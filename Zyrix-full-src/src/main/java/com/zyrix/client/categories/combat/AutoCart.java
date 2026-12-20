package com.zyrix.client.categories.combat;

import ai.auth.Module;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.InventoryPlayer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Set;
import net.minecraft.block.AbstractRailBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Lands a flaming arrow on a freshly placed TNT minecart.
 *
 * Logic ported from Echo's AutoCart (timing, cart hitbox collision, bow-release prediction,
 * protection block, return slot). Placement keeps Zyrix's direct interactBlock style: this
 * version does NOT aim with a rotation handler.
 *
 * Not compiled here. Assumes onReset() is the per-tick callback (as in the old Zyrix AutoCart)
 * and that onPacketSend(InventoryPlayer) fires before the packet leaves.
 */
public class AutoCart extends Module {
   private static final int MAX_SIMULATION_TICKS = 300;
   private static final int FRESH_ARROW_AGE = 3;
   private static final int LATENCY_MARGIN_TICKS = 5;
   private static final int PREDICTED_SHOT_LEAD_TICKS = 2;
   private static final int RELEASE_LOOKAHEAD_TICKS = 5;
   private static final int MAX_PING_TICKS = 40;
   private static final double GRAVITY = 0.05;
   private static final double AIR_DRAG = 0.99;
   private static final double FLUID_DRAG = 0.6;
   private static final int STEP_RAIL = 0;
   private static final int STEP_CART = 1;
   private static final int STEP_PROTECT = 2;
   private static final String RETURN_BOW = "Bow";
   private static final String RETURN_PREVIOUS = "Previous Slot";

   private final BooleanSetting placeRail = new BooleanSetting("Place Rail", "Place the rail under the predicted landing spot", true);
   private final BooleanSetting placeCart = new BooleanSetting("Place Cart", "Place the TNT minecart on the rail", true);
   private final BooleanSetting placeProtect = new BooleanSetting("Protect", "Place a slab or block between you and the rail", false);
   private final BooleanSetting freshOnly = new BooleanSetting("Fresh Arrows Only", "Ignore arrows already flying for more than a few ticks", true);
   private final BooleanSetting autoRestock = new BooleanSetting("Auto Restock", "Move a rail and a TNT minecart from the inventory into the hotbar while you hold or carry a bow", true);
   private final EnumSetting returnTo = new EnumSetting("Return To", "Hotbar slot to select when the sequence ends", RETURN_BOW, RETURN_BOW, RETURN_PREVIOUS);

   private final Set<Integer> freshArrowIds = new HashSet<>();
   private final Set<Integer> handledArrowIds = new HashSet<>();

   private boolean active;
   private PersistentProjectileEntity trackedArrow;
   private BlockPos railPos;
   private BlockPos protectPos;
   private Vec3d targetHit;
   private int waitUntilAge;
   private boolean cartSubmitted;
   private int previousSlot;
   private long nextActionMs;
   private long nextRestockMs;
   private int lastRailSlot = -1;
   private int lastCartSlot = -1;

   public AutoCart() {
      super("AutoCart", IconsPngType.COMBAT);
      this.addSettings(new ConfigSetting[]{this.placeRail, this.placeCart, this.placeProtect, this.freshOnly, this.autoRestock, this.returnTo});
   }

   @Override
   protected void onEnable() {
      this.freshArrowIds.clear();
      this.handledArrowIds.clear();
      this.resetSequence();
      this.nextRestockMs = 0L;
      this.lastRailSlot = -1;
      this.lastCartSlot = -1;
   }

   @Override
   protected void onDisable() {
      this.resetSequence();
      this.freshArrowIds.clear();
      this.handledArrowIds.clear();
   }

   // ---- per tick ---------------------------------------------------------------------------

   @Override
   protected void onReset() {
      if (mc.player == null || mc.world == null || mc.interactionManager == null) {
         this.resetSequence();
         return;
      }
      if (mc.currentScreen != null) {
         if (this.active) {
            this.finishSequence();
         }
         return;
      }

      this.scanArrows();
      if (!this.active) {
         this.restockHotbar();
         return;
      }

      if (this.trackedArrow != null) {
         if (this.trackedArrow.isRemoved() || this.isArrowStopped(this.trackedArrow)) {
            this.finishSequence();
            return;
         }
      } else if (mc.player.age > this.waitUntilAge) {
         this.finishSequence();
         return;
      }

      this.runPlacementStep();
   }

   private void scanArrows() {
      Set<Integer> seen = new HashSet<>();
      boolean mayStart = !this.active && (this.placeRail.isEnabled() || this.placeCart.isEnabled() || this.placeProtect.isEnabled());

      for (Entity entity : mc.world.getEntities()) {
         if (!(entity instanceof PersistentProjectileEntity arrow) || arrow instanceof TridentEntity || arrow.getOwner() != mc.player) {
            continue;
         }
         int id = arrow.getId();
         seen.add(id);
         if (this.isArrowStopped(arrow)) {
            continue;
         }
         if (arrow.age < FRESH_ARROW_AGE) {
            this.freshArrowIds.add(id);
            // A sequence started from the release prediction already covers this arrow.
            if (this.active && this.trackedArrow == null) {
               this.handledArrowIds.add(id);
            }
         }
         if (!mayStart || !arrow.isOnFire() || this.handledArrowIds.contains(id)) {
            continue;
         }
         if (this.freshOnly.isEnabled() && !this.freshArrowIds.contains(id)) {
            continue;
         }

         Simulation sim = new Simulation(arrow.getEntityPos(), arrow.getVelocity(), arrow);
         BlockHitResult hit = sim.run(MAX_SIMULATION_TICKS);
         if (hit == null || hit.getSide() != Direction.UP) {
            continue;
         }
         BlockPos rail = hit.getBlockPos().up();
         if (this.findCartCollisionTick(arrow.getEntityPos(), arrow.getVelocity(), arrow.age, rail) == -1) {
            continue;
         }
         int flightTicks = this.countFlightTicks(arrow.getEntityPos(), arrow.getVelocity(), arrow);
         if (this.startSequence(arrow, hit, flightTicks)) {
            this.handledArrowIds.add(id);
            mayStart = false;
         }
      }

      this.freshArrowIds.retainAll(seen);
      this.handledArrowIds.retainAll(seen);
   }

   private boolean startSequence(PersistentProjectileEntity arrow, BlockHitResult hit, int flightTicks) {
      BlockPos rail = hit.getBlockPos().up();
      Vec3d eye = mc.player.getCameraPosVec(1.0F);
      double range = mc.player.getBlockInteractionRange();
      double rangeSq = range * range;
      boolean railPresent = this.isRailAt(rail);

      if (this.placeRail.isEnabled() && !railPresent) {
         if (!mc.world.getBlockState(rail).isReplaceable() || !Block.hasTopRim(mc.world, rail.down())) {
            return false;
         }
         if (this.findHotbar(AutoCart::isRailItem) == -1) {
            return false;
         }
         if (eye.squaredDistanceTo(Vec3d.of(rail.down()).add(0.5, 1.0, 0.5)) > rangeSq) {
            return false;
         }
      }
      if (this.placeCart.isEnabled()) {
         if (!railPresent && !this.placeRail.isEnabled()) {
            return false;
         }
         if (this.findHotbar(stack -> stack.isOf(Items.TNT_MINECART)) == -1) {
            return false;
         }
         if (eye.squaredDistanceTo(this.cartClickPoint(rail, hit.getPos())) > rangeSq) {
            return false;
         }
      }

      BlockPos protection = null;
      if (this.placeProtect.isEnabled() && this.findProtectionSlot() != -1) {
         Vec3d toward = Vec3d.ofCenter(rail).subtract(mc.player.getEntityPos());
         BlockPos candidate = mc.player.getBlockPos().offset(Direction.getFacing(toward.x, 0.0, toward.z));
         if (!candidate.equals(rail)
            && mc.world.getBlockState(candidate).isReplaceable()
            && !mc.player.getBoundingBox().intersects(new Box(candidate))
            && !this.hasBlockingEntity(candidate)
            && new Box(candidate).raycast(eye, this.cartClickPoint(rail, hit.getPos())).isEmpty()
            && this.findPlacementFace(candidate) != null) {
            protection = candidate;
         }
      }
      if (arrow == null) {
         protection = null;
      }

      int extraSteps = (this.placeRail.isEnabled() && !railPresent ? 1 : 0) + (protection != null ? 1 : 0);
      int lead = arrow == null ? PREDICTED_SHOT_LEAD_TICKS : this.pingTicks() + LATENCY_MARGIN_TICKS;
      if (this.placeCart.isEnabled() && flightTicks < lead + extraSteps) {
         return false;
      }

      this.active = true;
      this.trackedArrow = arrow;
      this.railPos = rail;
      this.protectPos = protection;
      this.targetHit = hit.getPos();
      this.cartSubmitted = false;
      this.previousSlot = -1;
      this.waitUntilAge = mc.player.age + flightTicks;
      return true;
   }

   // ---- placement --------------------------------------------------------------------------

   private void runPlacementStep() {
      if (System.currentTimeMillis() < this.nextActionMs) {
         return;
      }
      int step = this.nextStep();
      if (step == -1) {
         this.finishSequence();
         return;
      }

      if (step == STEP_CART && this.trackedArrow != null) {
         int lead = this.pingTicks() + LATENCY_MARGIN_TICKS;
         int remaining = this.countFlightTicks(this.trackedArrow.getEntityPos(), this.trackedArrow.getVelocity(), this.trackedArrow);
         if (remaining < lead - 1) {
            this.finishSequence();
            return;
         }
         if (remaining > lead) {
            return;
         }
      }

      int slot = switch (step) {
         case STEP_RAIL -> this.findHotbar(AutoCart::isRailItem);
         case STEP_CART -> this.findHotbar(stack -> stack.isOf(Items.TNT_MINECART));
         default -> this.findProtectionSlot();
      };
      if (slot == -1) {
         if (step == STEP_PROTECT) {
            this.protectPos = null;
            return;
         }
         this.finishSequence();
         return;
      }

      BlockHitResult hit = switch (step) {
         case STEP_RAIL -> new BlockHitResult(Vec3d.of(this.railPos.down()).add(0.5, 1.0, 0.5), Direction.UP, this.railPos.down(), false);
         case STEP_CART -> new BlockHitResult(this.cartClickPoint(this.railPos, this.targetHit), Direction.UP, this.railPos, false);
         default -> this.findPlacementFace(this.protectPos);
      };
      if (hit == null) {
         if (step == STEP_PROTECT) {
            this.protectPos = null;
            return;
         }
         this.finishSequence();
         return;
      }
      double range = mc.player.getBlockInteractionRange();
      if (mc.player.getCameraPosVec(1.0F).squaredDistanceTo(hit.getPos()) > range * range) {
         if (step == STEP_PROTECT) {
            this.protectPos = null;
            return;
         }
         this.finishSequence();
         return;
      }

      if (this.previousSlot == -1) {
         this.previousSlot = mc.player.getInventory().getSelectedSlot();
      }
      mc.player.getInventory().setSelectedSlot(slot);
      if (step == STEP_RAIL) {
         this.lastRailSlot = slot;
      } else if (step == STEP_CART) {
         this.lastCartSlot = slot;
      }
      ActionResult result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
      if (result.isAccepted()) {
         mc.player.swingHand(Hand.MAIN_HAND);
         if (step == STEP_CART) {
            this.cartSubmitted = true;
         }
         this.nextActionMs = System.currentTimeMillis() + 50L;
      }
   }

   private int nextStep() {
      if (this.placeProtect.isEnabled() && this.protectPos != null && mc.world.getBlockState(this.protectPos).isReplaceable()) {
         return STEP_PROTECT;
      }
      if (this.placeRail.isEnabled() && !this.isRailAt(this.railPos)) {
         return STEP_RAIL;
      }
      if (this.placeCart.isEnabled() && !this.cartSubmitted
         && mc.world.getNonSpectatingEntities(TntMinecartEntity.class, new Box(this.railPos)).isEmpty()) {
         return STEP_CART;
      }
      return -1;
   }

   private Vec3d cartClickPoint(BlockPos rail, Vec3d targetHit) {
      double x = MathHelper.clamp(targetHit.x, rail.getX() + 0.1, rail.getX() + 0.9);
      double z = MathHelper.clamp(targetHit.z, rail.getZ() + 0.1, rail.getZ() + 0.9);
      return new Vec3d(x, rail.getY() + 0.15, z);
   }

   private BlockHitResult findPlacementFace(BlockPos pos) {
      Direction[] order = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
      for (Direction side : order) {
         BlockPos neighbor = pos.offset(side);
         BlockState state = mc.world.getBlockState(neighbor);
         Direction face = side.getOpposite();
         if (!state.isReplaceable() && state.isSideSolidFullSquare(mc.world, neighbor, face)) {
            Vec3d point = Vec3d.ofCenter(neighbor).add(face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            return new BlockHitResult(point, face, neighbor, false);
         }
      }
      return null;
   }

   private boolean hasBlockingEntity(BlockPos pos) {
      return !mc.world.getEntitiesByClass(LivingEntity.class, new Box(pos), entity -> !entity.isSpectator()).isEmpty();
   }

   // ---- bow release prediction ---------------------------------------------------------------

   @Override
   protected void onPacketSend(InventoryPlayer event) {
      if (!(event.packet instanceof PlayerActionC2SPacket action) || action.getAction() != PlayerActionC2SPacket.Action.RELEASE_USE_ITEM) {
         return;
      }
      if (mc.player == null || mc.world == null || this.active || !this.placeCart.isEnabled()) {
         return;
      }
      ItemStack bow = mc.player.getActiveItem();
      if (!(bow.getItem() instanceof BowItem) || !this.hasFlame(bow)) {
         return;
      }

      int useTicks = mc.player.getItemUseTime();
      float pull = BowItem.getPullProgress(useTicks);
      if (pull < 0.1F) {
         return;
      }
      Vec3d origin = mc.player.getCameraPosVec(1.0F).subtract(0.0, 0.1, 0.0);
      Vec3d baseVelocity = this.launchVelocity(pull);
      BlockHitResult baseHit = new Simulation(origin, baseVelocity, null).run(MAX_SIMULATION_TICKS);
      if (baseHit == null || baseHit.getSide() != Direction.UP) {
         return;
      }
      int baseFlight = this.countFlightTicks(origin, baseVelocity, null);
      if (baseFlight > this.pingTicks() + LATENCY_MARGIN_TICKS + RELEASE_LOOKAHEAD_TICKS) {
         return;
      }

      List<Vec3d> velocities = new ArrayList<>();
      velocities.add(baseVelocity);
      for (int adjust : new int[]{-1, 1}) {
         float adjusted = BowItem.getPullProgress(useTicks + adjust);
         if (adjusted >= 0.1F) {
            velocities.add(this.launchVelocity(adjusted));
         }
      }

      int bestScore = 0;
      int bestCollisionTick = -1;
      BlockHitResult bestHit = baseHit;
      for (Vec3d candidate : velocities) {
         BlockHitResult hit = new Simulation(origin, candidate, null).run(MAX_SIMULATION_TICKS);
         if (hit == null || hit.getSide() != Direction.UP) {
            continue;
         }
         BlockPos rail = hit.getBlockPos().up();
         int collisionTick = this.findCartCollisionTick(origin, candidate, 0, rail);
         if (collisionTick == -1) {
            continue;
         }
         int minimumLead = 2 + (this.isRailAt(rail) ? 0 : 1);
         int score = 0;
         for (Vec3d test : velocities) {
            if (this.findCartCollisionTick(origin, test, 0, rail) >= minimumLead) {
               score++;
            }
         }
         if (score > bestScore) {
            bestScore = score;
            bestCollisionTick = collisionTick;
            bestHit = hit;
         }
      }
      if (bestCollisionTick == -1) {
         return;
      }
      if (this.startSequence(null, bestHit, bestCollisionTick)) {
         this.waitUntilAge = mc.player.age + baseFlight;
      }
   }

   private Vec3d launchVelocity(float pull) {
      Vec3d motion = mc.player.getVelocity();
      Vec3d launch = Vec3d.fromPolar(mc.player.getPitch(), mc.player.getYaw()).multiply(pull * 3.0F);
      return launch.add(motion.x, mc.player.isOnGround() ? 0.0 : motion.y, motion.z);
   }

   private boolean hasFlame(ItemStack stack) {
      return stack.getEnchantments().getEnchantments().stream().anyMatch(entry -> entry.matchesKey(Enchantments.FLAME));
   }

   // ---- simulation -------------------------------------------------------------------------

   /** Block-only arrow flight: same drag, gravity and collision order as vanilla arrows. */
   private static final class Simulation {
      private Vec3d position;
      private Vec3d velocity;
      private final Entity source;
      private boolean stopped;
      private BlockHitResult impact;

      Simulation(Vec3d position, Vec3d velocity, Entity source) {
         this.position = position;
         this.velocity = velocity;
         this.source = source;
      }

      boolean isStopped() {
         return this.stopped;
      }

      Vec3d position() {
         return this.position;
      }

      void step() {
         if (this.stopped || mc.world == null) {
            return;
         }
         boolean inFluid = !mc.world.getFluidState(BlockPos.ofFloored(this.position)).isEmpty();
         Vec3d end = this.position.add(this.velocity);
         BlockHitResult hit = mc.world.raycast(new RaycastContext(
            this.position, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE,
            this.source != null ? this.source : mc.player));
         if (hit.getType() != HitResult.Type.MISS) {
            this.position = hit.getPos();
            this.impact = hit;
            this.stopped = true;
            return;
         }
         this.position = end;
         this.velocity = this.velocity.multiply(inFluid ? FLUID_DRAG : AIR_DRAG).subtract(0.0, GRAVITY, 0.0);
         if (end.y < mc.world.getBottomY() - 2) {
            this.stopped = true;
         }
      }

      BlockHitResult run(int maxSteps) {
         for (int i = 0; i < maxSteps && !this.stopped; i++) {
            this.step();
         }
         return this.impact;
      }
   }

   private int countFlightTicks(Vec3d origin, Vec3d velocity, Entity source) {
      Simulation sim = new Simulation(origin, velocity, source);
      int ticks = 0;
      while (!sim.isStopped() && ticks < MAX_SIMULATION_TICKS) {
         sim.step();
         ticks++;
      }
      return ticks;
   }

   /** First tick at which the arrow path crosses the cart hitbox on {@code rail}, or -1. */
   private int findCartCollisionTick(Vec3d origin, Vec3d velocity, int elapsedTicks, BlockPos rail) {
      Box cart = new Box(rail.getX() + 0.01, rail.getY() + 0.0625, rail.getZ() + 0.01,
         rail.getX() + 0.99, rail.getY() + 0.7625, rail.getZ() + 0.99);
      Simulation sim = new Simulation(origin, velocity, null);
      for (int tick = 1; tick <= MAX_SIMULATION_TICKS; tick++) {
         if (sim.isStopped()) {
            break;
         }
         Vec3d previous = sim.position();
         sim.step();
         double margin = Math.max(0.0, Math.min(0.3, (elapsedTicks + tick - 2) / 20.0));
         if (cart.expand(margin).raycast(previous, sim.position()).isPresent()) {
            return tick;
         }
      }
      return -1;
   }

   // ---- helpers ----------------------------------------------------------------------------

   private void finishSequence() {
      int target = -1;
      if (this.active && this.previousSlot != -1) {
         if (RETURN_PREVIOUS.equals(this.returnTo.getCurrentOption())) {
            target = this.previousSlot;
         } else if (mc.player.getInventory().getStack(this.previousSlot).getItem() instanceof BowItem) {
            target = this.previousSlot;
         } else {
            target = this.findHotbar(stack -> stack.getItem() instanceof BowItem);
            if (target == -1) {
               target = this.previousSlot;
            }
         }
      }
      this.resetSequence();
      if (target >= 0 && target <= 8 && mc.player != null) {
         mc.player.getInventory().setSelectedSlot(target);
      }
   }

   // ---- hotbar restock -------------------------------------------------------------------------

   private void restockHotbar() {
      if (!this.autoRestock.isEnabled() || System.currentTimeMillis() < this.nextRestockMs) {
         return;
      }
      if (mc.currentScreen != null || mc.player.isUsingItem()) {
         return;
      }
      ScreenHandler handler = mc.player.currentScreenHandler;
      if (handler != mc.player.playerScreenHandler || !handler.getCursorStack().isEmpty()) {
         return;
      }
      boolean hasBow = mc.player.getMainHandStack().getItem() instanceof BowItem
         || this.findHotbar(stack -> stack.getItem() instanceof BowItem) != -1;
      if (!hasBow) {
         return;
      }

      if (this.restockOne(AutoCart::isRailItem, this.lastRailSlot)
         || this.restockOne(stack -> stack.isOf(Items.TNT_MINECART), this.lastCartSlot)) {
         this.nextRestockMs = System.currentTimeMillis() + 250L + ThreadLocalRandom.current().nextInt(150);
      }
   }

   /** Returns true when a swap click was sent. */
   private boolean restockOne(java.util.function.Predicate<ItemStack> matcher, int preferredSlot) {
      if (this.findHotbar(matcher) != -1) {
         return false;
      }
      int source = -1;
      for (int i = 9; i < 36; i++) {
         ItemStack stack = mc.player.getInventory().getStack(i);
         if (!stack.isEmpty() && matcher.test(stack)) {
            source = i;
            break;
         }
      }
      if (source == -1) {
         return false;
      }

      int selected = mc.player.getInventory().getSelectedSlot();
      int destination = -1;
      if (preferredSlot >= 0 && preferredSlot <= 8 && preferredSlot != selected
         && mc.player.getInventory().getStack(preferredSlot).isEmpty()) {
         destination = preferredSlot;
      } else {
         for (int i = 0; i < 9; i++) {
            if (i != selected && mc.player.getInventory().getStack(i).isEmpty()) {
               destination = i;
               break;
            }
         }
      }
      if (destination == -1) {
         return false;
      }
      mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, source, destination, SlotActionType.SWAP, mc.player);
      return true;
   }

   private void resetSequence() {
      this.active = false;
      this.trackedArrow = null;
      this.railPos = null;
      this.protectPos = null;
      this.targetHit = null;
      this.cartSubmitted = false;
      this.waitUntilAge = 0;
      this.previousSlot = -1;
   }

   private int pingTicks() {
      if (mc.getNetworkHandler() == null || mc.player == null) {
         return 0;
      }
      PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
      int ms = entry == null ? 0 : entry.getLatency();
      return MathHelper.clamp(ms / 50, 0, MAX_PING_TICKS);
   }

   private boolean isArrowStopped(PersistentProjectileEntity arrow) {
      return arrow.isOnGround() || arrow.getVelocity().lengthSquared() < 1.0E-4;
   }

   private boolean isRailAt(BlockPos pos) {
      return mc.world.getBlockState(pos).getBlock() instanceof AbstractRailBlock;
   }

   private int findProtectionSlot() {
      int slab = this.findHotbar(stack -> stack.getItem() instanceof BlockItem item && item.getBlock() instanceof SlabBlock);
      if (slab != -1) {
         return slab;
      }
      return this.findHotbar(stack -> stack.getItem() instanceof BlockItem item && !(item.getBlock() instanceof AbstractRailBlock));
   }

   private int findHotbar(java.util.function.Predicate<ItemStack> matcher) {
      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = mc.player.getInventory().getStack(slot);
         if (!stack.isEmpty() && matcher.test(stack)) {
            return slot;
         }
      }
      return -1;
   }

   private static boolean isRailItem(ItemStack stack) {
      return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof AbstractRailBlock;
   }
}
