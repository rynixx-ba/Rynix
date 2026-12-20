package com.zyrix.client.categories.combat;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.aim.AimInterop;
import com.zyrix.client.categories.movement.Scaffold;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.config.FriendNameStore;
import com.zyrix.client.config.IntegerSetting;
import com.zyrix.client.config.KeybindSetting;
import com.zyrix.client.gui.TickProgress;
import com.zyrix.client.inventory.InventorySelectedUtils;
import com.zyrix.client.utils.AutoVanish;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.PageRaltUtils;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import net.minecraft.block.AbstractRailBlock;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ChargedProjectilesComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArrowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.lwjgl.glfw.GLFW;

/**
 * Xbowcart: the auto cart combo of BOOST FPS 1.21.11 (boostfps 1.0.4, by 30th6_ | ! KhangRelaX), ported into Zyrix.
 *
 * The run: place a rail on the block under the crosshair (skipped when one is already there), light the cell the arrow
 * will cross (flint and steel, or nothing when the crossbow has Flame), place a TNT minecart on the rail, shoot the
 * charged crossbow at the cart, optionally return to the previous hotbar slot. Two triggers:
 *  - Activation Key: runs the combo on the block under your crosshair (BOOST FPS "Burst" / CROSSBOW mode).
 *  - Reactive Boost: when a nearby non-friend player's totem pops, finds the best floor cell around them and runs
 *    the same combo there by itself.
 * Refill (None / Normal / Legit) keeps a TNT minecart in one hotbar slot.
 *
 * NOT ported on purpose: BOOST FPS "BOW" mode (release-use-item trigger, bow trajectory, Max Range, Start Delay).
 * Zyrix already has bow handling in AutoCart. The old Zyrix Xbowcart (Apexx port: stage machine, Instant speed
 * mode, double cart, safety block, lava ignition) was removed; this class replaces it under the same module name.
 *
 * Differences from BOOST FPS, all forced by Zyrix's structure:
 *  - The 'Friends' text setting is replaced by Zyrix's own friend list (FriendNameStore).
 *  - Silent alignment (Camera Align off) sends LookAndOnGround packets and runs each interaction with the player's
 *    yaw/pitch temporarily set to that rotation, then restores the camera. BOOST FPS did it through four mixins
 *    (movement packets, keyboard input, entity velocity); no new mixins are added here, so no movement fix exists
 *    and none is needed because the camera is never turned.
 *  - Totem pops come from onPacketReceive (status 35, resolved on the client tick) instead of a new mixin.
 *  - Legit refill does not block your input; it waits for the movement keys to be released, then swaps.
 *  - A new run is ignored while one is already in progress; refill is paused during a run; any exit path of a run
 *    (including failures) clears the silent rotation. The activation key is ignored while a screen is open.
 *  - Debug Log writes to the game log (logger "Xbowcart") instead of logs/boostfps-client.log.
 *
 * NOT compiled against Zyrix here. Not run in game.
 */
public class Xbowcart extends Module {
   private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("Xbowcart");

   private static final int EVENT_POP = 35;
   private static final long POP_DEDUP_WINDOW_MS = 250L;
   private static final long CLIENT_ACTION_TIMEOUT_MS = 1000L;
   private static final double MAX_REACH = 4.5;
   private static final double MAX_REACH_SQ = 20.25;
   private static final double TRACK_RANGE_SQ = 36.0;
   private static final double NEARBY_PLAYER_RANGE = 6.0;
   private static final int REACTIVE_RADIUS = 4;
   private static final int DEBUG_OVERLAY_COLOR = 0x64FF0000;

   private static final String IGN_AUTO = "Auto";
   private static final String IGN_FLAME = "Flame Only";
   private static final String IGN_FLINT = "Flint Only";
   private static final String REFILL_NONE = "None";
   private static final String REFILL_NORMAL = "Normal";
   private static final String REFILL_LEGIT = "Legit";

   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "xbowcart-worker");
      thread.setDaemon(true);
      return thread;
   });

   private final KeybindSetting activationKey = new KeybindSetting("Activation Key", "Press to run the cart combo on the block under your crosshair. Ignored while a screen is open");
   private final IntegerSetting actionDelay = new IntegerSetting("Action Delay", "Milliseconds to wait between the steps of a run (rail, cart, fire, shot)", 25, 0, 100);
   private final BooleanSetting tickSyncSetting = new BooleanSetting("Tick Sync", "Wait one client tick after selecting the slot and aiming before each interaction. While on, Swap Back is skipped (as in BOOST FPS)", true);
   private final BooleanSetting swapBack = new BooleanSetting("Swap Back", "Return to the previous hotbar slot after the run. Only takes effect with Tick Sync off", true);
   private final BooleanSetting cameraAlign = new BooleanSetting("Camera Align", "Turn the real camera toward each target. Off: only the rotation the server sees turns", false);
   private final EnumSetting ignitionMode = new EnumSetting("Ignition Mode", "Auto = a Flame crossbow shoots straight through, otherwise flint and steel. Flame Only needs a Flame crossbow. Flint Only always places fire", IGN_AUTO, IGN_AUTO, IGN_FLAME, IGN_FLINT);
   private final IntegerSetting preferredSlot = new IntegerSetting("Preferred Slot", "Hotbar slot (1-9) tried first for the charged crossbow. Other slots are searched only when it is not ready", 1, 1, 9);
   private final BooleanSetting reactiveBoost = new BooleanSetting("Reactive Boost", "Run the combo by itself when a tracked player's totem pops", false);
   private final IntegerSetting reactiveDelay = new IntegerSetting("Reactive Delay", "Client ticks to wait after the totem pop before the reactive run starts", 0, 0, 20);
   private final BooleanSetting trackedTarget = new BooleanSetting("Tracked Target", "Reactive Boost accepts the nearest non-friend player within 6 blocks (the one tracked internally)", true);
   private final BooleanSetting nearbyPlayers = new BooleanSetting("Nearby Players", "Reactive Boost also accepts any non-friend player within 6 blocks", false);
   private final EnumSetting refillMode = new EnumSetting("Refill Mode", "Keeps a TNT minecart in the Buffer Slot. Normal swaps at once. Legit waits until your movement keys are released", REFILL_NONE, REFILL_NONE, REFILL_NORMAL, REFILL_LEGIT);
   private final IntegerSetting refillSlot = new IntegerSetting("Buffer Slot", "Hotbar slot (1-9) that Refill Mode fills with a TNT minecart from the inventory", 9, 1, 9);
   private final BooleanSetting debugOverlay = new BooleanSetting("Debug Overlay", "Red overlay on hotbar slots holding a crossbow that is not ready", false);
   private final BooleanSetting debugLog = new BooleanSetting("Debug Log", "Write each step of a run to the game log", false);

   private final TickSync tickSync = new TickSync();
   private final AtomicBoolean sequenceRunning = new AtomicBoolean(false);
   private volatile boolean trackerPaused;
   private volatile PlayerEntity trackedPlayer;
   private volatile float[] silentRotation;
   private volatile EntityStatusS2CPacket pendingPop;
   private boolean activationHeld;
   private boolean serverRotationDirty;
   private int lastPopEntityId = Integer.MIN_VALUE;
   private long lastPopAtMs = -1L;

   public Xbowcart() {
      super("Xbowcart", IconsPngType.COMBAT);
      this.addSettings(new ConfigSetting[]{
         this.activationKey, this.actionDelay, this.tickSyncSetting, this.swapBack, this.cameraAlign,
         this.ignitionMode, this.preferredSlot,
         this.reactiveBoost, this.reactiveDelay, this.trackedTarget, this.nearbyPlayers,
         this.refillMode, this.refillSlot,
         this.debugOverlay, this.debugLog
      });
   }

   /** True while a run is in progress (KillAura and AutoDrain stay off the hotbar and the rotation meanwhile). */
   public boolean isSequenceRunning() {
      return this.isEnabled() && this.sequenceRunning.get();
   }

   // ---- lifecycle and tick ------------------------------------------------------------------

   @Override
   protected void onEnable() {
      this.resetState();
   }

   @Override
   protected void onDisable() {
      this.resetState();
   }

   @Override
   public void onReset() {
      this.tickSync.onClientTick();
      if (!this.ready()) {
         this.resetState();
         return;
      }
      this.updateTracker();
      this.handlePendingPop();
      this.handleRefill();
      boolean pressed = this.isActivationDown();
      if (pressed && !this.activationHeld) {
         this.activationHeld = true;
         if (mc.currentScreen == null) {
            this.startCrossbowRun();
         }
      }
      if (!pressed) {
         this.activationHeld = false;
      }
   }

   @Override
   protected void onPacketReceive(AutoVanish event) {
      // Network thread: only remember the packet, resolve the entity on the client tick.
      if (event.packet instanceof EntityStatusS2CPacket status && status.getStatus() == EVENT_POP) {
         this.pendingPop = status;
      }
   }

   @Override
   public void onRender2D(TickProgress tickProgress) {
      if (!this.debugOverlay.isEnabled() || tickProgress == null || !this.ready() || mc.options.hudHidden
         || !this.hasDebugBaseRequirements()) {
         return;
      }
      DrawContext context = tickProgress.drawContext;
      int left = mc.getWindow().getScaledWidth() / 2 - 91;
      int top = mc.getWindow().getScaledHeight() - 22;
      for (int slot = 0; slot < 9; slot++) {
         if (this.isDebugCandidate(mc.player.getInventory().getStack(slot))) {
            int x = left + slot * 20 + 1;
            context.fill(x, top + 1, x + 20, top + 21, DEBUG_OVERLAY_COLOR);
         }
      }
   }

   private boolean ready() {
      return this.isEnabled() && mc.player != null && mc.world != null && mc.interactionManager != null;
   }

   private void resetState() {
      this.activationHeld = false;
      this.pendingPop = null;
      this.trackedPlayer = null;
      this.trackerPaused = false;
      this.endRotation();
   }

   // ---- triggers ----------------------------------------------------------------------------

   private boolean isActivationDown() {
      if (!this.activationKey.isBound() || mc.getWindow() == null) {
         return false;
      }
      int keyCode = this.activationKey.getKeyCode();
      if (keyCode < 0) {
         return false;
      }
      return PageRaltUtils.canFlag(keyCode)
         ? GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), PageRaltUtils.getValue(keyCode)) == 1
         : InputUtil.isKeyPressed(mc.getWindow(), keyCode);
   }

   /** Activation Key: the combo on the block under the crosshair. */
   private void startCrossbowRun() {
      if (this.sequenceRunning.get()) {
         this.log("ABORT reason=RUN_IN_PROGRESS");
         return;
      }
      if (this.otherModuleHoldsSwap()) {
         this.log("ABORT reason=OTHER_MODULE_HOLDS_HOTBAR");
         return;
      }
      SearchResult crossbow = this.selectCrossbowForActivation();
      SearchResult rail = this.findRailInHotbar();
      SearchResult cart = this.findItemInHotbar(Items.TNT_MINECART);
      if (!crossbow.found() || !rail.found() || !cart.found()) {
         this.abort("MISSING_CROSSBOW_RAIL_OR_CART", "Need a charged crossbow, a rail and a TNT minecart in the hotbar");
         return;
      }
      boolean hasFlame = this.hasFlame(mc.player.getInventory().getStack(crossbow.slot()));
      SearchResult flint = this.findItemInHotbar(Items.FLINT_AND_STEEL);
      IgnitionPath ignition = resolveIgnition(this.ignitionMode.getCurrentOption(), hasFlame, flint.found());
      this.log("IGNITION_DECISION requested=" + this.ignitionMode.getCurrentOption() + " resolved=" + ignition
         + " hasFlame=" + hasFlame + " hasFlint=" + flint.found());
      if (ignition == IgnitionPath.UNAVAILABLE) {
         this.abort("IGNITION_UNAVAILABLE", "No ignition available for the Ignition Mode (flint and steel or a Flame crossbow)");
         return;
      }
      BlockHitResult ray = this.rayTraceFromEyes(MAX_REACH);
      if (ray == null || ray.getType() != HitResult.Type.BLOCK) {
         this.abort("NO_TARGET_BLOCK", "No block under the crosshair in reach");
         return;
      }
      BlockPos hitPos = ray.getBlockPos();
      if (this.squaredDistanceFromEyes(Vec3d.ofCenter(hitPos)) > MAX_REACH_SQ) {
         this.abort("TARGET_OUT_OF_REACH", "Target block is out of reach");
         return;
      }
      BlockPos basePos = mc.world.getBlockState(hitPos).isAir() ? hitPos.down() : hitPos;
      boolean useFlint = ignition == IgnitionPath.FLINT_IGNITE;
      BlockPos firePos = useFlint ? this.findFirePosition(basePos) : null;
      if (useFlint && firePos == null) {
         this.abort("NO_FIRE_POSITION", "No cell next to the cart to light the fire on");
         return;
      }
      int previousSlot = mc.player.getInventory().getSelectedSlot();
      int delayMs = this.delayMs();
      this.log("START mode=CROSSBOW basePos=" + basePos + " delayMs=" + delayMs);
      this.sequenceRunning.set(true);
      WORKER.execute(() -> {
         try {
            // The rail step is always run here; its action skips the placement when a rail is already on the cell.
            this.runCartSequence(basePos, crossbow, rail, cart, flint, useFlint, firePos, false, previousSlot, delayMs, "CROSSBOW");
         } finally {
            this.finishRun();
         }
      });
   }

   private void handlePendingPop() {
      EntityStatusS2CPacket status = this.pendingPop;
      this.pendingPop = null;
      if (status == null || mc.world == null) {
         return;
      }
      Entity entity = status.getEntity(mc.world);
      if (entity instanceof PlayerEntity player) {
         this.onTotemPop(player);
      }
   }

   /** Reactive Boost entry: a player's totem popped. */
   private void onTotemPop(PlayerEntity popTarget) {
      long nowMs = System.nanoTime() / 1_000_000L;
      this.log("TOTEM_POP entityId=" + popTarget.getId() + " name=" + popTarget.getName().getString());
      if (isDuplicateTotemPop(popTarget.getId(), nowMs, this.lastPopEntityId, this.lastPopAtMs, POP_DEDUP_WINDOW_MS)) {
         this.log("POP_DEDUP entityId=" + popTarget.getId() + " elapsedMs=" + (nowMs - this.lastPopAtMs) + " action=SKIP");
         return;
      }
      this.lastPopEntityId = popTarget.getId();
      this.lastPopAtMs = nowMs;
      if (!this.reactiveBoost.isEnabled() || this.sequenceRunning.get() || popTarget == mc.player) {
         return;
      }
      if (this.isFriend(popTarget)) {
         this.log("FRIEND_SKIP entityId=" + popTarget.getId() + " name=" + popTarget.getName().getString());
         return;
      }
      boolean tracked = this.trackedTarget.isEnabled() && this.trackedPlayer == popTarget;
      boolean nearby = this.nearbyPlayers.isEnabled() && mc.player.distanceTo(popTarget) <= NEARBY_PLAYER_RANGE;
      this.log("TARGET_DECISION tracked=" + tracked + " nearby=" + nearby);
      if (!tracked && !nearby) {
         return;
      }
      if (this.otherModuleHoldsSwap()) {
         this.log("ABORT reason=OTHER_MODULE_HOLDS_HOTBAR");
         return;
      }
      BlockPos placePos = this.findReactiveBoostPosition(popTarget);
      if (placePos == null) {
         this.log("ABORT reason=NO_REACTIVE_POSITION");
         return;
      }
      SearchResult crossbow = this.selectCrossbowForActivation();
      SearchResult cart = this.findItemInHotbar(Items.TNT_MINECART);
      if (!crossbow.found() || !cart.found()) {
         this.log("ABORT reason=MISSING_CROSSBOW_OR_CART");
         return;
      }
      boolean hasFlame = this.hasFlame(mc.player.getInventory().getStack(crossbow.slot()));
      SearchResult flint = this.findItemInHotbar(Items.FLINT_AND_STEEL);
      IgnitionPath ignition = resolveIgnition(this.ignitionMode.getCurrentOption(), hasFlame, flint.found());
      this.log("IGNITION_DECISION requested=" + this.ignitionMode.getCurrentOption() + " resolved=" + ignition
         + " hasFlame=" + hasFlame + " hasFlint=" + flint.found());
      if (ignition == IgnitionPath.UNAVAILABLE) {
         this.log("ABORT reason=IGNITION_UNAVAILABLE mode=" + this.ignitionMode.getCurrentOption());
         return;
      }
      boolean useFlint = ignition == IgnitionPath.FLINT_IGNITE;
      BlockPos firePos = useFlint ? this.findFirePosition(placePos) : null;
      if (useFlint && firePos == null) {
         this.log("ABORT reason=NO_FIRE_POSITION");
         return;
      }
      boolean railExists = this.isRailBlock(mc.world.getBlockState(placePos.up()));
      SearchResult rail = this.findRailInHotbar();
      if (!railExists && !rail.found()) {
         this.log("ABORT reason=NO_RAIL");
         return;
      }
      this.startReactiveRun(placePos, crossbow, rail, cart, flint, useFlint, firePos, railExists);
   }

   private void startReactiveRun(BlockPos basePos, SearchResult crossbow, SearchResult rail, SearchResult cart, SearchResult flint,
                                 boolean useFlint, BlockPos firePos, boolean railExists) {
      int previousSlot = mc.player.getInventory().getSelectedSlot();
      int delayMs = this.delayMs();
      int startDelayMs = clamp(this.reactiveDelay.getValue(), 0, 20) * 50;
      this.log("START mode=REACTIVE_BOOST basePos=" + basePos + " delayMs=" + delayMs + " startDelayMs=" + startDelayMs);
      this.sequenceRunning.set(true);
      WORKER.execute(() -> {
         try {
            sleep(startDelayMs);
            if (!this.ready() || !this.reactiveBoost.isEnabled()) {
               return;
            }
            this.trackerPaused = true;
            this.runCartSequence(basePos, crossbow, rail, cart, flint, useFlint, firePos, railExists, previousSlot, delayMs, "REACTIVE_BOOST");
         } finally {
            this.trackerPaused = false;
            this.finishRun();
         }
      });
   }

   /** Runs on every exit of a run, success or not: nothing is left aimed or marked as running. */
   private void finishRun() {
      this.sequenceRunning.set(false);
      mc.execute(this::endRotation);
   }

   // ---- the combo ---------------------------------------------------------------------------

   /** Worker thread. rail may be missing (not found) when railExists is true. */
   private void runCartSequence(BlockPos basePos, SearchResult crossbow, SearchResult rail, SearchResult cart, SearchResult flint,
                                boolean useFlint, BlockPos firePos, boolean railExists, int previousSlot, int delayMs, String label) {
      Vec3d placeVec = this.surfaceCenter(basePos);
      if (!railExists) {
         if (!this.performPreparedInteraction("rail", () -> {
            this.applyRotation(calculateAngle(placeVec));
            this.selectHotbar(rail.slot(), "rail");
         }, () -> {
            if (!this.isRailBlock(mc.world.getBlockState(basePos.up()))) {
               this.placeRailOn(basePos);
            }
         })) {
            return;
         }
         sleep(delayMs);
      }

      if (useFlint) {
         Vec3d fireVec = new Vec3d(firePos.getX() + 0.5, firePos.getY() + 1.0, firePos.getZ() + 0.5);
         if (!this.performPreparedInteraction("flint", () -> {
            this.applyRotation(calculateAngle(fireVec));
            this.selectHotbar(flint.slot(), "flint");
         }, () -> this.interactWithBlock(new BlockHitResult(fireVec, Direction.UP, firePos, false), "fire"))) {
            return;
         }
         sleep(delayMs);
      }

      if (!this.performPreparedInteraction("cart", () -> {
         this.applyRotation(calculateAngle(placeVec));
         this.selectHotbar(cart.slot(), "cart");
      }, () -> this.placeMinecartOn(basePos))) {
         return;
      }
      sleep(delayMs);

      if (!this.performPreparedInteraction("crossbow", () -> this.prepareCrossbowShot(basePos, crossbow.slot()),
         () -> this.shootCrossbow(basePos, crossbow.slot()))) {
         return;
      }
      sleep(delayMs);
      this.onClientAndWait(() -> this.finishSequence(previousSlot, label));
   }

   private void finishSequence(int previousSlot, String label) {
      if (shouldSwapBack(this.swapBack.isEnabled(), this.tickSyncSetting.isEnabled())) {
         this.selectHotbar(previousSlot, "swap_back");
      } else if (this.swapBack.isEnabled() && this.tickSyncSetting.isEnabled()) {
         this.log("SWAP_BACK action=SKIP reason=TICK_SYNC");
      }
      this.endRotation();
      this.log("RESULT status=DONE mode=" + label);
   }

   /**
    * Worker thread. The preparation (aim and slot) runs on the client thread; with Tick Sync the interaction waits
    * for the next client tick, then runs on the client thread too.
    */
   private boolean performPreparedInteraction(String context, Runnable preparation, Runnable interaction) {
      AtomicLong preparedTick = new AtomicLong(-1L);
      if (!this.onClientAndWait(() -> {
         preparation.run();
         preparedTick.set(this.tickSync.currentTick());
      })) {
         return false;
      }
      if (this.tickSyncSetting.isEnabled()) {
         boolean synced;
         try {
            synced = this.tickSync.awaitTickAfter(preparedTick.get(), CLIENT_ACTION_TIMEOUT_MS);
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            synced = false;
         }
         this.log("SYNC context=" + context + " mode=TICK preparedTick=" + preparedTick.get()
            + " currentTick=" + this.tickSync.currentTick() + " status=" + (synced ? "READY" : "TIMEOUT"));
         if (!synced) {
            return false;
         }
      } else {
         this.log("SYNC context=" + context + " mode=FAST status=SKIP_WAIT");
      }
      return this.onClientAndWait(interaction);
   }

   /** Worker thread: runs the action on the client thread and waits for it. False when it could not run. */
   private boolean onClientAndWait(Runnable action) {
      if (!this.ready()) {
         return false;
      }
      CompletableFuture<Boolean> completed = new CompletableFuture<>();
      try {
         mc.execute(() -> {
            if (!this.ready()) {
               completed.complete(false);
               return;
            }
            try {
               action.run();
               completed.complete(true);
            } catch (RuntimeException exception) {
               completed.completeExceptionally(exception);
            }
         });
         return completed.get(CLIENT_ACTION_TIMEOUT_MS, TimeUnit.MILLISECONDS);
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
      } catch (Exception exception) {
         this.log("ABORT reason=CLIENT_ACTION_FAILED error=" + exception.getClass().getSimpleName());
      }
      return false;
   }

   private void selectHotbar(int slot, String context) {
      if (mc.player != null && slot >= 0 && slot <= 8) {
         InventorySelectedUtils.handleSelectedSlot(slot);
         this.log("SLOT context=" + context + " slot=" + slot);
      }
   }

   // ---- rotation ----------------------------------------------------------------------------

   private void applyRotation(float[] angle) {
      if (this.cameraAlign.isEnabled()) {
         AimInterop.applyRotation(mc, angle[0], angle[1]);
      } else {
         this.silentRotation = angle;
         this.sendLook(angle[0], angle[1]);
      }
      this.log("ROTATION yaw=" + angle[0] + " pitch=" + angle[1] + " visible=" + this.cameraAlign.isEnabled());
   }

   private void sendLook(float yaw, float pitch) {
      if (mc.player == null || mc.player.networkHandler == null) {
         return;
      }
      mc.player.networkHandler.sendPacket(new LookAndOnGround(yaw, pitch, mc.player.isOnGround(), mc.player.horizontalCollision));
      this.serverRotationDirty = true;
   }

   /** Client thread. Drops the silent rotation and puts the server back on the camera if it was left elsewhere. */
   private void endRotation() {
      this.silentRotation = null;
      if (this.serverRotationDirty) {
         this.serverRotationDirty = false;
         if (mc.player != null && mc.player.networkHandler != null) {
            mc.player.networkHandler.sendPacket(new LookAndOnGround(mc.player.getYaw(), mc.player.getPitch(), mc.player.isOnGround(), mc.player.horizontalCollision));
         }
      }
   }

   /** Runs the action with the player's yaw/pitch set to the silent rotation, then puts the camera back. */
   private void runWithInteractionRotation(float[] angle, Runnable action) {
      if (mc.player == null) {
         return;
      }
      if (this.cameraAlign.isEnabled() || angle == null) {
         action.run();
         return;
      }
      float previousYaw = mc.player.getYaw();
      float previousPitch = mc.player.getPitch();
      this.sendLook(angle[0], angle[1]);
      mc.player.setYaw(angle[0]);
      mc.player.setPitch(angle[1]);
      try {
         action.run();
      } finally {
         mc.player.setYaw(previousYaw);
         mc.player.setPitch(previousPitch);
      }
   }

   // ---- interactions ------------------------------------------------------------------------

   private void interactWithItem() {
      if (this.ready()) {
         this.runWithInteractionRotation(this.silentRotation, () -> mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND));
      }
   }

   private void interactWithBlock(BlockHitResult hitResult, String context) {
      if (this.ready()) {
         this.runWithInteractionRotation(this.silentRotation, () -> mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hitResult));
         mc.player.swingHand(Hand.MAIN_HAND);
         this.log("INTERACT context=" + context + " block=" + hitResult.getBlockPos());
      }
   }

   private void placeRailOn(BlockPos basePos) {
      Vec3d hitPos = new Vec3d(basePos.getX() + 0.5, basePos.up().getY(), basePos.getZ() + 0.5);
      this.interactWithBlock(new BlockHitResult(hitPos, Direction.UP, basePos, false), "rail");
   }

   private void placeMinecartOn(BlockPos basePos) {
      Vec3d hitPos = new Vec3d(basePos.getX() + 0.5, basePos.up().getY() + 0.125, basePos.getZ() + 0.5);
      this.interactWithBlock(new BlockHitResult(hitPos, Direction.UP, basePos.up(), false), "cart");
   }

   private void prepareCrossbowShot(BlockPos basePos, int crossbowSlot) {
      Vec3d minecartCenter = new Vec3d(basePos.getX() + 0.5, basePos.getY() + 1.5, basePos.getZ() + 0.5);
      this.applyRotation(calculateAngle(minecartCenter));
      this.selectHotbar(crossbowSlot, "crossbow");
   }

   private void shootCrossbow(BlockPos basePos, int crossbowSlot) {
      if (!lockedCrossbowStillCharged(crossbowSlot, slot -> this.isCrossbowCharged(mc.player.getInventory().getStack(slot)))) {
         this.log("ABORT reason=LOCKED_CROSSBOW_INVALID slot=" + (crossbowSlot + 1));
         return;
      }
      this.interactWithItem();
      mc.player.swingHand(Hand.MAIN_HAND);
      this.log("SHOOT basePos=" + basePos);
   }

   // ---- geometry and searches ---------------------------------------------------------------

   /** Yaw and pitch from the player's eyes to the point (degrees, Minecraft convention). */
   private static float[] calculateAngle(Vec3d target) {
      Vec3d eyes = mc.player.getEyePos();
      double dx = target.x - eyes.x;
      double dy = target.y - eyes.y;
      double dz = target.z - eyes.z;
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      float yaw = MathHelper.wrapDegrees((float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
      float pitch = MathHelper.clamp((float)(-Math.toDegrees(Math.atan2(dy, horizontal))), -90.0F, 90.0F);
      return new float[]{yaw, pitch};
   }

   private Vec3d surfaceCenter(BlockPos basePos) {
      return new Vec3d(basePos.getX() + 0.5, basePos.up().getY(), basePos.getZ() + 0.5);
   }

   private double squaredDistanceFromEyes(Vec3d point) {
      return mc.player.getEyePos().squaredDistanceTo(point);
   }

   private BlockHitResult rayTraceFromEyes(double maxRange) {
      Vec3d eyes = mc.player.getEyePos();
      Vec3d end = eyes.add(mc.player.getRotationVec(1.0F).multiply(maxRange));
      return mc.world.raycast(new RaycastContext(eyes, end, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, mc.player));
   }

   /** The cell next to the cart's cell that the arrow's line to the cart crosses, for flint and steel. */
   private BlockPos findFirePosition(BlockPos targetPos) {
      Vec3d eyes = mc.player.getEyePos();
      Vec3d minecart = new Vec3d(targetPos.getX() + 0.5, targetPos.getY() + 1.5, targetPos.getZ() + 0.5);
      Vec3d direction = minecart.subtract(eyes).normalize();
      Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
      BlockPos best = null;
      double bestScore = Double.MAX_VALUE;
      for (Direction side : sides) {
         BlockPos candidate = targetPos.offset(side);
         if (this.isValidSupport(candidate) && mc.world.isAir(candidate.up())) {
            Vec3d fireCenter = new Vec3d(candidate.getX() + 0.5, candidate.getY() + 1.0, candidate.getZ() + 0.5);
            double t = fireCenter.subtract(eyes).dotProduct(direction);
            double minecartT = minecart.subtract(eyes).dotProduct(direction);
            if (t > 0.0 && t < minecartT) {
               double score = eyes.add(direction.multiply(t)).distanceTo(fireCenter);
               if (score < bestScore) {
                  bestScore = score;
                  best = candidate;
               }
            }
         }
      }
      if (best == null) {
         for (Direction side : sides) {
            BlockPos candidate = targetPos.offset(side);
            if (this.isValidSupport(candidate) && mc.world.isAir(candidate.up())) {
               return candidate;
            }
         }
      }
      return best;
   }

   /** Reactive Boost: the floor cell near the target whose cart would reach their feet, nearest to them wins. */
   private BlockPos findReactiveBoostPosition(Entity target) {
      Vec3d playerEyes = mc.player.getEyePos();
      Box targetBox = target.getBoundingBox();
      Vec3d targetFeet = new Vec3d(target.getX(), targetBox.minY, target.getZ());
      BlockPos targetPos = target.getBlockPos();
      BlockPos bestPos = null;
      double bestDistance = Double.MAX_VALUE;
      for (int x = targetPos.getX() - REACTIVE_RADIUS; x <= targetPos.getX() + REACTIVE_RADIUS; x++) {
         for (int z = targetPos.getZ() - REACTIVE_RADIUS; z <= targetPos.getZ() + REACTIVE_RADIUS; z++) {
            for (int y = targetPos.getY() - REACTIVE_RADIUS; y <= targetPos.getY(); y++) {
               BlockPos candidate = new BlockPos(x, y, z);
               if (!this.isValidSupport(candidate) || (double)(candidate.getY() + 1) > targetBox.minY) {
                  continue;
               }
               BlockState above = mc.world.getBlockState(candidate.up());
               if (!above.isAir() && !this.isRailBlock(above)) {
                  continue;
               }
               Vec3d surface = new Vec3d(x + 0.5, y + 1.0, z + 0.5);
               if (this.squaredDistanceFromEyes(surface) > MAX_REACH_SQ) {
                  continue;
               }
               BlockHitResult sight = mc.world.raycast(new RaycastContext(playerEyes, surface, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player));
               boolean sightClear = sight == null || sight.getType() != HitResult.Type.BLOCK || sight.getBlockPos().equals(candidate);
               if (!sightClear || !this.isPathClearOfPlayers(playerEyes, surface, target)) {
                  continue;
               }
               Vec3d cartCenter = new Vec3d(x + 0.5, y + 1.5, z + 0.5);
               BlockHitResult damage = mc.world.raycast(new RaycastContext(cartCenter, targetFeet, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player));
               if (damage != null && damage.getType() == HitResult.Type.BLOCK) {
                  continue;
               }
               double distance = cartCenter.squaredDistanceTo(targetFeet);
               if (distance < bestDistance) {
                  bestDistance = distance;
                  bestPos = candidate;
               }
            }
         }
      }
      this.log("POSITION selected=" + bestPos + " targetId=" + target.getId());
      return bestPos;
   }

   private boolean isPathClearOfPlayers(Vec3d from, Vec3d to, Entity excluded) {
      for (PlayerEntity player : mc.world.getPlayers()) {
         if (player != mc.player && player != excluded && player.getBoundingBox().raycast(from, to).isPresent()) {
            return false;
         }
      }
      return true;
   }

   private boolean isValidSupport(BlockPos pos) {
      if (mc.world == null) {
         return false;
      }
      BlockState state = mc.world.getBlockState(pos);
      return !state.isAir() && state.isSolidBlock(mc.world, pos);
   }

   private boolean isRailBlock(BlockState state) {
      return state != null && state.getBlock() instanceof AbstractRailBlock;
   }

   // ---- inventory ---------------------------------------------------------------------------

   private SearchResult findInHotbar(Predicate<ItemStack> predicate) {
      if (mc.player == null) {
         return SearchResult.missing();
      }
      for (int slot = 0; slot < 9; slot++) {
         if (predicate.test(mc.player.getInventory().getStack(slot))) {
            return new SearchResult(true, slot);
         }
      }
      return SearchResult.missing();
   }

   private SearchResult findItemInHotbar(Item... items) {
      return this.findInHotbar(stack -> {
         for (Item item : items) {
            if (stack.isOf(item)) {
               return true;
            }
         }
         return false;
      });
   }

   private SearchResult findItemInInventory(Item item) {
      if (mc.player == null) {
         return SearchResult.missing();
      }
      for (int index = 9; index < 36; index++) {
         if (mc.player.getInventory().getStack(index).isOf(item)) {
            return new SearchResult(true, index);
         }
      }
      return SearchResult.missing();
   }

   private SearchResult findRailInHotbar() {
      return this.findItemInHotbar(Items.RAIL, Items.POWERED_RAIL, Items.DETECTOR_RAIL, Items.ACTIVATOR_RAIL);
   }

   private SearchResult selectCrossbowForActivation() {
      CrossbowSelection selection = selectChargedCrossbowSlot(this.preferredSlot.getValue(),
         slot -> this.isCrossbowCharged(mc.player.getInventory().getStack(slot)));
      this.log("CROSSBOW_SELECT preferredSlot=" + clamp(this.preferredSlot.getValue(), 1, 9)
         + " selectedSlot=" + (selection.found() ? selection.slot() + 1 : -1) + " fallback=" + selection.fallback());
      return selection.found() ? new SearchResult(true, selection.slot()) : SearchResult.missing();
   }

   private boolean isCrossbowCharged(ItemStack stack) {
      ChargedProjectilesComponent projectiles = stack.get(DataComponentTypes.CHARGED_PROJECTILES);
      return stack.isOf(Items.CROSSBOW) && projectiles != null && !projectiles.isEmpty();
   }

   private boolean hasFlame(ItemStack stack) {
      return stack.getEnchantments().getEnchantments().stream().anyMatch(entry -> entry.matchesKey(Enchantments.FLAME));
   }

   private boolean hasArrowAmmoInInventory() {
      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (!stack.isEmpty() && stack.getItem() instanceof ArrowItem) {
            return true;
         }
      }
      ItemStack offhand = mc.player.getOffHandStack();
      return !offhand.isEmpty() && offhand.getItem() instanceof ArrowItem;
   }

   // ---- refill ------------------------------------------------------------------------------

   private void handleRefill() {
      String mode = this.refillMode.getCurrentOption();
      if (REFILL_NONE.equalsIgnoreCase(mode) || this.sequenceRunning.get()) {
         return;
      }
      if (mc.currentScreen != null || mc.player.currentScreenHandler != mc.player.playerScreenHandler) {
         return;
      }
      int hotbarSlot = clamp(this.refillSlot.getValue(), 1, 9) - 1;
      if (mc.player.getInventory().getStack(hotbarSlot).isOf(Items.TNT_MINECART)) {
         return;
      }
      SearchResult cart = this.findItemInInventory(Items.TNT_MINECART);
      if (!cart.found()) {
         return;
      }
      if (REFILL_LEGIT.equalsIgnoreCase(mode) && this.isMovementKeyDown()) {
         return;
      }
      mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, cart.slot(), hotbarSlot, SlotActionType.SWAP, mc.player);
      this.log("REFILL mode=" + mode + " inventorySlot=" + cart.slot() + " hotbarSlot=" + hotbarSlot);
   }

   private boolean isMovementKeyDown() {
      return mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed()
         || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed();
   }

   // ---- tracking, friends, debug overlay ----------------------------------------------------

   /** The nearest living non-friend player within 6 blocks (BOOST FPS TargetManager). */
   private void updateTracker() {
      if (this.trackerPaused) {
         return;
      }
      PlayerEntity best = null;
      double bestDistance = Double.MAX_VALUE;
      for (PlayerEntity player : mc.world.getPlayers()) {
         if (player == mc.player || !player.isAlive() || this.isFriend(player)) {
            continue;
         }
         double distance = mc.player.squaredDistanceTo(player);
         if (distance <= TRACK_RANGE_SQ && distance < bestDistance) {
            bestDistance = distance;
            best = player;
         }
      }
      this.trackedPlayer = best;
   }

   private boolean isFriend(PlayerEntity player) {
      return FriendNameStore.isFriend(player.getName().getString());
   }

   private boolean hasDebugBaseRequirements() {
      if (!this.findRailInHotbar().found() || !this.findItemInHotbar(Items.TNT_MINECART).found() || !this.hasArrowAmmoInInventory()) {
         return false;
      }
      for (int slot = 0; slot < 9; slot++) {
         if (this.isDebugCandidate(mc.player.getInventory().getStack(slot))) {
            return true;
         }
      }
      return false;
   }

   private boolean isDebugCandidate(ItemStack stack) {
      return stack.isOf(Items.CROSSBOW) && !this.isCrossbowCharged(stack)
         && resolveIgnition(this.ignitionMode.getCurrentOption(), this.hasFlame(stack), this.findItemInHotbar(Items.FLINT_AND_STEEL).found()) != IgnitionPath.UNAVAILABLE;
   }

   /** Another system (attack lock, Scaffold) owns the hotbar or the aim right now. */
   private boolean otherModuleHoldsSwap() {
      if (AimInterop.isAttackLocked(mc)) {
         return true;
      }
      for (Module module : ModuleRegistry.getModules()) {
         if (module != this && module.isEnabled() && module instanceof Scaffold) {
            return true;
         }
      }
      return false;
   }

   // ---- small helpers -----------------------------------------------------------------------

   private int delayMs() {
      return clamp(this.actionDelay.getValue(), 0, 100);
   }

   private void log(String message) {
      if (this.debugLog.isEnabled()) {
         LOG.info("{}", message);
      }
   }

   /** Client thread only: logs the reason and tells the player. */
   private void abort(String reason, String message) {
      this.log("ABORT reason=" + reason);
      if (mc.player != null) {
         mc.player.sendMessage(Text.literal("\u00a77[Xbowcart]\u00a7r " + message), false);
      }
   }

   private static int clamp(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }

   private static void sleep(long delayMs) {
      if (delayMs > 0L) {
         try {
            Thread.sleep(delayMs);
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
         }
      }
   }

   // ---- pure policy (BOOST FPS FpsOptimizerPolicy) ------------------------------------------

   private enum IgnitionPath {
      FLAME_DIRECT,
      FLINT_IGNITE,
      UNAVAILABLE
   }

   private record CrossbowSelection(int slot, boolean fallback) {
      boolean found() {
         return this.slot >= 0;
      }
   }

   private record SearchResult(boolean found, int slot) {
      static SearchResult missing() {
         return new SearchResult(false, -1);
      }
   }

   private static IgnitionPath resolveIgnition(String mode, boolean hasFlame, boolean hasFlint) {
      if (IGN_FLAME.equalsIgnoreCase(mode)) {
         return hasFlame ? IgnitionPath.FLAME_DIRECT : IgnitionPath.UNAVAILABLE;
      }
      if (IGN_FLINT.equalsIgnoreCase(mode)) {
         return hasFlint ? IgnitionPath.FLINT_IGNITE : IgnitionPath.UNAVAILABLE;
      }
      if (hasFlame) {
         return IgnitionPath.FLAME_DIRECT;
      }
      return hasFlint ? IgnitionPath.FLINT_IGNITE : IgnitionPath.UNAVAILABLE;
   }

   private static CrossbowSelection selectChargedCrossbowSlot(int preferredSlotOneBased, IntPredicate chargedAtSlot) {
      int preferred = clamp(preferredSlotOneBased, 1, 9) - 1;
      if (chargedAtSlot.test(preferred)) {
         return new CrossbowSelection(preferred, false);
      }
      for (int slot = 0; slot < 9; slot++) {
         if (chargedAtSlot.test(slot)) {
            return new CrossbowSelection(slot, true);
         }
      }
      return new CrossbowSelection(-1, true);
   }

   private static boolean lockedCrossbowStillCharged(int lockedSlot, IntPredicate chargedAtSlot) {
      return lockedSlot >= 0 && lockedSlot < 9 && chargedAtSlot.test(lockedSlot);
   }

   private static boolean isDuplicateTotemPop(int entityId, long nowMillis, int lastEntityId, long lastAcceptedMillis, long windowMillis) {
      return entityId == lastEntityId && lastAcceptedMillis >= 0L && nowMillis >= lastAcceptedMillis
         && nowMillis - lastAcceptedMillis < Math.max(0L, windowMillis);
   }

   private static boolean shouldSwapBack(boolean configuredSwapBack, boolean tickSync) {
      return configuredSwapBack && !tickSync;
   }

   /** Counts client ticks so the worker can wait for the tick after a slot change or aim (BOOST FPS ClientTickSynchronizer). */
   private static final class TickSync {
      private final Object monitor = new Object();
      private long tick;

      long currentTick() {
         synchronized (this.monitor) {
            return this.tick;
         }
      }

      void onClientTick() {
         synchronized (this.monitor) {
            this.tick++;
            this.monitor.notifyAll();
         }
      }

      boolean awaitTickAfter(long preparedTick, long timeoutMs) throws InterruptedException {
         long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(Math.max(0L, timeoutMs));
         synchronized (this.monitor) {
            while (this.tick <= preparedTick) {
               long remaining = deadline - System.nanoTime();
               if (remaining <= 0L) {
                  return false;
               }
               TimeUnit.NANOSECONDS.timedWait(this.monitor, remaining);
            }
            return true;
         }
      }
   }
}
