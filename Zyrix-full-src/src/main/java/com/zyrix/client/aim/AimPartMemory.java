package com.zyrix.client.aim;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Remembers the last aim point per (entity, body part) in box-relative coordinates, so tracking
 * resumes on the same relative spot after the crosshair left the target. Bounded to 32 entries
 * (eldest evicted).
 *
 * <p>Deobf of Orchard UnidentifiedClass0155 + its key record UnidentifiedClass0113 and the
 * bounded LinkedHashMap UnidentifiedClass0145 (all merged here, 1:1 behavior).</p>
 */
@Environment(EnvType.CLIENT)
final class AimPartMemory {
   /** Key: entity id + body part. */
   private record AimPartKey(int entityId, AimBodyPart part) {
   }

   /** LinkedHashMap that evicts the eldest entry past 32 entries. */
   private static class BoundedMap extends LinkedHashMap<AimPartMemory.AimPartKey, Vec3d> {
      private BoundedMap() {
         super(32, 0.75F, true);
      }

      @Override
      protected boolean removeEldestEntry(Map.Entry<AimPartMemory.AimPartKey, Vec3d> eldest) {
         return this.size() > 32;
      }
   }

   private final Map<AimPartMemory.AimPartKey, Vec3d> memory = new BoundedMap();

   int size() {
      return this.memory.size();
   }

   /** Box-relative aim point remembered for (entity, part), mapped into {@code box}; null if none. */
   Vec3d rememberedPoint(int entityId, AimBodyPart part, Box box) {
      if (box == null) {
         return null;
      } else {
         Vec3d relative = this.memory.get(new AimPartMemory.AimPartKey(entityId, safePart(part)));
         return relative == null ? null : lerpBox(box, relative);
      }
   }

   /** Forget everything (target lost / module disabled). */
   void clear() {
      this.memory.clear();
   }

   private static AimBodyPart safePart(AimBodyPart part) {
      return AimBodyPart.safePart(part);
   }

   /** Forget one (entity, part) entry. */
   void forget(int entityId, AimBodyPart part) {
      this.memory.remove(new AimPartMemory.AimPartKey(entityId, safePart(part)));
   }

   /** Convert {@code pos} to box-relative coordinates (0..1 per axis) and remember it. */
   void remember(int entityId, AimBodyPart part, Box box, Vec3d pos) {
      if (box != null && AimEngine.isFiniteVec(pos)) {
         this.memory.put(new AimPartMemory.AimPartKey(entityId, safePart(part)), toRelative(box, pos));
      }
   }

   private static Vec3d toRelative(Box box, Vec3d pos) {
      return new Vec3d(relative(pos.x, box.minX, box.maxX), relative(pos.y, box.minY, box.maxY), relative(pos.z, box.minZ, box.maxZ));
   }

   private static Vec3d lerpBox(Box box, Vec3d relative) {
      return new Vec3d(MathHelper.lerp(relative.x, box.minX, box.maxX), MathHelper.lerp(relative.y, box.minY, box.maxY), MathHelper.lerp(relative.z, box.minZ, box.maxZ));
   }

   private static double relative(double value, double min, double max) {
      double span = max - min;
      return span <= 1.0E-6 ? 0.5 : MathHelper.clamp((value - min) / span, 0.0, 1.0);
   }
}
