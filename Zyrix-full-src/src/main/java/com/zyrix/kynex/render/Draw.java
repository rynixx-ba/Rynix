package com.zyrix.kynex.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.zyrix.kynex.render.font.Font;
import com.zyrix.kynex.render.font.Fonts;
import com.zyrix.kynex.render.state.GradientBatch;
import com.zyrix.kynex.render.state.GrainGraph;
import com.zyrix.kynex.render.state.PrismLattice;
import com.zyrix.kynex.render.state.SpanPool;
import com.zyrix.kynex.render.state.SplineStore;
import com.zyrix.kynex.render.state.Submit;
import com.zyrix.kynex.render.state.TextState;
import com.zyrix.kynex.util.Colors;
import com.zyrix.client.utils.IconsPngType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

/**
 * Kynex render.Draw port: every primitive of the Kynex GUI (rects, gradients,
 * icon glyphs, faded textures, the brand logo). Icons resolve to the Kynex
 * adin codepoints when the atlas ships them, else the ported MSDF icon atlas.
 */
public final class Draw {
   public static final int TOP_LEFT = 1;
   public static final int TOP_RIGHT = 2;
   public static final int BOTTOM_RIGHT = 4;
   public static final int BOTTOM_LEFT = 8;
   public static final int ALL_CORNERS = 15;
   public static final int TILED = 32;

   private Draw() {
   }

   public static void rect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
      rect(context, x, y, width, height, radius, color, ALL_CORNERS, PrismLattice.sparseRing);
   }

   public static void rect(DrawContext context, int x, int y, int width, int height, int radius, int color, int corners) {
      rect(context, x, y, width, height, radius, color, corners, PrismLattice.sparseRing);
   }

   public static void rect(DrawContext context, float x, float y, float width, int height, int radius, int color) {
      if (!(width <= 0.0F) && height > 0) {
         context.getMatrices().pushMatrix();

         try {
            int quantised = (int)Math.ceil((double)width);
            context.getMatrices().translate(x, y).scale(width / (float)quantised, 1.0F);
            rect(context, 0, 0, quantised, height, radius, color);
         } finally {
            context.getMatrices().popMatrix();
         }
      }
   }

   public static void rect(DrawContext context, float x, float y, float width, float height, float radius, int color) {
      if (Float.isFinite(width) && Float.isFinite(height) && !(width <= 0.0F) && !(height <= 0.0F)) {
         int qw = Math.max(1, (int)Math.ceil((double)width));
         int qh = Math.max(1, (int)Math.ceil((double)height));
         context.getMatrices().pushMatrix();

         try {
            context.getMatrices().translate(x, y).scale(width / (float)qw, height / (float)qh);
            rect(context, 0, 0, qw, qh, Math.round(radius), color);
         } finally {
            context.getMatrices().popMatrix();
         }
      }
   }

   public static void gradient(DrawContext context, int x, int y, int width, int height, int radius, int topColor, int bottomColor) {
      rect(context, x, y, width, height, radius, topColor, bottomColor, ALL_CORNERS, PrismLattice.sparseRing);
   }

   /** Kynex bordered: an outer ring behind a fill. */
   public static void bordered(DrawContext context, float x, float y, float width, float height, float radius, int fill, int ring) {
      int r = Math.max(0, Math.round(radius));
      int h = Math.max(1, Math.round(height));
      rect(context, x - 1.0F, y - 1.0F, width + 2.0F, h + 2, r + 1, ring);
      rect(context, x, y, width, h, r, fill);
   }

   public static void hueBar(DrawContext context, int x, int y, int width, int height, int radius) {
      rect(context, x, y, width, height, radius, 0xFFFFFFFF, ALL_CORNERS, PrismLattice.outerCurve);
   }

   /** Vertical hue bar: the hue shader swept top (0) to bottom (1). */
   public static void hueBarVertical(DrawContext context, float x, float y, float width, float height, float radius) {
      if (width <= 0.0F || height <= 0.0F) {
         return;
      }

      context.getMatrices().pushMatrix();

      try {
         context.getMatrices().translate(x + width, y).rotate((float)(Math.PI * 0.5));
         rect(context, 0, 0, Math.max(1, Math.round(height)), Math.max(1, Math.round(width)), Math.max(0, Math.round(radius)), 0xFFFFFFFF, ALL_CORNERS, PrismLattice.outerCurve);
      } finally {
         context.getMatrices().popMatrix();
      }
   }

   public static void saturationValue(DrawContext context, int x, int y, int width, int height, int radius, int baseHue) {
      rect(context, x, y, width, height, radius, Colors.opaque(baseHue), ALL_CORNERS, PrismLattice.innerGrain);
   }

   /** Kynex stairs: one stepped glass stack row (SplineStore). */
   public static void stairs(DrawContext context, SplineStore.GradientBaker row, int color) {
      color = Opacity.apply(color);
      if (row.width() > 0 && row.height() > 0 && !Colors.transparent(color)) {
         Submit.submit(context, new SplineStore(new Matrix3x2f(context.getMatrices()), row, color));
      }
   }

   /** Kynex stairsSmooth: a stretched stepped row. */
   public static void stairsSmooth(DrawContext context, SplineStore.GradientBaker row, float x, float y, float height, int color) {
      if (!(height <= 0.0F) && Float.isFinite(height) && row.height() > 0) {
         context.getMatrices().pushMatrix();

         try {
            context.getMatrices().translate(x, y).scale(1.0F, height / (float)row.height());
            stairs(context, row, color);
         } finally {
            context.getMatrices().popMatrix();
         }
      }
   }

   /** Kynex Draw.icon(materialCodepoint): the vector icon glyph. */
   public static void icon(DrawContext context, int codepoint, float x, float y, float size, int color) {
      color = Opacity.apply(color);
      if (!(size <= 0.0F) && Float.isFinite(size) && !Colors.transparent(color)) {
         Font font = Fonts.MATERIAL_ICONS;
         Font.Glyph glyph = font.glyph(codepoint);
         Font.Bounds plane = glyph.planeBounds();
         if (plane != null && glyph.atlasBounds() != null) {
            float centerX = x + size * 0.5F;
            float centerY = y + size * 0.5F;
            float halfW = (plane.right() - plane.left()) * size * 0.5F;
            float halfH = (plane.bottom() - plane.top()) * size * 0.5F;
            Font.Bounds uv = font.uv(glyph);
            TextState.Glyphs glyphs = new TextState.Glyphs(1);
            glyphs.add(centerX - halfW, centerY - halfH, centerX + halfW, centerY + halfH, uv.left(), uv.top(), uv.right(), uv.bottom(), color);
            Submit.submit(context, TextState.icon(context, font.texture(), glyphs, 0));
         }
      }
   }

   /** Kynex Draw.icon(StencilTable, 3 colors): the layered category icon. */
   public static void icon(DrawContext context, StencilTable icon, float x, float y, float size, int color, int activeColor, int dimColor) {
      icon(context, icon, x, y, size, color, activeColor, dimColor, 0);
   }

   /**
    * The 3 stacked adin atlas layers (exactly like adin-0.1's iconLayers):
    * codepoints kynexCodepoint(), +1, +2 with color / activeColor / dimColor.
    * Port-only icons missing from the adin-0.1 atlas (USER, MACROS, STAR, ...)
    * fall back to their white category PNG, tinted with the hero color.
    */
   public static void icon(DrawContext context, StencilTable icon, float x, float y, float size, int color, int activeColor, int dimColor, int backdrop) {
      Font font = atlas(size, Fonts.ADIN_ICONS_SMALL, Fonts.ADIN_ICONS);
      int first = icon.kynexCodepoint();
      if (!font.has(first)) {
         IconsPngType png = icon.pngIcon();
         if (png != null) {
            context.drawTexture(
               RenderPipelines.GUI_TEXTURED,
               png.getIdentifier(),
               Math.round(x),
               Math.round(y),
               0.0F,
               0.0F,
               Math.round(size),
               Math.round(size),
               Math.round(size),
               Math.round(size),
               Opacity.apply(Colors.lerp(color, activeColor, 0.6F)));
         }

         return;
      }

      TextState.Glyphs glyphs = new TextState.Glyphs(3);
      layer(glyphs, font, first, x, y, size, color);
      layer(glyphs, font, first + 1, x, y, size, activeColor);
      layer(glyphs, font, first + 2, x, y, size, dimColor);
      if (!glyphs.isEmpty()) {
         Submit.submit(context, TextState.icon(context, font.texture(), glyphs, backdrop));
      }
   }

   /** adin-0.1 Draw.atlas: pick the small atlas when drawn small on screen. */
   private static Font atlas(float size, Font small, Font large) {
      return size * (float)MinecraftClient.getInstance().getWindow().getScaleFactor() <= 40.0F ? small : large;
   }

   private static void layer(TextState.Glyphs glyphs, Font font, int codepoint, float x, float y, float size, int color) {
      color = Opacity.apply(color);
      if (!Colors.transparent(color)) {
         Font.Glyph glyph = font.glyph(codepoint);
         Font.Bounds plane = glyph.planeBounds();
         Font.Bounds uv = font.uv(glyph);
         if (plane != null && uv != null) {
            glyphs.add(x + plane.left() * size, y + plane.top() * size, x + plane.right() * size, y + plane.bottom() * size, uv.left(), uv.top(), uv.right(), uv.bottom(), color);
         }
      }
   }

   /** Kynex fadedTexture: a textured span with a horizontal fade. */
   public static void fadedTexture(DrawContext context, Identifier texture, float x, float y, float width, float height, float u0, float fade) {
      int color = Opacity.apply(-1);
      if (!(width <= 0.0F) && !(height <= 0.0F) && !Colors.transparent(color)) {
         Matrix3x2f pose = new Matrix3x2f(context.getMatrices()).translate(x, y).scale(width, height);
         Submit.submit(context, new SpanPool(pose, TextState.texture(texture), u0, fade, color, Scissor.current()));
      }
   }

   /**
    * Kynex Draw.logo: the brand badge — a rounded accent mark with the
    * centered "Z" (the Kynex brand wordmark atlas is assets.bin-locked).
    */
   public static void logo(DrawContext context, float x, float y, float size, int color) {
      logo(context, x, y, size, color, Colors.withAlpha(color, 0.55F), Colors.withAlpha(color, 0.30F));
   }

   public static void logo(DrawContext context, float x, float y, float size, int accent, int highlight, int dim) {
      if (!(size <= 0.0F) && Float.isFinite(size)) {
         rect(context, x, y, size, size, size * 0.32F, accent);
         Text.drawCenteredX(context, "Z", x + size * 0.5F, y + size * 0.5F, size * 0.62F, 0xFFFFFFFF);
      }
   }

   private static void rect(DrawContext context, int x, int y, int width, int height, int radius, int color, int corners, RenderPipeline pipeline) {
      rect(context, x, y, width, height, radius, color, color, corners, pipeline);
   }

   private static void rect(DrawContext context, int x, int y, int width, int height, int radius, int topColor, int bottomColor, int corners, RenderPipeline pipeline) {
      topColor = Opacity.apply(topColor);
      bottomColor = Opacity.apply(bottomColor);
      if (width > 0 && height > 0 && (!Colors.transparent(topColor) || !Colors.transparent(bottomColor))) {
         if (width <= 32767 && height <= 32767) {
            int maxRadius = (corners & TILED) != 0 ? Math.max(width, height) : Math.min(width, height) / 2;
            Submit.submit(context, new GrainGraph(new Matrix3x2f(context.getMatrices()), x, y, width, height, Math.clamp(radius, 0, maxRadius), corners, topColor, bottomColor, pipeline));
         } else {
            throw new IllegalArgumentException("Rect too large");
         }
      }
   }
}
