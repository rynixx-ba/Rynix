package com.zyrix.kynex.render.state;

import com.zyrix.kynex.util.Maths;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import com.zyrix.kynex.render.Rect;

/** Kynex render.state.TintState port: SDF shape packing (x8 quantisation). */
final class TintState {
   static final float AA_PADDING = 1.0F;
   private static final float QUANTISE = 8.0F;

   private TintState() {
   }

   static ScreenRect bounds(Rect rect, Matrix3x2fc pose) {
      Rect expanded = rect.expand(1.0F);
      return new ScreenRect(
         (int)Math.floor((double)expanded.minX()),
         (int)Math.floor((double)expanded.minY()),
         (int)Math.ceil((double)expanded.width()) + 1,
         (int)Math.ceil((double)expanded.height()) + 1).transform(pose);
   }

   static void fill(VertexConsumer consumer, Matrix3x2fc pose, Rect rect, int color) {
      shape(consumer, pose, rect.minX(), rect.minY(), rect.width(), rect.height(), 0.0F, color);
   }

   static void band(VertexConsumer consumer, Matrix3x2fc pose, Rect rect, float stroke, int color) {
      Rect expanded = rect.expand(stroke * 0.5F);
      shape(consumer, pose, expanded.minX(), expanded.minY(), expanded.width(), expanded.height(), stroke, color);
   }

   /** Kynex probeAtlas: the 8 corner segments of a corner-marked outline. */
   static void corners(VertexConsumer consumer, Matrix3x2fc pose, Rect rect, float stroke, float cornerFraction, int color) {
      Rect expanded = rect.expand(stroke * 0.5F);
      float corner = Math.min(cornerFraction, Math.min(expanded.width(), expanded.height()) * 0.5F);
      float x0 = expanded.minX();
      float y0 = expanded.minY();
      float x1 = expanded.maxX();
      float y1 = expanded.maxY();
      shape(consumer, pose, x0, y0, corner, stroke, 0.0F, color);
      shape(consumer, pose, x0, y0, stroke, corner, 0.0F, color);
      shape(consumer, pose, x1 - corner, y0, corner, stroke, 0.0F, color);
      shape(consumer, pose, x1 - stroke, y0, stroke, corner, 0.0F, color);
      shape(consumer, pose, x0, y1 - stroke, corner, stroke, 0.0F, color);
      shape(consumer, pose, x0, y1 - corner, stroke, corner, 0.0F, color);
      shape(consumer, pose, x1 - corner, y1 - stroke, corner, stroke, 0.0F, color);
      shape(consumer, pose, x1 - stroke, y1 - corner, stroke, corner, 0.0F, color);
   }

   static void line(VertexConsumer consumer, Matrix3x2fc pose, float x0, float y0, float x1, float y1, float width, int color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float length = Maths.length(dx, dy);
      if (!Maths.nearlyZero(length)) {
         Matrix3x2f rotated = new Matrix3x2f(pose).translate(x0, y0).rotate((float)Math.atan2((double)dy, (double)dx));
         shape(consumer, rotated, 0.0F, -width * 0.5F, length, width, 0.0F, color);
      }
   }

   private static void shape(VertexConsumer consumer, Matrix3x2fc pose, float x, float y, float width, float height, float radius, int color) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         int qw = quantise(width);
         int qh = quantise(height);
         int qr = quantise(radius);
         vertex(consumer, pose, x, y, -1.0F, -1.0F, qw, qh, qr, color);
         vertex(consumer, pose, x, y, -1.0F, height + 1.0F, qw, qh, qr, color);
         vertex(consumer, pose, x, y, width + 1.0F, height + 1.0F, qw, qh, qr, color);
         vertex(consumer, pose, x, y, width + 1.0F, -1.0F, qw, qh, qr, color);
      }
   }

   private static void vertex(VertexConsumer consumer, Matrix3x2fc pose, float x, float y, float uvx, float uvy, int qw, int qh, int qr, int color) {
      consumer.vertex(pose, x + uvx, y + uvy).color(color).texture(uvx, uvy).overlay(qr, 0).light(qw, qh);
   }

   private static int quantise(float value) {
      return Math.clamp(Math.round(value * QUANTISE), 0, 32767);
   }
}
