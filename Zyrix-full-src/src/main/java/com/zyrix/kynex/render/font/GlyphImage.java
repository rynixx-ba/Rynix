package com.zyrix.kynex.render.font;

import com.zyrix.kynex.util.Colors;
import java.io.InputStream;
import net.minecraft.client.texture.NativeImage;

/**
 * Kynex render.font.GlyphImage port: CPU-side MSDF rasterizer used to bake
 * glyph images (brand logo) into a NativeImage.
 */
public final class GlyphImage {
   private GlyphImage() {
   }

   public static NativeImage atlas(String path) {
      try (InputStream stream = GlyphImage.class.getResourceAsStream(path)) {
         if (stream == null) {
            throw new IllegalStateException("Missing atlas: " + path);
         } else {
            return NativeImage.read(stream);
         }
      } catch (Exception exception) {
         throw new IllegalStateException("Cannot load atlas: " + path, exception);
      }
   }

   public static float width(Font font, String text, float emPx) {
      float total = 0.0F;
      int previous = 0;

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         total += (font.glyph(c).advance() + font.kerning(previous, c)) * emPx;
         previous = c;
      }

      return total;
   }

   public static void draw(
      NativeImage target, Font font, NativeImage atlas, Font.Glyph glyph, float penX, float baselineY, float emPx, int color, float alphaMul, float glyphScale, Mask mask
   ) {
      Font.Bounds plane = glyph.planeBounds();
      Font.Bounds area = glyph.atlasBounds();
      if (plane != null && area != null && !(alphaMul <= 0.0F)) {
         float pxPerEm = (area.right() - area.left()) / (plane.right() - plane.left());
         float rangePx = font.distanceRange() / pxPerEm * emPx * glyphScale;
         int x0 = Math.max(0, (int)Math.floor((double)(penX + plane.left() * emPx)));
         int x1 = Math.min(target.getWidth(), (int)Math.ceil((double)(penX + plane.right() * emPx)));
         int y0 = Math.max(0, (int)Math.floor((double)(baselineY + plane.top() * emPx)));
         int y1 = Math.min(target.getHeight(), (int)Math.ceil((double)(baselineY + plane.bottom() * emPx)));

         for (int py = y0; py < y1; py++) {
            for (int px = x0; px < x1; px++) {
               float planeX = ((float)px + 0.5F - penX) / emPx;
               float planeY = ((float)py + 0.5F - baselineY) / emPx;
               float coverage = mask == null ? 1.0F : mask.at(planeX, planeY);
               if (coverage > 0.0F) {
                  float gx = 0.5F + (planeX - 0.5F) / glyphScale;
                  float gy = 0.5F + (planeY - 0.5F) / glyphScale;
                  if (!(gx < plane.left()) && !(gx > plane.right()) && !(gy < plane.top()) && !(gy > plane.bottom())) {
                     float u = area.left() + (gx - plane.left()) / (plane.right() - plane.left()) * (area.right() - area.left());
                     float v = area.top() + (gy - plane.top()) / (plane.bottom() - plane.top()) * (area.bottom() - area.top());
                     float distance = (distanceAt(atlas, u, v) - 0.5F) * rangePx;
                     float alpha = Math.clamp(distance + 0.5F, 0.0F, 1.0F) * coverage * alphaMul;
                     if (alpha > 0.0F) {
                        target.setColorArgb(px, py, Colors.lerp(target.getColorArgb(px, py), color, alpha));
                     }
                  }
               }
            }
         }
      }
   }

   private static float distanceAt(NativeImage atlas, float x, float y) {
      int x0 = Math.clamp((int)Math.floor((double)(x - 0.5F)), 0, atlas.getWidth() - 2);
      int y0 = Math.clamp((int)Math.floor((double)(y - 0.5F)), 0, atlas.getHeight() - 2);
      float fx = Math.clamp(x - 0.5F - (float)x0, 0.0F, 1.0F);
      float fy = Math.clamp(y - 0.5F - (float)y0, 0.0F, 1.0F);
      float m00 = median(atlas.getColorArgb(x0, y0));
      float m10 = median(atlas.getColorArgb(x0 + 1, y0));
      float m01 = median(atlas.getColorArgb(x0, y0 + 1));
      float m11 = median(atlas.getColorArgb(x0 + 1, y0 + 1));
      return (m00 * (1.0F - fx) + m10 * fx) * (1.0F - fy) + (m01 * (1.0F - fx) + m11 * fx) * fy;
   }

   private static float median(int pixel) {
      float r = (float)(pixel >> 16 & 255) / 255.0F;
      float g = (float)(pixel >> 8 & 255) / 255.0F;
      float b = (float)(pixel & 255) / 255.0F;
      return Math.max(Math.min(r, g), Math.min(Math.max(r, g), b));
   }

   @FunctionalInterface
   public interface Mask {
      float at(float x, float y);
   }
}
