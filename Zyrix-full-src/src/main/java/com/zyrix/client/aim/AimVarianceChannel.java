package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Per-axis random variance envelope: a sequence of random values in [min, max], each held for a
 * random duration, smoothly blended between steps. The engine keeps three channels (yaw, pitch,
 * target blend) and reads the blended value every frame.
 *
 * <p>Deobf of Orchard UnidentifiedClass0430. Fields are package-private because
 * {@link AimEngine} drives the envelope directly.</p>
 */
@Environment(EnvType.CLIENT)
final class AimVarianceChannel {
   /** Seconds spent inside the current step. */
   float elapsed;
   /** Duration of the current step. */
   float currentDuration;
   /** Value at the end of the previous step. */
   float previousValue;
   /** Entity id the envelope belongs to (-1 = none). */
   int entityId;
   /** Index of the current step (feeds the hash rng). */
   int stepIndex;
   /** Current blended value. */
   float currentValue = 1.0F;
   /** Value at the end of the current step. */
   float nextValue;

   AimVarianceChannel() {
      this.previousValue = 1.0F;
      this.nextValue = 1.0F;
      this.entityId = -1;
   }

   void reset() {
      this.currentValue = 1.0F;
      this.previousValue = 1.0F;
      this.nextValue = 1.0F;
      this.elapsed = 0.0F;
      this.currentDuration = 0.0F;
      this.entityId = -1;
      this.stepIndex = 0;
   }
}
