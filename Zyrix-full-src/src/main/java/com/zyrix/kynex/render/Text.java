package com.zyrix.kynex.render;

import com.zyrix.kynex.render.font.Font;
import com.zyrix.kynex.render.font.Fonts;
import com.zyrix.kynex.render.state.Submit;
import com.zyrix.kynex.render.state.TextState;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;

/** Kynex render.Text port: comfortaa-bold MSDF text (widths, wrap, fit, fade). */
public final class Text {
   private static final Font font = Fonts.COMFORTAA_BOLD;
   private static final int CACHE_SIZE = 64;
   private static final Map<Wrap, List<String>> wrapCache;
   private static final Font.Bounds capital = font.glyph(72).planeBounds();

   private Text() {
   }

   public static float width(String text, float size) {
      float width = 0.0F;
      int previous = -1;

      Font.Glyph glyph;
      for (int i = 0; i < text.length(); previous = glyph.unicode()) {
         int codepoint = text.codePointAt(i);
         i += Character.charCount(codepoint);
         glyph = font.glyph(codepoint);
         width += font.kerning(previous, glyph.unicode()) + glyph.advance();
      }

      return width * size;
   }

   public static float centeredBaseline(String text, float size, float centerY) {
      return centerY - (capital.top() + capital.bottom()) * size * 0.5F;
   }

   public static void draw(DrawContext context, String text, float x, float baselineY, float size, int color) {
      stitch(context, text, x, baselineY, size, color, null);
   }

   public static void drawCentered(DrawContext context, String text, float centerX, float centerY, float size, int color) {
      draw(context, text, centerX, centeredBaseline(text, size, centerY), size, color);
   }

   public static void drawCenteredX(DrawContext context, String text, float centerX, float y, float size, int color) {
      drawCentered(context, text, centerX - width(text, size) / 2.0F, y, size, color);
   }

   public static String fit(String text, float maxWidth, float size) {
      if (width(text, size) <= maxWidth) {
         return text;
      } else {
         float limit = maxWidth / size - width("...", 1.0F);
         float consumed = 0.0F;
         int previous = -1;
         int cut = 0;

         for (int i = 0; i < text.length(); cut = i) {
            int codepoint = text.codePointAt(i);
            Font.Glyph glyph = font.glyph(codepoint);
            consumed += font.kerning(previous, glyph.unicode()) + glyph.advance();
            if (consumed > limit) {
               break;
            }

            previous = glyph.unicode();
            i += Character.charCount(codepoint);
         }

         return text.substring(0, cut) + "...";
      }
   }

   public static List<String> wrap(String text, float maxWidth, float size, int maxLines) {
      return wrapCache.computeIfAbsent(new Wrap(text, maxWidth, size, maxLines), key -> List.copyOf(wrapLines(key.text(), key.width(), key.size(), key.maxLines())));
   }

   private static List<String> wrapLines(String text, float maxWidth, float size, int maxLines) {
      List<String> lines = new ArrayList<>();
      StringBuilder current = new StringBuilder();

      for (String word : text.split(" ")) {
         String candidate = current.isEmpty() ? word : current + word;
         if (!current.isEmpty() && !(width(candidate, size) <= maxWidth)) {
            lines.add(current.toString());
            current.setLength(0);
            current.append(word);
            if (lines.size() == maxLines - 1) {
               break;
            }
         } else {
            current.setLength(0);
            current.append(candidate);
         }
      }

      if (lines.size() == maxLines - 1) {
         String rest = text.substring(Math.min(text.length(), String.join(" ", lines).length() + 1));
         lines.add(fit(rest, maxWidth, size));
      } else if (!current.isEmpty()) {
         lines.add(current.toString());
      }

      return lines;
   }

   /** Kynex drawFaded: horizontal alpha fade across the string. */
   public static void drawFaded(DrawContext context, String text, float x, float y, float size, int color, float fadeStart, float fadeEnd) {
      float span = fadeEnd - fadeStart;
      if (span == 0.0F) {
         span = 0.001F;
      }

      final float length = span;
      stitch(context, text, x, y, size, color, position -> Colors.withAlpha(color, Math.clamp((position - fadeStart) / length, 0.0F, 1.0F)));
   }

   /** Kynex draw(spans): mixed-color text in one batch. */
   public static void draw(DrawContext context, List<Span> spans, float x, float y, float size) {
      if (Float.isFinite(size) && !(size <= 0.0F)) {
         TextState.Glyphs glyphs = new TextState.Glyphs(spans.stream().mapToInt(span -> span.text().length()).sum());
         float penX = x;
         int previous = -1;

         for (Span span : spans) {
            penX = layout(glyphs, span.text(), span.color(), penX, previous, y, size, null);
            if (!span.text().isEmpty()) {
               previous = font.glyph(span.text().codePointBefore(span.text().length())).unicode();
            }
         }

         submit(context, glyphs);
      }
   }

   private static void stitch(DrawContext context, String text, float x, float baselineY, float size, int color, ColorAt gradient) {
      if (Float.isFinite(size) && !(size <= 0.0F)) {
         TextState.Glyphs glyphs = new TextState.Glyphs(text.length());
         layout(glyphs, text, color, x, -1, baselineY, size, gradient);
         submit(context, glyphs);
      }
   }

   private static float layout(TextState.Glyphs glyphs, String text, int color, float x, int previous, float baselineY, float size, ColorAt gradient) {
      int applied = Opacity.apply(color);

      Font.Glyph glyph;
      for (int i = 0; i < text.length(); previous = glyph.unicode()) {
         int codepoint = text.codePointAt(i);
         i += Character.charCount(codepoint);
         glyph = font.glyph(codepoint);
         x += font.kerning(previous, glyph.unicode()) * size;
         Font.Bounds plane = glyph.planeBounds();
         if (plane != null && glyph.atlasBounds() != null && !Colors.transparent(applied)) {
            Font.Bounds uv = font.uv(glyph);
            float left = x + plane.left() * size;
            float right = x + plane.right() * size;
            int leftColor = gradient == null ? applied : Opacity.apply(gradient.at(left));
            int rightColor = gradient == null ? applied : Opacity.apply(gradient.at(right));
            if (!Colors.transparent(leftColor) || !Colors.transparent(rightColor)) {
               glyphs.add(left, baselineY + plane.top() * size, right, baselineY + plane.bottom() * size, uv.left(), uv.top(), uv.right(), uv.bottom(), leftColor, rightColor);
            }
         }

         x += glyph.advance() * size;
      }

      return x;
   }

   private static void submit(DrawContext context, TextState.Glyphs glyphs) {
      if (!glyphs.isEmpty()) {
         Submit.submit(context, TextState.of(context, font.texture(), glyphs));
      }
   }

   static {
      wrapCache = new LinkedHashMap<>(CACHE_SIZE, 0.75F, true) {
         protected boolean removeEldestEntry(Map.Entry<Wrap, List<String>> eldest) {
            return this.size() > CACHE_SIZE;
         }
      };
   }

   private record Wrap(String text, float width, float size, int maxLines) {
   }

   public record Span(String text, int color) {
   }

   @FunctionalInterface
   public interface ColorAt {
      int at(float x);
   }
}
