package com.zyrix.kynex.render;

import net.minecraft.client.gui.DrawContext;

/** Kynex render.GradientTable port: pose helpers (translate / zoom / rotate / entrance). */
public final class GradientTable {
   private GradientTable() {
   }

   public static void translate(DrawContext context, float x, float y, Runnable body) {
      context.getMatrices().pushMatrix();

      try {
         context.getMatrices().translate(x, y);
         body.run();
      } finally {
         context.getMatrices().popMatrix();
      }
   }

   public static void scaleAbout(DrawContext context, float x, float y, float scale, Runnable body) {
      context.getMatrices().pushMatrix();

      try {
         context.getMatrices().translate(x, y).scale(scale, scale).translate(-x, -y);
         body.run();
      } finally {
         context.getMatrices().popMatrix();
      }
   }

   public static void rotateAbout(DrawContext context, float x, float y, float angle, Runnable body) {
      context.getMatrices().pushMatrix();

      try {
         context.getMatrices().rotateAbout(angle, x, y);
         body.run();
      } finally {
         context.getMatrices().popMatrix();
      }
   }

   /** Kynex scaleGlyph: entrance zoom (0 -> 1) around (x, y). */
   public static void entrance(DrawContext context, float x, float y, float progress, float maxScale, Runnable body) {
      zoom(context, x, y, progress, maxScale, 0.0F, 0.0F, body);
   }

   /** Kynex shiftTexel: entrance zoom + slide. */
   public static void zoom(DrawContext context, float x, float y, float progress, float maxScale, float slideX, float slideY, Runnable body) {
      float scale = maxScale + (1.0F - maxScale) * progress;
      float clamped = Math.clamp(progress, 0.0F, 1.0F);
      float slide = 1.0F - clamped;
      translate(context, slideX * slide, slideY * slide, () -> scaleAbout(context, x, y, scale, () -> Opacity.with(clamped, body)));
   }
}
