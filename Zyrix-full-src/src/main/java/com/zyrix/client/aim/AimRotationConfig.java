package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

/**
 * Full rotation request handed to {@link AimEngine} for one step.
 *
 * <p>Deobfuscated from Orchard "AimRotationConfig" (renamed, 1:1).</p>
 *
 * @param strength       aim strength (drives spring stiffness and scale factors)
 * @param strengthCurve  strength interpretation curve
 * @param rotationProfile tuning profile (NORMAL / DEVELOPER)
 * @param allowOverride  let the engine correct committed rotations (anti-reversal)
 * @param advanced       variance tuning (null = derived from strength/profile)
 * @param assist         humanized motion parameters (null = baseline)
 * @param silent         silent rotation (camera keeps the old view; KillAura always passes false)
 */
@Environment(EnvType.CLIENT)
public record AimRotationConfig(
   float strength,
   AimStrengthCurve strengthCurve,
   AimRotationProfile rotationProfile,
   boolean allowOverride,
   AimRotationVarianceConfig advanced,
   AimAssistMotionConfig assist,
   boolean silent
) {
   AimRotationConfig(float strength, AimStrengthCurve strengthCurve, AimRotationProfile rotationProfile, boolean allowOverride) {
      this(strength, strengthCurve, rotationProfile, allowOverride, AimRotationVarianceConfig.forProfile(strength, rotationProfile));
   }

   AimRotationConfig(float strength, AimStrengthCurve strengthCurve, AimRotationProfile rotationProfile, boolean allowOverride, AimRotationVarianceConfig advanced) {
      this(strength, strengthCurve, rotationProfile, allowOverride, advanced, AimAssistMotionConfig.baseline(), false);
   }

   AimRotationConfig(float strength, AimStrengthCurve strengthCurve, AimRotationProfile rotationProfile, boolean allowOverride, AimRotationVarianceConfig advanced, boolean silent) {
      this(strength, strengthCurve, rotationProfile, allowOverride, advanced, AimAssistMotionConfig.baseline(), silent);
   }

   AimRotationConfig(
      float strength,
      AimStrengthCurve strengthCurve,
      AimRotationProfile rotationProfile,
      boolean allowOverride,
      AimRotationVarianceConfig advanced,
      AimAssistMotionConfig assist
   ) {
      this(strength, strengthCurve, rotationProfile, allowOverride, advanced, assist, false);
   }

   public AimRotationConfig(
      float strength,
      AimStrengthCurve strengthCurve,
      AimRotationProfile rotationProfile,
      boolean allowOverride,
      AimRotationVarianceConfig advanced,
      AimAssistMotionConfig assist,
      boolean silent
   ) {
      if (advanced == null) {
         advanced = AimRotationVarianceConfig.forProfile(strength, rotationProfile);
      }

      if (assist == null) {
         assist = AimAssistMotionConfig.baseline();
      }

      this.strength = strength;
      this.strengthCurve = strengthCurve;
      this.rotationProfile = rotationProfile;
      this.allowOverride = allowOverride;
      this.advanced = advanced;
      this.assist = assist;
      this.silent = silent;
   }

   /** Simple probe config used for one-shot angle measurements. */
   static AimRotationConfig forProbe(float strengthScale) {
      float strength = MathHelper.clamp(strengthScale * 144.0F, 500.0F, 680.0F);
      return new AimRotationConfig(
         strength,
         AimStrengthCurve.AIM_ASSIST_500,
         AimRotationProfile.DEVELOPER,
         true,
         AimRotationVarianceConfig.forProfile(strength, AimRotationProfile.DEVELOPER),
         new AimAssistMotionConfig(0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F),
         false
      );
   }
}
