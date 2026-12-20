package com.zyrix.kynex.ui.screen;

import com.zyrix.kynex.hud.KynexHudRenderer;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.state.BgBatch;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.clickgui.ClickGui;
import com.zyrix.kynex.ui.clickgui.UiSounds;
import com.zyrix.kynex.util.Colors;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;

/**
 * Kynex TitleScreen skin: animated kynex_bg backdrop (with a smooth gradient
 * fallback under it), a glass ZYRIX logo plate and glass-pill buttons painted
 * over the vanilla ones. Every vanilla widget keeps its own position, label
 * and click action (Singleplayer / Multiplayer / Realms / Options / Quit).
 */
public final class KynexTitleScreen {
   private static final long BG_LOOP_MS = 24000L;
   private static final Map<Integer, HaloStore> HOVERS = new HashMap<>();
   private static final HaloStore LOGO_FADE = new HaloStore(0.0F, 320, HaloStore.MipClock.EASE_OUT_CUBIC);
   private static long lastButtonId = -1L;
   private static boolean logoStarted;
   private static float guiX;
   private static float guiY;
   private static float guiW;
   private static float guiH;
   private static float themeX;
   private static float themeY;
   private static float themeW;
   private static float themeH;

   private KynexTitleScreen() {
   }

   public static void renderBackground(DrawContext context, int width, int height) {
      // Always paint the smooth gradient first: if the kynex_bg shader is
      // unavailable (or Low-FX is on) this remains as the fallback backdrop.
      Draw.gradient(context, 0, 0, width, height, 0, 0xFF05070D, 0xFF0B1220);
      // single smooth vertical wash (no mid-screen glow step or seam)
      if (ClickGui.lowFx) {
         return;
      }

      try {
         int styleId = switch (ClickGui.bgStyle) {
            case MINIMAL -> BgBatch.STYLE_MINIMAL;
            case GRADIENT -> BgBatch.STYLE_GRADIENT;
            case AURORA -> BgBatch.STYLE_AURORA;
            case EMBER -> BgBatch.STYLE_EMBER;
            case CYBER_GRID -> BgBatch.STYLE_CYBER_GRID;
            case SAKURA -> BgBatch.STYLE_SAKURA;
         };
         float phase = ClickGui.reduceMotion ? 0.0F : (float)((double)(System.currentTimeMillis() % BG_LOOP_MS) / (double)BG_LOOP_MS);
         BgBatch.submit(context, 0.0F, 0.0F, (float)width, (float)height, 0.0F, styleId, 0.85F * ClickGui.bgIntensity, phase, Theme.ACCENT, Theme.SECONDARY);
      } catch (Throwable ignored) {
      }

      Draw.rect(context, 0.0F, 0.0F, (float)width, (float)height, 0.0F, Colors.withAlpha(0xFF05070D, 0.22F));
   }

   public static void renderOverlay(Screen screen, DrawContext context, int width, int height, int mouseX, int mouseY, float delta) {
      if (!KynexHudRenderer.isMasterOn()) {
         return;
      }

      if (!logoStarted) {
         logoStarted = true;
         LOGO_FADE.snap(0.0F);
         LOGO_FADE.to(1.0F);
      }

      float reveal = LOGO_FADE.current();
      float s = Math.clamp((float)width / 480.0F, 0.72F, 1.35F);
      float logoW = Math.min((float)width - 36.0F, 270.0F * s);
      float logoH = 70.0F * s;
      float logoX = ((float)width - logoW) * 0.5F;
      float logoY = Math.max(14.0F * s, (float)height * 0.13F);
      // glass plate behind the ZYRIX logo (covers the vanilla logo texture)
      RasterStack.pushLane(context, logoX, logoY, logoW, logoH, 18.0F * s, 0.88F, 0.42F, true, Theme.ACCENT, false);
      Draw.gradient(context, (int)logoX + 8, (int)logoY, (int)logoW - 16, 1, 0, Colors.withAlpha(Theme.ACCENT, 0.55F * reveal), Colors.withAlpha(Theme.ACCENT, 0.0F));
      float logoCenterX = (float)width * 0.5F;
      float logoCenterY = logoY + logoH * 0.5F;
      float logoSize = Math.min(34.0F * s, logoW * 0.22F);
      // shadow + accent gradient text (true centering: Text.drawCentered takes the LEFT x)
      float wordW = Text.width("ZYRIX", logoSize);
      float wordLeft = logoCenterX - wordW * 0.5F;
      Text.drawCenteredX(context, "ZYRIX", logoCenterX + 1.5F * s, logoCenterY + 2.0F * s, logoSize, Colors.withAlpha(0xFF000000, 0.45F * reveal));
      Text.drawCenteredX(context, "ZYRIX", logoCenterX, logoCenterY, logoSize, Colors.withAlpha(Theme.TEXT, reveal));
      float dot = 4.0F * s;
      float dotY = logoCenterY - logoSize * 0.78F;
      Draw.rect(context, wordLeft - dot * 2.0F - 2.0F * s, dotY, dot, dot, dot * 0.5F, Colors.withAlpha(Theme.ACCENT, reveal));
      Text.drawCenteredX(context, "KYNEX CLIENT", logoCenterX, logoCenterY + logoSize * 0.72F, 5.8F * s, Colors.withAlpha(Theme.MUTED, 0.9F * reveal));

      ClickableWidget hovered = null;
      for (Element element : screen.children()) {
         if (element instanceof ClickableWidget widget && widget.visible
            && mouseX >= widget.getX() && mouseX < widget.getRight() && mouseY >= widget.getY() && mouseY < widget.getBottom()) {
            hovered = widget;
         }
      }

      int hoveredId = hovered == null ? -1 : System.identityHashCode(hovered);
      if (hoveredId != lastButtonId) {
         lastButtonId = hoveredId;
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
         int id = System.identityHashCode(widget);
         HaloStore hover = HOVERS.computeIfAbsent(id, k -> new HaloStore(0.0F, 140, HaloStore.MipClock.EASE_OUT_CUBIC));
         boolean over = widget == hovered && widget.active;
         hover.to(over ? 1.0F : 0.0F);
         float hv = hover.current();
         boolean on = widget.active;
         if (w <= 30.0F) {
            // tiny square icon buttons (language / accessibility): same glass skin + redrawn vanilla icon
            float radius = Math.min(w, h) * 0.32F;
            Draw.rect(context, x - 1.0F, y - 1.0F, w + 2.0F, h + 2.0F, 0.0F, Colors.withAlpha(0xFF05070D, 0.98F));
            RasterStack.pushLane(context, x, y, w, h, radius, on ? 0.82F + 0.12F * hv : 0.5F, on ? 0.18F + 0.5F * hv : 0.10F, true, Theme.ACCENT, false);
            Draw.rect(context, x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, radius, Colors.withAlpha(0xFF0B101C, on ? 0.90F : 0.70F));
            if (hv > 0.01F) {
               Draw.rect(context, x, y, w, h, radius, Colors.withAlpha(Theme.ACCENT, 0.16F * hv));
            }

            // redraw the icon with the Kynex material font (globe = language, person = accessibility)
            int codepoint = x < (float)width * 0.5F ? 0xE394 : 0xE84E;
            float iconSize = Math.min(w, h) * 0.58F;
            int iconColor = !on ? Colors.withAlpha(Theme.MUTED, 0.55F) : Colors.lerp(Theme.MUTED, Theme.TEXT, hv);
            Draw.icon(context, codepoint, x + (w - iconSize) * 0.5F, y + (h - iconSize) * 0.5F, iconSize, iconColor);
            continue;
         }

         float radius = Math.min(h * 0.5F, 9.0F * s);
         // opaque square mask over the whole vanilla widget (hides its gray frame, corners + label)
         Draw.rect(context, x - 1.0F, y - 1.0F, w + 2.0F, h + 2.0F, 0.0F, Colors.withAlpha(0xFF05070D, 0.98F));
         RasterStack.pushLane(context, x, y, w, h, radius, on ? 0.82F + 0.12F * hv : 0.5F, on ? 0.18F + 0.5F * hv : 0.10F, true, Theme.ACCENT, false);
         Draw.rect(context, x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, radius, Colors.withAlpha(0xFF0B101C, on ? 0.90F : 0.70F));
         if (hv > 0.01F) {
            Draw.rect(context, x, y, w, h, radius, Colors.withAlpha(Theme.ACCENT, 0.16F * hv));
         }

         if (w > 30.0F) {
            String label = widget.getMessage().getString();
            float size = Math.clamp(h * 0.38F, 6.0F, 9.0F);
            label = Text.fit(label, w - 12.0F, size);
            int color = !on ? Colors.withAlpha(Theme.MUTED, 0.55F) : Colors.lerp(Theme.MUTED, Theme.TEXT, hv);
            Text.drawCenteredX(context, label, x + w * 0.5F, y + h * 0.5F, size, color);
         }
      }

      // Top-right ClickGui / Theme quick pills (vanilla buttons untouched)
      float bw = 62.0F * s;
      float bh = 18.0F * s;
      guiW = bw;
      guiH = bh;
      guiX = (float)width - 12.0F * s - bw - 6.0F * s - bw;
      guiY = 10.0F * s;
      themeX = (float)width - 12.0F * s - bw;
      themeY = guiY;
      themeW = bw;
      themeH = bh;
      boolean guiOver = mouseX >= guiX && mouseX < guiX + guiW && mouseY >= guiY && mouseY < guiY + guiH;
      boolean themeOver = mouseX >= themeX && mouseX < themeX + themeW && mouseY >= themeY && mouseY < themeY + themeH;
      drawPill(context, guiX, guiY, guiW, guiH, "ClickGUI", guiOver, s);
      drawPill(context, themeX, themeY, themeW, themeH, "Themes", themeOver, s);

      // clean footer bar: hides stray vanilla footer pixels and redraws version + copyright
      MinecraftClient mc = MinecraftClient.getInstance();
      Draw.rect(context, 0.0F, (float)height - 30.0F, (float)width, 30.0F, 0.0F, Colors.withAlpha(0xFF05070D, 0.94F));
      String version = "Minecraft " + net.minecraft.SharedConstants.getGameVersion().name();
      String versionType = mc.getVersionType();
      if (!"release".equalsIgnoreCase(versionType)) {
         version = version + "/" + versionType;
      }
      if (MinecraftClient.getModStatus().isModded()) {
         version = version + " (Modded)";
      }
      context.drawTextWithShadow(mc.textRenderer, version, 2, height - 10, 0xFFFFFFFF);
      String copyright = "Copyright Mojang AB. Do not distribute!";
      context.drawTextWithShadow(mc.textRenderer, copyright, width - mc.textRenderer.getWidth(copyright) - 2, height - 10, 0xFFFFFFFF);
   }

   private static void drawPill(DrawContext context, float x, float y, float w, float h, String label, boolean hovered, float s) {
      Draw.rect(context, x, y, w, h, 0.0F, Colors.withAlpha(0xFF05070D, 0.94F));
      RasterStack.pushLane(context, x, y, w, h, h * 0.5F, hovered ? 0.94F : 0.80F, hovered ? 0.6F : 0.22F, true, Theme.ACCENT, false);
      if (hovered) {
         Draw.rect(context, x, y, w, h, h * 0.5F, Colors.withAlpha(Theme.ACCENT, 0.16F));
      }
      Text.drawCenteredX(context, label, x + w * 0.5F, y + h * 0.5F, 6.5F * s, hovered ? Theme.TEXT : Theme.MUTED);
   }

   public static boolean mouseClicked(Screen screen, Click click) {
      if (!KynexHudRenderer.isMasterOn()) {
         return false;
      }

      MinecraftClient client = MinecraftClient.getInstance();
      if (click.x() >= (double)guiX && click.x() < (double)(guiX + guiW) && click.y() >= (double)guiY && click.y() < (double)(guiY + guiH)) {
         UiSounds.click();
         client.setScreen(new ClickGui());
         return true;
      }

      if (click.x() >= (double)themeX && click.x() < (double)(themeX + themeW) && click.y() >= (double)themeY && click.y() < (double)(themeY + themeH)) {
         UiSounds.click();
         ClickGui gui = new ClickGui();
         client.setScreen(gui);
         gui.openTab("THEME");
         return true;
      }

      return false;
   }
}
