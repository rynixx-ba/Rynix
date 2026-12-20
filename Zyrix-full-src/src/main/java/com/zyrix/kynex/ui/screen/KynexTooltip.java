package com.zyrix.kynex.ui.screen;

import com.zyrix.kynex.hud.KynexHudRenderer;
import com.zyrix.kynex.hud.KynexHudState;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

/**
 * Kynex item tooltip card. Vanilla still draws the text / item / lore lines
 * (so every server colour and formatting survives untouched); we replace only
 * the purple-bordered background with a rounded glass card carrying a 2px
 * rarity-coloured accent bar on the left, clamped inside the window.
 */
public final class KynexTooltip {
   private static final int COMMON = 0xFFCBD5E1;
   private static final int UNCOMMON = 0xFFFF55;
   private static final int RARE = 0xFF55FFFF;
   private static final int EPIC = 0xFFFF55FF;
   private static int rarityColor = COMMON;

   private KynexTooltip() {
   }

   public static boolean active() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (!KynexHudRenderer.isMasterOn()) {
         return false;
      }

      return client.player != null || client.world != null || KynexHudState.isClickGuiOpen();
   }

   /** Reads the item name colour (first tooltip line) to pick the rarity accent. */
   public static void capture(List<Text> lines) {
      if (lines == null || lines.isEmpty()) {
         rarityColor = COMMON;
         return;
      }

      Style style = lines.getFirst().getStyle();
      TextColor color = style == null ? null : style.getColor();
      if (color == null) {
         rarityColor = COMMON;
         return;
      }

      int rgb = color.getRgb();
      if ((rgb & 0xFFFFFF) == 0xFFFF55) {
         rarityColor = UNCOMMON;
      } else if ((rgb & 0xFFFFFF) == 0x55FFFF) {
         rarityColor = RARE;
      } else if ((rgb & 0xFFFFFF) == 0xFF55FF) {
         rarityColor = EPIC;
      } else if ((rgb & 0xFFFFFF) == 0xFFFFFF) {
         rarityColor = COMMON;
      } else {
         // custom-coloured item names keep their own accent
         rarityColor = 0xFF000000 | rgb;
      }
   }

   public static void capture(Text line) {
      if (line == null) {
         rarityColor = COMMON;
         return;
      }

      capture(List.of(line));
   }

   /**
    * Draws the glass card in place of the vanilla background. Returns false
    * when the Kynex skin is off (caller falls through to vanilla).
    */
   public static boolean renderCard(DrawContext context, int x, int y, int width, int height) {
      if (!active()) {
         return false;
      }

      int screenW = context.getScaledWindowWidth();
      int screenH = context.getScaledWindowHeight();
      float pad = 8.0F;
      float cardW = (float)width + pad * 2.0F;
      float cardH = (float)height + pad * 2.0F;
      float cardX = Math.clamp((float)x - pad, 2.0F, Math.max(2.0F, (float)screenW - cardW - 2.0F));
      float cardY = Math.clamp((float)y - pad, 2.0F, Math.max(2.0F, (float)screenH - cardH - 2.0F));
      int accent = rarityColor;
      // dark frosted card (theme-tinted edge ring + readable dark body)
      Draw.rect(context, cardX - 1.0F, cardY - 1.0F, cardW + 2.0F, cardH + 2.0F, 8.0F, Colors.withAlpha(Theme.ACCENT, 0.55F));
      Draw.rect(context, cardX, cardY, cardW, cardH, 7.0F, Colors.withAlpha(0xFF080C15, 0.93F));
      Draw.gradient(context, Math.round(cardX) + 8, Math.round(cardY) + 1, Math.round(cardW) - 16, 1, 0,
         Colors.withAlpha(Theme.TEXT, 0.14F), Colors.withAlpha(Theme.TEXT, 0.0F));
      // 2px rarity accent bar along the left edge
      float barH = Math.max(4.0F, cardH - 10.0F);
      Draw.rect(context, cardX + 2.0F, cardY + (cardH - barH) * 0.5F, 2.0F, barH, 1.0F, accent);
      return true;
   }
}
