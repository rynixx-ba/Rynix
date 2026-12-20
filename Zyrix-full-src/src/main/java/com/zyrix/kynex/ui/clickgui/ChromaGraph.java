package com.zyrix.kynex.ui.clickgui;

import com.zyrix.client.utils.IconsPngType;
import com.zyrix.kynex.backend.KynexBackend;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.StencilTable;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.component.Control;
import com.zyrix.kynex.util.Colors;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;

/**
 * Kynex ui.clickgui.ChromaGraph port: a sidebar category tab (13px icon,
 * hover glow ring, fitted 8.5px label, enabled-count badge, on-pill anim).
 */
public final class ChromaGraph extends Control {
   private final String tabId;
   private final StencilTable stencil;
   private final IconsPngType pngIcon;
   private final BooleanSupplier selected;
   private final HaloStore onPill = new HaloStore(0.0F, 150);

   public ChromaGraph(int x, int y, int width, int height, float scale, String id, StencilTable stencil, IconsPngType pngIcon, String label, BooleanSupplier selected, Runnable onSelect) {
      super(x, y, width, height, scale, net.minecraft.text.Text.literal(label), onSelect);
      this.tabId = id;
      this.stencil = stencil;
      this.pngIcon = pngIcon;
      this.selected = selected;
   }

   public static int iconInset(float scale) {
      return Math.round(5.0F * scale);
   }

   public String tabId() {
      return this.tabId;
   }

   public void setOnPill(boolean on) {
      this.onPill.to(on ? 1.0F : 0.0F);
   }

   protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
      float selected = this.onPill.current();
      float hovered = this.isHovered() && this.active ? 1.0F : 0.0F;
      int iconSize = Math.round(13.0F * this.scale);
      int iconX = Math.round((float)this.getX() + 10.5F * this.scale - (float)iconSize / 2.0F);
      int iconY = this.getY() + (this.getHeight() - iconSize) / 2;
      if (selected > 0.0F) {
         float glow = (float)iconSize * 0.6F;
         float cx = (float)iconX + (float)iconSize / 2.0F;
         float cy = (float)iconY + (float)iconSize / 2.0F;
         Draw.rect(context, cx - glow, cy - glow, glow * 2.0F, glow * 2.0F, glow, Colors.withAlpha(Theme.ACCENT, 0.16F * selected));
      }

      // The sidebar icon: the adin-0.1 3-layer category icon tinted along the
      // selection ramp (back < hero < front). Favorites keeps its PNG star
      // (adin-0.1 has no STAR glyph); icons missing from the adin atlas fall
      // back to their category PNG inside Draw.icon.
      int back = Colors.lerp(Theme.MUTED, Theme.ACCENT, selected);
      int hero = Colors.lerp(Theme.DIM, Theme.ACCENT, selected);
      int front = Colors.lerp(Theme.TEXT, Theme.ACCENT, selected);
      if (this.stencil == StencilTable.FRIENDS && this.pngIcon != null) {
         context.drawTexture(RenderPipelines.GUI_TEXTURED, this.pngIcon.getIdentifier(), iconX, iconY, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize, com.zyrix.kynex.render.Opacity.apply(hero));
      } else if (this.stencil != null) {
         Draw.icon(context, this.stencil, (float)iconX, (float)iconY, (float)iconSize, back, hero, front);
      } else if (this.pngIcon != null) {
         context.drawTexture(RenderPipelines.GUI_TEXTURED, this.pngIcon.getIdentifier(), iconX, iconY, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize, com.zyrix.kynex.render.Opacity.apply(hero));
      }
      int enabled = KynexBackend.enabledCount(this.tabId);
      String badge = enabled > 0 ? Integer.toString(enabled) : null;
      float badgeSize = 6.5F * this.scale;
      float badgeWidth = badge == null ? 0.0F : Math.max(11.0F * this.scale, Text.width(badge, badgeSize) + 6.0F * this.scale);
      String label = this.getMessage().getString();
      float labelX = (float)this.getX() + 22.0F * this.scale;
      float labelSize = 8.5F * this.scale;
      float available = Math.max(1.0F, (float)this.getRight() - 5.0F * this.scale - labelX - (badge == null ? 0.0F : badgeWidth + 4.0F * this.scale));
      labelSize *= Math.min(1.0F, available / Math.max(1.0F, Text.width(label, labelSize)));
      int labelColor = Colors.lerp(Colors.lerp(Theme.DIM, Theme.TEXT, hovered * 0.6F), Theme.ACCENT, selected);
      Text.drawCentered(context, label, labelX, (float)this.getY() + (float)this.getHeight() * 0.5F, labelSize, labelColor);
      if (badge != null) {
         float badgeHeight = 10.0F * this.scale;
         float badgeX = (float)this.getRight() - 5.0F * this.scale - badgeWidth;
         float badgeY = (float)this.getY() + ((float)this.getHeight() - badgeHeight) / 2.0F;
         Draw.rect(context, badgeX, badgeY, badgeWidth, badgeHeight, badgeHeight / 2.0F, Colors.lerp(Theme.ROW, Theme.ACCENT, 0.25F + 0.35F * selected));
         Text.drawCentered(context, badge, badgeX + (badgeWidth - Text.width(badge, badgeSize)) / 2.0F, badgeY + badgeHeight / 2.0F, badgeSize, Theme.TEXT);
      }
   }
}
