package com.zyrix.kynex.ui;

/** Kynex ui.UiScale port. */
public enum UiScale {
   PERCENT_100(1.0F),
   PERCENT_125(1.25F),
   PERCENT_150(1.5F),
   PERCENT_200(2.0F);

   public static final UiScale[] ALL = values();
   private static UiScale current = PERCENT_100;
   private final float factor;

   UiScale(float factor) {
      this.factor = factor;
   }

   public String displayName() {
      return "" + Math.round(this.factor * 100.0F);
   }

   public static UiScale current() {
      return current;
   }

   public static void set(UiScale scale) {
      current = scale;
   }

   public float factor() {
      return this.factor;
   }
}
