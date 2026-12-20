package com.zyrix.kynex.ui;

/** Kynex ui.HaloStore port: time-based value animator with easing. */
public final class HaloStore {
   private final long durationUp;
   private final long durationDown;
   private final MipClock easeUp;
   private final MipClock easeDown;
   private long duration;
   private long delay;
   private MipClock ease;
   private float value;
   private float target;
   private long startTime;

   public HaloStore(float initial, int durationMillis) {
      this(initial, durationMillis, MipClock.EASE_OUT_CUBIC);
   }

   public HaloStore(float initial, int durationMillis, MipClock ease) {
      this(initial, durationMillis, durationMillis, ease, ease);
   }

   public HaloStore(float initial, int durationUpMillis, int durationDownMillis, MipClock easeUp, MipClock easeDown) {
      this.durationUp = (long)durationUpMillis * 1000000L;
      this.durationDown = (long)durationDownMillis * 1000000L;
      this.easeUp = easeUp;
      this.easeDown = easeDown;
      this.duration = this.durationUp;
      this.ease = easeUp;
      this.snap(initial);
   }

   /** Kynex emitQuad: jump to the value instantly. */
   public void snap(float value) {
      this.value = value;
      this.target = value;
      this.delay = 0L;
      this.startTime = System.nanoTime();
   }

   /** Kynex popMask: animate to the target. */
   public void to(float target) {
      this.to(target, 0);
   }

   /** Kynex emitEdge: animate to the target with a delay in millis. */
   public void to(float target, int delayMillis) {
      if (target != this.target) {
         this.value = this.current();
         this.target = target;
         boolean up = target > this.value;
         this.duration = up ? this.durationUp : this.durationDown;
         this.ease = up ? this.easeUp : this.easeDown;
         this.delay = (long)delayMillis * 1000000L;
         this.startTime = System.nanoTime();
      }
   }

   /** Kynex shiftGrain: 0..1 progress towards the target (0 at the start, 1 when settled). */
   public float progress() {
      return 1.0F - this.remaining();
   }

   /** The inverse of {@link #progress()}: 1 at the start of the animation, 0 when settled. */
   public float remaining() {
      float delta = Math.abs(this.target - this.value);
      return delta <= 0.0F ? 0.0F : Math.clamp(Math.abs(this.target - this.current()) / delta, 0.0F, 1.0F);
   }

   public float target() {
      return this.target;
   }

   /** Kynex foldHalo: the current animated value. */
   public float current() {
      long elapsed = System.nanoTime() - this.startTime - this.delay;
      if (elapsed <= 0L) {
         return this.value;
      } else {
         float progress = Math.clamp((float)elapsed / (float)this.duration, 0.0F, 1.0F);
         return progress >= 1.0F ? this.target : this.value + (this.target - this.value) * this.ease.apply(progress);
      }
   }

   @FunctionalInterface
   public interface MipClock {
      MipClock EASE_OUT_CUBIC = t -> 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
      MipClock SMOOTHSTEP = t -> t * t * (3.0F - 2.0F * t);
      MipClock EASE_OUT_BACK = t -> overshoot(t, 1.70158F);
      MipClock EASE_OUT_SETTLE = t -> overshoot(t, 1.3F);
      MipClock EASE_OUT_EXPO = t -> t >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0F, -10.0F * t);
      MipClock EASE_IN_CUBIC = t -> t * t * t;

      float apply(float t);

      default float at(float t) {
         return this.apply(Math.clamp(t, 0.0F, 1.0F));
      }

      default float over(float t, float start, float length) {
         return this.at((t - start) / length);
      }

      private static float overshoot(float t, float amount) {
         float x = t - 1.0F;
         return 1.0F + (amount + 1.0F) * x * x * x + amount * x * x;
      }
   }
}
