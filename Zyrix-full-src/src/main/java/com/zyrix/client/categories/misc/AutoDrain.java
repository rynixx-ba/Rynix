package com.zyrix.client.categories.misc;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.aim.AimInterop;
import com.zyrix.client.categories.combat.Xbowcart;
import com.zyrix.client.categories.movement.Scaffold;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.config.FriendNameStore;
import com.zyrix.client.config.RangeSetting;
import com.zyrix.client.inventory.InventorySelectedUtils;
import com.zyrix.client.mixins.AccessorKeyBinding;
import com.zyrix.client.mixins.AccessorMinecraftClient;
import com.zyrix.client.utils.AutoDrainLogic;
import com.zyrix.client.utils.AutoDrainLogic.AttemptMemory;
import com.zyrix.client.utils.IconsPngType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import net.minecraft.block.AbstractCauldronBlock;
import net.minecraft.block.AbstractRedstoneGateBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

/**
 * AutoDrain: empties still water and lava sources within 3 blocks of the player, nearest first.
 *
 *  - Bucket: the vanilla empty-bucket pickup (interactItem). The server repeats the fluid raycast with the rotation
 *    it knows, so one look packet goes out before the use and one back to the camera right after it.
 *  - Block: a block from the hotbar is placed into the source through the face of a neighbour (interactBlock with a
 *    built hit result). The hit travels in the packet, so this mode sends no rotation.
 *
 * Source: AutoDrain-deobf (AutoDrainModule, DrainTarget, AutoDrainMode). What changed because Zyrix has none of its
 * helper classes:
 *  - RotationActionController (SILENT) is a synchronous silent rotation.
 *    The NORMAL ("Legit") rotation mode and its Strength setting are not ported.
 *  - UnidentifiedClass0104 (hotbar scheduler) is InventorySelectedUtils plus Switch Delay in ms.
 *  - UnidentifiedClass0222 (global action lock) is AimInterop.isAttackLocked plus the Zyrix modules that hold the
 *    hotbar (an Xbowcart run, Scaffold).
 *  - ClientPlayerInteractionManagerMixin0043 (onBucketEmptied after interactBlock) is a mixin on BucketItem.placeFluid,
 *    because the vanilla pour goes through interactItem, not interactBlock.
 *
 * Changes against the source, all from reading the code:
 *  - Memory for sources that do not go away (AutoDrainLogic.AttemptMemory). A use the client accepts is confirmed
 *    CONFIRM_TICKS later: fluid gone means it worked and the counts are reset, fluid still there means the use counts
 *    as failed. Three failed uses of one position skip it for BACKOFF_TICKS, and the same count exists per hotbar slot,
 *    so one protected or endless source no longer keeps the hotbar switching while nothing else is reached.
 *  - Reach is the live block interaction range, not a fixed 4.5 blocks.
 *  - Block mode needs the fluid block to be replaceable (no waterlogged blocks) and the neighbour to be a plain solid
 *    block with no block entity and no interaction of its own (doors, buttons, TNT, note block, ...), because the
 *    click lands on that neighbour.
 *  - The action slot search starts with the selected slot.
 *  - Protect Friends: a source within two blocks of a friend is skipped, so water a friend poured
 *    for their own web or movement play is never taken.
 *
 * Compiled against Zyrix and Minecraft 1.21.11 (yarn build 4); not tested in game. Only AutoDrainLogic ran on a JVM.
 */
public class AutoDrain extends Module {
   private static final String MODE_BUCKET = "Bucket";
   private static final String MODE_BLOCK = "Block";
   private static final int HOTBAR_SIZE = 9;
   /** Block radius around the player's block that is searched (the source uses 3). */
   private static final double SCAN_RADIUS = 3.0;
   private static final double SCAN_RADIUS_SQ = SCAN_RADIUS * SCAN_RADIUS;
   /** Sources this close to a friend stay alone while Protect Friends is on. */
   private static final double FRIEND_RADIUS = 2.0;
   private static final double FRIEND_RADIUS_SQ = FRIEND_RADIUS * FRIEND_RADIUS;
   /** Moves the click point off the neighbour's face, into the neighbour, before it is raycast. */
   private static final double AIM_EPSILON = 0.01;
   /** Neighbours tried in Block mode. Up is left out like in the source. */
   private static final Direction[] PLACE_DIRECTIONS = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
   /** A use the client accepted is checked after this many ticks: fluid gone = it worked. */
   private static final int CONFIRM_TICKS = 10;
   /** A position the player poured fluid onto stays protected while the fluid is there, and this long after it is gone. */
   private static final int SELF_FILL_TICKS = 120;
   /** How many of the nearest candidates get a line-of-sight check before the scan gives up. */
   private static final int MAX_RESOLVED_CANDIDATES = 16;

   private final EnumSetting mode = new EnumSetting("Mode", "Bucket = pick the source up with an empty bucket, Block = place a block from the hotbar into it", MODE_BUCKET, MODE_BUCKET, MODE_BLOCK);
   private final RangeSetting switchDelay = new RangeSetting("Switch Delay", "Random milliseconds to wait after a hotbar switch", 0.0, 0.0, 0.0, 300.0, 5.0);
   private final BooleanSetting switchBack = new BooleanSetting("Switch Back", "Return to the slot you started on after each pickup", true);
   private final BooleanSetting protectFriends = new BooleanSetting("Protect Friends", "Never drain sources within two blocks of a friend; water a friend poured stays theirs", true);

   /** A fluid source to empty. supportPos and clickFace only exist in Block mode. */
   private record DrainTarget(BlockPos pos, Vec3d hitPos, BlockPos supportPos, Direction clickFace, Vec3d raycastPos) {
   }

   private record Candidate(BlockPos pos, double distanceSq) {
   }

   /** A use the client accepted, waiting for the world to show whether it worked. */
   private record PendingUse(BlockPos pos, int usedAt, int slot) {
   }

   /** Failed uses per source position, keyed by BlockPos.asLong(). */
   private final AttemptMemory attempts = new AttemptMemory();
   /** Failed uses per hotbar slot. A slot whose item never works gives way to the next one. */
   private final AttemptMemory slotFailures = new AttemptMemory();
   private final Map<BlockPos, Integer> selfFilledPositions = new HashMap<>();
   private final Map<Long, PendingUse> pendingUses = new HashMap<>();
   private ClientPlayerEntity trackedPlayer;
   private DrainTarget target;
   private int originalSlot = -1;
   private int actionSlot = -1;
   private int jobAttempts;
   private int nextAttemptAge;
   private long actionReadyAtMs;

   public AutoDrain() {
      super("AutoDrain", IconsPngType.MISC);
      this.addSettings(this.mode, this.switchDelay, this.switchBack, this.protectFriends);
   }

   // ---- lifecycle ---------------------------------------------------------------------------

   @Override
   protected void onEnable() {
      this.trackedPlayer = null;
      this.dropJob();
      this.clearMemory();
   }

   @Override
   protected void onDisable() {
      this.finishJob();
   }

   @Override
   protected void onReset() {
      if (!this.isClientReady() || mc.player.isDead() || mc.player.isSpectator() || mc.currentScreen != null || this.hotbarTaken()) {
         this.finishJob();
         return;
      }

      this.trackPlayer();
      int age = mc.player.age;
      this.pruneSelfFilled(age);
      this.attempts.prune(age);
      this.slotFailures.prune(age);
      this.confirmUses(age);
      if (this.target == null) {
         this.startJob();
      }

      if (this.target != null) {
         this.tickJob();
      }
   }

   private boolean isClientReady() {
      return mc.player != null && mc.player.networkHandler != null && mc.world != null && mc.interactionManager != null && mc.options != null;
   }

   /** True while another system owns the hotbar or the server-side rotation. */
   private boolean hotbarTaken() {
      if (AimInterop.isAttackLocked(mc)) {
         return true;
      }

      for (Module module : ModuleRegistry.getModules()) {
         if (!module.isEnabled()) {
            continue;
         }

         if (module instanceof Xbowcart xbowcart && xbowcart.isSequenceRunning()) {
            return true;
         }

         if (module instanceof Scaffold) {
            return true;
         }
      }

      return false;
   }

   /** A new player entity (respawn, another world) starts with empty memory. */
   private void trackPlayer() {
      if (this.trackedPlayer == mc.player) {
         return;
      }

      this.trackedPlayer = mc.player;
      this.dropJob();
      this.clearMemory();
   }

   private void clearMemory() {
      this.attempts.clear();
      this.slotFailures.clear();
      this.selfFilledPositions.clear();
      this.pendingUses.clear();
   }

   /** Called by MixinBucketItemAutoDrain when a bucket pours fluid on the client (the player pouring by hand). */
   public void onFluidPlaced(BlockPos pos) {
      if (mc.player != null && pos != null) {
         this.selfFilledPositions.put(pos.toImmutable(), mc.player.age);
      }
   }

   private void pruneSelfFilled(int age) {
      this.selfFilledPositions.entrySet().removeIf(entry -> age - entry.getValue() > SELF_FILL_TICKS && !this.isSource(mc.world.getFluidState(entry.getKey())));
   }

   /** A use that was accepted CONFIRM_TICKS ago: fluid gone = it worked (counts reset), fluid still there = failed use. */
   private void confirmUses(int age) {
      if (this.pendingUses.isEmpty()) {
         return;
      }

      Iterator<PendingUse> iterator = this.pendingUses.values().iterator();
      while (iterator.hasNext()) {
         PendingUse use = iterator.next();
         if (age < use.usedAt() || age - use.usedAt() < CONFIRM_TICKS) {
            continue;
         }

         iterator.remove();
         if (!this.isSource(mc.world.getFluidState(use.pos()))) {
            this.attempts.forget(use.pos().asLong());
            this.slotFailures.forget(use.slot());
         }
      }
   }

   // ---- job ---------------------------------------------------------------------------------

   private void startJob() {
      this.actionSlot = this.findActionSlot();
      if (this.actionSlot < 0) {
         return;
      }

      DrainTarget found = this.scanForTarget();
      if (found == null) {
         this.actionSlot = -1;
         return;
      }

      this.target = found;
      this.jobAttempts = 0;
      this.nextAttemptAge = 0;
      int selected = mc.player.getInventory().getSelectedSlot();
      if (selected == this.actionSlot) {
         this.originalSlot = -1;
         this.actionReadyAtMs = 0L;
      } else {
         this.originalSlot = selected;
         InventorySelectedUtils.handleSelectedSlot(this.actionSlot);
         this.actionReadyAtMs = System.currentTimeMillis() + this.rollSwitchDelayMs();
      }
   }

   private void dropJob() {
      this.target = null;
      this.originalSlot = -1;
      this.actionSlot = -1;
      this.jobAttempts = 0;
      this.nextAttemptAge = 0;
      this.actionReadyAtMs = 0L;
   }

   /** Ends the job and puts the hotbar back when this module switched it and the player did not touch the slot since. */
   private void finishJob() {
      if (this.originalSlot >= 0 && this.switchBack.isEnabled() && mc.player != null && mc.player.getInventory().getSelectedSlot() == this.actionSlot) {
         InventorySelectedUtils.handleSelectedSlot(this.originalSlot);
      }

      this.dropJob();
   }

   private void tickJob() {
      int age = mc.player.age;
      int selected = mc.player.getInventory().getSelectedSlot();
      if (!this.isDrainable(this.target.pos()) || selected != this.actionSlot || !this.isActionItem(mc.player.getInventory().getStack(selected))) {
         this.finishJob();
         return;
      }

      if (age < this.nextAttemptAge || System.currentTimeMillis() < this.actionReadyAtMs) {
         return;
      }

      // Vanilla handled a right click in the last ticks; leave that one alone.
      if (((AccessorMinecraftClient)mc).zyrixGetItemUseCooldown() > 0) {
         return;
      }

      long key = this.target.pos().asLong();
      this.attempts.record(key, age);
      this.slotFailures.record(this.actionSlot, age);
      this.jobAttempts++;
      boolean accepted = this.isBlockMode() ? this.placeBlock(this.target) : this.pickUpWithBucket(this.target);
      if (accepted) {
         this.pendingUses.put(key, new PendingUse(this.target.pos(), age, this.actionSlot));
      }

      if (accepted || this.jobAttempts >= AutoDrainLogic.MAX_ATTEMPTS) {
         this.finishJob();
      } else {
         this.nextAttemptAge = age + AutoDrainLogic.RETRY_GAP_TICKS;
      }
   }

   private boolean isBlockMode() {
      return MODE_BLOCK.equals(this.mode.getCurrentOption());
   }

   /** A still water or lava source that is not protected, not skipped after too many failed uses and not waiting for its confirmation. */
   private boolean isDrainable(BlockPos pos) {
      long key = pos.asLong();
      if (this.selfFilledPositions.containsKey(pos) || this.attempts.isBlocked(key, mc.player.age) || this.pendingUses.containsKey(key)) {
         return false;
      }

      if (this.isNearFriend(pos)) {
         return false;
      }

      return this.isSource(mc.world.getFluidState(pos));
   }

   /** True while a friend stands within two blocks of the source; water a friend poured stays theirs. */
   private boolean isNearFriend(BlockPos pos) {
      if (!this.protectFriends.isFlag3()) {
         return false;
      }

      for (AbstractClientPlayerEntity player : mc.world.getPlayers()) {
         if (player != mc.player && FriendNameStore.isFriend(player.getName().getString()) && player.getBlockPos().getSquaredDistance(pos) <= FRIEND_RADIUS_SQ) {
            return true;
         }
      }

      return false;
   }

   private boolean isSource(FluidState fluidState) {
      return fluidState.isStill() && (fluidState.isOf(Fluids.WATER) || fluidState.isOf(Fluids.LAVA));
   }

   /** Nearest source in reach that this mode can act on, or null. */
   private DrainTarget scanForTarget() {
      Vec3d feet = mc.player.getEntityPos();
      Vec3d eye = mc.player.getEyePos();
      double reach = mc.player.getBlockInteractionRange();
      double reachSq = reach * reach;
      BlockPos origin = mc.player.getBlockPos();
      int radius = (int)Math.ceil(SCAN_RADIUS);
      BlockPos.Mutable cursor = new BlockPos.Mutable();
      List<Candidate> candidates = new ArrayList<>();

      for (int dy = -radius; dy <= radius; dy++) {
         for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
               cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
               if (!this.isDrainable(cursor)) {
                  continue;
               }

               Vec3d center = Vec3d.ofCenter(cursor);
               double distanceSq = feet.squaredDistanceTo(center);
               if (distanceSq <= SCAN_RADIUS_SQ && eye.squaredDistanceTo(center) <= reachSq) {
                  candidates.add(new Candidate(cursor.toImmutable(), distanceSq));
               }
            }
         }
      }

      if (candidates.size() > 1) {
         candidates.sort(Comparator.comparingDouble(Candidate::distanceSq));
      }

      int limit = Math.min(candidates.size(), MAX_RESOLVED_CANDIDATES);
      for (int i = 0; i < limit; i++) {
         DrainTarget resolved = this.resolveTarget(candidates.get(i).pos());
         if (resolved != null) {
            return resolved;
         }
      }

      return null;
   }

   /** Builds the hit for one source, or null when no clear line to it exists. */
   private DrainTarget resolveTarget(BlockPos pos) {
      Vec3d center = Vec3d.ofCenter(pos);
      if (!this.isBlockMode()) {
         // The vanilla empty bucket raycasts for a fluid source along the view: the same ray must reach this source first.
         return this.isVisible(center, pos, FluidHandling.SOURCE_ONLY) ? new DrainTarget(pos, center, null, null, center) : null;
      }

      if (!mc.world.getBlockState(pos).isReplaceable()) {
         return null;
      }

      Vec3d eye = mc.player.getEyePos();
      double reach = mc.player.getBlockInteractionRange();
      double reachSq = reach * reach;
      for (Direction direction : PLACE_DIRECTIONS) {
         BlockPos supportPos = pos.offset(direction);
         Direction clickFace = direction.getOpposite();
         if (!this.isSupport(supportPos)) {
            continue;
         }

         Vec3d facePoint = Vec3d.ofCenter(supportPos).add(clickFace.getOffsetX() * 0.5, clickFace.getOffsetY() * 0.5, clickFace.getOffsetZ() * 0.5);
         if (eye.squaredDistanceTo(facePoint) > reachSq) {
            continue;
         }

         Vec3d aimPoint = facePoint.subtract(clickFace.getOffsetX() * AIM_EPSILON, clickFace.getOffsetY() * AIM_EPSILON, clickFace.getOffsetZ() * AIM_EPSILON);
         if (this.isVisible(aimPoint, supportPos, FluidHandling.NONE)) {
            return new DrainTarget(pos, aimPoint, supportPos, clickFace, aimPoint);
         }
      }

      return null;
   }

   /** True when the first thing on the line from the eye to the point is the expected block. */
   private boolean isVisible(Vec3d point, BlockPos expected, FluidHandling fluidHandling) {
      BlockHitResult hit = mc.world.raycast(new RaycastContext(mc.player.getEyePos(), point, ShapeType.OUTLINE, fluidHandling, mc.player));
      return hit != null && hit.getType() == Type.BLOCK && hit.getBlockPos().equals(expected);
   }

   /** A neighbour the click can land on: solid, dry, and without an action of its own that would eat the click. */
   private boolean isSupport(BlockPos pos) {
      BlockState state = mc.world.getBlockState(pos);
      if (state.isAir() || state.isReplaceable() || !state.getFluidState().isEmpty() || state.getCollisionShape(mc.world, pos).isEmpty()) {
         return false;
      }

      if (state.hasBlockEntity()) {
         return false;
      }

      Block block = state.getBlock();
      return !(block instanceof AbstractRedstoneGateBlock || block instanceof AbstractCauldronBlock || block == Blocks.LEVER || block == Blocks.DAYLIGHT_DETECTOR
         || block == Blocks.NOTE_BLOCK || block == Blocks.DRAGON_EGG || block == Blocks.CAKE || block == Blocks.TNT || block == Blocks.REDSTONE_ORE
         || block == Blocks.DEEPSLATE_REDSTONE_ORE || block == Blocks.CAVE_VINES || block == Blocks.CAVE_VINES_PLANT || block == Blocks.SWEET_BERRY_BUSH
         || state.isIn(BlockTags.BUTTONS) || state.isIn(BlockTags.DOORS) || state.isIn(BlockTags.TRAPDOORS) || state.isIn(BlockTags.FENCE_GATES)
         || state.isIn(BlockTags.CANDLES) || state.isIn(BlockTags.CANDLE_CAKES) || state.isIn(BlockTags.FLOWER_POTS) || state.isIn(BlockTags.ANVIL));
   }

   // ---- hotbar ------------------------------------------------------------------------------

   /** The selected slot when it fits, then the first other slot that does; slots that failed lately are skipped. */
   private int findActionSlot() {
      int selected = mc.player.getInventory().getSelectedSlot();
      int age = mc.player.age;
      if (!this.slotFailures.isBlocked(selected, age) && this.isActionItem(mc.player.getInventory().getStack(selected))) {
         return selected;
      }

      for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
         if (slot != selected && !this.slotFailures.isBlocked(slot, age) && this.isActionItem(mc.player.getInventory().getStack(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private boolean isActionItem(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      }

      if (!this.isBlockMode()) {
         return stack.isOf(Items.BUCKET);
      }

      if (!(stack.getItem() instanceof BlockItem blockItem)) {
         return false;
      }

      BlockState defaultState = blockItem.getBlock().getDefaultState();
      if (defaultState.isAir() || !defaultState.getFluidState().isEmpty()) {
         return false;
      }

      // Cobweb has no collision shape of its own, but re-webbing over a water source poured onto a web is the
      // whole point of this mode in a fight; a solid block cannot replace a source an entity stands inside,
      // cobweb can. Anything else must still be a solid, placeable block.
      return blockItem.getBlock() == Blocks.COBWEB || !defaultState.getCollisionShape(mc.world, BlockPos.ORIGIN).isEmpty();
   }

   private long rollSwitchDelayMs() {
      return AutoDrainLogic.rollDelayMs(this.switchDelay.getMin(), this.switchDelay.getMax(), ThreadLocalRandom.current()::nextDouble);
   }

   // ---- use ---------------------------------------------------------------------------------

   private boolean pickUpWithBucket(DrainTarget target) {
      if (!this.isVisible(target.hitPos(), target.pos(), FluidHandling.SOURCE_ONLY)) {
         return false;
      }

      return this.useLookingAt(target.hitPos(), () -> {
         this.resetUseKey();
         ActionResult result = mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
         boolean accepted = result != null && result.isAccepted();
         if (accepted) {
            mc.player.swingHand(Hand.MAIN_HAND);
         }

         return accepted;
      });
   }

   private boolean placeBlock(DrainTarget target) {
      if (!this.isVisible(target.raycastPos(), target.supportPos(), FluidHandling.NONE)) {
         return false;
      }

      this.resetUseKey();
      BlockHitResult hit = new BlockHitResult(target.hitPos(), target.clickFace(), target.supportPos(), false);
      ActionResult result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
      boolean accepted = result != null && result.isAccepted();
      if (accepted) {
         mc.player.swingHand(Hand.MAIN_HAND);
      }

      return accepted;
   }

   /** {yaw, pitch} in degrees that looks along (dx,dy,dz), or null for a zero vector. */
   private static float[] anglesTo(double dx, double dy, double dz) {
      if (dx * dx + dy * dy + dz * dz < 1.0E-12) {
         return null;
      }
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      float yaw = wrapDegrees((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
      float pitch = wrapDegrees((float)(-Math.toDegrees(Math.atan2(dy, horizontal))));
      return new float[]{yaw, pitch};
   }

   private static float wrapDegrees(float degrees) {
      float f = degrees % 360.0F;
      if (f >= 180.0F) {
         f -= 360.0F;
      }
      if (f < -180.0F) {
         f += 360.0F;
      }
      return f;
   }

   /**
    * Looks at the point for the duration of one action: a look packet, the action with the player's yaw and pitch set
    * to it, then the camera back and a second look packet so the server follows.
    */
   private boolean useLookingAt(Vec3d point, BooleanSupplier action) {
      Vec3d eye = mc.player.getEyePos();
      float[] angles = anglesTo(point.x - eye.x, point.y - eye.y, point.z - eye.z);
      if (angles == null) {
         return false;
      }

      float cameraYaw = mc.player.getYaw();
      float cameraPitch = mc.player.getPitch();
      try {
         this.sendLook(angles[0], angles[1]);
         mc.player.setYaw(angles[0]);
         mc.player.setPitch(angles[1]);
         return action.getAsBoolean();
      } finally {
         mc.player.setYaw(cameraYaw);
         mc.player.setPitch(cameraPitch);
         this.sendLook(cameraYaw, cameraPitch);
      }
   }

   private void sendLook(float yaw, float pitch) {
      mc.player.networkHandler.sendPacket(new LookAndOnGround(yaw, pitch, mc.player.isOnGround(), mc.player.horizontalCollision));
   }

   /** Drops a use-key press of this tick, so vanilla does not use the action item again after the module (a full bucket would pour back). */
   private void resetUseKey() {
      if (mc.options != null && mc.options.useKey != null) {
         ((AccessorKeyBinding)mc.options.useKey).zyrixSetTimesPressed(0);
         mc.options.useKey.setPressed(false);
      }
   }
}
