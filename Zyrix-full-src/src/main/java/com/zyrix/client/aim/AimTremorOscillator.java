package com.zyrix.client.aim;

import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;

/**
 * Two independent low-frequency noise oscillators (yaw + pitch) used for hand tremor: each
 * oscillator walks through random target values and eases between them with smoothstep, then
 * the pair is scaled by aim speed and tremor strength.
 *
 * <p>Deobf of Orchard UnidentifiedClass0571 (renamed, 1:1).</p>
 */
@Environment(EnvType.CLIENT)
final class AimTremorOscillator {
   /** Yaw oscillator: phase inside the current step, 0..1. */
   private float yawPhase;
   /** Yaw oscillator: value blended from (previous step's target). */
   private float yawPrevious;
   /** Yaw oscillator: target of the current step. */
   private float yawNext;
   /** Yaw oscillator: steps per second. */
   private float yawFrequency = 2.7F;
   /** Pitch oscillator: phase inside the current step, 0..1. */
   private float pitchPhase;
   private long lastReseedNanos;
   /** Pitch oscillator: value blended from. */
   private float pitchPrevious;
   /** Pitch oscillator: target of the current step. */
   private float pitchNext;
   /** Pitch oscillator: steps per second. */
   private float pitchFrequency;

   AimTremorOscillator() {
      this.pitchFrequency = 4.5F;
      this.reseed(System.nanoTime());
   }

   void reseed() {
      this.reseed(System.nanoTime());
   }

   /** Reroll every oscillator parameter (called on target change / settle). */
   private void reseed(long now) {
      this.lastReseedNanos = now;
      ThreadLocalRandom random = ThreadLocalRandom.current();
      this.yawPhase = random.nextFloat();
      this.yawPrevious = random.nextFloat() * 2.0F - 1.0F;
      this.yawNext = random.nextFloat() * 2.0F - 1.0F;
      this.pitchPhase = random.nextFloat();
      this.pitchPrevious = random.nextFloat() * 2.0F - 1.0F;
      this.pitchNext = random.nextFloat() * 2.0F - 1.0F;
      this.yawFrequency = 2.2F + random.nextFloat() * 1.6F;
      this.pitchFrequency = 3.5F + random.nextFloat() * 2.5F;
   }

   /**
    * Advance both oscillators by {@code deltaSeconds} and return the tremor offsets
    * (yaw, pitch), scaled by {@code speedScale} and {@code amplitude}.
    *
    * @param deltaSeconds frame time, clamped to 0..0.1
    * @param speedScale   current aim speed magnitude (aim velocity * 20)
    * @param amplitude    tremor amplitude in degrees
    * @param pitchRatio   0..1 share applied to the pitch axis
    */
   float[] nextTremor(float deltaSeconds, float speedScale, float amplitude, float pitchRatio) {
      float dt = Math.max(0.0F, Math.min(deltaSeconds, 0.1F));

      for (this.yawPhase = this.yawPhase + dt * this.yawFrequency; this.yawPhase >= 1.0F; this.yawNext = ThreadLocalRandom.current().nextFloat() * 2.0F - 1.0F) {
         this.yawPhase--;
         this.yawPrevious = this.yawNext;
      }

      for (this.pitchPhase = this.pitchPhase + dt * this.pitchFrequency; this.pitchPhase >= 1.0F; this.pitchNext = ThreadLocalRandom.current().nextFloat() * 2.0F - 1.0F) {
         this.pitchPhase--;
         this.pitchPrevious = this.pitchNext;
      }

      float yawT = this.yawPhase;
      float yawBlend = yawT * yawT * (3.0F - 2.0F * yawT);
      float yawNoise = MathHelper.lerp(yawBlend, this.yawPrevious, this.yawNext);
      float pitchT = this.pitchPhase;
      float pitchBlend = pitchT * pitchT * (3.0F - 2.0F * pitchT);
      float pitchNoise = MathHelper.lerp(pitchBlend, this.pitchPrevious, this.pitchNext);
      float speedFactor = MathHelper.clamp(speedScale / 120.0F, 0.0F, 1.0F);
      float strength = 0.06F + 0.94F * speedFactor * speedFactor;
      float yawAmplitude = amplitude * strength;
      float pitchAmplitude = amplitude * MathHelper.clamp(pitchRatio, 0.0F, 1.0F) * strength;
      return new float[]{yawNoise * yawAmplitude, pitchNoise * pitchAmplitude};
   }

   /** Same as {@link #nextTremor} with a fixed 0.65 pitch ratio. */
   float[] nextTremorDefaultPitch(float deltaSeconds, float speedScale, float amplitude) {
      return this.nextTremor(deltaSeconds, speedScale, amplitude, 0.65F);
   }
}
