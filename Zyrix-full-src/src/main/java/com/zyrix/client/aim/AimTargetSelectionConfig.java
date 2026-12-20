package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * How the engine should pick the aim point on a target.
 *
 * <p>Deobfuscated from Orchard "AimTargetSelectionConfig" (renamed, 1:1).</p>
 *
 * @param range                   max scan distance
 * @param fovRadiusDegrees        max angle off the view direction (half cone)
 * @param smart                   smart point picking (visibility aware, edge inset)
 * @param bodyAimPart             the "Aim Priority" part
 * @param priorityHead            head selectable
 * @param priorityChest           chest selectable
 * @param priorityLegs            legs selectable
 * @param stableUpperBody         stable-upper-body tracking mode
 * @param yieldWhenCrosshairSatisfied  aim yields while the crosshair already rests on the target
 * @param centerAim               always aim at the box center
 * @param edgeOffset              inset from the box edge in smart mode
 */
@Environment(EnvType.CLIENT)
public record AimTargetSelectionConfig(
   double range,
   float fovRadiusDegrees,
   boolean smart,
   AimBodyPart bodyAimPart,
   boolean priorityHead,
   boolean priorityChest,
   boolean priorityLegs,
   boolean stableUpperBody,
   boolean yieldWhenCrosshairSatisfied,
   boolean centerAim,
   double edgeOffset
) {
   public AimTargetSelectionConfig(double range, float fovRadiusDegrees, boolean smart, AimBodyPart bodyAimPart, boolean head, boolean chest, boolean legs, boolean stableUpperBody, boolean yieldWhenCrosshairSatisfied) {
      this(range, fovRadiusDegrees, smart, bodyAimPart, head, chest, legs, stableUpperBody, yieldWhenCrosshairSatisfied, false);
   }

   AimTargetSelectionConfig(double range, float fovRadiusDegrees, boolean smart, AimBodyPart bodyAimPart, boolean head, boolean chest, boolean legs, boolean stableUpperBody, boolean yieldWhenCrosshairSatisfied, boolean centerAim) {
      this(range, fovRadiusDegrees, smart, bodyAimPart, head, chest, legs, stableUpperBody, yieldWhenCrosshairSatisfied, centerAim, 0.0);
   }

   public AimTargetSelectionConfig(double range, float fovRadiusDegrees, boolean smart, AimBodyPart bodyAimPart, boolean head, boolean chest, boolean legs, boolean stableUpperBody) {
      this(range, fovRadiusDegrees, smart, bodyAimPart, head, chest, legs, stableUpperBody, false);
   }
}
