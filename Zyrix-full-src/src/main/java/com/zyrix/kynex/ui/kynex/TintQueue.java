package com.zyrix.kynex.ui.kynex;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.clickgui.ClickGui;
import com.zyrix.kynex.ui.clickgui.GlassTuning;
import com.zyrix.kynex.ui.clickgui.ShadeClock;
import net.minecraft.client.gui.DrawContext;

/** Kynex ui.kynex.TintQueue port: accent glow + window chrome helpers. */
public final class TintQueue {
   private TintQueue() {
   }

   public static int lerpRamp(int color, int alpha) {
      return color & 0xFFFFFF | Math.clamp(alpha, 0, 255) << 24;
   }

   /** Kynex glow: 7 concentric accent rings (window shadow glow). */
   public static void glow(DrawContext context, float x, float y, float width, float height, float radius, int color, float scale) {
      for (int i = 7; i > 0; --i) {
         float grow = (float)i * 1.6F * scale;
         Draw.rect(context, x - grow, y - grow, width + grow * 2.0F, height + grow * 2.0F, radius + grow, lerpRamp(color, 3));
      }
   }

   /**
    * One ClickGUI glass surface (window, module card, settings panel). When the
    * active surface material is Liquid Glass the surface is a single refractive
    * {@link RasterStack#pushLiquid} quad (bezel lensing, fresnel rim, caustics);
    * every other material keeps the frosted Kynex glass lane.
    */
   public static void surface(DrawContext context, float x, float y, float width, float height, float radius, float alpha, float rim, boolean borderOn, int accent) {
      if (ClickGui.surfaceStyle == ClickGui.SurfaceStyle.LIQUID_GLASS && !ClickGui.lowFx) {
         RasterStack.pushLiquid(context, x, y, width, height, radius, alpha, rim, borderOn, accent);
      } else {
         RasterStack.pushLane(context, x, y, width, height, radius, alpha, rim, borderOn, accent, false);
      }
   }

   /** Kynex shiftAtlas: the full window chrome (glass + MAIN + topbar). */
   public static void windowChrome(DrawContext context, ShadeClock layout) {
      float scale = layout.scale();
      if (ClickGui.surfaceStyle == ClickGui.SurfaceStyle.LIQUID_GLASS && !ClickGui.lowFx) {
         // Liquid Glass window: one refractive quad - the lens bezel, fresnel rim,
         // top gloss and drifting caustics all come from the kynex_liquid shader.
         RasterStack.pushLiquid(
            context,
            (float)layout.x(),
            (float)layout.y(),
            (float)layout.width(),
            (float)layout.height(),
            12.0F * scale,
            GlassTuning.opacity,
            GlassTuning.rim,
            false,
            Theme.ACCENT
         );
      } else {
         RasterStack.flushAtlas(context, (float)layout.x(), (float)layout.y(), (float)layout.width(), (float)layout.height(), 12.0F * scale, 0.6F, 0.25F, false);
      }

      int inset = layout.atLeastOne(6.0F);
      if (Theme.mode() == Theme.Mode.LIGHT) {
         // the sidebar has no surface of its own - tint it in light mode so
         // the dark labels / wordmark stay readable on it
         Draw.rect(
            context,
            layout.x() + inset,
            layout.y() + inset,
            layout.sidebarWidth() - inset + 10.0F * scale,
            layout.height() - 2 * inset,
            layout.atLeastOne(8.0F),
            com.zyrix.kynex.util.Colors.withAlpha(Theme.SIDEBAR, 0.82F));
      }

      Draw.rect(
         context,
         layout.contentX(),
         layout.y() + inset,
         layout.contentWidth() - inset,
         layout.height() - 2 * inset,
         layout.atLeastOne(8.0F),
         lerpRamp(Theme.MAIN, StencilCache.quality() == 0 ? 190 : 70));
      Draw.gradient(
         context,
         layout.contentX(),
         layout.y() + inset,
         layout.contentWidth() - inset,
         layout.topBarHeight() - inset,
         15,
         lerpRamp(Theme.ACCENT, 22),
         lerpRamp(Theme.ACCENT, 0));
      Draw.rect(context, layout.contentX() + layout.padding(), layout.contentY() - 1, layout.contentWidth() - 2 * layout.padding(), 1, 0, lerpRamp(Theme.ACCENT, 35));
   }

   /** Soft fade built from thin strips (peak alpha at the edge, 0 at the far side) so no hard edge shows. */
   public static void fade(DrawContext context, int x, int y, int w, int h, int color, int peakAlpha, boolean fromTop) {
      if (w <= 0 || h <= 0 || peakAlpha <= 0) {
         return;
      }

      int steps = Math.min(16, h);
      for (int i = 0; i < steps; i++) {
         float t = 1.0F - (float)i / (float)steps;
         int a = Math.round((float)peakAlpha * t * t);
         if (a <= 0) {
            continue;
         }

         int y0 = y + Math.round((float)h * (float)i / (float)steps);
         int y1 = y + Math.round((float)h * (float)(i + 1) / (float)steps);
         if (!fromTop) {
            int mirror = y + h;
            int ny0 = mirror - (y1 - y);
            int ny1 = mirror - (y0 - y);
            y0 = ny0;
            y1 = ny1;
         }

         Draw.rect(context, x, y0, w, Math.max(1, y1 - y0), 0, lerpRamp(color, a));
      }
   }
}
