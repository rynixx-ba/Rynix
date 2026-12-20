package com.zyrix.kynex.hud;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;

/**
 * Kynex Performance port (dev.koifih.client.module.impl.hud.Performance, 3.3.6):
 * the 150x64 FPS graph card at the bottom-right. One FPS sample per 100ms,
 * 52 slots = a 5 second window labelled -5s..now, a 250ms-refreshed FPS pill
 * with the 120/60 colour thresholds, accent top hairline and clipped area +
 * line graph with head dot.
 */
public final class KynexPerformance {
   private static final int SLOTS = 52;
   private static final long SAMPLE_NANOS = 100_000_000L;
   private static final long PILL_REFRESH_NANOS = 250_000_000L;
   private static final float[] HISTORY = new float[SLOTS];
   private static int filled;
   private static long sampleStart;
   private static int frameCount;
   private static float displayFps;
   private static float graphMax;
   private static int pillFps = -1;
   private static long pillStamp;
   private static final float SCALE_SETTING = 1.0F;

   private KynexPerformance() {
   }

   public static void render(DrawContext context, MinecraftClient client) {
      long now = System.nanoTime();
      sample(now);
      float s = UiScale.current().factor() * SCALE_SETTING;
      int width = client.getWindow().getScaledWidth();
      int height = client.getWindow().getScaledHeight();
      float w = 150.0F * s;
      float h = 64.0F * s;
      float x = (float)width - 6.0F * s - w;
      float y = (float)height - 30.0F * s - h;
      RasterStack.pushLane(context, x, y, w, h, 8.0F * s, 0.80F, 0.20F, false, Theme.ACCENT, false);
      // accent top hairline (Kynex fallback branch)
      Draw.rect(context, x + 8.0F * s, y, w - 16.0F * s, 1.0F, 0.0F, Colors.withAlpha(0xFFFFFFFF, 0.10F));

      KynexHudMath.textLeft(context, "Performance", x + 8.0F * s, y + 11.0F * s, 8.0F * s, Theme.TEXT);
      drawPill(context, x + w - 5.0F * s, y + 11.0F * s, s, now);

      float gx = x + 8.0F * s;
      float gy = y + 20.0F * s;
      float gw = w - 16.0F * s;
      float gh = h - 33.0F * s;
      String[] labels = new String[]{"-5s", "-4s", "-3s", "-2s", "-1s", "now"};
      for (int i = 0; i < labels.length; i++) {
         float lw = Text.width(labels[i], 6.0F * s);
         float lx = gx + gw * (float)i / 5.0F;
         float cx = i == 5 ? lx - lw * 0.5F : (i == 0 ? lx + lw * 0.5F : lx);
         KynexHudMath.textCenter(context, labels[i], cx, y + h - 6.5F * s, 6.0F * s, Theme.DIM);
      }

      Draw.rect(context, gx, gy + gh, gw, 1.0F, 0.0F, Colors.withAlpha(Theme.TEXT, 0.06F));
      // Y-axis scale labels: auto-scaled max at the top, 0 at the baseline.
      String maxLabel = Integer.toString(Math.max(1, Math.round(graphMax)));
      KynexHudMath.textLeft(context, maxLabel, gx + 2.0F * s, gy + 5.0F * s, 5.5F * s, Colors.withAlpha(Theme.DIM, 0.85F));
      KynexHudMath.textLeft(context, "0", gx + 2.0F * s, gy + gh - 4.0F * s, 5.5F * s, Colors.withAlpha(Theme.DIM, 0.85F));
      if (filled < 2) {
         return;
      }

      float step = gw / 50.0F;
      float fraction = Math.min(1.0F, (float)(now - sampleStart) / (float)SAMPLE_NANOS);
      float right = gx + gw;
      int points = SLOTS + 1;
      float[] xs = new float[points];
      float[] ys = new float[points];
      int first = SLOTS - filled;
      for (int i = first; i < SLOTS; i++) {
         xs[i] = right - (51 - i + fraction) * step;
         ys[i] = gy + gh * (1.0F - Math.min(1.0F, HISTORY[i] / Math.max(1.0F, graphMax)));
      }
      xs[SLOTS] = right;
      ys[SLOTS] = gy + gh * (1.0F - Math.min(1.0F, displayFps / Math.max(1.0F, graphMax)));
      float bottom = gy + gh;

      ScreenRect clip = new ScreenRect(Math.round(gx), Math.round(gy), Math.round(gw), Math.round(gh));
      Scissor.clip(clip, () -> {
         // area fill: accent 0.22 -> 0
         for (int i = first; i < points - 1; i++) {
            float x0 = xs[i];
            float x1 = xs[i + 1];
            float y0 = ys[i];
            float y1 = ys[i + 1];
            int colStart = (int)Math.ceil(x0);
            for (int px = colStart; px < x1; px++) {
               float t = (px - x0) / Math.max(0.001F, x1 - x0);
               int top = Math.round(y0 + (y1 - y0) * t);
               int hgt = Math.round(bottom) - top;
               if (hgt > 0) {
                  Draw.gradient(context, px, top, 1, hgt, 0, Colors.withAlpha(Theme.ACCENT, 0.22F), Colors.withAlpha(Theme.ACCENT, 0.0F));
               }
            }
         }

         // glow + main line
         for (int pass = 0; pass < 2; pass++) {
            float thickness = (pass == 0 ? 4.0F : 1.4F) * s;
            int color = pass == 0 ? Colors.withAlpha(Theme.ACCENT, 0.18F) : Theme.ACCENT;
            for (int i = first; i < points - 1; i++) {
               drawSegment(context, xs[i], ys[i], xs[i + 1], ys[i + 1], thickness, color);
            }
         }
      });

      float hx = xs[SLOTS];
      float hy = ys[SLOTS];
      float r = 4.0F * s;
      Draw.rect(context, hx - r, hy - r, 2.0F * r, 2.0F * r, r, Colors.withAlpha(Theme.ACCENT, 0.25F));
      Draw.rect(context, hx - r * 0.5F, hy - r * 0.5F, r, r, r * 0.5F, 0xFFFFFFFF);
   }

   private static void sample(long now) {
      if (sampleStart == 0L) {
         sampleStart = now;
      }

      frameCount++;
      long elapsed = now - sampleStart;
      if (elapsed >= SAMPLE_NANOS) {
         float fps = (float)frameCount * 1.0E9F / (float)elapsed;
         System.arraycopy(HISTORY, 1, HISTORY, 0, SLOTS - 1);
         HISTORY[SLOTS - 1] = fps;
         filled = Math.min(SLOTS, filled + 1);
         float dt = (float)elapsed / 1.0E9F;
         displayFps = displayFps <= 0.0F ? fps : displayFps + (fps - displayFps) * (1.0F - (float)Math.exp(-dt * 6.0F));
         // floor at 10 FPS so low-fps graphs still use the full vertical range
         float peak = 10.0F;
         for (int i = SLOTS - filled; i < SLOTS; i++) {
            peak = Math.max(peak, HISTORY[i]);
         }

         float target = peak * 1.15F;
         graphMax = graphMax <= 0.0F ? target : graphMax + (target - graphMax) * (1.0F - (float)Math.exp(-dt * 3.0F));
         frameCount = 0;
         sampleStart = now;
      }
   }

   private static void drawPill(DrawContext context, float right, float centerY, float s, long now) {
      if (now - pillStamp >= PILL_REFRESH_NANOS || pillFps < 0) {
         pillFps = Math.round(displayFps);
         pillStamp = now;
      }

      String number = Integer.toString(Math.max(0, pillFps));
      String unit = "FPS";
      float numSize = 9.0F * s;
      float unitSize = 6.0F * s;
      float dot = 4.0F * s;
      float numW = Text.width(number, numSize);
      float unitW = Text.width(unit, unitSize);
      float pillW = 6.0F * s + dot + 4.0F * s + numW + 2.5F * s + unitW + 6.0F * s;
      float pillH = 13.0F * s;
      float pillX = right - pillW;
      float pillY = centerY - pillH / 2.0F;
      Draw.rect(context, pillX, pillY, pillW, pillH, pillH * 0.5F, Colors.withAlpha(0xFF000000, 0.42F));
      Draw.rect(context, pillX, pillY, pillW, 1.0F, 0.0F, Colors.withAlpha(0xFFFFFFFF, 0.06F));
      int dotColor = pillFps >= 120 ? 0xFF4ADE80 : (pillFps >= 60 ? 0xFFFACC15 : 0xFFF87171);
      float dotX = pillX + 6.0F * s;
      Draw.rect(context, dotX - 1.5F * s, centerY - dot * 0.5F - 1.5F * s, dot + 3.0F * s, dot + 3.0F * s, dot * 0.5F + 1.5F * s, Colors.withAlpha(dotColor, 0.25F));
      Draw.rect(context, dotX, centerY - dot * 0.5F, dot, dot, dot * 0.5F, dotColor);
      float textX = dotX + dot + 4.0F * s;
      // shadowed number
      KynexHudMath.textLeft(context, number, textX + 0.5F * s, centerY + 0.5F * s, numSize, Colors.withAlpha(0xFF000000, 0.55F));
      KynexHudMath.textLeft(context, number, textX, centerY, numSize, 0xFFFFFFFF);
      KynexHudMath.textLeft(context, unit, textX + numW + 2.5F * s, centerY + 0.6F * s, unitSize, Theme.ACCENT);
   }

   private static void drawSegment(DrawContext context, float x0, float y0, float x1, float y1, float thickness, int color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float length = (float)Math.sqrt((double)(dx * dx + dy * dy));
      if (length < 0.01F) {
         return;
      }
      int steps = Math.max(1, Math.round(length));
      for (int i = 0; i <= steps; i++) {
         float t = (float)i / (float)steps;
         float px = x0 + dx * t;
         float py = y0 + dy * t;
         Draw.rect(context, px - thickness * 0.5F, py - thickness * 0.5F, thickness, thickness, thickness * 0.5F, color);
      }
   }
}
