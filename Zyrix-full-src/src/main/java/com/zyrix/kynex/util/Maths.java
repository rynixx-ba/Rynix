package com.zyrix.kynex.util;

/** Kynex util.Maths port (2D subset used by the render engine). */
public final class Maths {
   private Maths() {
   }

   public static float length(float x, float y) {
      return (float)Math.sqrt((double)(x * x + y * y));
   }

   public static float length(float x, float y, float z) {
      return (float)Math.sqrt((double)(x * x + y * y + z * z));
   }

   public static boolean nearlyZero(float value) {
      return Math.abs(value) < 1.0E-6F;
   }

   public static float min(float first, float... rest) {
      float result = first;

      for (float value : rest) {
         result = Math.min(result, value);
      }

      return result;
   }

   public static float max(float first, float... rest) {
      float result = first;

      for (float value : rest) {
         result = Math.max(result, value);
      }

      return result;
   }

   public static float random(float low, float high) {
      return high > low ? java.util.concurrent.ThreadLocalRandom.current().nextFloat(low, high) : low;
   }
}
