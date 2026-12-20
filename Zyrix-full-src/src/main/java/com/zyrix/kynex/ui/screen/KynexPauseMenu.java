package com.zyrix.kynex.ui.screen;

import com.zyrix.kynex.hud.KynexHudRenderer;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.clickgui.UiSounds;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;

/**
 * Glass restyle for the vanilla pause menu (GameMenuScreen). The original
 * widgets stay untouched (all callbacks / buttons keep working); we replace
 * the blurred dirt background and paint every vanilla button as a rounded
 * glass pill with a soft hover highlight, matching the ClickGui look.
 */
public final class KynexPauseMenu {
   private static ClickableWidget lastHovered;

   private KynexPauseMenu() {
   }

   public static boolean active() {
      MinecraftClient client = MinecraftClient.getInstance();
      return KynexHudRenderer.isMasterOn() && client.player != null && client.world != null;
   }

   public static void renderBackdrop(DrawContext context, int width, int height) {
      RasterStack.pushLane(context, 0.0F, 0.0F, (float)width, (float)height, 0.0F, 0.82F, 0.0F, false, 0xFF05070D, false);
      Draw.rect(context, 0.0F, 0.0F, (float)width, (float)height, 0.0F, Colors.withAlpha(0xFF05070D, 0.58F));
      // soft accent vignette lines at the top / bottom edges
      Draw.gradient(context, 0, 0, width, Math.max(1, height / 6), 0, Colors.withAlpha(Theme.ACCENT, 0.06F), Colors.withAlpha(Theme.ACCENT, 0.0F));
   }

   public static void render(Screen screen, DrawContext context, int mouseX, int mouseY, float delta) {
      if (!active()) {
         return;
      }

      ClickableWidget hovered = null;
      for (Element element : screen.children()) {
         if (!(element instanceof ClickableWidget widget) || !widget.visible) {
            continue;
         }

         if (mouseX >= widget.getX() && mouseX < widget.getRight() && mouseY >= widget.getY() && mouseY < widget.getBottom()) {
            hovered = widget;
         }
      }

      if (hovered != lastHovered) {
         lastHovered = hovered;
         if (hovered != null && hovered.active) {
            UiSounds.hover();
         }
      }

      for (Element element : screen.children()) {
         if (!(element instanceof ClickableWidget widget) || !widget.visible) {
            continue;
         }

         float x = (float)widget.getX();
         float y = (float)widget.getY();
         float w = (float)widget.getWidth();
         float h = (float)widget.getHeight();
         boolean over = widget == hovered;
         boolean on = widget.active;
         float radius = h * 0.5F;
         float alpha = on ? (over ? 0.95F : 0.84F) : 0.55F;
         // opaque mask over the whole vanilla widget (hides its gray frame + label)
         Draw.rect(context, x, y, w, h, 0.0F, Colors.withAlpha(0xFF05070D, 0.97F));
         RasterStack.pushLane(context, x, y, w, h, radius, alpha, over && on ? 0.65F : 0.16F, true, Theme.ACCENT, false);
         // opaque dark mask hides the vanilla gray button + its label underneath
         Draw.rect(context, x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, radius, Colors.withAlpha(0xFF0B101C, on ? 0.90F : 0.70F));
         if (over && on) {
            Draw.rect(context, x, y, w, h, radius, Colors.withAlpha(Theme.ACCENT, 0.16F));
         }

         String label = widget.getMessage().getString();
         float size = Math.clamp(h * 0.36F, 6.0F, 9.5F);
         label = Text.fit(label, w - 12.0F, size);
         int color = !on ? Colors.withAlpha(Theme.MUTED, 0.6F) : (over ? Theme.TEXT : Theme.MUTED);
         Text.drawCenteredX(context, label, x + w * 0.5F, y + h * 0.5F, size, color);
      }

      // glass title plate: covers the vanilla "Game Menu" TextWidget (y 40..49) and draws a clean title
      float titleSize = 7.5F;
      float titleW = Math.max(92.0F, Text.width("GAME MENU", titleSize) + 34.0F);
      float titleH = 19.0F;
      float titleX = (float)screen.width * 0.5F - titleW * 0.5F;
      float titleY = 35.0F;
      Draw.rect(context, titleX, titleY, titleW, titleH, 0.0F, Colors.withAlpha(0xFF05070D, 0.97F));
      RasterStack.pushLane(context, titleX, titleY, titleW, titleH, titleH * 0.5F, 0.94F, 0.35F, true, Theme.ACCENT, false);
      Draw.rect(context, titleX + 1.0F, titleY + 1.0F, titleW - 2.0F, titleH - 2.0F, titleH * 0.5F, Colors.withAlpha(0xFF0B101C, 0.94F));
      Text.drawCenteredX(context, "GAME MENU", (float)screen.width * 0.5F, titleY + titleH * 0.5F, titleSize, Theme.TEXT);
   }

   /** Lets the pause menu mixin reset hover tracking when the screen closes. */
   public static void reset() {
      lastHovered = null;
   }

   public static boolean mouseClicked(Screen screen, Click click) {
      return false;
   }
}
