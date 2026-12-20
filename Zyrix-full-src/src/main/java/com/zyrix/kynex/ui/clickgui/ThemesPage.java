package com.zyrix.kynex.ui.clickgui;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import com.zyrix.client.gui.ThemePreset;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;

/**
 * Kynex ui.clickgui.CurvePool port: the Themes page - the 4x4 Kynex preset
 * grid. Every card previews the preset palette as four rounded swatches
 * (accent / secondary / background / surface); the active preset carries the
 * accent ring + dot badge. The grid scrolls inside a scissor region that
 * stops above the two Surface/Background rows so every row stays reachable.
 */
public final class ThemesPage implements Page {
   private static final int COLUMNS = 4;
   private ShadeClock layout;
   private int cardW;
   private int cardH;
   private int gap;
   private float scroll;
   /** 0 = Opacity, 1 = Rim Glow, 2 = Refract (Liquid Glass), 3 = BG FX; -1 when no slider is being dragged. */
   private int draggingSlider = -1;
   private static final String[] TUNING_LABELS = {"Opacity", "Rim Glow", "Refract", "BG FX"};
   private static final int TUNING_BG_FX = 3;

   /** {barX, barY, barW, barH} of Glass Tuning slider {@code i}, laid out right-aligned on the title line. */
   private float[] tuningBar(int i) {
      float scale = this.layout.scale();
      float barW = 40.0F * scale;
      float labelSize = 6.0F * scale;
      float right = (float)(this.layout.right() - this.layout.padding()) - 12.0F * scale;
      float centerY = (float)(this.layout.contentY() + this.layout.padding()) + 8.0F * scale;
      float x = right;
      for (int k = TUNING_LABELS.length - 1; k >= i; k--) {
         x -= barW;
         if (k > i) {
            x -= Text.width(TUNING_LABELS[k], labelSize) + 6.0F * scale + 8.0F * scale;
         }
      }

      return new float[]{x, centerY - 2.0F * scale, barW, 4.0F * scale};
   }

   private float tuningValue(int i) {
      return switch (i) {
         case 0 -> Math.clamp((GlassTuning.opacity - 0.5F) / 0.5F, 0.0F, 1.0F);
         case 1 -> GlassTuning.rim;
         case 2 -> Math.clamp(GlassTuning.refraction() / GlassTuning.MAX_REFRACTION, 0.0F, 1.0F);
         default -> Math.clamp((ClickGui.bgIntensity - 0.2F) / 0.8F, 0.0F, 1.0F);
      };
   }

   private void applyTuning(int i, double px) {
      float[] bar = this.tuningBar(i);
      float t = Math.clamp((float)((px - (double)bar[0]) / (double)bar[2]), 0.0F, 1.0F);
      if (i == 0) {
         GlassTuning.opacity = 0.5F + 0.5F * t;
      } else if (i == 1) {
         GlassTuning.rim = t;
      } else if (i == 2) {
         GlassTuning.setRefraction(t * GlassTuning.MAX_REFRACTION);
      } else {
         ClickGui.bgIntensity = 0.2F + 0.8F * t;
         ClickGui.persistBgOptions(false);
      }
   }

   private void drawTuning(DrawContext context, float scale) {
      float labelSize = 6.0F * scale;
      float thumb = 7.0F * scale;
      for (int i = 0; i < TUNING_LABELS.length; i++) {
         float[] bar = this.tuningBar(i);
         float t = this.tuningValue(i);
         float midY = bar[1] + bar[3] / 2.0F;
         Text.drawCentered(context, TUNING_LABELS[i], bar[0] - 6.0F * scale - Text.width(TUNING_LABELS[i], labelSize), midY, labelSize, Theme.MUTED);
         Draw.rect(context, bar[0], bar[1], bar[2], bar[3], bar[3] / 2.0F, Colors.lerp(Theme.TRACK, Theme.MUTED, 0.35F));
         Draw.rect(context, bar[0], bar[1], bar[2] * t, bar[3], bar[3] / 2.0F, Theme.ACCENT);
         Draw.rect(context, bar[0] + bar[2] * t - thumb / 2.0F, midY - thumb / 2.0F, thumb, thumb, thumb / 2.0F, 0xFFFFFFFF);
      }
   }

   @Override
   public boolean mouseDragged(Click click, double dx, double dy) {
      if (this.draggingSlider >= 0) {
         this.applyTuning(this.draggingSlider, click.x());
         return true;
      }

      return false;
   }

   @Override
   public boolean mouseReleased(Click click) {
      boolean was = this.draggingSlider >= 0;
      if (this.draggingSlider == TUNING_BG_FX) {
         ClickGui.persistBgOptions();
      }

      this.draggingSlider = -1;
      return was;
   }

   @Override
   public void init(ShadeClock layout) {
      this.layout = layout;
      this.gap = layout.atLeastOne(6.0F);
      this.cardW = (layout.rowWidth() - this.gap * (COLUMNS - 1)) / COLUMNS;
      this.cardH = layout.atLeastOne(52.0F);
   }

   /** The first grid row sits just below the page title. */
   private int gridTop(ShadeClock layout) {
      return layout.contentY() + layout.padding() + layout.scaled(18.0F);
   }

   /** The scrollable area ends above the bottom pill bar. */
   private int viewHeight(ShadeClock layout) {
      return Math.max(this.cardH + this.gap, layout.bottom() - Math.round(KynexPills.reservedHeight(layout)) - layout.scaled(4.0F) - this.gridTop(layout));
   }

   @Override
   public void draw(DrawContext context, ShadeClock layout, int mouseX, int mouseY, float delta, float contentAlpha) {
      this.init(layout);
      float scale = layout.scale();
      float rowStride = this.cardH + this.gap;
      int rows = (ThemePreset.KYNEX_GRID.length + COLUMNS - 1) / COLUMNS;
      float maxScroll = Math.max(0.0F, rows * rowStride - this.gap - this.viewHeight(layout));
      this.scroll = Math.clamp(this.scroll, 0.0F, maxScroll);
      com.zyrix.kynex.render.Opacity.with(contentAlpha, () -> {
         this.drawTuning(context, scale);
         // the page title
         Text.drawCentered(context, "Themes", (float)layout.rowX() + 2.0F * scale, (float)(layout.contentY() + layout.padding()) + 8.0F * scale, 9.0F * scale, Theme.TEXT);
         ScreenRect clip = new ScreenRect(layout.contentX(), this.gridTop(layout), layout.contentWidth(), this.viewHeight(layout));
         Scissor.clip(clip, () -> {
            for (int i = 0; i < ThemePreset.KYNEX_GRID.length; i++) {
               ThemePreset preset = ThemePreset.KYNEX_GRID[i];
               int column = i % COLUMNS;
               int row = i / COLUMNS;
               float x = (float)(layout.rowX() + column * (this.cardW + this.gap));
               float y = (float)this.gridTop(layout) + row * rowStride - this.scroll;
               if (y + (float)this.cardH < (float)this.gridTop(layout) || y > (float)(this.gridTop(layout) + this.viewHeight(layout))) {
                  continue;
               }

               boolean active = preset.getDisplayName().equalsIgnoreCase(com.zyrix.client.gui.ThemeEngine.getActivePreset().getDisplayName());
               boolean hovered = (float)mouseX >= x && (float)mouseX < x + (float)this.cardW && (float)mouseY >= y && (float)mouseY < y + (float)this.cardH;
               RasterStack.pushLane(context, x, y, (float)this.cardW, (float)this.cardH, 8.0F * scale, hovered ? 0.95F : 0.9F, active ? 0.5F : 0.08F, true, preset.getPrimary(), hovered);
               if (active) {
                  // accent ring (a dark tinted fill, NOT opaque - the 0 fill
                  // used to look like a solid block on bright presets like
                  // Crimson) + the small dot badge for the active preset
                  Draw.bordered(context, x, y, (float)this.cardW, (float)this.cardH, 8.0F * scale, Colors.lerp(Theme.ROW, Theme.ACCENT, 0.14F), Theme.ACCENT);
                  float badge = 8.0F * scale;
                  Draw.rect(context, x + (float)this.cardW - 12.0F * scale - badge, y + 6.0F * scale, badge, badge, badge / 2.0F, Theme.ACCENT);
               }

               Text.draw(context, Text.fit(preset.getDisplayName(), (float)this.cardW - 14.0F * scale, 7.5F * scale), x + 8.0F * scale, y + 11.0F * scale, 7.5F * scale, active ? Theme.TEXT : Theme.MUTED);
               // the 4-swatch palette strip: accent / secondary / background / surface
               float stripY = y + (float)this.cardH - 14.0F * scale;
               float stripH = 8.0F * scale;
               float swatchGap = 2.0F * scale;
               float swatchW = ((float)this.cardW - 16.0F * scale - swatchGap * 3.0F) / 4.0F;

               for (int s = 0; s < 4; s++) {
                  Draw.rect(context, x + 8.0F * scale + (float)s * (swatchW + swatchGap), stripY, swatchW, stripH, 2.0F * scale, preset.getSwatch(s));
               }
            }
         });
      });
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      for (int i = 0; i < TUNING_LABELS.length; i++) {
         float[] bar = this.tuningBar(i);
         float pad = 4.0F * this.layout.scale();
         if (click.x() >= (double)(bar[0] - pad) && click.x() < (double)(bar[0] + bar[2] + pad) && click.y() >= (double)(bar[1] - 1.5F * pad) && click.y() < (double)(bar[1] + bar[3] + 1.5F * pad)) {
            this.draggingSlider = i;
            this.applyTuning(i, click.x());
            return true;
         }
      }

      float rowStride = this.cardH + this.gap;
      // cards scrolled out of the viewport (under the title or the Surface/Background rows) are not clickable
      if (click.y() < (double)this.gridTop(this.layout) || click.y() >= (double)(this.gridTop(this.layout) + this.viewHeight(this.layout))) {
         return false;
      }

      for (int i = 0; i < ThemePreset.KYNEX_GRID.length; i++) {
         int column = i % COLUMNS;
         int row = i / COLUMNS;
         float x = (float)(this.layout.rowX() + column * (this.cardW + this.gap));
         float y = (float)this.gridTop(this.layout) + row * rowStride - this.scroll;
         if (click.x() >= (double)x && click.x() < (double)(x + (float)this.cardW) && click.y() >= (double)y && click.y() < (double)(y + (float)this.cardH)) {
            ThemePreset preset = ThemePreset.KYNEX_GRID[i];
            UiSounds.click();
            Theme.setAccent(preset.getPrimary());
            try {
               com.zyrix.client.gui.ThemeEngine.applyPreset(preset);
            } catch (Throwable ignored) {
            }

            return true;
         }
      }

      return false;
   }

   @Override
   public boolean mouseScrolled(double vertical) {
      this.scroll -= (float)(vertical * 24.0);
      return true;
   }
}
