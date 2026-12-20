package com.zyrix.client.aim;

import com.zyrix.client.world.ClampMath;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

/**
 * Bridge between the aim engine (ported from Orchard) and ZyrixClient.
 *
 * <p>Replaces the Orchard utility calls that lived in {@code UnidentifiedClass0104}: the
 * transparent-block raycast, the camera-ray entity raycast, rotation application and the
 * shield/blocking checks. All bodies are 1:1 ports unless noted; only the rotation application
 * was adapted to Zyrix idioms (last rotation sync like AimAssist, head/body yaw like
 * WorldExtractionEntity).</p>
 */
public final class AimInterop {
   /** True while {@link #attackCrosshairTarget} drives the current attack. */
   private static boolean internalAttack;
   /** Player-tick until which another system holds the attack lock. */
   private static int attackLockUntil = Integer.MIN_VALUE;

   private AimInterop() {
   }

   /**
    * Block raycast that steps through transparent obstacles (cobweb, water, air, replaceable
    * blocks and blocks without a collision shape) up to 8 times, so aim visibility is not
    * broken by bushes or water curtains. Deobf of Orchard UnidentifiedClass0104.method1027.
    */
   public static BlockHitResult blockRaycastIgnoreTransparent(MinecraftClient mc, Entity entity, Vec3d from, Vec3d to) {
      if (mc != null && mc.world != null && entity != null) {
         Vec3d start = from;
         int attempts = 8;

         while (attempts-- > 0) {
            BlockHitResult hit = mc.world.raycast(new RaycastContext(start, to, ShapeType.COLLIDER, FluidHandling.NONE, entity));
            if (hit == null || hit.getType() == Type.MISS) {
               return hit;
            }

            BlockState state = mc.world.getBlockState(hit.getBlockPos());
            if (!state.isOf(net.minecraft.block.Blocks.COBWEB)
               && !state.isOf(net.minecraft.block.Blocks.WATER)
               && !state.isAir()
               && !state.isReplaceable()
               && !state.getCollisionShape(mc.world, hit.getBlockPos()).isEmpty()) {
               return hit;
            }

            Vec3d direction = to.subtract(start).normalize();
            start = hit.getPos().add(direction.multiply(0.01));
            if (start.squaredDistanceTo(from) >= to.squaredDistanceTo(from)) {
               return hit;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   /**
    * Entity raycast along the camera ray, cancelled when a block stands closer than the entity.
    * Deobf of Orchard UnidentifiedClass0104.method1224.
    */
   public static EntityHitResult entityRaycast(MinecraftClient mc, double range) {
      if (mc != null && mc.player != null && mc.world != null) {
         Entity camera = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
         Vec3d cameraPos = camera.getCameraPosVec(1.0F);
         Vec3d direction = camera.getRotationVec(1.0F);
         Vec3d end = cameraPos.add(direction.multiply(range));
         Box searchBox = camera.getBoundingBox().stretch(direction.multiply(range)).expand(1.0, 1.0, 1.0);
         EntityHitResult entityHit = ProjectileUtil.raycast(camera, cameraPos, end, searchBox, AimInterop::isRaycastableEntity, range * range);
         if (entityHit != null) {
            HitResult blockHit = camera.raycast(range, 1.0F, false);
            if (blockHit != null && blockHit.getType() != Type.MISS && cameraPos.squaredDistanceTo(blockHit.getPos()) < cameraPos.squaredDistanceTo(entityHit.getPos())) {
               entityHit = null;
            }
         }

         return entityHit;
      } else {
         return null;
      }
   }

   /** Raycast predicate: living, non-spectator, not a friend (Orchard method1582). */
   private static boolean isRaycastableEntity(Entity entity) {
      return !entity.isSpectator() && entity instanceof LivingEntity && !com.zyrix.client.config.FriendNameStore.canFlag(entity);
   }

   // ---------------------------------------------------------------------
   // Attack execution (v3 path, restored: same-tick deterministic attack)
   // ---------------------------------------------------------------------

   /** True while the engine drives the current attack. */
   public static boolean isInternalAttack() {
      return internalAttack;
   }

   /**
    * Executes an attack on the given hit right now: redirects the crosshair, runs the vanilla
    * {@code doAttack()} (Zyrix's attack-intercept chain sees it with owner=null, so
    * AutoShieldBreaker / HitSwap / MaceBomber still hook every attack) and restores the
    * crosshair afterwards. Deobf of Orchard UnidentifiedClass0104.method0213.
    */
   public static boolean attackCrosshairTarget(MinecraftClient mc, EntityHitResult hit) {
      if (mc == null || mc.player == null || hit == null) {
         return false;
      } else {
         com.zyrix.client.mixins.AccessorMinecraftClient client = (com.zyrix.client.mixins.AccessorMinecraftClient) mc;
         HitResult previous = mc.crosshairTarget;
         // Vanilla doAttack() returns false without attacking while MinecraftClient.attackCooldown
         // is above 0 (10 ticks after any swing into air, e.g. a manual click). That silently
         // delayed or dropped the aura's attacks, so clear it for this attack and put it back
         // if the attack did not go through.
         int previousAttackCooldown = client.zyrixGetAttackCooldown();
         boolean attacked = false;
         mc.crosshairTarget = hit;
         internalAttack = true;
         try {
            if (previousAttackCooldown > 0) {
               client.zyrixSetAttackCooldown(0);
            }

            attacked = client.zyrixDoAttack();
            return attacked;
         } finally {
            if (!attacked && previousAttackCooldown > 0) {
               client.zyrixSetAttackCooldown(previousAttackCooldown);
            }

            mc.crosshairTarget = previous;
            internalAttack = false;
         }
      }
   }

   // ---------------------------------------------------------------------
   // Attack lock (was UnidentifiedClass0222.method1552/method0569)
   // ---------------------------------------------------------------------

   /** Locks engine attacks until {@code ticks} player ticks from now. */
   public static void lockAttacks(MinecraftClient mc, int ticks) {
      if (mc != null && mc.player != null && mc.player.isAlive()) {
         attackLockUntil = Math.max(attackLockUntil, mc.player.age + Math.max(1, ticks));
      }
   }

   /** True while another system holds the attack lock. */
   public static boolean isAttackLocked(MinecraftClient mc) {
      return mc != null && mc.player != null && mc.player.isAlive() && attackLockUntil != Integer.MIN_VALUE && mc.player.age <= attackLockUntil;
   }

   /** Clears the attack lock when the player changes. */
   public static void clearAttackLockIfPlayerChanged(MinecraftClient mc) {
      if (mc == null || mc.player == null || !mc.player.isAlive()) {
         attackLockUntil = Integer.MIN_VALUE;
      }
   }

   /**
    * Simple line-of-sight check between two points (block raycast, MISS or past-target = clear).
    * Deobf of the engine-internal Orchard UnidentifiedClass0104.method0434 raycast.
    */
   public static boolean hasLineOfSight(MinecraftClient mc, Vec3d from, Vec3d to) {
      if (mc != null && mc.world != null && mc.player != null) {
         BlockHitResult hit = mc.world.raycast(new RaycastContext(from, to, ShapeType.COLLIDER, FluidHandling.NONE, mc.player));
         return hit == null || hit.getType() != Type.BLOCK;
      } else {
         return false;
      }
   }

   /**
    * Apply a rotation to the local player: yaw/pitch, interpolated last rotation (AimAssist
    * idiom, keeps rendering smooth) and head/body yaw so the model follows the aim.
    * Replaces Orchard UnidentifiedClass0104.method0325 + method1888.
    */
   public static void applyRotation(MinecraftClient mc, float yaw, float pitch) {
      if (mc != null && mc.player != null) {
         ClientPlayerEntity player = mc.player;
         float clampedPitch = MathHelper.clamp(pitch, -90.0F, 90.0F);
         float yawDelta = yaw - player.getYaw();
         float pitchDelta = clampedPitch - player.getPitch();
         player.setYaw(yaw);
         player.setPitch(clampedPitch);
         player.lastYaw += yawDelta;
         player.lastPitch += pitchDelta;
         player.setHeadYaw(yaw);
         player.setBodyYaw(yaw);
      }
   }

   /**
    * True while the entity is using an item that blocks attacks (a raised or raising shield).
    * Component based like Zyrix's TriggerBot; deobf of Orchard UnidentifiedClass0104.method2371.
    */
   public static boolean isBlockingOrShielded(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         return entity.isUsingItem() && isShieldStack(entity.getActiveItem());
      }
   }

   /** Item can block attacks (has a BlocksAttacks component). Orchard method0720. */
   public static boolean isShieldStack(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.get(DataComponentTypes.BLOCKS_ATTACKS) != null;
   }

   /** True when the entity's box intersects a cobweb block. Orchard UnidentifiedClass0104.method1580. */
   public static boolean isInCobweb(Entity entity) {
      if (entity != null && entity.getEntityWorld() != null) {
         Box box = entity.getBoundingBox();
         BlockPos min = BlockPos.ofFloored(box.minX, box.minY, box.minZ);
         BlockPos max = BlockPos.ofFloored(box.maxX - 1.0E-7, box.maxY - 1.0E-7, box.maxZ - 1.0E-7);

         for (BlockPos pos : BlockPos.iterate(min, max)) {
            if (entity.getEntityWorld().getBlockState(pos).isOf(net.minecraft.block.Blocks.COBWEB)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   /**
    * Mouse sensitivity step in degrees (the smallest mouse-quantized rotation step), used by
    * the engine to quantize aim steps so they look mouse-driven. Orchard method1387; delegates
    * the math to Zyrix's {@link ClampMath#getSensitivityMouse()}.
    */
   public static float mouseSensitivityStep(MinecraftClient mc) {
      if (mc != null && mc.options != null) {
         try {
            return ClampMath.getSensitivityMouse();
         } catch (Exception exception) {
            return 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   /** Optional helper kept from Orchard UnidentifiedClass0104.method1782 (raycast to one entity). */
   public static Optional<EntityHitResult> raycastEntityBox(MinecraftClient mc, LivingEntity entity, double range) {
      if (mc != null && mc.player != null && mc.world != null && entity != null && entity.isAlive() && !(range <= 0.0)) {
         Vec3d eyePos = mc.player.getEyePos();
         Vec3d end = eyePos.add(mc.player.getRotationVec(1.0F).multiply(range));
         Optional<Vec3d> hit = entity.getBoundingBox().expand(0.1).raycast(eyePos, end);
         if (hit.isPresent() && !(eyePos.squaredDistanceTo(hit.get()) > range * range)) {
            BlockHitResult blockHit = mc.world.raycast(new RaycastContext(eyePos, hit.get(), ShapeType.COLLIDER, FluidHandling.NONE, mc.player));
            return blockHit != null
                  && blockHit.getType() != Type.MISS
                  && eyePos.squaredDistanceTo(blockHit.getPos()) + 1.0E-6 < eyePos.squaredDistanceTo(hit.get())
               ? Optional.empty()
               : Optional.of(new EntityHitResult(entity, hit.get()));
         } else {
            return Optional.empty();
         }
      } else {
         return Optional.empty();
      }
   }
}
