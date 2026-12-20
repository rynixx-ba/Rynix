package com.zyrix.client.aim;

import com.zyrix.client.config.FriendNameStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Spring-based, heavily humanized aim engine.
 *
 * <p>Deobfuscated from Orchard "UnidentifiedClass0086" (the KillAura aim engine). Behavior is a
 * 1:1 transcription of the decompiled original; only names, grouping and decompiler artifacts
 * changed. Calls into ZyrixClient infrastructure go through {@link AimInterop}.</p>
 *
 * <p>Overview per step ({@link #stepAim}): the engine keeps an internal "current aim point"
 * that lerps toward the candidate point (tracking state in {@link #resolveTargetAngles}), adds
 * several humanization layers on top (sway, noise envelopes, bursts, drift, approach nudges,
 * overshoot impulses, tremor, micro pauses, an entry ramp), integrates the result through a
 * per-axis spring ({@link #springStep}), quantizes the step to the mouse sensitivity grid and
 * finally applies it to the player rotation (or queues it for silent rotation, unused by
 * KillAura). A reaction delay, target stickiness and reversal detection round it off.</p>
 *
 * <p>Public surface notes: {@code tickSilentAim} replaces Orchard's per-frame static ticker
 * (was called by their ModuleManager; here KillAura calls it from its render pass). The silent
 * rotation path is kept for fidelity but KillAura always runs with {@code silent=false}.</p>
 */
@Environment(EnvType.CLIENT)
public final class AimEngine {
   private static final long SILENT_STATE_TIMEOUT_NANOS = 150000000L; // field0163
   private static final long RENDER_STEP_MIN_GAP_NANOS = 100000000L; // gap below which the tick step does nothing
   private static final int FIXED_STEPS_PER_FRAME_LIMIT = 4; // field1490
   private static final float FIXED_STEP_SECONDS = 0.016666668F; // 1/60 s
   private static final float MIN_FRAME_DELTA = 0.0033333334F; // 1/300 s
   private static final float MAX_FRAME_DELTA = 0.055555556F; // 1/18 s
   private static final float REST_PAUSE_LATE_PHASE = 0.65F; // fraction of the ramp duration
   private static final float RAMP_TRIGGER_DISTANCE = 3.36F; // distance that (re)arms the entry ramp
   private static final float RAMP_RERUN_DISTANCE_MARGIN = 6.0F;
   private static final float ENTRY_RAMP_LENGTH = 0.25F;
   private static final double SILENT_POINT_RESELECT_DISTANCE_SQ = 25.0;
   private static final int MAX_BOX_PROBE_POINTS = 28;
   private static final double POINT_EQUIVALENT_EPSILON = 1.0E-7;

   /** Engines with an active silent rotation state, ticked every frame. */
   private static final List<AimEngine> SILENT_AIM_ENGINES = new ArrayList<>();

   // ---- spring state ----
   /** Current spring velocity of the yaw axis (degrees per second). */
   private float yawVelocity; // field1403
   /** Current spring velocity of the pitch axis. */
   private float pitchVelocity; // field1501
   /** Low-pass filtered yaw step of the previous frame (tanh limiter state). */
   private float smoothedYawStep; // field4207
   /** Low-pass filtered pitch step of the previous frame. */
   private float smoothedPitchStep; // field3366
   /** Sub-step residual (in degrees) below one mouse sensitivity step, yaw axis. */
   private float yawMouseResidual; // field0005
   /** Sub-step residual, pitch axis. */
   private float pitchMouseResidual; // field0033

   // ---- reaction delay ----
   private boolean reactionDelayActive; // field3946
   private float reactionDelayRemaining; // field4201

   // ---- timing ----
   private long lastStepNanos; // field2624: nano time of the last completed engine step
   private long lastRenderStepNanos; // field1782: nano time of the last render/tick attempt
   private long fixedAccumulatorNanos; // field3629
   private float fixedAccumulatorSeconds; // field3618

   // ---- silent rotation bookkeeping (unused by KillAura: silent=false) ----
   private AimRotationConfig activeConfig; // aimRotationConfig
   private AimTargetCandidate activeCandidate; // aimTargetCandidate
   private long silentStateExpiryNanos; // field3450

   // ---- tracking state for the current candidate ----
   private int trackedEntityId = -1; // field4366
   /** Internal aim point, lerped toward the candidate point every step. */
   private Vec3d currentAimPoint; // field3976

   // ---- box-space wobble (random offset inside the target box, refreshed every few steps) ----
   private int boxWobbleRefreshIn; // field2475
   private float boxWobbleX; // field0004
   private float boxWobbleY; // field1155
   private float boxWobbleZ; // field2683

   // ---- tracking lerp parameters ----
   /** -1..1 lateral bias of the aim drift while tracking. */
   private float lateralDriftFactor; // field4705
   /** Seconds the aim takes to fully engage a new target. */
   private float engageFadeDuration; // field0240
   private float engageFadeRemaining; // field0610
   /** Random 0.82..1.18 scale of the target blend rate. */
   private float blendScaleRoll; // field3058
   /** -0.4..0.4 yaw bias of the approach/curve layer. */
   private float yawOffsetFactor; // field1047
   /** -0.22..0.22 pitch bias of the approach/curve layer. */
   private float pitchOffsetFactor; // field4437
   /** +1/-1 direction of the arc-bend correction. */
   private float curveDirection; // field4771
   /** 0.28..1.4 strength of the arc-bend correction. */
   private float curveIntensity; // field1209

   // ---- reversal detection (aim snapping back against its direction) ----
   private int yawReversalTicks; // field0927
   private int pitchReversalTicks; // field3007
   private boolean hasCommittedRotation; // field2720
   private float committedYaw; // field1334
   private float committedPitch; // field0282

   // ---- variance envelope state (per target) ----
   private int noiseEntityId; // field4965
   private float lastNoiseDistance = Float.NaN; // field4713
   private float noiseElapsed; // field4363
   private float noiseDurationRoll; // field4101
   private float noiseYawBias; // field4341
   private float noisePitchBias; // field3402
   private float smoothedNoiseYaw; // field3948
   private float smoothedNoisePitch; // field2180
   private float noisePhaseA; // field4190
   private float noisePhaseB; // field2084
   private float noiseFreqA; // field3003
   private float noiseFreqB; // field3903
   private float noiseCoupling; // field1566
   private float noisePhaseOffset; // field3318

   // ---- burst state (occasional strong directional nudges) ----
   private int burstEntityId; // field4950
   private float burstElapsed; // field3520
   private float burstDuration; // field4653
   private float burstYawDir; // field0575
   private float burstPitchDir; // field1219

   // ---- sway state (slow sinusoidal wander while tracking) ----
   private int swayEntityId; // field0761
   private float swayPhaseA; // field3626
   private float swayPhaseB; // field2424
   private float swayFreqA; // field4138
   private float swayFreqB; // field3205
   private float swayYawAmp; // field4811
   private float swayPitchAmp; // field1215

   // ---- target stickiness ----
   private int currentTargetId; // field3139
   private double currentTargetScore; // field2192

   // ---- rest pause (aim briefly settles after locking on) ----
   private boolean restPauseActive; // field5007
   private float restPauseRemaining; // field2892
   /** 0..ENTRY_RAMP_LENGTH seconds of smooth entry after (re)engage. */
   private float entryRampProgress; // field3677

   // ---- micro pauses (very short strength reductions) ----
   private float microPauseRemaining; // field1544
   private float microPauseScale; // field3632

   // ---- aim drift (perpendicular wander around the target point, in blocks) ----
   private boolean driftSeeded; // field4140
   private float driftFreqX; // field4378
   private float driftFreqY; // field3435
   private float driftFreqZ; // field1908
   private float driftPhaseX; // field4549
   private float driftPhaseY; // field2588
   private float driftPhaseZ; // field0620
   private float driftPhaseAccX; // field1231
   private float driftPhaseAccY; // field2273
   private float driftPhaseAccZ; // field4099

   // ---- drift nudge (second, angle-based drift layer) ----
   private float driftNudgePhaseA; // field2570
   private float driftNudgePhaseB; // field2294
   private float driftNudgeFreqA = 0.45F; // field3428
   private float driftNudgeFreqB = 0.35F; // field0105

   // ---- box drift wobble (third layer, wobbling the point inside the box) ----
   private boolean boxDriftSeeded; // field4070
   private float boxDriftPhaseA; // field2484
   private float boxDriftPhaseB; // field3377
   private float boxDriftPhaseC; // field0768
   private float boxDriftFreqA; // field3211
   private float boxDriftFreqB; // field2587
   private float boxDriftFreqC; // field4019

   // ---- tremor and overshoot residuals ----
   private float tremorYaw; // field0017
   private float tremorPitch; // field2363
   private float overshootYawResidual; // field4733
   private float overshootPitchResidual; // field2314

   // ---- entry ramp (short spring ramp when a far target gets engaged) ----
   private boolean rampActive; // field0267
   private float rampStartDistance; // field4396
   private float rampElapsed; // field0784
   private float rampDuration; // field0070
   private float rampVelocity; // field1847
   private float rampYawWeight; // field1452
   private float rampPitchWeight; // field0417
   private float rampDeadzone; // field0305
   private int rampEntityId; // field0314

   // ---- collaborators ----
   private final AimPartMemory partMemory; // field1874
   private final AimTremorOscillator tremorOscillator; // field0874
   private final AimVarianceChannel yawVarianceChannel; // field2782
   private final AimVarianceChannel pitchVarianceChannel; // field2692
   private final AimVarianceChannel blendVarianceChannel; // field4456

   public AimEngine() {
      this.yawVarianceChannel = new AimVarianceChannel();
      this.pitchVarianceChannel = new AimVarianceChannel();
      this.blendVarianceChannel = new AimVarianceChannel();
      this.driftPhaseAccX = (float) (Math.random() * 6.2831853);
      this.driftPhaseAccY = (float) (Math.random() * 6.2831853);
      this.driftFreqX = 1.0F;
      this.driftFreqY = 1.0F;
      this.microPauseScale = 1.0F;
      this.boxDriftPhaseA = (float) (Math.random() * 6.2831853);
      this.boxDriftPhaseB = (float) (Math.random() * 6.2831853);
      this.boxDriftPhaseC = (float) (Math.random() * 6.2831853);
      this.boxDriftFreqA = 1.0F;
      this.boxDriftFreqB = 1.0F;
      this.boxDriftFreqC = 1.0F;
      this.driftFreqZ = 1.0F;
      this.driftPhaseAccZ = (float) (Math.random() * 6.2831853);
      this.blendScaleRoll = 1.0F;
      this.curveDirection = 1.0F;
      this.curveIntensity = 1.0F;
      this.driftNudgeFreqA = 0.45F;
      this.driftNudgeFreqB = 0.35F;
      this.partMemory = new AimPartMemory();
      this.swayEntityId = -1;
      this.burstEntityId = -1;
      this.noiseEntityId = -1;
      this.lastNoiseDistance = Float.NaN;
      this.rampEntityId = -1;
      this.currentTargetId = -1;
      this.currentTargetScore = Double.MAX_VALUE;
      this.tremorOscillator = new AimTremorOscillator();
   }

   // =====================================================================================================
   // Static helpers shared with the aim config records
   // =====================================================================================================

   /** lerp(a, b, clamp(t, 0, 1)). Orchard method1736. */
   static float lerpClamped(float a, float b, float t) {
      return MathHelper.lerp(MathHelper.clamp(t, 0.0F, 1.0F), a, b);
   }

   /** clamp() that keeps non-finite input at the lower bound. Orchard method1066. */
   static float clampFinite(float value, float min, float max) {
      return !Float.isFinite(value) ? min : MathHelper.clamp(value, min, max);
   }

   /** Strength (1..500) mapped to 0..1. Orchard method2297. */
   static float strengthToFactor500(float strength) {
      float clamped = MathHelper.clamp(strength, 1.0F, 500.0F);
      return MathHelper.clamp((clamped - 1.0F) / 499.0F, 0.0F, 1.0F);
   }

   /** Strength (1..300) mapped to 0..1. Orchard method1531 / method0190 (identical bodies). */
   static float strengthToFactor300(float strength) {
      float clamped = MathHelper.clamp(strength, 1.0F, 300.0F);
      return MathHelper.clamp((clamped - 1.0F) / 299.0F, 0.0F, 1.0F);
   }

   /** Null + finiteness check for a world position. Orchard method2144. */
   static boolean isFiniteVec(Vec3d vec) {
      return vec != null && Double.isFinite(vec.x) && Double.isFinite(vec.y) && Double.isFinite(vec.z);
   }

   /** Box shrunk by {@code inset} on every side (inset clamped to half the shortest side). Orchard method0725. */
   public static Box shrinkBox(Box box, double inset) {
      if (box == null) {
         return null;
      } else {
         double shortest = Math.min(box.getLengthX(), Math.min(box.getLengthY(), box.getLengthZ()));
         double maxInset = Math.max(0.0, shortest * 0.49);
         double clampedInset = Double.isFinite(inset) ? MathHelper.clamp(inset, 0.0, maxInset) : 0.0;
         return new Box(
            box.minX + clampedInset, box.minY + clampedInset, box.minZ + clampedInset, box.maxX - clampedInset, box.maxY - clampedInset, box.maxZ - clampedInset
         );
      }
   }

   /** smoothstep of x inside the a..b range. Orchard method1435. */
   private static float smoothstepRange(float a, float b, float x) {
      float t = MathHelper.clamp((x - a) / (b - a), 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   /** Small xorshift hash used to derive stable per-entity randomness. Orchard method2080. */
   private int xorshiftHash(int seed) {
      int hash = seed ^ seed << 13;
      hash ^= hash >>> 17;
      return hash ^ hash << 5;
   }

   /** Positive hash to 0..1. Orchard method0416. */
   private float hashToUnit(int hash) {
      return (hash & 2147483647) / 2.1474836E9F;
   }

   /** Spatial hash of a block position (feeds the per-point randomness). Orchard method1497. */
   private static int positionHash(Vec3d pos) {
      int x = (int) Math.round(pos.x);
      int y = (int) Math.round(pos.y);
      int z = (int) Math.round(pos.z);
      return x * 73856093 ^ y * 19349663 ^ z * 83492791;
   }

   /** pow(scale, 1 - 0.6*factor) / scale: steepens low values when factor rises. Orchard method0540. */
   static float speedPowerScale(float scale, float factor) {
      if (Float.isFinite(scale) && !(scale <= 0.0F)) {
         float clamped = MathHelper.clamp(scale, 0.0F, 1.0F);
         if (clamped >= 1.0F) {
            return 1.0F;
         } else {
            float f = Float.isFinite(factor) ? MathHelper.clamp(factor, 0.0F, 1.0F) : 0.0F;
            float exponent = 1.0F - f * 0.6F;
            return (float) Math.pow(clamped, exponent) / clamped;
         }
      } else {
         return 1.0F;
      }
   }

   /** Reaction delay in seconds for a config (scaled by the curve-normal smoothness). Orchard method0714. */
   static float reactionDelaySeconds(AimRotationConfig config) {
      if (config == null) {
         return 0.0F;
      } else {
         float reaction = config.assist().reactionTimeSeconds();
         float curveFactor = curveNormalSmoothnessFactor(config);
         return reaction * (1.0F - curveFactor * 0.82F);
      }
   }

   /** 0..1 "curve normal" smoothness share (only AIM_CURVE_NORMAL uses it, else 0). Orchard method1234. */
   static float curveNormalSmoothnessFactor(AimRotationConfig config) {
      if (config != null && config.strengthCurve() == AimStrengthCurve.AIM_CURVE_NORMAL) {
         float strengthFactor = MathHelper.clamp(config.strength() / 200.0F, 0.0F, 1.0F);
         float smoothness = config.assist().smoothness();
         float scale = 0.3F + (1.0F - smoothness) * 0.7F;
         return MathHelper.clamp(strengthFactor * scale, 0.0F, 1.0F);
      } else {
         return 0.0F;
      }
   }

   // =====================================================================================================
   // Silent rotation bookkeeping (KillAura runs silent=false; kept for parity)
   // =====================================================================================================

   /** Orchard method1659: per-frame ticker over all engines with a live silent state. */
   public static void tickSilentAim(MinecraftClient mc) {
      if (mc != null && mc.player != null && mc.world != null) {
         long now = System.nanoTime();
         synchronized (SILENT_AIM_ENGINES) {
            for (int i = SILENT_AIM_ENGINES.size() - 1; i >= 0; i--) {
               SILENT_AIM_ENGINES.get(i).tickSilentState(mc, now);
            }
         }
      }
   }

   private void tickSilentState(MinecraftClient mc, long now) {
      if (this.activeConfig != null && this.activeCandidate != null && now <= this.silentStateExpiryNanos) {
         this.renderStep(mc, this.activeConfig, true, this.activeCandidate, false);
      } else {
         this.clearSilentState();
      }
   }

   private void clearSilentState() {
      this.activeConfig = null;
      this.activeCandidate = null;
      this.silentStateExpiryNanos = 0L;
      synchronized (SILENT_AIM_ENGINES) {
         SILENT_AIM_ENGINES.remove(this);
      }
   }

   private void registerSilentState(AimRotationConfig config, AimTargetCandidate candidate, long now) {
      this.activeConfig = config;
      this.activeCandidate = candidate;
      this.silentStateExpiryNanos = now + SILENT_STATE_TIMEOUT_NANOS;
      synchronized (SILENT_AIM_ENGINES) {
         if (!SILENT_AIM_ENGINES.contains(this)) {
            SILENT_AIM_ENGINES.add(this);
         }
      }
   }

   /**
    * Apply a silent rotation for {@code candidate}. Orchard routed this through
    * RotationActionController.method1603; the Zyrix port applies the rotation directly (the
    * silent path is never enabled by KillAura).
    */
   private boolean applySilentRotation(MinecraftClient mc, AimTargetCandidate candidate, float yaw, float pitch) {
      if (mc != null && mc.world != null && candidate != null) {
         Entity entity = mc.world.getEntityById(candidate.entityId());
         if (entity != null) {
            AimInterop.applyRotation(mc, yaw, pitch);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   // =====================================================================================================
   // Public API used by KillAura
   // =====================================================================================================

   /** Lock-on: cap on how far one hard snap step may turn, in degrees (0 = unlimited). Set by KillAura before each step. */
   private float lockOnMaxStepDegrees;

   public void setLockOnMaxStepDegrees(float degrees) {
      this.lockOnMaxStepDegrees = Float.isFinite(degrees) ? Math.max(0.0F, degrees) : 0.0F;
   }

   /** True while the aim is still inside its reaction-time delay for a fresh target. */
   public boolean isInReactionDelay() {
      return this.reactionDelayActive && this.reactionDelayRemaining > 0.0F;
   }

   /** Count down the reaction delay by {@code deltaSeconds}. */
   void tickReactionDelay(float deltaSeconds) {
      if (this.reactionDelayActive) {
         this.reactionDelayRemaining -= deltaSeconds;
         if (this.reactionDelayRemaining <= 0.0F) {
            this.reactionDelayActive = false;
            this.reactionDelayRemaining = 0.0F;
         }
      }
   }

   /** Arm the reaction delay (no-op for non-finite or non-positive durations). */
   private void armReactionDelay(float seconds) {
      if (!(seconds <= 0.0F) && Float.isFinite(seconds)) {
         this.reactionDelayActive = true;
         this.reactionDelayRemaining = seconds;
      } else {
         this.reactionDelayActive = false;
         this.reactionDelayRemaining = 0.0F;
      }
   }

   /**
    * Target stickiness: switching from the remembered target to {@code entityId} is only allowed
    * when there is no remembered target, it is the same one, or the newcomer is 1.4x closer.
    */
   public boolean canSwitchTargetTo(int entityId, double distance) {
      return this.currentTargetId != -1 && entityId != this.currentTargetId ? distance * 1.4F < this.currentTargetScore : true;
   }

   /** Remember the current target id + score for stickiness. */
   public void rememberTarget(int entityId, double score) {
      this.currentTargetId = entityId;
      this.currentTargetScore = score;
   }

   /** Forget the remembered target. Orchard method0605. */
   public void forgetTarget() {
      this.currentTargetId = -1;
      this.currentTargetScore = Double.MAX_VALUE;
   }

   /** Magnitude of the current aim velocity (degrees per second). Orchard method0407. */
   public float getAimSpeedMagnitude() {
      return (float) Math.hypot(this.yawVelocity, this.pitchVelocity);
   }

   /** Full reset (module enable). Orchard method2237. */
   public void reset() {
      this.resetSoftState();
   }

   /** Release (module disable): soft reset + drop the silent state. Orchard method1752. */
   public void release() {
      this.resetSoftState();
      this.clearSilentState();
   }

   // =====================================================================================================
   // Candidate building (aim point selection)
   // =====================================================================================================

   /**
    * Full candidate check for {@code entity} against a view position + direction: alive, not
    * self, not a friend, crosshair-satisfied shortcut, then aim point selection and scoring.
    */
   public AimTargetCandidate findCandidateInView(
      MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection, boolean tracked, boolean allowInvisible, Vec3d eyePos, Vec3d viewDirection
   ) {
      if (mc != null && mc.player != null && entity != null && selection != null && eyePos != null && viewDirection != null) {
         if (entity != mc.player && entity.isAlive() && !entity.isRemoved() && (allowInvisible || !entity.isInvisible())) {
            if (FriendNameStore.canFlag(entity)) {
               return null;
            } else {
               double dirLengthSq = viewDirection.lengthSquared();
               if (dirLengthSq <= 1.0E-6) {
                  return null;
               } else {
                  viewDirection = viewDirection.multiply(1.0 / Math.sqrt(dirLengthSq));
                  if (isFiniteVec(eyePos) && isFiniteVec(viewDirection)) {
                     AimTargetCandidate satisfied = this.buildTrackedCandidate(mc, entity, selection, tracked, eyePos);
                     if (satisfied != null) {
                        return satisfied;
                     } else {
                        Vec3d aimPoint = this.selectAimPoint(mc, eyePos, viewDirection, entity, selection);
                        return !isFiniteVec(aimPoint) ? null : this.buildCandidate(mc, entity, selection, tracked, eyePos, viewDirection, aimPoint);
                     }
                  } else {
                     return null;
                  }
               }
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   /** Candidate using the player's own look direction as the view direction. Orchard method0141. */
   public AimTargetCandidate findCandidateDefaultView(MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection, boolean tracked, boolean allowInvisible) {
      return mc != null && mc.player != null
         ? this.findCandidateInView(mc, entity, selection, tracked, allowInvisible, mc.player.getEyePos(), this.normalizedLookVec(mc))
         : null;
   }

   /** Same as above with invisible targets always rejected. Orchard method0325. */
   public AimTargetCandidate findCandidateCurrentView(MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection, boolean tracked) {
      return this.findCandidateDefaultView(mc, entity, selection, tracked, false);
   }

   /**
    * Candidate for a caller-supplied aim position (eye pos + view direction given directly).
    * Orchard method2162.
    */
   public AimTargetCandidate findCandidateAt(
      MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection, boolean tracked, Vec3d aimPos, Vec3d eyePos, Vec3d viewDirection, boolean allowInvisible
   ) {
      if (mc != null && mc.player != null && entity != null && selection != null && isFiniteVec(aimPos)) {
         if (entity == mc.player || !entity.isAlive() || entity.isRemoved() || !allowInvisible && entity.isInvisible() || FriendNameStore.canFlag(entity)) {
            return null;
         } else {
            return isFiniteVec(eyePos) && isFiniteVec(viewDirection)
               ? this.buildCandidate(mc, entity, selection, tracked, eyePos, viewDirection, aimPos)
               : null;
         }
      } else {
         return null;
      }
   }

   /** Candidate for an aim position using the player's eye pos and look direction. Orchard method0516. */
   public AimTargetCandidate findCandidateAtEyeView(MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection, boolean tracked, Vec3d aimPos) {
      return mc != null && mc.player != null
         ? this.findCandidateAt(mc, entity, selection, tracked, aimPos, mc.player.getEyePos(), this.normalizedLookVec(mc), false)
         : null;
   }

   /**
    * Crosshair-satisfied shortcut: when the config yields and the crosshair (or a ray along the
    * view) already rests on an enabled part of the target, that hit becomes the candidate with
    * top score. Orchard method1114 (the (mc, entity, config, tracked, eyePos) overload).
    */
   private AimTargetCandidate buildTrackedCandidate(MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection, boolean tracked, Vec3d eyePos) {
      Vec3d yieldPoint = this.findCrosshairYieldPoint(mc, entity, selection);
      if (yieldPoint == null || this.squaredDistanceToBox(eyePos, entity.getBoundingBox()) > selection.range() * selection.range()) {
         return null;
      } else if (!this.isPartAllowedFor(entity, yieldPoint, selection)) {
         return null;
      } else {
         float selfSpeed = (float) mc.player.getVelocity().horizontalLength();
         float targetSpeed = (float) entity.getVelocity().horizontalLength();
         return new AimTargetCandidate(
            entity.getId(),
            yieldPoint,
            0.0F,
            -Double.MAX_VALUE,
            Math.max(selection.fovRadiusDegrees(), 0.5F),
            tracked,
            Float.isFinite(selfSpeed) ? Math.max(0.0F, selfSpeed) : 0.0F,
            Float.isFinite(targetSpeed) ? Math.max(0.0F, targetSpeed) : 0.0F,
            selection.stableUpperBody(),
            true
         );
      }
   }

   /** Scored candidate around a chosen aim point. Orchard method0540 (the 7-arg overload). */
   private AimTargetCandidate buildCandidate(
      MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection, boolean tracked, Vec3d eyePos, Vec3d viewDirection, Vec3d aimPoint
   ) {
      if (mc != null && mc.player != null && entity != null && selection != null && isFiniteVec(eyePos) && isFiniteVec(viewDirection) && isFiniteVec(aimPoint)) {
         double range = selection.range();
         double boxDistanceSq = this.squaredDistanceToBox(eyePos, entity.getBoundingBox());
         if (boxDistanceSq > range * range) {
            return null;
         } else {
            Vec3d toPoint = aimPoint.subtract(eyePos);
            double horizontal = Math.sqrt(toPoint.x * toPoint.x + toPoint.z * toPoint.z);
            float fovRadius = Math.max(selection.fovRadiusDegrees(), 0.5F);
            float angle = this.angleBetween(viewDirection, toPoint);
            if (angle > fovRadius) {
               return null;
            } else {
               double perpendicular = Math.sqrt(this.perpendicularDistanceSq(eyePos, viewDirection, aimPoint));
               double score = angle + perpendicular * 1.8 + Math.sqrt(boxDistanceSq) * 1.1;
               if (tracked) {
                  score -= 2.0;
               }

               float angleFactor = MathHelper.clamp(angle / Math.max(fovRadius, 1.0F), 0.0F, 1.0F);
               float selfSpeed = (float) mc.player.getVelocity().horizontalLength();
               if (!Float.isFinite(selfSpeed) || selfSpeed < 0.0F) {
                  selfSpeed = 0.0F;
               }

               float targetSpeed = (float) entity.getVelocity().horizontalLength();
               if (!Float.isFinite(targetSpeed) || targetSpeed < 0.0F) {
                  targetSpeed = 0.0F;
               }

               return new AimTargetCandidate(
                  entity.getId(),
                  aimPoint,
                  angleFactor,
                  score,
                  fovRadius,
                  tracked,
                  selfSpeed,
                  targetSpeed,
                  selection.stableUpperBody(),
                  this.isAimSatisfied(mc, entity, selection)
               );
            }
         }
      } else {
         return null;
      }
   }

   // =====================================================================================================
   // Aim point selection
   // =====================================================================================================

   /**
    * Main aim point selection (Orchard method0434, the (mc, eye, dir, entity, config) overload):
    * distance gate, then either the stable-upper-body path or the multi-part path that scores
    * visible points of every enabled part band (with a smart fallback to the whole box).
    */
   private Vec3d selectAimPoint(MinecraftClient mc, Vec3d eyePos, Vec3d viewDirection, LivingEntity entity, AimTargetSelectionConfig selection) {
      double range = selection.range();
      float fovRadius = Math.max(selection.fovRadiusDegrees(), 0.5F);
      if (this.squaredDistanceToBox(eyePos, entity.getBoundingBox()) > range * range) {
         return null;
      } else if (selection.stableUpperBody()) {
         return this.selectStableUpperBodyPoint(mc, eyePos, viewDirection, entity, selection, range, fovRadius);
      } else {
         boolean allParts = selection.priorityHead() && selection.priorityChest() && selection.priorityLegs();
         AimBodyPart priorityPart = AimBodyPart.safePart(selection.bodyAimPart());
         Vec3d bestPoint = null;
         Box bestBox = null;
         double bestScore = Double.POSITIVE_INFINITY;

         for (AimBodyPart part : AimPartSelector.activeParts(selection.priorityHead(), selection.priorityChest(), selection.priorityLegs())) {
            Box band = AimPartSelector.bandFor(entity, part);
            Vec3d point = this.pickVisiblePointFromGrid(mc, eyePos, viewDirection, entity, band, range, fovRadius);
            if (selection.smart() && !isFiniteVec(point)) {
               point = this.pickVisibleScoredPoint(mc, eyePos, viewDirection, entity, entity.getBoundingBox(), range, fovRadius);
            }

            if (isFiniteVec(point)) {
               Vec3d toPoint = point.subtract(eyePos);
               float angle = this.angleBetween(viewDirection, toPoint);
               if (!(angle > fovRadius)) {
                  double distanceSq = eyePos.squaredDistanceTo(point);
                  double partScore;
                  if (part == priorityPart) {
                     partScore = Double.NEGATIVE_INFINITY;
                  } else if (allParts) {
                     partScore = distanceSq;
                  } else {
                     double perpendicular = Math.sqrt(this.perpendicularDistanceSq(eyePos, viewDirection, point));
                     partScore = angle + perpendicular * 1.8 + Math.sqrt(distanceSq) * 1.1;
                  }

                  if (partScore < bestScore) {
                     bestScore = partScore;
                     bestPoint = point;
                     bestBox = band;
                  }
               }
            }
         }

         if (!isFiniteVec(bestPoint)) {
            return null;
         } else if (this.areBothIdle(mc, entity)) {
            this.resetBoxWobble();
            return bestPoint;
         } else {
            Vec3d wobbled = this.applyBoxWobble(bestPoint, entity, bestBox);
            if (!isFiniteVec(wobbled)) {
               return bestPoint;
            } else if (eyePos.squaredDistanceTo(wobbled) > range * range) {
               return bestPoint;
            } else {
               Vec3d toWobbled = wobbled.subtract(eyePos);
               if (this.angleBetween(viewDirection, toWobbled) > fovRadius) {
                  return bestPoint;
               } else {
                  return selection.smart() && !AimInterop.hasLineOfSight(mc, eyePos, wobbled) ? bestPoint : wobbled;
               }
            }
         }
      }
   }

   /** Stable-upper-body variant (Orchard method1114, the (mc, eye, dir, entity, config, range, fov) overload). */
   private Vec3d selectStableUpperBodyPoint(MinecraftClient mc, Vec3d eyePos, Vec3d viewDirection, LivingEntity entity, AimTargetSelectionConfig selection, double range, float fovRadius) {
      Box box = entity.getBoundingBox();
      if (selection.centerAim()) {
         Vec3d center = box.getCenter();
         return this.isPointSelectable(mc, eyePos, viewDirection, center, range * range, fovRadius) ? center : null;
      } else if (selection.smart()) {
         Box shrunk = shrinkBox(box, selection.edgeOffset());
         return this.pickVisiblePointWithCenter(mc, eyePos, viewDirection, entity, shrunk, range, fovRadius);
      } else {
         AimBodyPart priorityPart = AimBodyPart.safePart(selection.bodyAimPart());
         Vec3d bestPoint = null;
         double bestScore = Double.POSITIVE_INFINITY;

         for (AimBodyPart part : AimPartSelector.activeParts(selection.priorityHead(), selection.priorityChest(), selection.priorityLegs())) {
            Box band = AimPartSelector.bandFor(entity, part);
            // Stable point first: the part's preferred point (center column at its preferred height).
            // pickVisiblePointWithCenter alone returns the view ray clamped to the band, i.e. wherever the
            // crosshair already is, so a lock-on built on it never moved once the crosshair was inside the box.
            Vec3d point = AimPartSelector.pointFor(entity, part);
            if (!isFiniteVec(point) || !this.isPointSelectable(mc, eyePos, viewDirection, point, range * range, fovRadius)) {
               point = this.pickVisiblePointWithCenter(mc, eyePos, viewDirection, entity, band, range, fovRadius);
            }

            if (isFiniteVec(point)) {
               float angle = this.angleBetween(viewDirection, point.subtract(eyePos));
               double perpendicular = Math.sqrt(this.perpendicularDistanceSq(eyePos, viewDirection, point));
               double partScore = part == priorityPart ? Double.NEGATIVE_INFINITY : angle + perpendicular * 1.8;
               if (partScore < bestScore) {
                  bestScore = partScore;
                  bestPoint = point;
               }
            }
         }

         return bestPoint;
      }
   }

   /** Point + view dependent visibility of a grid of box probe points (Orchard method0540, the (mc, eye, dir, entity, box, range, fov) overload). */
   private Vec3d pickVisiblePointFromGrid(MinecraftClient mc, Vec3d eyePos, Vec3d viewDirection, LivingEntity entity, Box box, double range, float fovRadius) {
      if (mc != null && mc.world != null && eyePos != null && viewDirection != null && entity != null && box != null) {
         double rangeSq = range * range;
         Vec3d nearest = null;
         Vec3d farthest = null;
         double nearestDistSq = Double.POSITIVE_INFINITY;
         double farthestDistSq = Double.NEGATIVE_INFINITY;

         for (Vec3d point : this.enumerateBoxPoints(eyePos, box)) {
            if (this.isPointSelectable(mc, eyePos, viewDirection, point, rangeSq, fovRadius)) {
               double distSq = eyePos.squaredDistanceTo(point);
               if (distSq < nearestDistSq) {
                  nearestDistSq = distSq;
                  nearest = point;
               }

               if (distSq > farthestDistSq) {
                  farthestDistSq = distSq;
                  farthest = point;
               }
            }
         }

         if (!isFiniteVec(nearest)) {
            return null;
         } else if (!isFiniteVec(farthest)) {
            return nearest;
         } else {
            Vec3d mid = nearest.lerp(farthest, 0.5);
            Vec3d snappedMid = this.clampToBox(nearest.lerp(mid, 0.5), box);
            if (this.isPointSelectable(mc, eyePos, viewDirection, snappedMid, rangeSq, fovRadius)) {
               return snappedMid;
            } else {
               return this.isPointSelectable(mc, eyePos, viewDirection, mid, rangeSq, fovRadius) ? this.clampToBox(mid, box) : nearest;
            }
         }
      } else {
         return null;
      }
   }

   /** Center ray first, then the grid (Orchard method1582). */
   private Vec3d pickVisiblePointWithCenter(MinecraftClient mc, Vec3d eyePos, Vec3d viewDirection, LivingEntity entity, Box box, double range, float fovRadius) {
      if (mc != null && mc.world != null && eyePos != null && viewDirection != null && entity != null && box != null) {
         double rangeSq = range * range;
         Vec3d centerHit = this.closestPointOnBox(eyePos, viewDirection, box);
         if (this.isPointSelectable(mc, eyePos, viewDirection, centerHit, rangeSq, fovRadius)) {
            return centerHit;
         } else {
            Vec3d best = null;
            double bestDistSq = Double.POSITIVE_INFINITY;

            for (Vec3d point : this.enumerateBoxPoints(eyePos, box)) {
               if (this.isPointSelectable(mc, eyePos, viewDirection, point, rangeSq, fovRadius)) {
                  double distSq = eyePos.squaredDistanceTo(point);
                  if (distSq < bestDistSq) {
                     bestDistSq = distSq;
                     best = point;
                  }
               }
            }

            return best;
         }
      } else {
         return null;
      }
   }

   /** Grid + scored choice (Orchard method0923, the (mc, eye, dir, entity, box, range, fov) overload). */
   private Vec3d pickVisibleScoredPoint(MinecraftClient mc, Vec3d eyePos, Vec3d viewDirection, LivingEntity entity, Box box, double range, float fovRadius) {
      if (mc != null && mc.world != null && eyePos != null && viewDirection != null && entity != null) {
         Box targetBox = box == null ? entity.getBoundingBox() : box;
         double rangeSq = range * range;
         Vec3d best = null;
         double bestScore = Double.POSITIVE_INFINITY;

         for (Vec3d point : this.enumerateBoxPoints(eyePos, targetBox)) {
            if (isFiniteVec(point) && !(eyePos.squaredDistanceTo(point) > rangeSq)) {
               Vec3d toPoint = point.subtract(eyePos);
               float angle = this.angleBetween(viewDirection, toPoint);
               if (!(angle > fovRadius) && AimInterop.hasLineOfSight(mc, eyePos, point)) {
                  double distSq = eyePos.squaredDistanceTo(point);
                  double perpendicular = this.perpendicularDistanceSq(eyePos, viewDirection, point);
                  double score = distSq + perpendicular * 0.35 + angle * 0.02;
                  if (score < bestScore) {
                     bestScore = score;
                     best = point;
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   /** In range + inside the fov cone + line of sight (Orchard method1403, the 6-arg overload). */
   private boolean isPointSelectable(MinecraftClient mc, Vec3d eyePos, Vec3d viewDirection, Vec3d point, double rangeSq, float fovRadius) {
      if (isFiniteVec(point) && !(eyePos.squaredDistanceTo(point) > rangeSq)) {
         Vec3d toPoint = point.subtract(eyePos);
         return this.angleBetween(viewDirection, toPoint) <= fovRadius && AimInterop.hasLineOfSight(mc, eyePos, point);
      } else {
         return false;
      }
   }

   /**
    * Yield point while the crosshair rests on the target (Orchard method0325, the
    * (mc, entity, config) overload). Used by the tracked-candidate shortcut.
    */
   private Vec3d findCrosshairYieldPoint(MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection) {
      if (selection != null && selection.yieldWhenCrosshairSatisfied() && mc != null && mc.player != null && entity != null) {
         if (mc.crosshairTarget instanceof EntityHitResult entityHit && entityHit.getEntity() == entity) {
            Vec3d pos = entityHit.getPos();
            if (!selection.centerAim()
               && (
                  selection.smart()
                     || AimPartSelector.isPartEnabled(AimPartSelector.partForHit(entity, pos), selection.priorityHead(), selection.priorityChest(), selection.priorityLegs())
               )) {
               return pos;
            }
         }

         Vec3d eyePos = mc.player.getEyePos();
         Vec3d look = this.normalizedLookVec(mc);
         if (isFiniteVec(eyePos) && isFiniteVec(look) && !(look.lengthSquared() <= 1.0E-6)) {
            Vec3d end = eyePos.add(look.normalize().multiply(selection.range()));
            Optional<Vec3d> hit = entity.getBoundingBox().raycast(eyePos, end);
            if (!hit.isEmpty() && AimInterop.hasLineOfSight(mc, eyePos, hit.get())) {
               Vec3d hitPos = hit.get();
               return !selection.centerAim()
                     && (
                        selection.smart()
                           || AimPartSelector.isPartEnabled(AimPartSelector.partForHit(entity, hitPos), selection.priorityHead(), selection.priorityChest(), selection.priorityLegs())
                     )
                  ? hitPos
                  : null;
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   /** Aim-satisfied probe used for the candidate flag (Orchard method0434, the (mc, entity, config) overload). */
   private boolean isAimSatisfied(MinecraftClient mc, LivingEntity entity, AimTargetSelectionConfig selection) {
      Vec3d yieldPoint = this.findCrosshairYieldPoint(mc, entity, selection);
      return yieldPoint != null && this.isPartAllowedFor(entity, yieldPoint, selection);
   }

   /** Part priority check for a concrete point (Orchard method0725, the (entity, point, config) overload). */
   private boolean isPartAllowedFor(LivingEntity entity, Vec3d point, AimTargetSelectionConfig selection) {
      if (!selection.centerAim() && !selection.smart()) {
         AimBodyPart priorityPart = AimBodyPart.safePart(selection.bodyAimPart());
         AimBodyPart hitPart = AimPartSelector.partForHit(entity, point);
         boolean priorityEnabled = AimPartSelector.isPartEnabled(priorityPart, selection.priorityHead(), selection.priorityChest(), selection.priorityLegs());
         return !priorityEnabled || hitPart == priorityPart;
      } else {
         return true;
      }
   }

   /** The 28 probe points of a box: view projection, face centers, edge midpoints and corners. Orchard method1224 (the (Vec3d, Box) overload). */
   private List<Vec3d> enumerateBoxPoints(Vec3d eyePos, Box box) {
      ArrayList<Vec3d> points = new ArrayList<>(MAX_BOX_PROBE_POINTS);
      points.add(this.nearestPointOnBoxSurface(eyePos, box));
      double midX = (box.minX + box.maxX) * 0.5;
      double midY = (box.minY + box.maxY) * 0.5;
      double midZ = (box.minZ + box.maxZ) * 0.5;
      double clampedX = MathHelper.clamp(eyePos.x, box.minX, box.maxX);
      double clampedY = MathHelper.clamp(eyePos.y, box.minY, box.maxY);
      double clampedZ = MathHelper.clamp(eyePos.z, box.minZ, box.maxZ);
      double[] xs = new double[]{box.minX, midX, box.maxX, clampedX};
      double[] ys = new double[]{box.minY, midY, box.maxY, clampedY};
      double[] zs = new double[]{box.minZ, midZ, box.maxZ, clampedZ};

      for (double x : xs) {
         for (double y : ys) {
            for (double z : zs) {
               boolean onSurface = approxEqual(x, box.minX)
                  || approxEqual(x, box.maxX)
                  || approxEqual(y, box.minY)
                  || approxEqual(y, box.maxY)
                  || approxEqual(z, box.minZ)
                  || approxEqual(z, box.maxZ);
               if (onSurface) {
                  points.add(new Vec3d(x, y, z));
               }
            }
         }
      }

      return points;
   }

   /** Point on the box surface nearest to {@code pos} (Orchard method0923, the (Vec3d, Box) overload). */
   private Vec3d nearestPointOnBoxSurface(Vec3d pos, Box box) {
      double clampedX = MathHelper.clamp(pos.x, box.minX, box.maxX);
      double clampedY = MathHelper.clamp(pos.y, box.minY, box.maxY);
      double clampedZ = MathHelper.clamp(pos.z, box.minZ, box.maxZ);
      boolean inside = pos.x >= box.minX && pos.x <= box.maxX && pos.y >= box.minY && pos.y <= box.maxY && pos.z >= box.minZ && pos.z <= box.maxZ;
      if (!inside) {
         return new Vec3d(clampedX, clampedY, clampedZ);
      } else {
         double distMinX = Math.abs(pos.x - box.minX);
         double distMaxX = Math.abs(box.maxX - pos.x);
         double distMinY = Math.abs(pos.y - box.minY);
         double distMaxY = Math.abs(box.maxY - pos.y);
         double distMinZ = Math.abs(pos.z - box.minZ);
         double distMaxZ = Math.abs(box.maxZ - pos.z);
         double nearest = Math.min(Math.min(Math.min(distMinX, distMaxX), Math.min(distMinY, distMaxY)), Math.min(distMinZ, distMaxZ));
         if (nearest == distMinX) {
            return new Vec3d(box.minX, clampedY, clampedZ);
         } else if (nearest == distMaxX) {
            return new Vec3d(box.maxX, clampedY, clampedZ);
         } else if (nearest == distMinY) {
            return new Vec3d(clampedX, box.minY, clampedZ);
         } else if (nearest == distMaxY) {
            return new Vec3d(clampedX, box.maxY, clampedZ);
         } else {
            return nearest == distMinZ ? new Vec3d(clampedX, clampedY, box.minZ) : new Vec3d(clampedX, clampedY, box.maxZ);
         }
      }
   }

   /** Point where the view ray enters the box, projected from the box center (Orchard method2069, the (Vec3d, Vec3d, Box) overload). */
   private Vec3d closestPointOnBox(Vec3d eyePos, Vec3d viewDirection, Box box) {
      if (eyePos != null && viewDirection != null && box != null) {
         Vec3d center = box.getCenter();
         Vec3d toCenter = center.subtract(eyePos);
         double projection = Math.max(0.1, toCenter.dotProduct(viewDirection));
         Vec3d projected = eyePos.add(viewDirection.multiply(projection));
         double x = MathHelper.clamp(projected.x, box.minX, box.maxX);
         double y = MathHelper.clamp(projected.y, box.minY, box.maxY);
         double z = MathHelper.clamp(projected.z, box.minZ, box.maxZ);
         return new Vec3d(x, y, z);
      } else {
         return box == null ? null : box.getCenter();
      }
   }

   /** Closest point of segment ab to p (Orchard method0232). */
   private Vec3d closestPointOnSegment(Vec3d p, Vec3d a, Vec3d b) {
      Vec3d ab = b.subtract(a);
      double abLengthSq = ab.lengthSquared();
      if (abLengthSq <= 1.0E-6) {
         return b;
      } else {
         double t = ab.dotProduct(p.subtract(a)) / abLengthSq;
         t = MathHelper.clamp(t, 0.0, 1.0);
         return a.add(ab.multiply(t));
      }
   }

   /** Closest point of the entity's vertical axis (feet..head) to the eye (Orchard method1982, the (Vec3d, Vec3d, LivingEntity) overload). */
   private Vec3d closestPointOnVerticalAxis(Vec3d eyePos, Vec3d viewDirection, LivingEntity entity) {
      Box box = entity.getBoundingBox();
      Vec3d center = box.getCenter();
      double height = box.maxY - box.minY;
      Vec3d feet = new Vec3d(center.x, box.minY, center.z);
      Vec3d head = new Vec3d(center.x, box.minY + height, center.z);
      return this.closestPointOnSegment(eyePos, feet, head);
   }

   private Vec3d clampToBox(Vec3d pos, Box box) {
      return pos != null && box != null
         ? new Vec3d(MathHelper.clamp(pos.x, box.minX, box.maxX), MathHelper.clamp(pos.y, box.minY, box.maxY), MathHelper.clamp(pos.z, box.minZ, box.maxZ))
         : pos;
   }

   private boolean isInsideBox(Vec3d pos, Box box) {
      return isFiniteVec(pos) && box != null
         ? pos.x >= box.minX - 1.0E-6
            && pos.x <= box.maxX + 1.0E-6
            && pos.y >= box.minY - 1.0E-6
            && pos.y <= box.maxY + 1.0E-6
            && pos.z >= box.minZ - 1.0E-6
            && pos.z <= box.maxZ + 1.0E-6
         : false;
   }

   private static boolean approxEqual(double a, double b) {
      return Math.abs(a - b) <= POINT_EQUIVALENT_EPSILON;
   }

   /** Squared distance from a point to a box (0 when inside). Orchard method1027 (the (Vec3d, Box) overload). */
   private double squaredDistanceToBox(Vec3d pos, Box box) {
      if (pos != null && box != null) {
         double dx = pos.x - MathHelper.clamp(pos.x, box.minX, box.maxX);
         double dy = pos.y - MathHelper.clamp(pos.y, box.minY, box.maxY);
         double dz = pos.z - MathHelper.clamp(pos.z, box.minZ, box.maxZ);
         return dx * dx + dy * dy + dz * dz;
      } else {
         return Double.POSITIVE_INFINITY;
      }
   }

   /** Angle between two directions in degrees (POSITIVE_INFINITY for degenerate input). Orchard method1782 (the (Vec3d, Vec3d) overload). */
   private float angleBetween(Vec3d a, Vec3d b) {
      double lengthA = a.length();
      double lengthB = b.length();
      if (!(lengthA <= 1.0E-6) && !(lengthB <= 1.0E-6)) {
         double cos = a.dotProduct(b) / (lengthA * lengthB);
         cos = MathHelper.clamp(cos, -1.0, 1.0);
         return (float) Math.toDegrees(Math.acos(cos));
      } else {
         return Float.POSITIVE_INFINITY;
      }
   }

   /** Squared distance from {@code point} to the view ray through {@code eyePos}/{@code viewDirection}. Orchard method1224 (the 3-Vec3d overload). */
   private double perpendicularDistanceSq(Vec3d eyePos, Vec3d viewDirection, Vec3d point) {
      Vec3d toPoint = point.subtract(eyePos);
      double projection = Math.max(0.0, toPoint.dotProduct(viewDirection));
      Vec3d onRay = eyePos.add(viewDirection.multiply(projection));
      return point.squaredDistanceTo(onRay);
   }

   // =====================================================================================================
   // Box-space wobble layers
   // =====================================================================================================

   private void resetBoxWobble() {
      this.boxWobbleRefreshIn = 0;
      this.boxWobbleX = 0.0F;
      this.boxWobbleY = 0.0F;
      this.boxWobbleZ = 0.0F;
   }

   /**
    * Slow box-space wobble of the aim point: every few steps a random offset is rolled and the
    * point is shifted by it, clamped to the box. Orchard method1686 (the (Vec3d, LivingEntity, Box) overload).
    */
   private Vec3d applyBoxWobble(Vec3d point, LivingEntity entity, Box box) {
      if (entity != null && point != null) {
         this.boxWobbleRefreshIn--;
         if (this.boxWobbleRefreshIn <= 0) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            Box entityBox = entity.getBoundingBox();
            float halfWidth = (float) ((entityBox.maxX - entityBox.minX) * 0.5);
            float height = (float) (entityBox.maxY - entityBox.minY);
            this.boxWobbleX = randomSignedTri(random) * halfWidth * 0.22F;
            this.boxWobbleY = randomSignedTri(random) * height * 0.18F + 0.1F;
            this.boxWobbleZ = randomSignedTri(random) * halfWidth * 0.22F;
            this.boxWobbleRefreshIn = 2 + random.nextInt(5);
         }

         Box targetBox = box == null ? entity.getBoundingBox() : box;
         double x = MathHelper.clamp(point.x + this.boxWobbleX, targetBox.minX, targetBox.maxX);
         double y = MathHelper.clamp(point.y + this.boxWobbleY, targetBox.minY, targetBox.maxY);
         double z = MathHelper.clamp(point.z + this.boxWobbleZ, targetBox.minZ, targetBox.maxZ);
         return new Vec3d(x, y, z);
      } else {
         return point;
      }
   }

   /** Public box-wobble wrapper used by external callers in Orchard (method1201). */
   Vec3d wobbledAimPoint(Vec3d point, LivingEntity entity) {
      return this.applyBoxWobble(point, entity, null);
   }

   /**
    * Third wobble layer: three-phase sinusoidal offsets around the point, clamped to the box.
    * Orchard method1782 (the (Vec3d, Box, float, float) overload).
    */
   private Vec3d applyBoxDriftWobble(Vec3d point, Box box, float deltaSeconds, float amplitude) {
      if (!this.boxDriftSeeded) {
         ThreadLocalRandom random = ThreadLocalRandom.current();
         this.boxDriftFreqA = random.nextFloat() * 1.0999999F + 0.3F;
         this.boxDriftFreqB = random.nextFloat() * 1.0999999F + 0.3F;
         this.boxDriftFreqC = random.nextFloat() * 1.0999999F + 0.3F;
         this.driftPhaseX = random.nextFloat() * (float) (Math.PI * 2);
         this.driftPhaseY = random.nextFloat() * (float) (Math.PI * 2);
         this.driftPhaseZ = random.nextFloat() * (float) (Math.PI * 2);
         this.boxDriftSeeded = true;
      }

      float dt = Math.max(0.0F, Math.min(deltaSeconds, 0.1F));
      this.boxDriftPhaseA = this.boxDriftPhaseA + dt * this.boxDriftFreqA * (float) (Math.PI * 2);
      this.boxDriftPhaseB = this.boxDriftPhaseB + dt * this.boxDriftFreqB * (float) (Math.PI * 2);
      this.boxDriftPhaseC = this.boxDriftPhaseC + dt * this.boxDriftFreqC * (float) (Math.PI * 2);
      float waveX = (float) (Math.sin(this.boxDriftPhaseA) * 0.6 + Math.sin(this.boxDriftPhaseA * 1.9) * 0.4);
      float waveY = (float) (Math.sin(this.boxDriftPhaseB) * 0.55 + Math.sin(this.boxDriftPhaseB * 1.5) * 0.45);
      float waveZ = (float) (Math.sin(this.boxDriftPhaseC) * 0.65 + Math.sin(this.boxDriftPhaseC * 1.7) * 0.35);
      double x = point.x + waveX * amplitude;
      double y = point.y + waveY * amplitude;
      double z = point.z + waveZ * amplitude;
      return new Vec3d(
         MathHelper.clamp(x, box.minX, box.maxX), MathHelper.clamp(y, box.minY, box.maxY), MathHelper.clamp(z, box.minZ, box.maxZ)
      );
   }

   /** Triangular-ish random in -1..1 (average of three uniforms). Orchard method1316 (the ThreadLocalRandom overload). */
   private static float randomSignedTri(ThreadLocalRandom random) {
      return (random.nextFloat() + random.nextFloat() + random.nextFloat()) / 1.5F - 1.0F;
   }

   /** Random magnitude in min..max with a random sign. Orchard method2162 (the ThreadLocalRandom overload). */
   private float randomSignedRange(ThreadLocalRandom random, float min, float max) {
      float magnitude = min + random.nextFloat() * (max - min);
      return magnitude * (random.nextBoolean() ? 1.0F : -1.0F);
   }

   // =====================================================================================================
   // Tracking state (internal aim point + target angles)
   // =====================================================================================================

   /**
    * Resolve the target angles for this step and maintain the internal aim point
    * ({@link #currentAimPoint}) that lerps toward the candidate point. Orchard method0725.
    *
    * @param currentYaw  the player's current yaw (fallback when the point is degenerate)
    * @param currentPitch the player's current pitch
    * @param deltaSeconds frame time
    */
   private AimAngles resolveTargetAngles(MinecraftClient mc, AimRotationConfig config, AimTargetCandidate candidate, float currentYaw, float currentPitch, float deltaSeconds) {
      Vec3d eyePos = mc.player.getEyePos();
      Vec3d targetPos = candidate.targetPos();
      if (!isFiniteVec(targetPos)) {
         return new AimAngles(currentYaw, this.clampPitch(currentPitch));
      } else {
         if (this.trackedEntityId != candidate.entityId() || !isFiniteVec(this.currentAimPoint)) {
            boolean sameAsBurstTarget = this.burstEntityId == candidate.entityId();
            Vec3d previousPoint = isFiniteVec(this.currentAimPoint) ? this.currentAimPoint : this.pointAlongView(mc, targetPos);
            if (!sameAsBurstTarget && isFiniteVec(previousPoint) && previousPoint.squaredDistanceTo(targetPos) > SILENT_POINT_RESELECT_DISTANCE_SQ) {
               previousPoint = this.pointAlongView(mc, targetPos);
            }

            this.trackedEntityId = candidate.entityId();
            if (candidate.stableUpperBody()) {
               this.currentAimPoint = targetPos;
               this.boxWobbleRefreshIn = 0;
               this.lateralDriftFactor = 0.0F;
               this.engageFadeDuration = 0.0F;
               this.engageFadeRemaining = 0.0F;
               this.armReactionDelay(reactionDelaySeconds(config));
               this.blendScaleRoll = 1.0F;
               this.yawOffsetFactor = 0.0F;
               this.pitchOffsetFactor = 0.0F;
               ThreadLocalRandom random = ThreadLocalRandom.current();
               this.curveDirection = random.nextBoolean() ? 1.0F : -1.0F;
               this.curveIntensity = 0.28F + random.nextFloat() * 0.24F;
               this.driftNudgePhaseA = random.nextFloat() * (float) (Math.PI * 2);
               this.driftNudgePhaseB = random.nextFloat() * (float) (Math.PI * 2);
               this.driftNudgeFreqA = 0.32F + random.nextFloat() * 0.26F;
               this.driftNudgeFreqB = 0.24F + random.nextFloat() * 0.22F;
               this.tremorOscillator.reseed();
               this.resetBurstState();
               this.rememberTarget(candidate.entityId(), candidate.score());
            } else {
               float initialBlend = this.isDeveloperProfile(config) ? 0.42F + ThreadLocalRandom.current().nextFloat() * 0.2F : 0.18F + ThreadLocalRandom.current().nextFloat() * 0.16F;
               this.currentAimPoint = previousPoint.lerp(targetPos, initialBlend);
               this.boxWobbleRefreshIn = 0;
               ThreadLocalRandom random = ThreadLocalRandom.current();
               this.lateralDriftFactor = (random.nextFloat() - 0.5F) * 2.0F;
               this.engageFadeDuration = this.rollEngageDuration(config, candidate, random);
               this.engageFadeRemaining = this.engageFadeDuration;
               this.armReactionDelay(reactionDelaySeconds(config));
               this.blendScaleRoll = 0.82F + random.nextFloat() * 0.36F;
               this.yawOffsetFactor = (random.nextFloat() - 0.5F) * 1.1F;
               this.pitchOffsetFactor = (random.nextFloat() - 0.5F) * 0.7F;
               this.curveDirection = random.nextBoolean() ? 1.0F : -1.0F;
               this.curveIntensity = 0.76F + random.nextFloat() * 0.64F;
               this.beginSwayState(candidate.entityId(), random);
               this.beginBurstState(candidate.entityId(), random);
               this.rememberTarget(candidate.entityId(), candidate.score());
            }
         } else if (candidate.stableUpperBody()) {
            this.currentAimPoint = targetPos;
            this.rememberTarget(candidate.entityId(), candidate.score());
         } else {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            float wander = Math.min(deltaSeconds, 0.1F) * 0.34F;
            this.yawOffsetFactor = this.yawOffsetFactor + (random.nextFloat() - 0.5F) * wander;
            this.pitchOffsetFactor = this.pitchOffsetFactor + (random.nextFloat() - 0.5F) * wander * 0.7F;
            this.yawOffsetFactor = MathHelper.clamp(this.yawOffsetFactor, -0.4F, 0.4F);
            this.pitchOffsetFactor = MathHelper.clamp(this.pitchOffsetFactor, -0.22F, 0.22F);
            if (random.nextFloat() < 0.008F) {
               this.curveDirection = -this.curveDirection;
            }

            this.curveIntensity = this.curveIntensity + (random.nextFloat() - 0.5F) * wander * 0.65F;
            this.curveIntensity = MathHelper.clamp(this.curveIntensity, 0.72F, 1.38F);
            this.lateralDriftFactor = this.lateralDriftFactor + (random.nextFloat() - 0.5F) * wander * 0.4F;
            this.lateralDriftFactor = MathHelper.clamp(this.lateralDriftFactor, -1.0F, 1.0F);
            AimRotationVarianceConfig advanced = config.advanced();
            float blendVariance = this.stepVarianceChannel(
               this.blendVarianceChannel,
               candidate.entityId(),
               113,
               deltaSeconds,
               advanced.blendVarianceMin(),
               advanced.blendVarianceMax(),
               advanced.varianceDurationMin(),
               advanced.varianceDurationMax()
            );
            float blendRate = this.targetBlendRate(config, candidate.angleFactor(), blendVariance, candidate.stableUpperBody());
            this.currentAimPoint = this.currentAimPoint.lerp(targetPos, blendRate);
            this.rememberTarget(candidate.entityId(), candidate.score());
         }

         Vec3d aimPoint = candidate.stableUpperBody() ? this.currentAimPoint : this.applyAimDrift(eyePos, this.currentAimPoint, deltaSeconds, config);
         Vec3d toPoint = aimPoint.subtract(eyePos);
         double horizontal = Math.sqrt(toPoint.x * toPoint.x + toPoint.z * toPoint.z);
         if (horizontal <= 1.0E-4) {
            return toPoint.lengthSquared() <= 1.0E-8
               ? new AimAngles(currentYaw, this.clampPitch(currentPitch))
               : new AimAngles(currentYaw, this.pitchForVerticalVec(toPoint));
         } else {
            float yaw = (float) (Math.toDegrees(Math.atan2(toPoint.z, toPoint.x)) - 90.0);
            float pitch = this.clampPitch((float) (-Math.toDegrees(Math.atan2(toPoint.y, horizontal))));
            return new AimAngles(yaw, pitch);
         }
      }
   }

   /** Point along the current view at the target's distance (clamped to 0.75..8 blocks). Orchard method2162 (the (mc, Vec3d) overload). */
   private Vec3d pointAlongView(MinecraftClient mc, Vec3d targetPos) {
      if (mc != null && mc.player != null && targetPos != null) {
         Vec3d eyePos = mc.player.getEyePos();
         Vec3d look = this.normalizedLookVec(mc);
         if (!isFiniteVec(look)) {
            return targetPos;
         } else {
            double distance = Math.max(0.75, Math.min(eyePos.distanceTo(targetPos), 8.0));
            return eyePos.add(look.multiply(distance));
         }
      } else {
         return targetPos;
      }
   }

   /** Normalized look vector of the local player (null-safe). Orchard method1114 (the (mc) overload). */
   private Vec3d normalizedLookVec(MinecraftClient mc) {
      Vec3d rotation = mc.player.getRotationVec(1.0F);
      double lengthSq = rotation.lengthSquared();
      return lengthSq <= 1.0E-6 ? null : rotation.multiply(1.0 / Math.sqrt(lengthSq));
   }

   /** Engage fade duration roll (developer profile tracks faster). Orchard method0938 (the (cfg, candidate, random) overload). */
   private float rollEngageDuration(AimRotationConfig config, AimTargetCandidate candidate, ThreadLocalRandom random) {
      if (!this.isDeveloperProfile(config)) {
         return 0.06F + random.nextFloat() * 0.105F;
      } else {
         return candidate.trackedTarget() ? 0.01F + random.nextFloat() * 0.026F : 0.014F + random.nextFloat() * 0.038F;
      }
   }

   /** Rate at which the internal aim point lerps toward the candidate point. Orchard method1497 (the 4-arg overload). */
   private float targetBlendRate(AimRotationConfig config, float angleFactor, float blendVariance, boolean stableUpperBody) {
      float strengthFactor = this.strengthFactor(config);
      float rate = MathHelper.clamp((0.05F + (1.0F - strengthFactor) * 0.11F + angleFactor * 0.08F) * blendVariance, 0.035F, 0.26F);
      if (this.isDeveloperProfile(config)) {
         rate *= config.advanced().targetBlendMultiplier();
         rate = MathHelper.clamp(rate, 0.06F, 0.54F);
      }

      return stableUpperBody ? MathHelper.clamp(rate * 0.48F, 0.018F, 0.12F) : rate;
   }

   /** Perpendicular aim drift around the tracked point, in blocks. Orchard method0833 (the 4-arg overload). */
   private Vec3d applyAimDrift(Vec3d eyePos, Vec3d point, float deltaSeconds, AimRotationConfig config) {
      AimRotationVarianceConfig advanced = config.advanced();
      float amplitude = advanced.driftAmplitudeBlocks();
      if (amplitude <= 1.0E-6F) {
         return point;
      } else {
         if (!this.driftSeeded) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            this.driftFreqX = random.nextFloat() * 1.35F + 0.35F;
            this.driftFreqY = random.nextFloat() * 1.35F + 0.35F;
            this.driftFreqZ = random.nextFloat() * 1.35F + 0.35F;
            this.driftPhaseX = random.nextFloat() * (float) (Math.PI * 2);
            this.driftPhaseY = random.nextFloat() * (float) (Math.PI * 2);
            this.driftPhaseZ = random.nextFloat() * (float) (Math.PI * 2);
            this.driftSeeded = true;
         }

         float dt = Math.max(0.0F, Math.min(deltaSeconds, 0.1F));
         ThreadLocalRandom random = ThreadLocalRandom.current();
         float wobbleX = 1.0F + (random.nextFloat() - 0.5F) * 0.018F;
         float wobbleY = 1.0F + (random.nextFloat() - 0.5F) * 0.018F;
         float wobbleZ = 1.0F + (random.nextFloat() - 0.5F) * 0.014F;
         float frequencyScale = advanced.driftFrequencyScale();
         this.driftPhaseAccX = this.driftPhaseAccX + dt * this.driftFreqX * wobbleX * frequencyScale * (float) (Math.PI * 2);
         this.driftPhaseAccY = this.driftPhaseAccY + dt * this.driftFreqY * wobbleY * frequencyScale * (float) (Math.PI * 2);
         this.driftPhaseAccZ = this.driftPhaseAccZ + dt * this.driftFreqZ * wobbleZ * frequencyScale * (float) (Math.PI * 2);
         float waveX = (float) (
            Math.sin(this.driftPhaseAccX + this.driftPhaseX) * 0.5
               + Math.sin(this.driftPhaseAccX * 1.7 + this.driftPhaseY) * 0.3
               + Math.sin(this.driftPhaseAccZ * 2.3 + this.driftPhaseZ) * 0.2
         );
         float waveY = (float) (
            Math.sin(this.driftPhaseAccY + this.driftPhaseY) * 0.45
               + Math.sin(this.driftPhaseAccY * 1.3 + this.driftPhaseX) * 0.3
               + Math.sin(this.driftPhaseAccZ * 1.9 + this.driftPhaseZ) * 0.25
         );
         waveX += (random.nextFloat() - 0.5F) * 0.018F;
         waveY += (random.nextFloat() - 0.5F) * 0.018F;
         Vec3d toPoint = point.subtract(eyePos);
         double horizontal = Math.sqrt(toPoint.x * toPoint.x + toPoint.z * toPoint.z);
         if (horizontal <= 1.0E-4) {
            return point;
         } else {
            double leftX = -toPoint.z / horizontal;
            double leftZ = toPoint.x / horizontal;
            double offsetX = leftX * waveX * amplitude;
            double offsetZ = leftZ * waveX * amplitude;
            double offsetY = waveY * amplitude;
            return point.add(offsetX, offsetY, offsetZ);
         }
      }
   }

   // =====================================================================================================
   // Profile / strength interpretation
   // =====================================================================================================

   private boolean isDeveloperProfile(AimRotationConfig config) {
      return config.rotationProfile() == AimRotationProfile.DEVELOPER;
   }

   /** AIM_ASSIST_500 + DEVELOPER + no smoothness + not silent: the "instant snap" tuning. Orchard method1483. */
   private boolean isInstantSnapProfile(AimRotationConfig config) {
      return config != null
         && config.strengthCurve() == AimStrengthCurve.AIM_ASSIST_500
         && config.rotationProfile() == AimRotationProfile.DEVELOPER
         && config.assist().smoothness() <= 1.0E-4F
         && !config.silent();
   }

   /** AIM_CURVE_NORMAL with (near) zero strength disables the engine step. Orchard method1316 (the cfg overload). */
   private boolean isZeroStrengthCurve(AimRotationConfig config) {
      return config != null && config.strengthCurve() == AimStrengthCurve.AIM_CURVE_NORMAL && config.strength() <= 0.001F;
   }

   /** Inverse strength factor: high strength -> small factor (faster, tighter). Orchard method0309. */
   private float strengthFactor(AimRotationConfig config) {
      if (config.strengthCurve() != AimStrengthCurve.AIM_CURVE_300 && config.strengthCurve() != AimStrengthCurve.AIM_ASSIST_500) {
         float strength = MathHelper.clamp(config.strength(), 0.0F, 200.0F);
         float factor = strength / 100.0F;
         return MathHelper.clamp(1.01F - factor, 0.01F, 1.0F);
      } else {
         return MathHelper.clamp(lerpClamped(0.14F, 0.01F, this.strengthFactorByCurve(config)), 0.01F, 0.14F);
      }
   }

   private float strengthFactorByCurve(AimRotationConfig config) {
      return config.strengthCurve() == AimStrengthCurve.AIM_ASSIST_500 ? strengthToFactor500(config.strength()) : strengthToFactor300(config.strength());
   }

   /** Scale factor that only applies to AIM_CURVE_NORMAL. Orchard method0321. */
   private float curveNormalScale(AimRotationConfig config) {
      return config != null && config.strengthCurve() == AimStrengthCurve.AIM_CURVE_NORMAL ? MathHelper.clamp(config.strength() / 100.0F, 0.0F, 2.0F) : 1.0F;
   }

   // =====================================================================================================
   // Spring tuning
   // =====================================================================================================

   /** Spring stiffness of the yaw axis. Orchard method1497 (the 1-arg overload). */
   private float yawSpringStiffness(AimRotationConfig config) {
      float strengthFactor = this.strengthFactor(config);
      float stiffness = (1.0F + (1.0F - strengthFactor) * 1.55F) * 1.45F * this.curveNormalScale(config);
      if (this.isDeveloperProfile(config)) {
         stiffness *= config.advanced().lockMultiplier();
      }

      return stiffness;
   }

   /** Spring stiffness of the pitch axis. Orchard method0710. */
   private float pitchSpringStiffness(AimRotationConfig config) {
      float strengthFactor = this.strengthFactor(config);
      float stiffness = (0.74F + (1.0F - strengthFactor) * 1.15F) * 1.45F * this.curveNormalScale(config);
      if (this.isDeveloperProfile(config)) {
         stiffness *= config.advanced().lockMultiplier();
      }

      return stiffness;
   }

   /** Smooth time of the per-axis spring. Orchard method1766. */
   private float smoothTimeScale(AimRotationConfig config, float angleFactor, float variance, boolean isYaw) {
      float strengthFactor = this.strengthFactor(config);
      float smoothTime = MathHelper.clamp(0.2F + strengthFactor * 0.42F - angleFactor * 0.15F, 0.1F, 0.72F);
      smoothTime = MathHelper.clamp(smoothTime * MathHelper.clamp(2.0F - variance, 0.88F, 1.12F), 0.09F, 0.78F);
      float velocity = isYaw ? Math.abs(this.yawVelocity) : Math.abs(this.pitchVelocity);
      float velocityBoost = isYaw ? 0.35F : 0.12F;
      if (this.isDeveloperProfile(config)) {
         velocityBoost *= 0.78F;
      }

      float velocityFactor = MathHelper.clamp(velocity / 60.0F, 0.0F, 1.0F);
      smoothTime *= 1.0F + velocityBoost * velocityFactor;
      if (this.isDeveloperProfile(config)) {
         smoothTime *= config.advanced().smoothTimeScale();
         return MathHelper.clamp(smoothTime, 0.035F, 0.32F);
      } else {
         return MathHelper.clamp(smoothTime, 0.09F, 1.05F);
      }
   }

   /** Max angular speed of the spring in degrees per second. Orchard method2355 (the 4-arg overload). */
   private float springSpeed(AimRotationConfig config, float stiffness, float angleFactor, float variance) {
      float clampedStiffness = Math.max(stiffness, 0.005F);
      float strengthFactor = this.strengthFactor(config);
      float speed = clampedStiffness * 20.0F * (0.95F + (1.0F - strengthFactor) * 0.55F + angleFactor * 0.95F) * variance * 1.45F * this.curveNormalScale(config);
      if (this.isDeveloperProfile(config)) {
         speed *= config.advanced().lockMultiplier();
      }

      return speed;
   }

   /** Critically damped spring step (Unity-style SmoothDamp). Orchard method1674. */
   private SpringStep smoothDampStep(float current, float target, float velocity, float smoothTime, float maxAcceleration, float dt) {
      float smoothTimeClamped = Math.max(0.04F, smoothTime);
      float omega = 2.0F / smoothTimeClamped;
      float x = omega * dt;
      float f = 1.0F / (1.0F + x + 0.48F * x * x + 0.235F * x * x * x);
      float change = current - target;
      float maxChange = maxAcceleration * smoothTimeClamped;
      change = MathHelper.clamp(change, -maxChange, maxChange);
      float adjusted = current - change;
      float temp = (velocity + omega * change) * dt;
      float newVelocity = (velocity - omega * temp) * f;
      float nextAngle = adjusted + (change + temp) * f;
      boolean overshot = target - current > 0.0F == nextAngle > target;
      if (overshot) {
         nextAngle = target;
         newVelocity = 0.0F;
      }

      return new SpringStep(nextAngle, newVelocity);
   }

   /** Wrap-aware wrapper around {@link #smoothDampStep}. Orchard method2049. */
   private SpringStep wrapDampedStep(float current, float target, float velocity, float smoothTime, float maxAcceleration, float dt) {
      float wrappedDelta = MathHelper.wrapDegrees(target - current);
      float wrappedTarget = current + wrappedDelta;
      return this.smoothDampStep(current, wrappedTarget, velocity, smoothTime, maxAcceleration, dt);
   }

   /** Damped harmonic spring step with a fixed eigenfrequency. Orchard method2069 (the 6-arg overload). */
   private SpringStep dampedSpringStep(float current, float target, float velocity, float maxVelocity, float maxStep, float dt) {
      float omega = 12.88053F;
      float damping = 1.0F;
      float diff = current - target;
      float acceleration = -2.0F * damping * omega * velocity - omega * omega * diff;
      float newVelocity = velocity + acceleration * dt;
      if (maxVelocity > 0.0F) {
         newVelocity = MathHelper.clamp(newVelocity, -maxVelocity, maxVelocity);
      }

      float step = newVelocity * dt;
      if (maxStep > 0.0F) {
         step = MathHelper.clamp(step, -maxStep, maxStep);
      }

      float nextAngle = current + step;
      boolean crossed = target - current > 0.0F == nextAngle > target;
      if (crossed && Math.abs(diff) <= maxStep) {
         nextAngle = target;
         newVelocity = 0.0F;
      }

      return new SpringStep(nextAngle, newVelocity);
   }

   /**
    * One spring integration for one axis. Blocked axes only bleed velocity; yaw wraps degrees;
    * pitch is clamped; the stable path uses SmoothDamp, the moving path the harmonic spring.
    * Orchard method1686 (the 12-arg overload).
    */
   private SpringStep springStep(
      AimRotationConfig config, float current, float target, float velocity, float stiffness, boolean blocked, float deltaSeconds, float angleFactor, float variance, boolean isYaw, float distance, boolean stableUpperBody
   ) {
      float smoothTime = this.smoothTimeScale(config, angleFactor, variance, !isYaw);
      float speed = this.springSpeed(config, stiffness, angleFactor, variance);
      if (stableUpperBody) {
         // easeDistance: 0.14..1.0 by distance/30 (Orchard UnidentifiedClass0374.method1715)
         float distanceFactor = distanceEase(distance);
         float smoothness = config.assist().smoothness();
         float curveFactor = curveNormalSmoothnessFactor(config);
         float smoothTimeScale = 0.85F + smoothness * 1.65F + (1.0F - distanceFactor) * 0.65F;
         float speedScale = 0.52F - smoothness * 0.24F + distanceFactor * 0.42F;
         smoothTime *= smoothTimeScale * (1.0F - curveFactor * 0.48F);
         speed *= speedScale * (1.0F + curveFactor * 1.65F);
         if (this.isInstantSnapProfile(config)) {
            smoothTime *= 0.3F;
            speed *= 4.2F;
         }
      }

      float dt = MathHelper.clamp(deltaSeconds, MIN_FRAME_DELTA, MAX_FRAME_DELTA);
      if (blocked) {
         return new SpringStep(current, approach(velocity, 0.0F, speed * dt * 1.25F));
      } else if (isYaw) {
         return this.wrapDampedStep(current, target, velocity, smoothTime, speed, dt);
      } else {
         return stableUpperBody
            ? this.smoothDampStep(current, this.clampPitch(target), velocity, smoothTime, speed, dt)
            : this.dampedSpringStep(current, this.clampPitch(target), velocity, speed, stiffness, dt);
      }
   }

   /** 0.14..1.0 ease by distance/30. Orchard UnidentifiedClass0374.method1715 (inlined here). */
   private static float distanceEase(double distance) {
      double clamped = Double.isFinite(distance) ? Math.max(0.0, distance) : 0.0;
      double t = Math.min(1.0, Math.min(1.0, clamped / 30.0));
      double smooth = t * t * (3.0 - 2.0 * t);
      return (float) (0.14 + smooth * 0.86);
   }

   /** Sign-preserving min of |a| and |b| (0 when signs differ or input is ~0). Orchard UnidentifiedClass0374.method1761. */
   private static double signPreservingMin(double a, double b) {
      return Double.isFinite(a) && Double.isFinite(b) && !(Math.abs(a) <= 1.0E-9) && Math.signum(a) == Math.signum(b)
         ? Math.copySign(Math.min(Math.abs(b), Math.abs(a)), a)
         : 0.0;
   }

   /** Smoothstep 0.5..12 -> 0..1. Orchard UnidentifiedClass0374.method2020 (used by the stable step). */
   private static float fallDistanceEase(double distance) {
      double clamped = Double.isFinite(distance) ? Math.max(0.0, distance) : 0.0;
      double t = Math.max(0.0, Math.min(1.0, (clamped - 0.5) / 11.5));
      return (float) (t * t * (3.0 - 2.0 * t));
   }

   private float clampPitch(float pitch) {
      return MathHelper.clamp(pitch, -90.0F, 90.0F);
   }

   /** Move {@code value} toward {@code target} by at most {@code maxStep}. Orchard method1583. */
   private static float approach(float value, float target, float maxStep) {
      return value < target ? Math.min(value + maxStep, target) : Math.max(value - maxStep, target);
   }

   /** Keep pitch unchanged when the difference is below the snap threshold. Orchard method0519. */
   private float pitchSnap(float currentPitch, float targetPitch) {
      float clamped = this.clampPitch(targetPitch);
      return Math.abs(clamped - currentPitch) <= 0.0125F ? currentPitch : clamped;
   }

   /** Both the player and the target are (nearly) standing still. Orchard method2309. */
   private boolean areBothIdle(MinecraftClient mc, LivingEntity entity) {
      if (mc != null && mc.player != null && entity != null) {
         double selfSpeed = mc.player.getVelocity().horizontalLength();
         double targetSpeed = entity.getVelocity().horizontalLength();
         return Double.isFinite(selfSpeed) && Double.isFinite(targetSpeed) ? selfSpeed <= 0.012F && targetSpeed <= 0.012F : false;
      } else {
         return false;
      }
   }

   /** Aim settled enough to hold still (deadzone stability check). Orchard method0044. */
   private boolean isAimSettledEnough(AimTargetCandidate candidate, float distance) {
      if (candidate != null && !candidate.stableUpperBody() && !(distance > 0.42F)) {
         return !(candidate.selfHorizontalSpeed() > 0.012F) && !(candidate.targetHorizontalSpeed() > 0.012F)
            ? Math.abs(this.yawVelocity) <= 0.011F && Math.abs(this.pitchVelocity) <= 0.011F
            : false;
      } else {
         return false;
      }
   }

   // =====================================================================================================
   // Variance channels (hash-driven random envelopes)
   // =====================================================================================================

   /** Hash-based lerp of (d..0.992..0.72 style chains). Orchard method0631. */
   private float hashLerp3(int a, int b, int c, float d, float e) {
      int hash = this.xorshiftHash(a * 31 + c * 17 + b);
      int branch = Math.floorMod(hash, 3);
      float r = this.hashToUnit(this.xorshiftHash(a * 97 + c * 37 + b * 3));
      float f1 = lerpClamped(d, 0.992F, 0.72F);
      float f2 = lerpClamped(1.008F, e, 0.28F);
      float result;
      switch (branch) {
         case 0:
            result = lerpClamped(d, f1, r);
            break;
         case 1:
            result = lerpClamped(f2, e, r);
            break;
         default:
            result = lerpClamped(f1, f2, r);
      }

      return result;
   }

   /** Hash-based lerp between d and e. Orchard method2241. */
   private float hashLerp2(int a, int b, int c, float d, float e) {
      float r = this.hashToUnit(this.xorshiftHash(a * 53 + c * 29 + b * 5));
      return lerpClamped(d, e, r);
   }

   /** Advance one variance channel: hold random values for random durations, blended with smoothstep. Orchard method1114 (the channel overload). */
   private float stepVarianceChannel(AimVarianceChannel channel, int entityId, int salt, float deltaSeconds, float min, float max, float durationMin, float durationMax) {
      if (channel.entityId != entityId) {
         channel.entityId = entityId;
         channel.stepIndex = 0;
         channel.currentValue = 1.0F;
         channel.previousValue = 1.0F;
         channel.nextValue = this.hashLerp3(entityId, salt, 0, min, max);
         channel.currentDuration = this.hashLerp2(entityId, salt, 0, durationMin, durationMax);
         channel.elapsed = 0.0F;
      }

      for (channel.elapsed = channel.elapsed + Math.max(deltaSeconds, 0.0F);
         channel.elapsed >= channel.currentDuration;
         channel.currentDuration = this.hashLerp2(entityId, salt, channel.stepIndex, durationMin, durationMax)
      ) {
         channel.elapsed = channel.elapsed - channel.currentDuration;
         channel.currentValue = channel.nextValue;
         channel.previousValue = channel.currentValue;
         channel.stepIndex++;
         channel.nextValue = this.hashLerp3(entityId, salt, channel.stepIndex, min, max);
      }

      float t = channel.currentDuration <= 1.0E-4F ? 1.0F : MathHelper.clamp(channel.elapsed / channel.currentDuration, 0.0F, 1.0F);
      float s = t * t * (3.0F - 2.0F * t);
      channel.currentValue = MathHelper.lerp(s, channel.previousValue, channel.nextValue);
      return channel.currentValue;
   }

   // =====================================================================================================
   // Sway / noise / burst layers
   // =====================================================================================================

   /** Reroll the sway phases for a target. Orchard method1782 (the (int, ThreadLocalRandom) overload). */
   private void beginSwayState(int entityId, ThreadLocalRandom random) {
      this.swayEntityId = entityId;
      this.swayPhaseA = random.nextFloat() * (float) (Math.PI * 2);
      this.swayPhaseB = random.nextFloat() * (float) (Math.PI * 2);
      this.swayFreqA = 1.35F + random.nextFloat() * 3.5500002F;
      this.swayFreqB = 0.97200006F + random.nextFloat() * 3.5500002F * 0.58F;
      this.swayYawAmp = 0.075F + random.nextFloat() * 0.145F;
      this.swayPitchAmp = this.swayYawAmp * 0.4F;
   }

   /** Slow sinusoidal sway while tracking (non-stable targets, developer profile). Orchard method0923 (the 5-arg overload). */
   private AimNudge computeSwayNudge(AimRotationConfig config, AimTargetCandidate candidate, float distance, float deltaSeconds, boolean render) {
      if (this.isDeveloperProfile(config) && candidate != null && !candidate.stableUpperBody() && !(distance <= 0.45F)) {
         if (this.swayEntityId != candidate.entityId()) {
            this.beginSwayState(candidate.entityId(), ThreadLocalRandom.current());
         }

         float dt = Math.max(0.0F, Math.min(deltaSeconds, 0.1F));
         this.swayPhaseA = this.wrapTau(this.swayPhaseA + dt * this.swayFreqA * (float) (Math.PI * 2));
         this.swayPhaseB = this.wrapTau(this.swayPhaseB + dt * this.swayFreqB * (float) (Math.PI * 2));
         AimRotationVarianceConfig advanced = config.advanced();
         float window = smoothstepRange(0.45F, 10.5F, distance);
         float speed = (float) Math.hypot(this.yawVelocity, this.pitchVelocity);
         float speedScale = MathHelper.clamp(0.32F + speed / 36.0F, 0.32F, 1.0F);
         float layerScale = MathHelper.clamp(0.72F + advanced.stepJitterMultiplier() * 0.18F + advanced.tremorMultiplier() * 0.22F, 0.7F, 1.35F);
         if (render) {
            layerScale *= 0.55F;
         }

         float amplitude = window * speedScale * layerScale;
         if (amplitude <= 1.0E-4F) {
            return AimNudge.zero();
         } else {
            float yawWave = (float) (Math.sin(this.swayPhaseA) * 0.72 + Math.sin(this.swayPhaseA * 2.17F + this.swayPhaseB) * 0.28);
            float pitchWave = (float) (Math.sin(this.swayPhaseB) * 0.68 + Math.sin(this.swayPhaseB * 1.63F + this.swayPhaseA) * 0.32);
            return new AimNudge(pitchWave * this.swayPitchAmp * amplitude, yawWave * this.swayYawAmp * amplitude);
         }
      } else {
         return AimNudge.zero();
      }
   }

   /** Reroll the noise envelope for a target. Orchard method0833 (the (int, ThreadLocalRandom, boolean) overload). */
   private void beginNoiseState(int entityId, ThreadLocalRandom random, boolean first) {
      this.noiseEntityId = entityId;
      this.noiseElapsed = 0.0F;
      this.noiseDurationRoll = 0.18F + random.nextFloat() * 0.23999998F;
      this.noiseYawBias = this.randomSignedRange(random, 0.28F, 0.92F);
      float pitchMagnitude = 0.12F + random.nextFloat() * 0.29999998F;
      float pitchSign = random.nextFloat() < 0.68F ? -Math.signum(this.noiseYawBias) : Math.signum(this.noiseYawBias);
      this.noisePitchBias = pitchMagnitude * pitchSign;
      this.noiseFreqA = 1.35F + random.nextFloat() * 3.15F;
      this.noiseFreqB = this.noiseFreqA * (0.78F + random.nextFloat() * 0.54F);
      this.noiseCoupling = this.randomSignedRange(random, 0.1F, 0.28F);
      this.noisePhaseOffset = this.randomSignedRange(random, 0.62F, 1.75F);
      if (first) {
         this.smoothedNoiseYaw = this.noiseYawBias * (0.1F + random.nextFloat() * 0.2F);
         this.smoothedNoisePitch = this.noisePitchBias * (0.1F + random.nextFloat() * 0.2F);
         this.noisePhaseA = random.nextFloat() * (float) (Math.PI * 2);
         this.noisePhaseB = random.nextFloat() * (float) (Math.PI * 2);
      }
   }

   /** Noise envelope nudge (AIM_ASSIST_500, tick side only, mid distances). Orchard method1101 (the 5-arg overload). */
   private AimNudge computeNoiseNudge(AimRotationConfig config, AimTargetCandidate candidate, float distance, float deltaSeconds, boolean render) {
      if (!this.isNoiseWindow(config, candidate, distance, render)) {
         this.decayNoise(deltaSeconds);
         this.lastNoiseDistance = Float.NaN;
         return AimNudge.zero();
      } else {
         boolean sameTarget = this.noiseEntityId == candidate.entityId();
         float previousDistance = sameTarget ? this.lastNoiseDistance : Float.NaN;
         boolean hasPrevious = Float.isFinite(previousDistance);
         float distanceDelta = hasPrevious ? previousDistance - distance : 0.0F;
         boolean closingOrStable = !hasPrevious || distanceDelta >= -0.04F;
         if (!sameTarget || this.noiseDurationRoll <= 1.0E-4F) {
            this.beginNoiseState(candidate.entityId(), ThreadLocalRandom.current(), true);
         }

         this.lastNoiseDistance = distance;
         if (!closingOrStable) {
            this.decayNoise(deltaSeconds);
            return AimNudge.zero();
         } else {
            float window = 1.0F - smoothstepRange(6.5F, 16.0F, distance);
            if (window <= 1.0E-4F) {
               this.decayNoise(deltaSeconds);
               return AimNudge.zero();
            } else {
               float dt = MathHelper.clamp(deltaSeconds, 0.0F, 0.1F);
               this.noiseElapsed += dt;
               if (this.noiseElapsed >= this.noiseDurationRoll) {
                  this.beginNoiseState(candidate.entityId(), ThreadLocalRandom.current(), false);
               }

               float blend = MathHelper.clamp(dt * 6.5F, 0.0F, 1.0F);
               ThreadLocalRandom random = ThreadLocalRandom.current();
               float driftStep = 0.05F * dt;
               this.noiseFreqA = this.noiseFreqA + (random.nextFloat() - 0.5F) * driftStep;
               this.noiseFreqA = MathHelper.clamp(this.noiseFreqA, 1.0F, 5.0F);
               this.noiseFreqB = this.noiseFreqB + (random.nextFloat() - 0.5F) * driftStep;
               this.noiseFreqB = MathHelper.clamp(this.noiseFreqB, 1.0F, 5.0F);
               float biasStep = 0.02F * dt;
               this.noiseYawBias = this.noiseYawBias + (random.nextFloat() - 0.5F) * biasStep;
               this.noiseYawBias = MathHelper.clamp(this.noiseYawBias, -0.92F, 0.92F);
               this.noisePitchBias = this.noisePitchBias + (random.nextFloat() - 0.5F) * biasStep;
               this.noisePitchBias = MathHelper.clamp(this.noisePitchBias, -0.42F, 0.42F);
               this.smoothedNoiseYaw = this.smoothedNoiseYaw + ((this.noiseYawBias - this.smoothedNoiseYaw) * blend + (random.nextFloat() - 0.5F) * 0.005F);
               this.smoothedNoisePitch = this.smoothedNoisePitch + ((this.noisePitchBias - this.smoothedNoisePitch) * blend + (random.nextFloat() - 0.5F) * 0.005F);
               float phaseJitterA = (random.nextFloat() - 0.5F) * 0.12F;
               float phaseJitterB = (random.nextFloat() - 0.5F) * 0.12F;
               this.noisePhaseA = this.wrapTau(this.noisePhaseA + dt * this.noiseFreqA * (float) (Math.PI * 2) + phaseJitterA);
               this.noisePhaseB = this.wrapTau(this.noisePhaseB + dt * this.noiseFreqB * (float) (Math.PI * 2) + phaseJitterB);
               float closingScale = hasPrevious ? MathHelper.clamp((distanceDelta + 0.04F) / 0.89000005F, 0.35F, 1.0F) : 0.72F;
               float speedScale = MathHelper.clamp(0.78F + (candidate.selfHorizontalSpeed() + candidate.targetHorizontalSpeed()) * 8.5F, 0.78F, 1.35F);
               float amplitude = MathHelper.clamp(window * closingScale * speedScale, 0.0F, 0.78F);
               float sineA = (float) Math.sin(this.noisePhaseA);
               float sineB = (float) Math.sin(this.noisePhaseA * 0.58F + this.noisePhaseOffset);
               float waveA = sineA * 0.56F + (float) Math.sin(this.noisePhaseB * 1.37F + this.noisePhaseA * 0.41F) * 0.27F + sineB * 0.17F;
               float waveB = (float) Math.sin(this.noisePhaseA + this.noisePhaseOffset) * 0.46F + (float) Math.sin(this.noisePhaseB) * 0.34F + sineA * this.noiseCoupling * 0.2F;
               float yawNudge = this.smoothedNoiseYaw + waveA * 0.26F;
               float pitchNudge = this.smoothedNoisePitch + waveB * 0.16F + yawNudge * this.noiseCoupling * 0.26F;
               return new AimNudge(yawNudge * amplitude, pitchNudge * amplitude);
            }
         }
      }
   }

   /** Noise only on the tick side (not render), AIM_ASSIST_500, mid distances. Orchard method0833 (the 4-arg boolean overload). */
   private boolean isNoiseWindow(AimRotationConfig config, AimTargetCandidate candidate, float distance, boolean render) {
      return config != null
         && config.strengthCurve() == AimStrengthCurve.AIM_ASSIST_500
         && !render
         && candidate != null
         && Float.isFinite(distance)
            ? distance > 1.35F && distance < 16.0F
            : false;
   }

   private void resetNoiseState() {
      this.noiseEntityId = -1;
      this.noiseElapsed = 0.0F;
      this.noiseDurationRoll = 0.0F;
      this.smoothedNoiseYaw = 0.0F;
      this.smoothedNoisePitch = 0.0F;
      this.noiseYawBias = 0.0F;
      this.noisePitchBias = 0.0F;
      this.noisePhaseA = 0.0F;
      this.noisePhaseB = 0.0F;
      this.noiseFreqA = 0.0F;
      this.noiseFreqB = 0.0F;
      this.noiseCoupling = 0.0F;
      this.noisePhaseOffset = 0.0F;
      this.lastNoiseDistance = Float.NaN;
   }

   /** Decay the smoothed noise toward zero. Orchard method0023 (the 1-arg overload). */
   private void decayNoise(float deltaSeconds) {
      float t = MathHelper.clamp(Math.max(deltaSeconds, 0.0F) * 6.5F, 0.0F, 1.0F);
      this.smoothedNoiseYaw = this.smoothedNoiseYaw + (0.0F - this.smoothedNoiseYaw) * t;
      this.smoothedNoisePitch = this.smoothedNoisePitch + (0.0F - this.smoothedNoisePitch) * t;
   }

   /** Reroll the burst direction for a target. Orchard method2337. */
   private void beginBurstState(int entityId, ThreadLocalRandom random) {
      this.burstEntityId = entityId;
      this.burstElapsed = 0.0F;
      this.burstDuration = 0.18F + random.nextFloat() * 0.22F;
      float yawMagnitude = 0.18F + random.nextFloat() * 0.64F;
      float pitchShare = 0.12F + random.nextFloat() * 0.22F;
      this.burstYawDir = yawMagnitude * (random.nextBoolean() ? 1.0F : -1.0F);
      this.burstPitchDir = yawMagnitude * pitchShare * (random.nextBoolean() ? 1.0F : -1.0F);
   }

   private void resetBurstState() {
      this.burstEntityId = -1;
      this.burstElapsed = 0.0F;
      this.burstDuration = 0.0F;
      this.burstYawDir = 0.0F;
      this.burstPitchDir = 0.0F;
   }

   /** One-shot directional burst while approaching an untracked target. Orchard method1224 (the 5-arg overload). */
   private AimNudge computeBurstNudge(AimRotationConfig config, AimTargetCandidate candidate, float distance, float deltaSeconds, boolean render) {
      if (this.isDeveloperProfile(config)
         && candidate != null
         && !candidate.stableUpperBody()
         && this.burstEntityId == candidate.entityId()
         && !(this.burstDuration <= 1.0E-4F)
         && !(distance <= 3.25F)) {
         float dt = Math.max(0.0F, Math.min(deltaSeconds, 0.1F));
         this.burstElapsed = Math.min(this.burstDuration, this.burstElapsed + dt);
         float progress = MathHelper.clamp(this.burstElapsed / this.burstDuration, 0.0F, 1.0F);
         if (progress >= 1.0F) {
            if (!(distance > 4.15F)) {
               return AimNudge.zero();
            }

            this.beginBurstState(candidate.entityId(), ThreadLocalRandom.current());
            progress = 0.0F;
         }

         float sine = (float) Math.sin(progress * Math.PI);
         float window = smoothstepRange(3.25F, 24.0F, distance);
         float amplitude = sine * window;
         if (render) {
            amplitude *= 0.55F;
         }

         return amplitude <= 1.0E-4F ? AimNudge.zero() : new AimNudge(this.burstYawDir * amplitude, this.burstPitchDir * amplitude);
      } else {
         return AimNudge.zero();
      }
   }

   /** Approach nudge while closing in on an untracked target. Orchard method1403 (the 3-arg overload). */
   private AimNudge computeApproachNudge(AimRotationConfig config, AimTargetCandidate candidate, float distance) {
      if (candidate != null && !candidate.trackedTarget() && !(distance <= 1.35F)) {
         float fovFactor = MathHelper.clamp((candidate.angleFactor() - 0.18F) / 0.82F, 0.0F, 1.0F);
         if (fovFactor <= 1.0E-4F) {
            return AimNudge.zero();
         } else {
            float window = MathHelper.clamp((distance - 1.35F) / 1.65F, 0.0F, 1.0F);
            if (window <= 1.0E-4F) {
               return AimNudge.zero();
            } else {
               float profileScale = this.isDeveloperProfile(config) ? 0.6F : 1.0F;
               float amplitude = Math.min(0.02F, distance * 0.004F) * window * profileScale * fovFactor;
               return new AimNudge(this.yawOffsetFactor * amplitude, this.pitchOffsetFactor * amplitude * 0.72F);
            }
         }
      } else {
         return AimNudge.zero();
      }
   }

   /** Angle-based drift nudge (second drift layer, aim drift setting). Orchard method1686 (the 3-float overload). */
   private AimNudge computeDriftNudge(float aimDrift, float distance, float deltaSeconds) {
      if (!(aimDrift <= 0.0F) && !(distance <= 0.2F)) {
         float dt = MathHelper.clamp(deltaSeconds, 0.0F, 0.1F);
         this.driftNudgePhaseA = this.wrapTau(this.driftNudgePhaseA + dt * this.driftNudgeFreqA * (float) (Math.PI * 2));
         this.driftNudgePhaseB = this.wrapTau(this.driftNudgePhaseB + dt * this.driftNudgeFreqB * (float) (Math.PI * 2));
         float window = smoothstepRange(0.2F, 4.0F, distance);
         float amplitude = 0.22F * aimDrift * window;
         float waveA = (float) (Math.sin(this.driftNudgePhaseA) + Math.sin(this.driftNudgePhaseA * 0.47F + 1.3F) * 0.35F);
         float waveB = (float) (Math.sin(this.driftNudgePhaseB) + Math.sin(this.driftNudgePhaseB * 0.61F + 0.7F) * 0.28F);
         return new AimNudge(waveA * amplitude, waveB * amplitude * 0.72F);
      } else {
         return AimNudge.zero();
      }
   }

   /** mod 2*PI, always positive. Orchard method2147. */
   private float wrapTau(float angle) {
      float tau = (float) (Math.PI * 2);
      float wrapped = angle % tau;
      return wrapped < 0.0F ? wrapped + tau : wrapped;
   }

   // =====================================================================================================
   // Entry ramp (short velocity ramp when a far target gets engaged)
   // =====================================================================================================

   /** Begin the ramp: roll its duration and velocity weights. Orchard method1298. */
   private void beginRamp(float startDistance, float speedScale) {
      this.rampActive = true;
      this.rampStartDistance = startDistance;
      this.rampElapsed = 0.0F;
      this.rampDuration = this.rampDuration(startDistance, speedScale);
      this.rampVelocity = 0.0F;
      ThreadLocalRandom random = ThreadLocalRandom.current();
      this.rampYawWeight = 0.18F + random.nextFloat() * 0.099999994F;
      this.rampPitchWeight = 0.55F + random.nextFloat() * 0.14999998F;
      this.rampDeadzone = 0.01F + random.nextFloat() * 0.24F;
   }

   private void resetRamp() {
      this.rampActive = false;
      this.rampElapsed = 0.0F;
      this.rampDuration = 0.0F;
      this.rampVelocity = 0.0F;
      this.rampEntityId = -1;
   }

   /** (Re)arm the ramp for far targets in developer mode. Orchard method1316 (the (cfg, candidate, float) overload). */
   private void updateRamp(AimRotationConfig config, AimTargetCandidate candidate, float distance) {
      if (!this.isDeveloperProfile(config) || candidate == null) {
         this.resetRamp();
      } else if (distance <= RAMP_TRIGGER_DISTANCE) {
         this.resetRamp();
      } else {
         boolean newTarget = this.rampEntityId != candidate.entityId();
         boolean rerun = this.rampActive && distance > this.rampStartDistance + RAMP_RERUN_DISTANCE_MARGIN;
         if (!this.rampActive || newTarget || rerun) {
            float speedScale = MathHelper.clamp(1.4F + (1.0F - candidate.angleFactor()) * 2.4F, 1.2F, 4.0F);
            this.beginRamp(distance, speedScale);
            this.rampEntityId = candidate.entityId();
         }
      }
   }

   /** Log-based ramp duration. Orchard method1680. */
   private float rampDuration(float distance, float speedScale) {
      if (!(distance <= 0.0F) && !(speedScale <= 0.0F)) {
         float log = (float) (Math.log(2.0F * distance / speedScale + 1.0) / Math.log(2.0));
         return 0.14F * log + 0.08F;
      } else {
         return 0.1F;
      }
   }

   /** Rise/fall shape of the ramp velocity. Orchard method1415. */
   private float rampShape(float progress, float scale) {
      float rise = smoothstepRange(0.0F, 1.0F, progress / 0.35F);
      float risePow = (float) Math.pow(rise, 0.7);
      float fall = smoothstepRange(0.5F, 1.0F, progress);
      float fallPow = (float) Math.pow(fall, 1.4);
      return scale * risePow * (1.0F - fallPow);
   }

   /** Blend the raw distance with the previous velocity (deadzone near zero). Orchard method0310. */
   private float blendRampVelocity(float distance, float previousVelocity) {
      float blended = distance * this.rampYawWeight + previousVelocity * this.rampPitchWeight;
      return Math.abs(distance) < this.rampDeadzone ? 0.0F : blended;
   }

   /** One ramp velocity step toward zero error. Orchard method1340. */
   private float rampVelocityStep(float distance, float deltaSeconds, float maxStep) {
      if (!this.rampActive) {
         return 0.0F;
      } else {
         this.rampElapsed += deltaSeconds;
         float progress = this.rampDuration > 0.0F ? MathHelper.clamp(this.rampElapsed / this.rampDuration, 0.0F, 1.0F) : 1.0F;
         float magnitude = Math.abs(distance);
         float rampVelocity = this.rampShape(progress, maxStep);
         ThreadLocalRandom random = ThreadLocalRandom.current();
         rampVelocity += rampVelocity * (random.nextFloat() - 0.5F) * 2.0F * 0.08F;
         float capped = Math.signum(distance) * Math.min(rampVelocity, magnitude);
         float blended = this.blendRampVelocity(distance, this.rampVelocity);
         blended = MathHelper.clamp(blended, -maxStep * 0.6F, maxStep * 0.6F);
         float far = 8.0F;
         float near = 4.0F;
         float mix;
         if (magnitude >= far) {
            mix = 1.0F;
         } else if (magnitude <= near) {
            mix = 0.0F;
         } else {
            float t = (magnitude - near) / (far - near);
            mix = t * t * (3.0F - 2.0F * t);
         }

         float result = MathHelper.lerp(mix, blended, capped);
         this.rampVelocity = result;
         return result;
      }
   }

   /** True while the ramp is in its early phase. Orchard method2323. */
   boolean isRampEarlyPhase() {
      return this.rampActive && this.rampElapsed < this.rampDuration * REST_PAUSE_LATE_PHASE;
   }

   /** True once the ramp has passed its early phase. Orchard method1743. */
   boolean isRampLatePhase() {
      return this.rampActive && !this.isRampEarlyPhase();
   }

   /** Scale a step by the current ramp velocity. Orchard method0938 (the 6-arg overload). */
   private AimStep applyRampScale(AimRotationConfig config, float yawStep, float pitchStep, float distance, float deltaSeconds, float maxStep) {
      if (this.isDeveloperProfile(config) && this.rampActive && !(distance <= 1.0E-4F)) {
         float magnitude = (float) Math.hypot(yawStep, pitchStep);
         if (magnitude <= 1.0E-4F) {
            return new AimStep(yawStep, pitchStep);
         } else {
            float rampMagnitude = Math.abs(this.rampVelocityStep(distance, deltaSeconds, Math.max(maxStep, 0.005F)));
            if (rampMagnitude <= 1.0E-4F) {
               return new AimStep(yawStep, pitchStep);
            } else {
               float scale = MathHelper.clamp(rampMagnitude / magnitude, 0.42F, 1.34F);
               return new AimStep(yawStep * scale, pitchStep * scale);
            }
         }
      } else {
         return new AimStep(yawStep, pitchStep);
      }
   }

   // =====================================================================================================
   // Step post-processing (curve correction, overshoot, tremor, micro pauses, jitter, quantization)
   // =====================================================================================================

   /** Arc-bend correction: bends the step perpendicular to the approach direction. Orchard method2355 (the 9-arg overload). */
   private AimStep curveCorrection(
      AimRotationConfig config, float yawStep, float pitchStep, float dYaw, float dPitch, float distance, float stepMagnitude, float distanceFactor, boolean isYaw
   ) {
      if (!this.isInstantSnapProfile(config) && !(distance <= 1.35F) && !(stepMagnitude <= 1.0E-4F)) {
         float window = MathHelper.clamp((distance - 1.35F) / 1.65F, 0.0F, 1.0F);
         float profileScale = this.isDeveloperProfile(config) ? 1.08F : 1.0F;
         float yawShare = isYaw ? 0.34F : 0.19F;
         float pitchShare = isYaw ? 0.24F : 0.14F;
         if (this.isInstantSnapProfile(config)) {
            yawShare *= 0.4F;
            pitchShare *= 0.4F;
         }

         float correction = Math.min(yawShare, stepMagnitude * pitchShare) * window * profileScale * this.curveIntensity * MathHelper.clamp(0.55F + distanceFactor * 0.45F, 0.55F, 1.0F);
         if (correction <= 1.0E-4F) {
            return new AimStep(yawStep, pitchStep);
         } else {
            float perpendicularYaw = -dPitch / distance;
            float perpendicularPitch = dYaw / distance;
            yawStep += perpendicularYaw * correction * this.curveDirection;
            pitchStep += perpendicularPitch * correction * this.curveDirection * 0.58F;
            return new AimStep(yawStep, pitchStep);
         }
      } else {
         return new AimStep(yawStep, pitchStep);
      }
   }

   /** Sign-preserving overshoot kick. Orchard method1214. */
   private float overshootKick(float error, float cap, float factor) {
      if (!(factor <= 1.0E-6F) && !(Math.abs(error) <= 0.01F)) {
         float kick = Math.min(cap, Math.abs(error) * 0.42F);
         return Math.signum(error) * kick * factor;
      } else {
         return 0.0F;
      }
   }

   /** Occasional overshoot impulse with a counter-impulse on the next step. Orchard method1224 (the 6-arg overload). */
   private AimStep applyOvershoot(float yawStep, float pitchStep, float distance, float overshootFactor, float deltaSeconds, boolean render) {
      if (render || overshootFactor <= 1.0E-4F || distance <= 0.01F) {
         this.overshootYawResidual = 0.0F;
         this.overshootPitchResidual = 0.0F;
         return new AimStep(yawStep, pitchStep);
      } else if (this.overshootYawResidual == 0.0F && this.overshootPitchResidual == 0.0F) {
         float magnitude = (float) Math.hypot(yawStep, pitchStep);
         if (magnitude <= 0.005F) {
            return new AimStep(yawStep, pitchStep);
         } else {
            float window = smoothstepRange(0.9F, 2.3F, distance) * (1.0F - smoothstepRange(6.2F, 10.4F, distance));
            float chance = 1.15F * Math.max(deltaSeconds, 0.0F) * MathHelper.clamp(overshootFactor * 2.4F, 0.0F, 0.85F) * MathHelper.clamp(0.35F + window * 0.4F, 0.35F, 0.75F);
            ThreadLocalRandom random = ThreadLocalRandom.current();
            if (random.nextFloat() >= chance) {
               return new AimStep(yawStep, pitchStep);
            } else {
               boolean big = window > 0.55F && overshootFactor > 0.12F && random.nextFloat() < 0.144F;
               float kickMagnitude = big ? 0.52F + random.nextFloat() * 1.78F : 0.11F + random.nextFloat() * 0.49F;
               kickMagnitude *= MathHelper.clamp(0.75F + overshootFactor * 2.6F, 0.75F, big ? 1.75F : 1.45F);
               float yawKick = yawStep * kickMagnitude;
               float pitchShare = big ? 0.38F + random.nextFloat() * 0.24F : 0.78F + random.nextFloat() * 0.26F;
               float pitchKick = pitchStep * kickMagnitude * pitchShare;
               float decay = big ? 1.06F : 0.82F;
               this.overshootYawResidual = -yawKick * decay;
               this.overshootPitchResidual = -pitchKick * decay;
               return new AimStep(yawStep + yawKick, pitchStep + pitchKick);
            }
         }
      } else {
         yawStep += this.overshootYawResidual;
         pitchStep += this.overshootPitchResidual;
         this.overshootYawResidual = 0.0F;
         this.overshootPitchResidual = 0.0F;
         return new AimStep(yawStep, pitchStep);
      }
   }

   /** Micro pause scale for this step (1.0 = none). Orchard method0023 (the (cfg, float, boolean) overload). */
   private float microPauseScale(AimRotationConfig config, float deltaSeconds, boolean render) {
      if (render) {
         this.microPauseRemaining = 0.0F;
         this.microPauseScale = 1.0F;
         return 1.0F;
      } else {
         float dt = Math.max(0.0F, Math.min(deltaSeconds, 0.1F));
         if (this.microPauseRemaining > 0.0F) {
            this.microPauseRemaining -= dt;
            if (this.microPauseRemaining > 0.0F) {
               return this.microPauseScale;
            }

            this.microPauseRemaining = 0.0F;
            this.microPauseScale = 1.0F;
         }

         AimRotationVarianceConfig advanced = config.advanced();
         float chance = 0.82F * advanced.microPauseChanceMultiplier() * dt;
         float minScale = advanced.microPauseMinScale();
         float maxScale = advanced.microPauseMaxScale();
         float minDuration = 0.04F * advanced.microPauseDurationMultiplier();
         float maxDuration = 0.18F * advanced.microPauseDurationMultiplier();
         ThreadLocalRandom random = ThreadLocalRandom.current();
         if (random.nextFloat() < chance) {
            this.microPauseRemaining = minDuration + random.nextFloat() * (maxDuration - minDuration);
            this.microPauseScale = minScale + random.nextFloat() * (maxScale - minScale);
            return this.microPauseScale;
         } else {
            return 1.0F;
         }
      }
   }

   /** Small random jitter added to a step. Orchard method0325 (the (cfg, float, boolean) overload). */
   private float stepJitter(AimRotationConfig config, float step, boolean render) {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      float sign = (random.nextFloat() - 0.5F) * 2.0F;
      float magnitude = Math.abs(step);
      float amplitude = Math.max(0.0015F, magnitude * 0.018F);
      amplitude = Math.min(amplitude, 0.035F);
      if (render) {
         amplitude *= 0.35F;
      } else {
         amplitude *= config.advanced().stepJitterMultiplier();
      }

      return sign * amplitude;
   }

   private void setMouseResidual(boolean isYaw, float residual) {
      if (isYaw) {
         this.yawMouseResidual = residual;
      } else {
         this.pitchMouseResidual = residual;
      }
   }

   /** Quantize a step to whole mouse sensitivity steps, keeping the remainder as residual. Orchard method0325 (the 3-arg overload). */
   private float quantizeMouseStep(float step, float sensitivityStep, boolean isYaw) {
      if (!(sensitivityStep <= 1.0E-6F) && Float.isFinite(sensitivityStep) && Float.isFinite(step)) {
         float residual = isYaw ? this.yawMouseResidual : this.pitchMouseResidual;
         step += residual;
         float magnitude = Math.abs(step);
         if (magnitude < sensitivityStep * 0.06F) {
            this.setMouseResidual(isYaw, step);
            return 0.0F;
         } else {
            float quantized = Math.round(step / sensitivityStep) * sensitivityStep;
            this.setMouseResidual(isYaw, MathHelper.clamp(step - quantized, -sensitivityStep * 0.5F, sensitivityStep * 0.5F));
            return quantized;
         }
      } else {
         return step;
      }
   }

   /** Anti-reversal tick update: 4 tick pause after a hard direction flip. Orchard method0833 (the 5-arg overload). */
   private int reversalTickUpdate(float target, float committed, float delta, int ticks, boolean isYaw) {
      if (Math.abs(delta) <= 0.01F) {
         return 0;
      } else {
         float diff = isYaw ? MathHelper.wrapDegrees(target - committed) : target - committed;
         return Math.abs(diff) >= 0.8F && Math.signum(diff) != Math.signum(delta) ? 4 : Math.max(0, ticks - 1);
      }
   }

   /** Feed the reversal detectors (only when the config allows rotation overrides). Orchard method0434 (the 5-arg overload). */
   private void updateReversalTicks(AimRotationConfig config, float yaw, float pitch, float dYaw, float dPitch) {
      if (config.allowOverride() && this.hasCommittedRotation) {
         this.yawReversalTicks = this.reversalTickUpdate(yaw, this.committedYaw, dYaw, this.yawReversalTicks, true);
         this.pitchReversalTicks = this.reversalTickUpdate(pitch, this.committedPitch, dPitch, this.pitchReversalTicks, false);
      } else {
         this.yawReversalTicks = 0;
         this.pitchReversalTicks = 0;
      }
   }

   /** Remember a committed rotation (Orchard method0434, the (float, float) overload). */
   private void commitRotation(float yaw, float pitch) {
      this.hasCommittedRotation = true;
      this.committedYaw = yaw;
      this.committedPitch = this.clampPitch(pitch);
   }

   /** Sync the committed rotation with the actual player rotation after a step. Orchard method1316 (the (mc, cfg, float, float) overload). */
   private void commitRotationState(MinecraftClient mc, AimRotationConfig config, float yaw, float pitch) {
      if ((config == null || !config.silent()) && mc != null && mc.player != null) {
         this.commitRotation(mc.player.getYaw(), this.clampPitch(mc.player.getPitch()));
      } else {
         this.commitRotation(yaw, pitch);
      }
   }

   /** Settle: full engine state reset (keeps the module-level state) and commit the current rotation. Orchard method1884. */
   private void settleRotation(MinecraftClient mc) {
      if (mc != null && mc.player != null) {
         this.resetEngineState();
         this.commitRotation(mc.player.getYaw(), this.clampPitch(mc.player.getPitch()));
      } else {
         this.resetSoftState();
      }
   }

   private void zeroSpringVelocity() {
      this.yawVelocity = 0.0F;
      this.pitchVelocity = 0.0F;
   }

   private void resetStepSmooth() {
      this.smoothedYawStep = 0.0F;
      this.smoothedPitchStep = 0.0F;
   }

   private void resetTremor() {
      this.tremorYaw = 0.0F;
      this.tremorPitch = 0.0F;
      this.overshootYawResidual = 0.0F;
      this.overshootPitchResidual = 0.0F;
   }

   // =====================================================================================================
   // The step methods
   // =====================================================================================================

   /**
    * Stable-upper-body step (Orchard method0434, the (mc, cfg, candidate, dt) overload):
    * resolve angles, spring toward them, tanh-limit the step, quantize and apply.
    */
   private void stepStableAim(MinecraftClient mc, AimRotationConfig config, AimTargetCandidate candidate, float deltaSeconds) {
      if (config.strengthCurve() == AimStrengthCurve.LOCK_ON) {
         this.stepLockOnAim(mc, config, candidate, deltaSeconds);
         return;
      }

      AimAssistMotionConfig assist = config.assist();
      float yaw = mc.player.getYaw();
      float pitch = this.clampPitch(mc.player.getPitch());
      AimAngles angles = this.resolveTargetAngles(mc, config, candidate, yaw, pitch, deltaSeconds);
      float targetYaw = angles.targetYaw();
      float targetPitch = this.pitchSnap(pitch, angles.targetPitch());
      float dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
      float dPitch = targetPitch - pitch;
      float distance = (float) Math.hypot(dYaw, dPitch);
      AimNudge drift = this.computeDriftNudge(assist.aimDrift(), distance, deltaSeconds);
      if (drift.isActive()) {
         targetYaw += drift.yaw();
         targetPitch = this.clampPitch(targetPitch + drift.pitch());
         dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
         dPitch = targetPitch - pitch;
         distance = (float) Math.hypot(dYaw, dPitch);
      }

      this.resetTremor();
      this.tickReactionDelay(deltaSeconds);
      if (assist.reactionTimeSeconds() > 0.0F && this.isInReactionDelay()) {
         this.settleStable(yaw, pitch);
      } else if (distance <= Math.max(0.01F, assist.deadzoneDegrees())) {
         this.settleStable(yaw, pitch);
      } else {
         this.updateReversalTicks(config, yaw, pitch, dYaw, dPitch);
         boolean yawBlocked = this.yawReversalTicks > 0;
         boolean pitchBlocked = this.pitchReversalTicks > 0;
         if (yawBlocked && pitchBlocked) {
            this.settleStable(yaw, pitch);
         } else {
            float distanceFactor = distanceEase(distance);
            SpringStep yawSpring = this.springStep(config, yaw, targetYaw, this.yawVelocity, this.yawSpringStiffness(config), yawBlocked, deltaSeconds, distanceFactor, 1.0F, true, distance, true);
            SpringStep pitchSpring = this.springStep(config, pitch, targetPitch, this.pitchVelocity, this.pitchSpringStiffness(config), pitchBlocked, deltaSeconds, distanceFactor, 1.0F, false, distance, true);
            float yawDelta = MathHelper.wrapDegrees(yawSpring.nextAngle() - yaw);
            float pitchDelta = pitchSpring.nextAngle() - pitch;
            this.yawVelocity = yawSpring.velocity();
            this.pitchVelocity = pitchSpring.velocity();
            float stepMagnitude = (float) Math.hypot(yawDelta, pitchDelta);
            AimStep curved = this.curveCorrection(config, yawDelta, pitchDelta, dYaw, dPitch, distance, stepMagnitude, distanceFactor, true);
            yawDelta = curved.yaw();
            pitchDelta = curved.pitch();
            if (assist.handTremor() > 0.0F) {
               float tremorSpeed = (float) Math.hypot(this.yawVelocity, this.pitchVelocity) * 20.0F;
               float[] tremor = this.tremorOscillator.nextTremor(deltaSeconds, tremorSpeed, 0.045F * assist.handTremor(), assist.pitchRatio());
               yawDelta += tremor[0];
               pitchDelta += tremor[1];
            }

            float sensitivityStep = AimInterop.mouseSensitivityStep(mc);
            float dtScale = MathHelper.clamp(deltaSeconds * 60.0F, 0.25F, 3.0F);
            float smoothBase = Math.max(sensitivityStep, (0.1F + (1.0F - assist.smoothness()) * 0.18F) * dtScale);
            float curveFactor = curveNormalSmoothnessFactor(config);
            smoothBase *= 1.0F + curveFactor * 1.4F;
            if (this.isInstantSnapProfile(config)) {
               smoothBase *= 3.8F;
            }

            float yawLimit = yawDelta - this.smoothedYawStep;
            float yawLimited = Math.abs(yawLimit) <= 1.0E-5F ? yawLimit : (float) (smoothBase * Math.tanh(yawLimit / smoothBase));
            yawDelta = this.smoothedYawStep + yawLimited;
            float pitchLimit = pitchDelta - this.smoothedPitchStep;
            float pitchLimited = Math.abs(pitchLimit) <= 1.0E-5F ? pitchLimit : (float) (smoothBase * Math.tanh(pitchLimit / smoothBase));
            pitchDelta = this.smoothedPitchStep + pitchLimited;
            yawDelta *= assist.horizontalSpeed();
            pitchDelta *= assist.verticalSpeed() * assist.pitchRatio();
            yawDelta *= speedPowerScale(assist.horizontalSpeed(), curveFactor);
            pitchDelta *= speedPowerScale(assist.verticalSpeed(), curveFactor) * speedPowerScale(assist.pitchRatio(), curveFactor);
            yawDelta = this.quantizeMouseStep(yawDelta, sensitivityStep, true);
            pitchDelta = this.quantizeMouseStep(pitchDelta, sensitivityStep, false);
            yawDelta = (float) signPreservingMin(dYaw, yawDelta);
            pitchDelta = (float) signPreservingMin(dPitch, pitchDelta);
            this.smoothedYawStep = yawDelta;
            this.smoothedPitchStep = pitchDelta;
            if (Math.abs(yawDelta) <= 0.01F && Math.abs(pitchDelta) <= 0.01F) {
               this.commitRotation(yaw, pitch);
            } else {
               float newYaw = yaw + yawDelta;
               float newPitch = this.clampPitch(pitch + pitchDelta);
               if (config.silent()) {
                  this.applySilentRotation(mc, candidate, newYaw, newPitch);
               } else {
                  AimInterop.applyRotation(mc, newYaw, newPitch);
               }

               this.commitRotationState(mc, config, newYaw, newPitch);
            }
         }
      }
   }

   /** Stable-path settle: zero velocity, drop the step smoother, commit. */
   private void settleStable(float yaw, float pitch) {
      this.zeroSpringVelocity();
      this.resetStepSmooth();
      this.commitRotation(yaw, pitch);
   }

   /**
    * Lock-on step (Zyrix addition, no Orchard counterpart): hard snap of the rotation onto the
    * aim point. Runs instead of the stable step while the config carries the LOCK_ON strength
    * curve: the full remaining yaw/pitch error is corrected in a single step, so the springs,
    * the curve correction, the tremor, the tanh step ramp and the axis shares are all
    * bypassed. The KillAura Lock-on preset passes a fully zeroed assist config (no smoothness,
    * reaction delay, drift or tremor) and a stable-upper-body candidate (aim point = candidate
    * point, no internal-point lerp), so the only remaining shaping is the mouse-sensitivity
    * quantization, which keeps the rotation on the mouse grid like a real flick.
    */
   private void stepLockOnAim(MinecraftClient mc, AimRotationConfig config, AimTargetCandidate candidate, float deltaSeconds) {
      float yaw = mc.player.getYaw();
      float pitch = this.clampPitch(mc.player.getPitch());
      AimAngles angles = this.resolveTargetAngles(mc, config, candidate, yaw, pitch, deltaSeconds);
      float dYaw = MathHelper.wrapDegrees(angles.targetYaw() - yaw);
      float dPitch = this.clampPitch(angles.targetPitch()) - pitch;
      float maxStep = this.lockOnMaxStepDegrees;
      if (maxStep > 0.0F) {
         // flick limit: shrink the whole error vector so yaw and pitch keep their ratio
         float magnitude = (float) Math.hypot(dYaw, dPitch);
         if (magnitude > maxStep) {
            float scale = maxStep / magnitude;
            dYaw *= scale;
            dPitch *= scale;
         }
      }

      this.resetTremor();
      this.zeroSpringVelocity();
      this.resetStepSmooth();
      this.tickReactionDelay(deltaSeconds);
      if (Math.abs(dYaw) <= 0.01F && Math.abs(dPitch) <= 0.01F) {
         this.settleStable(yaw, pitch);
      } else {
         float sensitivityStep = AimInterop.mouseSensitivityStep(mc);
         float yawDelta = this.quantizeMouseStep(dYaw, sensitivityStep, true);
         float pitchDelta = this.quantizeMouseStep(dPitch, sensitivityStep, false);
         if (Math.abs(yawDelta) <= 0.01F && Math.abs(pitchDelta) <= 0.01F) {
            this.commitRotation(yaw, pitch);
         } else {
            float newYaw = yaw + yawDelta;
            float newPitch = this.clampPitch(pitch + pitchDelta);
            if (config.silent()) {
               this.applySilentRotation(mc, candidate, newYaw, newPitch);
            } else {
               AimInterop.applyRotation(mc, newYaw, newPitch);
            }

            this.commitRotationState(mc, config, newYaw, newPitch);
         }
      }
   }

   /**
    * The main aim step (Orchard method2162). Aim-satisfied targets settle; stable-upper-body
    * targets use the compact stable step; everything else runs the full humanization stack:
    * sway, noise, bursts, approach nudges, ramps, springs, curve distortion, overshoot,
    * tremor and twitch, micro pauses, entry ramp, reaction delay fade, engage fade, jitter,
    * sensitivity quantization and finally the rotation application.
    */
   private void stepAim(MinecraftClient mc, AimRotationConfig config, AimTargetCandidate candidate, float deltaSeconds, boolean render) {
      if (candidate.aimSatisfied()) {
         this.zeroSpringVelocity();
         this.resetStepSmooth();
         this.resetTremor();
         this.tremorOscillator.reseed();
         this.commitRotation(mc.player.getYaw(), this.clampPitch(mc.player.getPitch()));
      } else {
         AimAssistMotionConfig assist = config.assist();
         if (candidate.stableUpperBody()) {
            this.stepStableAim(mc, config, candidate, deltaSeconds);
         } else {
            float yaw = mc.player.getYaw();
            float pitch = this.clampPitch(mc.player.getPitch());
            AimAngles angles = this.resolveTargetAngles(mc, config, candidate, yaw, pitch, deltaSeconds);
            float targetYaw = angles.targetYaw();
            float targetPitch = this.pitchSnap(pitch, angles.targetPitch());
            float dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
            float dPitch = targetPitch - pitch;
            float distance = (float) Math.hypot(dYaw, dPitch);
            if (distance <= Math.max(0.01F, assist.deadzoneDegrees())) {
               this.settleMoving(yaw, pitch);
            } else if (this.isAimSettledEnough(candidate, distance)) {
               this.settleMoving(yaw, pitch);
            } else {
               AimRotationVarianceConfig advanced = config.advanced();
               AimNudge sway = this.computeSwayNudge(config, candidate, distance, deltaSeconds, render);
               if (sway.isActive()) {
                  targetYaw += sway.yaw();
                  targetPitch = this.clampPitch(targetPitch + sway.pitch());
                  dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
                  dPitch = targetPitch - pitch;
                  distance = (float) Math.hypot(dYaw, dPitch);
               }

               AimNudge noise = this.computeNoiseNudge(config, candidate, distance, deltaSeconds, render);
               if (noise.isActive()) {
                  targetYaw += noise.yaw();
                  targetPitch = this.clampPitch(targetPitch + noise.pitch());
                  dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
                  dPitch = targetPitch - pitch;
                  distance = (float) Math.hypot(dYaw, dPitch);
               }

               AimNudge burst = this.computeBurstNudge(config, candidate, distance, deltaSeconds, render);
               if (burst.isActive()) {
                  targetYaw = yaw + dYaw + burst.yaw();
                  targetPitch = this.clampPitch(pitch + dPitch + burst.pitch());
                  dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
                  dPitch = targetPitch - pitch;
                  distance = (float) Math.hypot(dYaw, dPitch);
               }

               this.updateRamp(config, candidate, distance);
               AimNudge approach = this.computeApproachNudge(config, candidate, distance);
               if (approach.isActive()) {
                  targetYaw = yaw + dYaw + approach.yaw();
                  targetPitch = this.clampPitch(pitch + dPitch + approach.pitch());
                  dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
                  dPitch = targetPitch - pitch;
                  distance = (float) Math.hypot(dYaw, dPitch);
               }

               this.updateReversalTicks(config, yaw, pitch, dYaw, dPitch);
               float yawVariance = this.stepVarianceChannel(
                  this.yawVarianceChannel, candidate.entityId(), 45, deltaSeconds, advanced.yawVarianceMin(), advanced.yawVarianceMax(), advanced.varianceDurationMin(), advanced.varianceDurationMax()
               );
               float pitchVariance = this.stepVarianceChannel(
                  this.pitchVarianceChannel, candidate.entityId(), 87, deltaSeconds, advanced.pitchVarianceMin(), advanced.pitchVarianceMax(), advanced.varianceDurationMin(), advanced.varianceDurationMax()
               );
               float angleFactor = this.angleFactorOrRatio(candidate, dYaw, dPitch);
               angleFactor = MathHelper.clamp(angleFactor * this.blendScaleRoll, 0.0F, 1.0F);
               float yawGate = this.noiseGate(config, angleFactor, yawVariance);
               float pitchGate = this.noiseGate(config, angleFactor, pitchVariance) * 0.78F;
               if (Math.abs(dYaw) <= yawGate && Math.abs(dPitch) <= pitchGate && Math.abs(this.yawVelocity) <= 0.011F && Math.abs(this.pitchVelocity) <= 0.011F) {
                  this.settleMoving(yaw, pitch);
                  float restChance = config.advanced().restTriggerChance() * Math.max(deltaSeconds, 0.0F) * 0.35F;
                  if (!candidate.stableUpperBody() && !this.restPauseActive && ThreadLocalRandom.current().nextFloat() < restChance) {
                     ThreadLocalRandom random = ThreadLocalRandom.current();
                     this.restPauseActive = true;
                     this.restPauseRemaining = 0.3F + random.nextFloat() * 0.59999996F;
                  }
               } else {
                  boolean yawBlocked = this.yawReversalTicks > 0;
                  boolean pitchBlocked = this.pitchReversalTicks > 0;
                  if (yawBlocked && pitchBlocked) {
                     this.zeroSpringVelocity();
                     this.commitRotation(yaw, pitch);
                  } else {
                     float yawStiffness = this.yawSpringStiffness(config);
                     float pitchStiffness = this.pitchSpringStiffness(config);
                     SpringStep yawSpring = this.springStep(
                        config, yaw, targetYaw, this.yawVelocity, yawStiffness, yawBlocked, deltaSeconds, angleFactor, yawVariance, true, distance, candidate.stableUpperBody()
                     );
                     SpringStep pitchSpring = dPitch == 0.0F
                        ? new SpringStep(pitch, 0.0F)
                        : this.springStep(
                           config, pitch, targetPitch, this.pitchVelocity, pitchStiffness, pitchBlocked, deltaSeconds, angleFactor, pitchVariance, false, distance, candidate.stableUpperBody()
                        );
                     float yawDelta = MathHelper.wrapDegrees(yawSpring.nextAngle() - yaw);
                     float pitchDelta = pitchSpring.nextAngle() - pitch;
                     this.yawVelocity = yawSpring.velocity();
                     this.pitchVelocity = pitchSpring.velocity();
                     float stepMagnitude = (float) Math.hypot(yawDelta, pitchDelta);
                     if (!this.isInstantSnapProfile(config) && distance > 1.0E-4F && stepMagnitude > 1.0E-4F) {
                        float ratio = MathHelper.clamp(stepMagnitude / distance, 0.0F, 1.0F);
                        float smooth = ratio * ratio * (3.0F - 2.0F * ratio);
                        float normalized = smooth / Math.max(ratio, 1.0E-4F);
                        float distortion = MathHelper.clamp(1.0F + (normalized - 1.0F) * 0.42F, 0.55F, 1.45F);
                        float lateralShare = 0.22F;
                        if (this.isDeveloperProfile(config)) {
                           lateralShare *= 0.78F;
                        }

                        float sine = (float) Math.sin(ratio * Math.PI);
                        float lateral = this.lateralDriftFactor * lateralShare * sine;
                        float yawShare = distortion * (1.0F - lateral * 0.5F);
                        float pitchShare = distortion * (1.0F + lateral);
                        yawDelta *= yawShare;
                        pitchDelta *= pitchShare;
                     }

                     AimStep ramped = this.applyRampScale(config, yawDelta, pitchDelta, distance, deltaSeconds, Math.max(yawStiffness, pitchStiffness));
                     yawDelta = ramped.yaw();
                     pitchDelta = ramped.pitch();
                     stepMagnitude = (float) Math.hypot(yawDelta, pitchDelta);
                     AimStep curved = this.curveCorrection(config, yawDelta, pitchDelta, dYaw, dPitch, distance, stepMagnitude, angleFactor, candidate.stableUpperBody());
                     yawDelta = curved.yaw();
                     pitchDelta = curved.pitch();
                     float stableScale = candidate.stableUpperBody() ? 0.16F * fallDistanceEase(distance) : 1.0F;
                     float overshootFactor = advanced.overshootMultiplier() * stableScale;
                     if (overshootFactor > 0.0F && distance > 1.0E-4F) {
                        float fovFactor = MathHelper.clamp(candidate.angleFactor() * 1.65F, 0.0F, 1.0F);
                        float velocityFactor = MathHelper.clamp((Math.abs(this.yawVelocity) + Math.abs(this.pitchVelocity)) / 95.0F, 0.0F, 1.0F);
                        float approachWindow = smoothstepRange(0.95F, 2.6F, distance);
                        float closeWindow = 1.0F - smoothstepRange(6.8F, 11.5F, distance);
                        float window = approachWindow * closeWindow;
                        float trackedScale = candidate.trackedTarget() ? 0.42F : 0.78F;
                        float strength = window * trackedScale * MathHelper.clamp(0.18F + fovFactor * 0.42F + velocityFactor * 0.16F, 0.0F, 0.9F) * overshootFactor;
                        yawDelta += this.overshootKick(dYaw, 1.36F, strength);
                        pitchDelta += this.overshootKick(dPitch, 0.84F, strength * 0.78F);
                        AimStep overshot = this.applyOvershoot(yawDelta, pitchDelta, distance, strength, deltaSeconds, render);
                        yawDelta = overshot.yaw();
                        pitchDelta = overshot.pitch();
                     } else {
                        this.overshootYawResidual = 0.0F;
                        this.overshootPitchResidual = 0.0F;
                     }

                     ThreadLocalRandom random = ThreadLocalRandom.current();
                     float yawSpeedMagnitude = Math.abs(this.yawVelocity);
                     float pitchSpeedMagnitude = Math.abs(this.pitchVelocity);
                     float tremorScale = advanced.tremorMultiplier() * stableScale;
                     float speedWindow = MathHelper.clamp(distance / 2.0F, 0.0F, 1.0F);
                     speedWindow *= speedWindow;
                     float yawTremorAmplitude = (0.028F + Math.min(yawSpeedMagnitude * 0.0014F, 0.06F)) * tremorScale * speedWindow;
                     float pitchTremorAmplitude = (0.028F + Math.min(pitchSpeedMagnitude * 0.0014F, 0.06F)) * tremorScale * speedWindow;
                     float twitchCap = 0.18F * tremorScale;
                     if (twitchCap <= 1.0E-6F) {
                        this.tremorYaw = 0.0F;
                        this.tremorPitch = 0.0F;
                     } else {
                        this.tremorYaw = MathHelper.clamp(this.tremorYaw * 0.86F + (random.nextFloat() - 0.5F) * yawTremorAmplitude, -twitchCap, twitchCap);
                        this.tremorPitch = MathHelper.clamp(this.tremorPitch * 0.86F + (random.nextFloat() - 0.5F) * pitchTremorAmplitude, -twitchCap, twitchCap);
                     }

                     if (random.nextFloat() < 0.55F * advanced.twitchChanceMultiplier() * stableScale * Math.max(deltaSeconds, 0.0F)) {
                        float twitchMagnitude = (0.07F + random.nextFloat() * 0.15F) * advanced.twitchMagnitudeMultiplier();
                        float twitchClamp = 0.28800002F * Math.max(tremorScale, advanced.twitchMagnitudeMultiplier());
                        if (random.nextBoolean()) {
                           float direction = yawDelta == 0.0F ? (random.nextBoolean() ? 1.0F : -1.0F) : -Math.signum(yawDelta);
                           this.tremorYaw = MathHelper.clamp(this.tremorYaw + direction * twitchMagnitude, -twitchClamp, twitchClamp);
                        } else {
                           float direction = pitchDelta == 0.0F ? (random.nextBoolean() ? 1.0F : -1.0F) : -Math.signum(pitchDelta);
                           this.tremorPitch = MathHelper.clamp(this.tremorPitch + direction * twitchMagnitude, -twitchClamp, twitchClamp);
                        }
                     }

                     yawDelta += this.tremorYaw;
                     pitchDelta += this.tremorPitch;
                     float tremorSpeed = (float) Math.hypot(this.yawVelocity, this.pitchVelocity) * 20.0F;
                     float tremorAmplitude = 0.07F * advanced.tremorMultiplier() * speedWindow;
                     float[] tremor = this.tremorOscillator.nextTremorDefaultPitch(deltaSeconds, tremorSpeed, tremorAmplitude);
                     yawDelta += tremor[0];
                     pitchDelta += tremor[1];
                     float curveFactor = curveNormalSmoothnessFactor(config);
                     yawDelta *= assist.horizontalSpeed();
                     pitchDelta *= assist.verticalSpeed() * assist.pitchRatio();
                     yawDelta *= speedPowerScale(assist.horizontalSpeed(), curveFactor);
                     pitchDelta *= speedPowerScale(assist.verticalSpeed(), curveFactor) * speedPowerScale(assist.pitchRatio(), curveFactor);
                     if (Math.abs(targetPitch - pitch) <= 0.0015F && Math.abs(pitchDelta) <= 0.0015F) {
                        pitchDelta = 0.0F;
                        this.pitchVelocity = 0.0F;
                     }

                     if (Math.abs(yawDelta) <= 0.01F && Math.abs(pitchDelta) <= 0.01F) {
                        this.commitRotation(yaw, pitch);
                     } else {
                        float pauseScale = this.microPauseScale(config, deltaSeconds, render);
                        yawDelta *= pauseScale;
                        pitchDelta *= pauseScale;
                        if (this.entryRampProgress < ENTRY_RAMP_LENGTH) {
                           this.entryRampProgress = this.entryRampProgress + Math.max(0.0F, Math.min(deltaSeconds, 0.1F));
                           float entryT = MathHelper.clamp(this.entryRampProgress / ENTRY_RAMP_LENGTH, 0.0F, 1.0F);
                           entryT = entryT * entryT * (3.0F - 2.0F * entryT);
                           yawDelta *= entryT;
                           pitchDelta *= entryT;
                        }

                        this.tickReactionDelay(deltaSeconds);
                        if (this.isInReactionDelay()) {
                           float fade = MathHelper.clamp(1.0F - this.reactionDelayRemaining / Math.max(this.reactionDelayRemaining + deltaSeconds, 0.001F), 0.05F, 0.25F);
                           yawDelta *= fade;
                           pitchDelta *= fade;
                        }

                        if (this.engageFadeRemaining > 0.0F && this.engageFadeDuration > 1.0E-4F) {
                           float progress = MathHelper.clamp(this.engageFadeRemaining / this.engageFadeDuration, 0.0F, 1.0F);
                           float scale = MathHelper.clamp(1.0F - 0.85F * progress, 0.15F, 1.0F);
                           yawDelta *= scale;
                           pitchDelta *= scale;
                           this.engageFadeRemaining = Math.max(0.0F, this.engageFadeRemaining - Math.max(deltaSeconds, 0.0F));
                        }

                        yawDelta += this.stepJitter(config, yawDelta, render) * stableScale;
                        pitchDelta += this.stepJitter(config, pitchDelta, render) * stableScale;
                        float sensitivityStep = AimInterop.mouseSensitivityStep(mc);
                        yawDelta = this.quantizeMouseStep(yawDelta, sensitivityStep, true);
                        pitchDelta = this.quantizeMouseStep(pitchDelta, sensitivityStep, false);
                        float newYaw = yaw + yawDelta;
                        float newPitch = this.clampPitch(pitch + pitchDelta);
                        if (config.silent()) {
                           this.applySilentRotation(mc, candidate, newYaw, newPitch);
                        } else {
                           AimInterop.applyRotation(mc, newYaw, newPitch);
                        }

                        this.commitRotationState(mc, config, newYaw, newPitch);
                        if (Math.abs(this.lateralDriftFactor) > 1.0E-4F) {
                           float decay = Math.max(0.05F, 0.55F);
                           this.lateralDriftFactor = this.lateralDriftFactor * (float) Math.exp(-Math.max(deltaSeconds, 0.0F) / decay);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   /** Moving-path settle: zero velocity, reset tremor, reseed the tremor oscillator, commit. */
   private void settleMoving(float yaw, float pitch) {
      this.zeroSpringVelocity();
      this.resetTremor();
      this.tremorOscillator.reseed();
      this.commitRotation(yaw, pitch);
   }

   /** angleFactor of the candidate, or the step/dist ratio when that is larger. Orchard method0938 (the 3-arg overload). */
   private float angleFactorOrRatio(AimTargetCandidate candidate, float dYaw, float dPitch) {
      float fovRadius = Math.max(candidate.fovRadiusDegrees(), 1.0F);
      float ratio = MathHelper.clamp((float) Math.hypot(dYaw, dPitch) / fovRadius, 0.0F, 1.0F);
      return Math.max(candidate.angleFactor(), ratio);
   }

   /** Noise gate for a step (small gates = finer hold). Orchard method2069 (the (cfg, float, float) overload). */
   private float noiseGate(AimRotationConfig config, float angleFactor, float variance) {
      float strengthFactor = this.strengthFactor(config);
      return MathHelper.clamp(0.024F + strengthFactor * 0.038F + (1.0F - variance) * 0.09F - angleFactor * 0.018F, 0.024F, 0.14F);
   }

   // =====================================================================================================
   // Public stepping entries (tick / render / fixed rate)
   // =====================================================================================================

   /** Tick entry: only steps when rendering has been silent for >100 ms. Orchard method1982. */
   public void tickStep(MinecraftClient mc, AimRotationConfig config, boolean allowed, AimTargetCandidate candidate, boolean force) {
      long now = System.nanoTime();
      if (force) {
         if (now - this.lastRenderStepNanos > RENDER_STEP_MIN_GAP_NANOS) {
            this.fixedStepDriver(mc, config, allowed, candidate, now, true);
         }
      } else {
         this.resetFixedAccumulator();
         if (now - this.lastRenderStepNanos > RENDER_STEP_MIN_GAP_NANOS) {
            this.stepEngine(mc, config, allowed, candidate, 0.05F, now, false);
         }
      }
   }

   /** Render entry: steps with the real frame delta (or fixed 60 Hz steps when forced). Orchard method0516. */
   public void renderStep(MinecraftClient mc, AimRotationConfig config, boolean allowed, AimTargetCandidate candidate, boolean force) {
      long now = System.nanoTime();
      if (force) {
         this.lastRenderStepNanos = now;
         this.fixedStepDriver(mc, config, allowed, candidate, now, true);
      } else {
         this.resetFixedAccumulator();
         float deltaSeconds = this.frameDeltaSeconds(now);
         this.lastRenderStepNanos = now;
         this.stepEngine(mc, config, allowed, candidate, deltaSeconds, now, false);
      }
   }

   private void resetFixedAccumulator() {
      this.fixedAccumulatorNanos = 0L;
      this.fixedAccumulatorSeconds = 0.0F;
   }

   /** Fixed 60 Hz stepping for forced steps (max 4 catch-up steps per frame). Orchard method0938 (the 6-arg overload). */
   private void fixedStepDriver(MinecraftClient mc, AimRotationConfig config, boolean allowed, AimTargetCandidate candidate, long now, boolean render) {
      if (this.fixedAccumulatorNanos == 0L) {
         this.fixedAccumulatorNanos = now;
         this.fixedAccumulatorSeconds = 0.0F;
         this.stepEngine(mc, config, allowed, candidate, FIXED_STEP_SECONDS, now, render);
      } else {
         float elapsed = MathHelper.clamp((float) (now - this.fixedAccumulatorNanos) / 1.0E9F, 0.0F, 0.2F);
         this.fixedAccumulatorNanos = now;
         this.fixedAccumulatorSeconds = Math.min(this.fixedAccumulatorSeconds + elapsed, 0.06666667F);

         int steps;
         for (steps = 0; this.fixedAccumulatorSeconds >= FIXED_STEP_SECONDS && steps < FIXED_STEPS_PER_FRAME_LIMIT; steps++) {
            this.stepEngine(mc, config, allowed, candidate, FIXED_STEP_SECONDS, now, render);
            this.fixedAccumulatorSeconds -= FIXED_STEP_SECONDS;
         }

         if (steps == 0 && this.fixedAccumulatorSeconds > 0.0F) {
            float remainder = MathHelper.clamp(this.fixedAccumulatorSeconds, MIN_FRAME_DELTA, FIXED_STEP_SECONDS);
            this.fixedAccumulatorSeconds = 0.0F;
            this.stepEngine(mc, config, allowed, candidate, remainder, now, render);
         }
      }
   }

   /** Seconds since the last completed engine step, clamped to 0.001..1/18. Orchard method0540 (the long overload). */
   private float frameDeltaSeconds(long now) {
      if (this.lastStepNanos == 0L) {
         return FIXED_STEP_SECONDS;
      } else {
         float delta = (float) (now - this.lastStepNanos) / 1.0E9F;
         return MathHelper.clamp(delta, 0.001F, MAX_FRAME_DELTA);
      }
   }

   /**
    * Guarded dispatch: nothing to do / not allowed settles the aim; a rest pause holds it; a
    * null candidate settles and forgets the burst state; else the step runs. Orchard method1686
    * (the 7-arg overload).
    */
   private void stepEngine(MinecraftClient mc, AimRotationConfig config, boolean allowed, AimTargetCandidate candidate, float deltaSeconds, long now, boolean render) {
      if (mc == null || mc.player == null) {
         this.resetSoftState();
      } else if (allowed && !this.isZeroStrengthCurve(config)) {
         if (this.restPauseActive) {
            float step = Math.max(0.0F, Math.min(deltaSeconds, 0.1F));
            this.restPauseRemaining -= step;
            if (!(this.restPauseRemaining <= 0.0F)) {
               this.settleRotation(mc);
               this.lastStepNanos = now;
               return;
            }

            this.restPauseActive = false;
            this.restPauseRemaining = 0.0F;
            this.entryRampProgress = 0.0F;
         }

         if (candidate == null) {
            this.settleRotation(mc);
            this.trackedEntityId = -1;
            this.resetBurstState();
            this.lastStepNanos = now;
         } else {
            this.stepAim(mc, config, candidate, deltaSeconds, render);
            this.lastStepNanos = now;
         }
      } else {
         this.settleRotation(mc);
         this.restPauseActive = false;
         this.restPauseRemaining = 0.0F;
         this.lastStepNanos = now;
      }
   }

   // =====================================================================================================
   // Angle probes
   // =====================================================================================================

   /** Current angle error between the player's aim and a world position, in degrees. Orchard method2355 (the (mc, Vec3d) overload). */
   public float angleDegreesTo(MinecraftClient mc, Vec3d pos) {
      if (mc != null && mc.player != null && pos != null) {
         Vec3d eyePos = mc.player.getEyePos();
         Vec3d toPos = pos.subtract(eyePos);
         double horizontal = Math.sqrt(toPos.x * toPos.x + toPos.z * toPos.z);
         float yaw = horizontal <= 1.0E-4 ? mc.player.getYaw() : (float) (Math.toDegrees(Math.atan2(toPos.z, toPos.x)) - 90.0);
         float pitch = this.clampPitch((float) (-Math.toDegrees(Math.atan2(toPos.y, horizontal))));
         float dYaw = MathHelper.wrapDegrees(yaw - mc.player.getYaw());
         float dPitch = pitch - this.clampPitch(mc.player.getPitch());
         return (float) Math.hypot(dYaw, dPitch);
      } else {
         return Float.MAX_VALUE;
      }
   }

   /**
    * Probe: run one engine step toward {@code aimPos} with a probe config and return the
    * remaining angle error. Orchard method1403 (the (mc, Vec3d, float) overload).
    */
   public float angleErrorAfterTurn(MinecraftClient mc, Vec3d aimPos, float strengthScale) {
      if (mc != null && mc.player != null && mc.world != null && aimPos != null && isFiniteVec(aimPos)) {
         if (mc.crosshairTarget instanceof BlockHitResult blockHit
            && blockHit.getType() == Type.BLOCK
            && blockHit.getPos().squaredDistanceTo(aimPos) <= 0.04000000000000001) {
            return 0.0F;
         } else {
            long now = System.nanoTime();
            AimRotationConfig probe = AimRotationConfig.forProbe(strengthScale);
            int hash = positionHash(aimPos);
            AimTargetCandidate probeCandidate = AimTargetCandidate.forPosition(hash, aimPos);
            if (probeCandidate == null) {
               return Float.MAX_VALUE;
            } else {
               this.registerSilentState(probe, probeCandidate, now);
               this.tickStep(mc, probe, true, probeCandidate, false);
               float yaw = mc.player.getYaw();
               float pitch = this.clampPitch(mc.player.getPitch());
               Vec3d eyePos = mc.player.getEyePos();
               Vec3d toPos = aimPos.subtract(eyePos);
               double horizontal = Math.sqrt(toPos.x * toPos.x + toPos.z * toPos.z);
               float error;
               if (horizontal <= 1.0E-4) {
                  error = Math.abs(this.pitchForVerticalVec(toPos) - pitch);
               } else {
                  float targetYaw = (float) (Math.toDegrees(Math.atan2(toPos.z, toPos.x)) - 90.0);
                  float targetPitch = this.clampPitch((float) (-Math.toDegrees(Math.atan2(toPos.y, horizontal))));
                  float dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
                  float dPitch = targetPitch - pitch;
                  error = (float) Math.hypot(dYaw, dPitch);
               }

               return error;
            }
         }
      } else {
         return Float.MAX_VALUE;
      }
   }

   /** Pitch that points straight up/down along a vertical vector. Orchard method0434 (the Vec3d overload). */
   private float pitchForVerticalVec(Vec3d vec) {
      return vec != null && vec.y > 0.0 ? -90.0F : 90.0F;
   }

   // =====================================================================================================
   // Resets
   // =====================================================================================================

   /** Soft reset (Orchard method1754): committed rotation + part memory + full engine state. */
   private void resetSoftState() {
      this.hasCommittedRotation = false;
      this.committedYaw = 0.0F;
      this.committedPitch = 0.0F;
      this.partMemory.clear();
      this.resetEngineState();
   }

   /** Full engine state reset (Orchard method1755). */
   private void resetEngineState() {
      this.zeroSpringVelocity();
      this.yawReversalTicks = 0;
      this.pitchReversalTicks = 0;
      this.currentAimPoint = null;
      this.trackedEntityId = -1;
      this.lastStepNanos = 0L;
      this.lastRenderStepNanos = 0L;
      this.fixedAccumulatorNanos = 0L;
      this.fixedAccumulatorSeconds = 0.0F;
      this.yawVarianceChannel.reset();
      this.pitchVarianceChannel.reset();
      this.blendVarianceChannel.reset();
      this.microPauseRemaining = 0.0F;
      this.microPauseScale = 1.0F;
      this.restPauseActive = false;
      this.restPauseRemaining = 0.0F;
      this.entryRampProgress = ENTRY_RAMP_LENGTH;
      this.resetTremor();
      this.lateralDriftFactor = 0.0F;
      this.engageFadeRemaining = 0.0F;
      this.engageFadeDuration = 0.0F;
      this.blendScaleRoll = 1.0F;
      this.yawOffsetFactor = 0.0F;
      this.pitchOffsetFactor = 0.0F;
      this.curveDirection = 1.0F;
      this.curveIntensity = 1.0F;
      this.resetStepSmooth();
      this.yawMouseResidual = 0.0F;
      this.pitchMouseResidual = 0.0F;
      this.swayEntityId = -1;
      this.swayPhaseA = 0.0F;
      this.swayPhaseB = 0.0F;
      this.swayFreqA = 0.0F;
      this.swayFreqB = 0.0F;
      this.swayYawAmp = 0.0F;
      this.swayPitchAmp = 0.0F;
      this.resetBurstState();
      this.resetNoiseState();
      this.resetRamp();
      this.resetBoxWobble();
      this.currentTargetId = -1;
      this.currentTargetScore = Double.MAX_VALUE;
      this.reactionDelayRemaining = 0.0F;
      this.reactionDelayActive = false;
      this.tremorOscillator.reseed();
   }

   // =====================================================================================================
   // Unused in this build (kept from the original for parity)
   // =====================================================================================================

   /** Not referenced in this build. Orchard method2011. */
   private float unusedPitchLockScale(AimRotationConfig config) {
      return lerpClamped(1.45F, 2.15F, strengthToFactor300(config.strength()));
   }

   /** Not referenced in this build. Orchard method0096. */
   private float unusedOvershootScale(AimRotationConfig config) {
      return lerpClamped(1.35F, 2.85F, strengthToFactor300(config.strength()));
   }

   /** Not referenced in this build. Orchard method1342. */
   private float unusedStepScale(AimRotationConfig config) {
      return lerpClamped(0.46F, 0.24F, strengthToFactor300(config.strength()));
   }

   /** Not referenced in this build. Orchard method0232 (the (mc, Vec3d, Vec3d) overload): gate 0.016..0.1 by angle. */
   private float unusedDistanceGate(MinecraftClient mc, Vec3d from, Vec3d to) {
      Vec3d delta = to.subtract(from);
      double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
      if (horizontal <= 1.0E-4) {
         return 0.016F;
      } else {
         float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
         float pitch = (float) (-Math.toDegrees(Math.atan2(delta.y, horizontal)));
         float dYaw = MathHelper.wrapDegrees(yaw - mc.player.getYaw());
         float dPitch = pitch - this.clampPitch(mc.player.getPitch());
         float distance = (float) Math.sqrt(dYaw * dYaw + dPitch * dPitch);
         float t = MathHelper.clamp((distance - 2.5F) / 11.5F, 0.0F, 1.0F);
         return 0.016F + t * 0.084F;
      }
   }

   /** Not referenced in this build. Orchard method0540 (the (mc, cfg, angles, yaw, pitch, dt) overload). */
   private void unusedStableStep(MinecraftClient mc, AimRotationConfig config, AimAngles angles, float yaw, float pitch, float deltaSeconds) {
      float targetYaw = angles.targetYaw();
      float targetPitch = this.clampPitch(angles.targetPitch());
      float dYaw = MathHelper.wrapDegrees(targetYaw - yaw);
      float dPitch = targetPitch - pitch;
      float distance = (float) Math.hypot(dYaw, dPitch);
      float settleDistance = 0.35F;
      if (distance <= settleDistance && Math.abs(this.yawVelocity) <= 0.5F && Math.abs(this.pitchVelocity) <= 0.5F) {
         this.zeroSpringVelocity();
         this.commitRotation(yaw, pitch);
      } else {
         float stiffness = this.yawSpringStiffness(config);
         float smoothTime = 0.06F + 0.04F * MathHelper.clamp(distance / 15.0F, 0.0F, 1.0F);
         float maxVelocity = stiffness * 22.0F;
         float dt = MathHelper.clamp(deltaSeconds, MIN_FRAME_DELTA, MAX_FRAME_DELTA);
         SpringStep yawStep = this.wrapDampedStep(yaw, targetYaw, this.yawVelocity, smoothTime, maxVelocity, dt);
         SpringStep pitchStep = this.dampedSpringStep(pitch, targetPitch, this.pitchVelocity, maxVelocity, stiffness, dt);
         float yawDelta = MathHelper.wrapDegrees(yawStep.nextAngle() - yaw);
         float pitchDelta = pitchStep.nextAngle() - pitch;
         this.yawVelocity = yawStep.velocity();
         this.pitchVelocity = pitchStep.velocity();
         float sensitivityStep = AimInterop.mouseSensitivityStep(mc);
         yawDelta = this.quantizeMouseStep(yawDelta, sensitivityStep, true);
         pitchDelta = this.quantizeMouseStep(pitchDelta, sensitivityStep, false);
         if (Math.abs(yawDelta) <= 0.01F && Math.abs(pitchDelta) <= 0.01F) {
            this.commitRotation(yaw, pitch);
         } else {
            float newYaw = yaw + yawDelta;
            float newPitch = this.clampPitch(pitch + pitchDelta);
            AimInterop.applyRotation(mc, newYaw, newPitch);
            this.commitRotation(mc.player.getYaw(), this.clampPitch(mc.player.getPitch()));
         }
      }
   }

   /** Not referenced in this build. Orchard method1603: clamp a point into an entity's box. */
   private Vec3d unusedClampToEntityBox(Vec3d pos, LivingEntity entity) {
      Box box = entity.getBoundingBox();
      return new Vec3d(
         MathHelper.clamp(pos.x, box.minX, box.maxX), MathHelper.clamp(pos.y, box.minY, box.maxY), MathHelper.clamp(pos.z, box.minZ, box.maxZ)
      );
   }
}
