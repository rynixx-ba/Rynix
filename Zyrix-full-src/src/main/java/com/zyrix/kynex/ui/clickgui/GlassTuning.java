package com.zyrix.kynex.ui.clickgui;

/** The Theme page's "Glass Tuning" values shared by the ClickGUI glass surfaces. */
public final class GlassTuning {
   /** Glass opacity of the window, module cards and the settings panel (0.5 .. 1.0). */
   public static float opacity = 0.68F;
   /** Border / rim strength of those surfaces (0.0 .. 1.0); also scales the Liquid Glass rim light. */
   public static float rim = 1.0F;
   /** Upper bound of the Liquid Glass "Refract" slider (bezel lensing strength). */
   public static final float MAX_REFRACTION = 1.5F;
   /** Liquid Glass refraction strength: 0 = flat glass, 1.0 = default lensing, 1.5 = heavy water-glass. */
   private static float refraction = 1.0F;

   private GlassTuning() {
   }

   public static float refraction() {
      return refraction;
   }

   public static void setRefraction(float value) {
      refraction = Math.clamp(value, 0.0F, MAX_REFRACTION);
   }
}
