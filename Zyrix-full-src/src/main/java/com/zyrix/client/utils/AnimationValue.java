package com.zyrix.client.utils;

/**
 * Ported from Kynex's HaloStore animation primitive: a single animated float
 * with asymmetric rise/fall durations, mid-flight retargeting and selectable
 * easing curves, driven by {@link System#nanoTime()} so it is frame-rate
 * independent.
 *
 * <p>Call {@link #setTarget(float)} every frame with the desired end value; it
 * only restarts the animation when the target actually changes, so widgets can
 * feed it their hover state unconditionally. Then call {@link #update()} once
 * per frame to advance and read the eased value.
 */
public final class AnimationValue {
   /** Easing curves used by {@link AnimationValue}, mirroring Kynex's HaloStore.MipClock. */
   public enum Easing {
      LINEAR {
         @Override
         public float apply(float t) {
            return t;
         }
      },
      SMOOTHSTEP {
         @Override
         public float apply(float t) {
            return t * t * (3.0F - 2.0F * t);
         }
      },
      EASE_OUT_CUBIC {
         @Override
         public float apply(float t) {
            float inv = 1.0F - t;
            return 1.0F - inv * inv * inv;
         }
      },
      EASE_OUT_EXPO {
         @Override
         public float apply(float t) {
            return t >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0D, -10.0D * t);
         }
      },
      EASE_OUT_BACK {
         @Override
         public float apply(float t) {
            float c = 1.70158F;
            float p = t - 1.0F;
            return 1.0F + (c + 1.0F) * p * p * p + c * p * p;
         }
      },
      EASE_IN_CUBIC {
         @Override
         public float apply(float t) {
            return t * t * t;
         }
      };

      public abstract float apply(float t);
   }

   private float value;
   private float from;
   private float to;
   private long startTime;
   private float riseMillis = 120.0F;
   private float fallMillis = 220.0F;
   private Easing riseEase = Easing.EASE_OUT_EXPO;
   private Easing fallEase = Easing.EASE_OUT_CUBIC;

   public AnimationValue(float initial) {
      this.value = initial;
      this.from = initial;
      this.to = initial;
      this.startTime = System.nanoTime();
   }

   public void setDurations(float riseMillis, float fallMillis) {
      this.riseMillis = Math.max(0.0F, riseMillis);
      this.fallMillis = Math.max(0.0F, fallMillis);
   }

   public void setEasing(Easing riseEase, Easing fallEase) {
      this.riseEase = riseEase;
      this.fallEase = fallEase;
   }

   public float getTarget() {
      return this.to;
   }

   public boolean isSettled() {
      return this.value == this.to;
   }

   /**
    * Retargets the animation, restarting it from the current value when the
    * target changes (mid-flight retargeting). Setting the same target again is
    * a no-op so per-frame calls never restart a running animation.
    */
   public void setTarget(float target) {
      if (target != this.to) {
         this.from = this.value;
         this.to = target;
         this.startTime = System.nanoTime();
      }
   }

   public float update() {
      float duration = this.to > this.from ? this.riseMillis : this.fallMillis;
      if (duration <= 0.0F) {
         this.value = this.to;
         return this.value;
      }

      float t = (float)(System.nanoTime() - this.startTime) / 1000000.0F / duration;
      if (t >= 1.0F) {
         this.value = this.to;
         return this.value;
      } else {
         Easing easing = this.to > this.from ? this.riseEase : this.fallEase;
         this.value = this.from + (this.to - this.from) * easing.apply(t);
         return this.value;
      }
   }
}
