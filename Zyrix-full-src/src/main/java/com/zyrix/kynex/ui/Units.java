package com.zyrix.kynex.ui;

/** Kynex ui.Units port (display unit formatting). */
public enum Units {
   METRIC {
      public String distance(int blocks) {
         return "" + blocks;
      }
   },
   IMPERIAL {
      public String distance(int blocks) {
         return "" + Math.round((float)blocks * 3.28084F);
      }
   };

   public static final Units[] ALL = values();
   private static Units current = METRIC;
   private static final float FEET_PER_BLOCK = 3.28084F;

   public abstract String distance(int blocks);

   public String displayName() {
      return this == METRIC ? "Metric" : "Imperial";
   }

   public static Units current() {
      return current;
   }

   public static void set(Units units) {
      current = units;
   }
}
