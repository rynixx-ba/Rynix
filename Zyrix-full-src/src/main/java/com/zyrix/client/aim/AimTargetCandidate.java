package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

/**
 * One aimable point on a target, with its scoring data.
 *
 * <p>Deobfuscated from Orchard "AimTargetCandidate" (renamed, 1:1).</p>
 *
 * @param entityId            the aimed entity's network id
 * @param targetPos           the chosen aim point (world space)
 * @param angleFactor         aim angle / fov radius, 0..1 (how far off the view the point is)
 * @param score               selection score (lower = better; tracked targets get a bonus)
 * @param fovRadiusDegrees    fov radius used while scoring
 * @param trackedTarget       true when this is the already-chosen target (not a scan candidate)
 * @param selfHorizontalSpeed player's horizontal speed at scan time
 * @param targetHorizontalSpeed target's horizontal speed at scan time
 * @param stableUpperBody     true when the engine runs in stable-upper-body mode for this target
 * @param aimSatisfied        true when the crosshair already rests on the target (aim may yield)
 */
@Environment(EnvType.CLIENT)
public record AimTargetCandidate(
   int entityId,
   Vec3d targetPos,
   float angleFactor,
   double score,
   float fovRadiusDegrees,
   boolean trackedTarget,
   float selfHorizontalSpeed,
   float targetHorizontalSpeed,
   boolean stableUpperBody,
   boolean aimSatisfied
) {
   AimTargetCandidate(int entityId, Vec3d targetPos, float angleFactor, double score, float fovRadiusDegrees) {
      this(entityId, targetPos, angleFactor, score, fovRadiusDegrees, false, 0.0F, 0.0F, false);
   }

   /** Marker candidate for a plain world position (used by angle probes). */
   static AimTargetCandidate forPosition(int entityId, Vec3d pos) {
      return pos == null ? null : new AimTargetCandidate(entityId, pos, 0.0F, 0.0, 360.0F, false, 0.0F, 0.0F, true, false);
   }

   AimTargetCandidate(int entityId, Vec3d targetPos, float angleFactor, double score, float fovRadiusDegrees, boolean trackedTarget) {
      this(entityId, targetPos, angleFactor, score, fovRadiusDegrees, trackedTarget, 0.0F, 0.0F, false);
   }

   AimTargetCandidate(
      int entityId, Vec3d targetPos, float angleFactor, double score, float fovRadiusDegrees, boolean trackedTarget, float selfHorizontalSpeed, float targetHorizontalSpeed, boolean stableUpperBody
   ) {
      this(entityId, targetPos, angleFactor, score, fovRadiusDegrees, trackedTarget, selfHorizontalSpeed, targetHorizontalSpeed, stableUpperBody, false);
   }

   /** Copy of this candidate with the aim point moved to {@code newTargetPos}. */
   public AimTargetCandidate withTargetPos(Vec3d newTargetPos) {
      return newTargetPos == null ? null
         : new AimTargetCandidate(
            this.entityId,
            newTargetPos,
            this.angleFactor,
            this.score,
            this.fovRadiusDegrees,
            this.trackedTarget,
            this.selfHorizontalSpeed,
            this.targetHorizontalSpeed,
            this.stableUpperBody,
            this.aimSatisfied
         );
   }
}
