package com.zyrix.client.aim;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Maps {@link AimBodyPart}s to hitbox bands and answers "which part is this point in".
 *
 * <p>Deobfuscated from Orchard "AimPartSelector" (renamed, behavior 1:1). The original was an
 * interface with two module-facing abstract methods ({@code getBodyAimPart()} /
 * {@code isBodyPartPriority(AutoMaceAimPart)}); those belonged to Orchard's module API and are
 * not ported, everything else is unchanged.</p>
 *
 * <p>Deobf note: {@link #isPartEnabled} maps CHEST to the first flag and HEAD to the second,
 * exactly like the decompiled original (call sites pass head, chest, legs in that order, so
 * chest/head are effectively swapped there). Kept as-is to preserve behavior.</p>
 */
@Environment(EnvType.CLIENT)
public final class AimPartSelector {
   private AimPartSelector() {
   }

   private static void addPart(List<AimBodyPart> list, AimBodyPart part, boolean enabled) {
      if (enabled && !list.contains(part)) {
         list.add(part);
      }
   }

   /** Priority part first, then the enabled parts in HEAD, CHEST, LEGS order. */
   public static List<AimBodyPart> orderedParts(AimBodyPart priorityPart, boolean head, boolean chest, boolean legs) {
      AimBodyPart priority = AimBodyPart.safePart(priorityPart);
      ArrayList<AimBodyPart> list = new ArrayList<>(3);
      list.add(priority);
      addPart(list, AimBodyPart.HEAD, head);
      addPart(list, AimBodyPart.CHEST, chest);
      addPart(list, AimBodyPart.LEGS, legs);
      return list;
   }

   /** Horizontal band of {@code entity}'s box that belongs to {@code part}. */
   public static Box bandFor(LivingEntity entity, AimBodyPart part) {
      if (entity == null) {
         return null;
      } else {
         Box box = entity.getBoundingBox();
         AimBodyPart safePart = AimBodyPart.safePart(part);
         double height = box.maxY - box.minY;
         double minY = box.minY + height * safePart.minHeight();
         double maxY = box.minY + height * safePart.maxHeight();
         return new Box(box.minX, minY, box.minZ, box.maxX, Math.max(minY + 0.01, maxY), box.maxZ);
      }
   }

   /**
    * True when {@code part} is selectable. When no part flag is on, every part is enabled.
    * Note the CHEST/HEAD flag order quirk documented on the class.
    */
   public static boolean isPartEnabled(AimBodyPart part, boolean firstFlag, boolean secondFlag, boolean thirdFlag) {
      if (!firstFlag && !secondFlag && !thirdFlag) {
         return true;
      } else {
         return switch (AimBodyPart.safePart(part)) {
            case CHEST -> firstFlag;
            case HEAD -> secondFlag;
            case LEGS -> thirdFlag;
         };
      }
   }

   /** Which part of {@code entity} the point {@code hitPos} lies in (by relative height). */
   public static AimBodyPart partForHit(LivingEntity entity, Vec3d hitPos) {
      if (entity != null && hitPos != null) {
         Box box = entity.getBoundingBox();
         double height = Math.max(box.maxY - box.minY, 0.01);
         double rel = MathHelper.clamp((hitPos.y - box.minY) / height, 0.0, 1.0);
         if (rel >= AimBodyPart.HEAD.minHeight()) {
            return AimBodyPart.HEAD;
         } else {
            return rel >= AimBodyPart.CHEST.minHeight() ? AimBodyPart.CHEST : AimBodyPart.LEGS;
         }
      } else {
         return AimBodyPart.CHEST;
      }
   }

   /** Enabled parts in HEAD, CHEST, LEGS order; when none are on, all three are returned. */
   public static List<AimBodyPart> activeParts(boolean head, boolean chest, boolean legs) {
      ArrayList<AimBodyPart> list = new ArrayList<>(3);
      addPart(list, AimBodyPart.HEAD, head);
      addPart(list, AimBodyPart.CHEST, chest);
      addPart(list, AimBodyPart.LEGS, legs);
      if (list.isEmpty()) {
         list.add(AimBodyPart.HEAD);
         list.add(AimBodyPart.CHEST);
         list.add(AimBodyPart.LEGS);
      }

      return list;
   }

   /** Preferred static aim point for {@code part} (center column at the part's preferred height). */
   public static Vec3d pointFor(LivingEntity entity, AimBodyPart part) {
      if (entity == null) {
         return null;
      } else {
         Box box = entity.getBoundingBox();
         Vec3d center = box.getCenter();
         AimBodyPart safePart = AimBodyPart.safePart(part);
         double height = box.maxY - box.minY;
         double y = box.minY + height * safePart.preferredHeight();
         return new Vec3d(center.x, y, center.z);
      }
   }
}
