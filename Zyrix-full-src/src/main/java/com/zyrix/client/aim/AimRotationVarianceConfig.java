package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

/**
 * Tuning numbers for every humanization layer of the aim engine (variance envelopes, drift,
 * tremor, twitches, overshoot, micro pauses, blend rates).
 *
 * <p>Deobfuscated from Orchard "AimRotationVarianceConfig" (renamed, 1:1). The compact
 * constructor clamps every component into its valid range.</p>
 */
@Environment(EnvType.CLIENT)
public record AimRotationVarianceConfig(
   float yawVarianceMin,
   float yawVarianceMax,
   float pitchVarianceMin,
   float pitchVarianceMax,
   float blendVarianceMin,
   float blendVarianceMax,
   float varianceDurationMin,
   float varianceDurationMax,
   float driftAmplitudeBlocks,
   float driftFrequencyScale,
   float stepJitterMultiplier,
   float tremorMultiplier,
   float twitchChanceMultiplier,
   float twitchMagnitudeMultiplier,
   float overshootMultiplier,
   float microPauseChanceMultiplier,
   float microPauseMinScale,
   float microPauseMaxScale,
   float microPauseDurationMultiplier,
   float restTriggerChance,
   float targetBlendMultiplier,
   float smoothTimeScale,
   float lockMultiplier
) {
   /** Baseline config used when nothing stronger is requested. */
   static AimRotationVarianceConfig baseline() {
      return new AimRotationVarianceConfig(
         0.88F, 1.14F, 0.86F, 1.12F, 0.9F, 1.1F, 0.12F, 0.5F, 0.075F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 1.0F, 0.1F, 0.6F, 1.0F, 0.4F, 1.0F, 1.0F, 1.0F
      );
   }

   /** Variance derived from aim strength and motion intensity (KillAura's main entry). */
   public static AimRotationVarianceConfig fromStrengthAndMotion(float strength, float motionIntensity) {
      AimRotationVarianceConfig baseline = forStrength(strength);
      float motion = MathHelper.clamp(motionIntensity, 0.0F, 1.0F);
      float strengthFactor = MathHelper.clamp((strength - 500.0F) / 200.0F, 0.0F, 1.0F);
      float smoothTime = AimEngine.lerpClamped(baseline.smoothTimeScale() * 0.72F, baseline.smoothTimeScale() * 0.86F, motion);
      float lock = AimEngine.lerpClamped(baseline.lockMultiplier() * 1.22F, baseline.lockMultiplier() * 1.36F, motion);
      return new AimRotationVarianceConfig(
         AimEngine.lerpClamped(0.78F, 0.72F, motion),
         AimEngine.lerpClamped(1.32F, 1.42F, motion),
         AimEngine.lerpClamped(0.78F, 0.72F, motion),
         AimEngine.lerpClamped(1.3F, 1.38F, motion),
         AimEngine.lerpClamped(0.8F, 0.74F, motion),
         AimEngine.lerpClamped(1.28F, 1.36F, motion),
         AimEngine.lerpClamped(0.055F, 0.045F, motion),
         AimEngine.lerpClamped(0.32F, 0.24F, motion),
         0.0F,
         AimEngine.lerpClamped(baseline.driftFrequencyScale() * 1.18F, 1.58F, motion),
         AimEngine.lerpClamped(1.52F, 1.96F, motion),
         AimEngine.lerpClamped(0.86F, 1.08F, motion),
         AimEngine.lerpClamped(0.72F, 0.98F, motion),
         AimEngine.lerpClamped(0.78F, 1.04F, motion),
         AimEngine.lerpClamped(baseline.overshootMultiplier() * 0.55F, 0.28F, motion),
         AimEngine.lerpClamped(baseline.microPauseChanceMultiplier(), 0.3F, motion),
         AimEngine.lerpClamped(baseline.microPauseMinScale(), 0.42F, motion),
         AimEngine.lerpClamped(baseline.microPauseMaxScale(), 0.82F, motion),
         AimEngine.lerpClamped(baseline.microPauseDurationMultiplier(), 0.68F, motion),
         AimEngine.lerpClamped(baseline.restTriggerChance(), 0.04F, motion),
         AimEngine.lerpClamped(baseline.targetBlendMultiplier() * 1.34F, baseline.targetBlendMultiplier() * 1.52F, motion),
         AimEngine.lerpClamped(smoothTime, smoothTime * 0.84F, strengthFactor),
         AimEngine.lerpClamped(lock, lock * 1.1F, strengthFactor)
      );
   }

   /** Variance for a given strength and rotation profile (DEVELOPER differs from NORMAL). */
   static AimRotationVarianceConfig forProfile(float strength, AimRotationProfile profile) {
      if (profile != AimRotationProfile.DEVELOPER) {
         return baseline();
      } else {
         float strengthFactor = AimEngine.strengthToFactor300(strength);
         return new AimRotationVarianceConfig(
            0.7F,
            1.55F,
            0.7F,
            1.5F,
            0.78F,
            1.3F,
            0.12F,
            0.58F,
            0.08F,
            1.02F,
            1.8F,
            1.3F,
            1.2F,
            1.35F,
            AimEngine.lerpClamped(0.35F, 1.7F, strengthFactor),
            0.36F,
            0.46F,
            0.82F,
            0.68F,
            0.08F,
            AimEngine.lerpClamped(1.45F, 2.15F, strengthFactor),
            AimEngine.lerpClamped(0.46F, 0.24F, strengthFactor),
            AimEngine.lerpClamped(1.35F, 2.85F, strengthFactor)
         );
      }
   }

   private static AimRotationVarianceConfig forStrength(float strength) {
      float strengthFactor = AimEngine.strengthToFactor500(strength);
      return new AimRotationVarianceConfig(
         0.7F,
         1.55F,
         0.7F,
         1.5F,
         0.78F,
         1.3F,
         0.12F,
         0.58F,
         0.08F,
         1.02F,
         1.8F,
         1.3F,
         1.2F,
         1.35F,
         AimEngine.lerpClamped(0.35F, 1.7F, strengthFactor),
         0.36F,
         0.46F,
         0.82F,
         0.68F,
         0.08F,
         AimEngine.lerpClamped(1.45F, 2.15F, strengthFactor),
         AimEngine.lerpClamped(0.46F, 0.24F, strengthFactor),
         AimEngine.lerpClamped(1.35F, 2.85F, strengthFactor)
      );
   }

   public AimRotationVarianceConfig(
      float yawVarianceMin,
      float yawVarianceMax,
      float pitchVarianceMin,
      float pitchVarianceMax,
      float blendVarianceMin,
      float blendVarianceMax,
      float varianceDurationMin,
      float varianceDurationMax,
      float driftAmplitudeBlocks,
      float driftFrequencyScale,
      float stepJitterMultiplier,
      float tremorMultiplier,
      float twitchChanceMultiplier,
      float twitchMagnitudeMultiplier,
      float overshootMultiplier,
      float microPauseChanceMultiplier,
      float microPauseMinScale,
      float microPauseMaxScale,
      float microPauseDurationMultiplier,
      float restTriggerChance,
      float targetBlendMultiplier,
      float smoothTimeScale,
      float lockMultiplier
   ) {
      yawVarianceMin = AimEngine.clampFinite(yawVarianceMin, 0.05F, 5.0F);
      yawVarianceMax = AimEngine.clampFinite(Math.max(yawVarianceMax, yawVarianceMin), yawVarianceMin, 5.0F);
      pitchVarianceMin = AimEngine.clampFinite(pitchVarianceMin, 0.05F, 5.0F);
      pitchVarianceMax = AimEngine.clampFinite(Math.max(pitchVarianceMax, pitchVarianceMin), pitchVarianceMin, 5.0F);
      blendVarianceMin = AimEngine.clampFinite(blendVarianceMin, 0.05F, 5.0F);
      blendVarianceMax = AimEngine.clampFinite(Math.max(blendVarianceMax, blendVarianceMin), blendVarianceMin, 5.0F);
      varianceDurationMin = AimEngine.clampFinite(varianceDurationMin, 0.02F, 5.0F);
      varianceDurationMax = AimEngine.clampFinite(Math.max(varianceDurationMax, varianceDurationMin), varianceDurationMin, 5.0F);
      driftAmplitudeBlocks = AimEngine.clampFinite(driftAmplitudeBlocks, 0.0F, 1.0F);
      driftFrequencyScale = AimEngine.clampFinite(driftFrequencyScale, 0.0F, 8.0F);
      stepJitterMultiplier = AimEngine.clampFinite(stepJitterMultiplier, 0.0F, 8.0F);
      tremorMultiplier = AimEngine.clampFinite(tremorMultiplier, 0.0F, 8.0F);
      twitchChanceMultiplier = AimEngine.clampFinite(twitchChanceMultiplier, 0.0F, 8.0F);
      twitchMagnitudeMultiplier = AimEngine.clampFinite(twitchMagnitudeMultiplier, 0.0F, 8.0F);
      overshootMultiplier = AimEngine.clampFinite(overshootMultiplier, 0.0F, 4.0F);
      microPauseChanceMultiplier = AimEngine.clampFinite(microPauseChanceMultiplier, 0.0F, 8.0F);
      microPauseMinScale = AimEngine.clampFinite(microPauseMinScale, 0.0F, 1.0F);
      microPauseMaxScale = AimEngine.clampFinite(Math.max(microPauseMaxScale, microPauseMinScale), microPauseMinScale, 1.0F);
      microPauseDurationMultiplier = AimEngine.clampFinite(microPauseDurationMultiplier, 0.0F, 8.0F);
      restTriggerChance = AimEngine.clampFinite(restTriggerChance, 0.0F, 1.0F);
      targetBlendMultiplier = AimEngine.clampFinite(targetBlendMultiplier, 0.0F, 8.0F);
      smoothTimeScale = AimEngine.clampFinite(smoothTimeScale, 0.02F, 8.0F);
      lockMultiplier = AimEngine.clampFinite(lockMultiplier, 0.05F, 24.0F);
      this.yawVarianceMin = yawVarianceMin;
      this.yawVarianceMax = yawVarianceMax;
      this.pitchVarianceMin = pitchVarianceMin;
      this.pitchVarianceMax = pitchVarianceMax;
      this.blendVarianceMin = blendVarianceMin;
      this.blendVarianceMax = blendVarianceMax;
      this.varianceDurationMin = varianceDurationMin;
      this.varianceDurationMax = varianceDurationMax;
      this.driftAmplitudeBlocks = driftAmplitudeBlocks;
      this.driftFrequencyScale = driftFrequencyScale;
      this.stepJitterMultiplier = stepJitterMultiplier;
      this.tremorMultiplier = tremorMultiplier;
      this.twitchChanceMultiplier = twitchChanceMultiplier;
      this.twitchMagnitudeMultiplier = twitchMagnitudeMultiplier;
      this.overshootMultiplier = overshootMultiplier;
      this.microPauseChanceMultiplier = microPauseChanceMultiplier;
      this.microPauseMinScale = microPauseMinScale;
      this.microPauseMaxScale = microPauseMaxScale;
      this.microPauseDurationMultiplier = microPauseDurationMultiplier;
      this.restTriggerChance = restTriggerChance;
      this.targetBlendMultiplier = targetBlendMultiplier;
      this.smoothTimeScale = smoothTimeScale;
      this.lockMultiplier = lockMultiplier;
   }
}
