package com.zyrix.kynex.hud;

import com.zyrix.kynex.render.Text;
import net.minecraft.client.gui.DrawContext;

/** Small math/text helpers shared by the ported Kynex HUD elements. */
public final class KynexHudMath {
   private KynexHudMath() {
   }

   public static float smooth(float from, float to, float speed, float dt) {
      return from + (to - from) * (1.0F - (float)Math.exp(-speed * dt));
   }

   public static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   public static float easeOutCubic(float t) {
      float f = 1.0F - clamp01(t);
      return 1.0F - f * f * f;
   }

   public static float easeOutBack(float t) {
      float x = clamp01(t);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float p = x - 1.0F;
      return 1.0F + c3 * p * p * p + c1 * p * p;
   }

   public static int lerpColor(int from, int to, float t) {
      t = clamp01(t);
      int result = 0;

      for (int shift = 0; shift <= 24; shift += 8) {
         int a = from >>> shift & 0xFF;
         int b = to >>> shift & 0xFF;
         result |= Math.round((float)a + (float)(b - a) * t) << shift;
      }

      return result;
   }

   /**
    * Zyrix's Text.drawCentered only centres vertically - its x parameter is the
    * LEFT edge of the run. These helpers convert from the alignment the caller
    * actually wants so text never drifts right by half its width.
    */
   public static void textLeft(DrawContext context, String text, float leftX, float centerY, float size, int color) {
      Text.drawCentered(context, text, leftX, centerY, size, color);
   }

   public static void textRight(DrawContext context, String text, float rightX, float centerY, float size, int color) {
      Text.drawCentered(context, text, rightX - Text.width(text, size), centerY, size, color);
   }

   public static void textCenter(DrawContext context, String text, float centerX, float centerY, float size, int color) {
      Text.drawCentered(context, text, centerX - Text.width(text, size) * 0.5F, centerY, size, color);
   }
}
