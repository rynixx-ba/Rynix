package com.zyrix.client.utils;

/** Pure motion math for the module settings gear; no Minecraft types so it can be checked on a plain JVM. */
public final class SettingsGearMotion {
   public static final float OPEN_ANGLE = 120.0F;
   public static final float SWAY_AMPLITUDE = 4.0F;
   public static final float HOVER_ANGLE = 18.0F;
   private static final long SWAY_PERIOD_NANOS = 3_000_000_000L;

   private SettingsGearMotion() {
   }

   public static double clamp01(double value) {
      return Double.isNaN(value) ? 0.0 : Math.max(0.0, Math.min(1.0, value));
   }

   public static double smooth(double value) {
      double v = clamp01(value);
      return v * v * (3.0 - 2.0 * v);
   }

   /** Rotation in degrees. Depends only on open progress, hover and a 3 s periodic sway, so it returns exactly to 0 when closed and idle. */
   public static float angleDegrees(double openProgress, double hover, long nanoTime) {
      double open = clamp01(openProgress);
      double phase = Math.floorMod(nanoTime, SWAY_PERIOD_NANOS) / (double)SWAY_PERIOD_NANOS;
      double sway = Math.sin(phase * Math.PI * 2.0) * SWAY_AMPLITUDE * smooth(open);
      return (float)(OPEN_ANGLE * open + sway + HOVER_ANGLE * clamp01(hover));
   }

   public static float scale(double hover, double press) {
      return (float)(1.0 + 0.07 * clamp01(hover) - 0.16 * clamp01(press));
   }
}
