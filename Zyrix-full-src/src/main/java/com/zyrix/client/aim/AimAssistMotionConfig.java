package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Motion parameters of the humanized aim (percentages scaled to 0..1 by the caller).
 *
 * <p>Deobfuscated from Orchard "AimAssistMotionConfig" (renamed, 1:1). The compact constructor
 * clamps every component.</p>
 *
 * @param smoothness          0..1, higher = gentler spring
 * @param reactionTimeSeconds delay before the aim starts tracking a new target
 * @param aimDrift            0..1 drift strength
 * @param handTremor          0..1 tremor strength
 * @param pitchRatio          0..1 vertical share of the motion
 * @param horizontalSpeed     0..1 relative horizontal speed share
 * @param verticalSpeed       0..1 relative vertical speed share
 * @param deadzoneDegrees     angles below this are not corrected
 */
@Environment(EnvType.CLIENT)
public record AimAssistMotionConfig(
   float smoothness,
   float reactionTimeSeconds,
   float aimDrift,
   float handTremor,
   float pitchRatio,
   float horizontalSpeed,
   float verticalSpeed,
   float deadzoneDegrees
) {
   public AimAssistMotionConfig(
      float smoothness,
      float reactionTimeSeconds,
      float aimDrift,
      float handTremor,
      float pitchRatio,
      float horizontalSpeed,
      float verticalSpeed
   ) {
      this(smoothness, reactionTimeSeconds, aimDrift, handTremor, pitchRatio, horizontalSpeed, verticalSpeed, 0.0F);
   }

   static AimAssistMotionConfig baseline() {
      return new AimAssistMotionConfig(0.85F, 0.08F, 0.0F, 0.0F, 0.65F, 1.0F, 1.0F);
   }

   public AimAssistMotionConfig(
      float smoothness,
      float reactionTimeSeconds,
      float aimDrift,
      float handTremor,
      float pitchRatio,
      float horizontalSpeed,
      float verticalSpeed,
      float deadzoneDegrees
   ) {
      smoothness = AimEngine.clampFinite(smoothness, 0.0F, 1.0F);
      reactionTimeSeconds = AimEngine.clampFinite(reactionTimeSeconds, 0.0F, 0.5F);
      aimDrift = AimEngine.clampFinite(aimDrift, 0.0F, 1.0F);
      handTremor = AimEngine.clampFinite(handTremor, 0.0F, 1.0F);
      pitchRatio = AimEngine.clampFinite(pitchRatio, 0.0F, 1.0F);
      horizontalSpeed = AimEngine.clampFinite(horizontalSpeed, 0.0F, 1.0F);
      verticalSpeed = AimEngine.clampFinite(verticalSpeed, 0.0F, 1.0F);
      deadzoneDegrees = AimEngine.clampFinite(deadzoneDegrees, 0.0F, 3.0F);
      this.smoothness = smoothness;
      this.reactionTimeSeconds = reactionTimeSeconds;
      this.aimDrift = aimDrift;
      this.handTremor = handTremor;
      this.pitchRatio = pitchRatio;
      this.horizontalSpeed = horizontalSpeed;
      this.verticalSpeed = verticalSpeed;
      this.deadzoneDegrees = deadzoneDegrees;
   }
}
