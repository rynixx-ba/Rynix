package com.zyrix.kynex.ui.clickgui;

import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.kynex.StencilCache;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.DrawContext;

/**
 * The two compact settings rows along the bottom edge of the Themes page:
 * "Surface" (Solid / Frosted / Liquid Glass / Clear / Tinted) and
 * "Background" (Minimal / Aurora / Ember / Cyber Grid / Sakura / RGB Flow /
 * Reduce Motion). Borderless text items spread evenly across the row width;
 * the active item is {@code Theme.TEXT}, inactive {@code Theme.MUTED}.
 */
public final class KynexPills {
   private static final int ICON_NONE = 0;
   private static final int ICON_RGB = 1;
   private static final int ICON_PAUSE = 2;

   private record Item(String label, Runnable action, BooleanSupplier on, int icon) {
      Item(String label, Runnable action, BooleanSupplier on) {
         this(label, action, on, ICON_NONE);
      }
   }

   /** {@code equalCells}: items sit centred in equal-width columns; {@code dividerBefore}: index of the item preceded by a thin divider (-1 = none). */
   private record Row(String label, List<Item> items, boolean equalCells, int dividerBefore) {
   }

   private final List<Row> rows = new ArrayList<>();
   private final com.zyrix.kynex.ui.HaloStore slide = new com.zyrix.kynex.ui.HaloStore(0.0F, 150, com.zyrix.kynex.ui.HaloStore.MipClock.EASE_OUT_EXPO);

   public KynexPills() {
      List<Item> surface = new ArrayList<>();
      surface.add(surfaceItem("Solid", ClickGui.SurfaceStyle.SOLID));
      surface.add(surfaceItem("Frosted", ClickGui.SurfaceStyle.FROSTED));
      surface.add(surfaceItem("Liquid Glass", ClickGui.SurfaceStyle.LIQUID_GLASS));
      surface.add(surfaceItem("Clear", ClickGui.SurfaceStyle.CLEAR));
      surface.add(surfaceItem("Tinted", ClickGui.SurfaceStyle.TINTED));
      this.rows.add(new Row("Surface", surface, true, -1));

      List<Item> background = new ArrayList<>();
      background.add(bgItem("Minimal", ClickGui.BgStyle.MINIMAL));
      background.add(bgItem("Gradient", ClickGui.BgStyle.GRADIENT));
      background.add(bgItem("Aurora", ClickGui.BgStyle.AURORA));
      background.add(bgItem("Ember", ClickGui.BgStyle.EMBER));
      background.add(bgItem("Cyber Grid", ClickGui.BgStyle.CYBER_GRID));
      background.add(bgItem("Sakura", ClickGui.BgStyle.SAKURA));
      background.add(new Item("RGB Flow", () -> ClickGui.rgbFlow = !ClickGui.rgbFlow, () -> ClickGui.rgbFlow, ICON_RGB));
      background.add(new Item("Reduce Motion", () -> ClickGui.setReduceMotion(!ClickGui.reduceMotion), () -> ClickGui.reduceMotion, ICON_PAUSE));
      background.add(new Item("Over Cards", () -> { ClickGui.particlesOverCards = !ClickGui.particlesOverCards; ClickGui.persistBgOptions(); }, () -> ClickGui.particlesOverCards));
      background.add(new Item("Reset", ClickGui::resetBackground, () -> false));
      this.rows.add(new Row("Background", background, false, 6));
   }

   private static Item surfaceItem(String label, ClickGui.SurfaceStyle style) {
      return new Item(label, () -> applySurface(style), () -> ClickGui.surfaceStyle == style);
   }

   private static Item bgItem(String label, ClickGui.BgStyle style) {
      return new Item(label, () -> ClickGui.setBgStyle(style), () -> ClickGui.bgStyle == style);
   }

   private static void setFeature(String feature, boolean enabled) {
      if (StencilCache.isDisabled(feature) == enabled) {
         StencilCache.toggleFeature(feature);
      }
   }

   /** Maps a surface style onto the StencilCache / glass settings. */
   private static void applySurface(ClickGui.SurfaceStyle style) {
      ClickGui.surfaceStyle = style;
      boolean solid = style == ClickGui.SurfaceStyle.SOLID;
      ClickGui.lowFx = solid;
      if (!solid && !StencilCache.always()) {
         StencilCache.toggleAlways();
      }

      boolean acrylic = !solid;
      if (StencilCache.acrylic() != acrylic) {
         StencilCache.toggleAcrylic();
      }

      boolean gradient = style == ClickGui.SurfaceStyle.LIQUID_GLASS;
      if (StencilCache.gradient() != gradient) {
         StencilCache.toggleGradient();
      }

      setFeature("colortint", style == ClickGui.SurfaceStyle.TINTED);
      switch (style) {
         case SOLID -> {
            GlassTuning.opacity = 1.0F;
            GlassTuning.rim = 0.6F;
         }
         case FROSTED -> {
            GlassTuning.opacity = 0.85F;
            GlassTuning.rim = 0.8F;
         }
         case LIQUID_GLASS -> {
            GlassTuning.opacity = 0.68F;
            GlassTuning.rim = 1.0F;
            GlassTuning.setRefraction(1.0F);
         }
         case CLEAR -> {
            GlassTuning.opacity = 0.5F;
            GlassTuning.rim = 0.6F;
         }
         case TINTED -> {
            GlassTuning.opacity = 0.72F;
            GlassTuning.rim = 0.8F;
         }
      }
   }

   public void reveal() {
      this.slide.to(1.0F);
   }

   public void hide() {
      this.slide.to(0.0F);
   }

   /** Total height the two rows (plus bottom margin) occupy; the Themes grid stops above this. */
   public static float reservedHeight(ShadeClock layout) {
      float scale = layout.scale();
      return 2.0F * 12.0F * scale + 4.0F * scale + 10.0F * scale;
   }

   private float rowY(ShadeClock layout, int index) {
      float scale = layout.scale();
      float h = 12.0F * scale;
      return (float)layout.bottom() - 8.0F * scale - 2.0F * h - 4.0F * scale + index * (h + 4.0F * scale);
   }

   /** Shared label column so both rows' items start at the same x. */
   private float labelColumn(float size, float scale) {
      float w = 0.0F;
      for (Row row : this.rows) {
         w = Math.max(w, Text.width(row.label(), size));
      }

      return w + 12.0F * scale;
   }

   private static float iconWidth(Item item, float size) {
      return item.icon() == ICON_NONE ? 0.0F : size * 1.15F + size * 0.5F;
   }

   private static float itemWidth(Item item, float size) {
      return Text.width(item.label(), size) + iconWidth(item, size);
   }

   /**
    * Item start x positions for a row (last slot = label x). Equal-cell rows centre each item in an equal
    * column; the others spread items with equal gaps. Both span rowX..rowX+rowWidth; the font shrinks if
    * the items cannot fit.
    */
   private float[] layoutRow(ShadeClock layout, Row row, float[] sizeOut) {
      float scale = layout.scale();
      float size = 7.0F * scale;
      float area;
      float total;
      float minGap = 6.0F * scale;
      int n = row.items().size();
      while (true) {
         area = (float)layout.rowWidth() - this.labelColumn(size, scale);
         total = 0.0F;
         for (Item item : row.items()) {
            total += itemWidth(item, size);
         }

         float slack = row.equalCells() ? area / n - total / n : (area - total) / (n - 1);
         if (slack >= minGap || size <= 5.0F * scale) {
            break;
         }

         size -= 0.25F * scale;
      }

      sizeOut[0] = size;
      float start = (float)layout.rowX() + this.labelColumn(size, scale);
      float[] xs = new float[n + 1];
      if (row.equalCells()) {
         float cell = area / n;
         for (int i = 0; i < n; i++) {
            xs[i] = start + cell * (i + 0.5F) - itemWidth(row.items().get(i), size) / 2.0F;
         }
      } else {
         float gap = Math.max(0.0F, (area - total) / (n - 1));
         float x = start;
         for (int i = 0; i < n; i++) {
            xs[i] = x;
            x += itemWidth(row.items().get(i), size) + gap;
         }
      }

      xs[n] = (float)layout.rowX();
      return xs;
   }

   private static void drawIcon(DrawContext context, Item item, float x, float centerY, float size, int color) {
      float box = size * 1.15F;
      float top = centerY - box / 2.0F;
      if (item.icon() == ICON_RGB) {
         float w = box / 3.0F;
         com.zyrix.kynex.render.Draw.rect(context, x, top, w + 0.5F, box, 1.0F, 0xFFE5484D);
         com.zyrix.kynex.render.Draw.rect(context, x + w, top, w + 0.5F, box, 0.0F, 0xFF46C37B);
         com.zyrix.kynex.render.Draw.rect(context, x + 2.0F * w, top, w, box, 1.0F, 0xFF4C8DF6);
      } else if (item.icon() == ICON_PAUSE) {
         float bar = Math.max(1.0F, box * 0.28F);
         com.zyrix.kynex.render.Draw.rect(context, x + box * 0.12F, top, bar, box, 0.0F, color);
         com.zyrix.kynex.render.Draw.rect(context, x + box * 0.12F + bar * 1.8F, top, bar, box, 0.0F, color);
      }
   }

   public void render(DrawContext context, ShadeClock layout, int mouseX, int mouseY) {
      float revealed = this.slide.current();
      if (revealed <= 0.0F) {
         return;
      }

      float scale = layout.scale();
      float h = 12.0F * scale;
      com.zyrix.kynex.render.Opacity.with(revealed, () -> {
         float[] sizeOut = new float[1];
         for (int r = 0; r < this.rows.size(); r++) {
            Row row = this.rows.get(r);
            float[] xs = this.layoutRow(layout, row, sizeOut);
            float size = sizeOut[0];
            float y = this.rowY(layout, r);
            Text.drawCentered(context, row.label(), xs[row.items().size()], y + h / 2.0F, size, Theme.DIM);
            for (int i = 0; i < row.items().size(); i++) {
               Item item = row.items().get(i);
               float w = itemWidth(item, size);
               boolean hovered = (float)mouseX >= xs[i] - 2.0F * scale && (float)mouseX < xs[i] + w + 2.0F * scale && (float)mouseY >= y && (float)mouseY < y + h;
               int color = item.on().getAsBoolean() || hovered ? Theme.TEXT : Theme.MUTED;
               float iconW = iconWidth(item, size);
               drawIcon(context, item, xs[i], y + h / 2.0F, size, color);
               Text.drawCentered(context, item.label(), xs[i] + iconW, y + h / 2.0F, size, color);
               if (i == row.dividerBefore() && i > 0) {
                  float prevEnd = xs[i - 1] + itemWidth(row.items().get(i - 1), size);
                  float dx = Math.round((prevEnd + xs[i]) / 2.0F);
                  com.zyrix.kynex.render.Draw.rect(context, dx, y + h * 0.15F, 1.0F, h * 0.7F, 0.0F, com.zyrix.kynex.util.Colors.withAlpha(Theme.DIM, 0.35F));
               }
            }
         }
      });
   }

   /** Click hit-test: returns true when an item consumed the click. */
   public boolean click(ShadeClock layout, double px, double py) {
      if (this.slide.current() <= 0.0F) {
         return false;
      }

      float scale = layout.scale();
      float h = 12.0F * scale;
      float[] sizeOut = new float[1];
      for (int r = 0; r < this.rows.size(); r++) {
         float y = this.rowY(layout, r);
         if (py < (double)y || py >= (double)(y + h)) {
            continue;
         }

         Row row = this.rows.get(r);
         float[] xs = this.layoutRow(layout, row, sizeOut);
         for (int i = 0; i < row.items().size(); i++) {
            float w = itemWidth(row.items().get(i), sizeOut[0]);
            if (px >= (double)(xs[i] - 3.0F * scale) && px < (double)(xs[i] + w + 3.0F * scale)) {
               row.items().get(i).action().run();
               UiSounds.click();
               return true;
            }
         }
      }

      return false;
   }
}
