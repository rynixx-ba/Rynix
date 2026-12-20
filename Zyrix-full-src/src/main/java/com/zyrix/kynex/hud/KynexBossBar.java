package com.zyrix.kynex.hud;

import com.zyrix.client.mixins.AccessorBossBarHud;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.entity.boss.BossBar;

/**
 * Kynex CustomBossBar port (dev.koifih.client.module.impl.hud.CustomBossBar):
 * up to three 24px glass bars stacked at the top centre with the boss name,
 * interpolated progress, glow + gloss, notches and a "+N" overflow pill.
 * The vanilla boss bar pass is cancelled by BossBarMixin.
 */
public final class KynexBossBar {
   private static final int MAX_BARS = 3;
   private static final float BAR_H = 24.0F;
   private static final Map<UUID, float[]> STATE = new HashMap<>();
   private static long lastFrame;

   private KynexBossBar() {
   }

   /** True while the vanilla boss-bar hud has at least one bar. */
   public static boolean hasVisibleBars(MinecraftClient client) {
      return client.inGameHud != null && !((AccessorBossBarHud)client.inGameHud.getBossBarHud()).zyrix$bossBars().isEmpty();
   }

   public static void render(DrawContext context, MinecraftClient client) {
      if (client.world == null || client.player == null) {
         return;
      }

      Collection<ClientBossBar> bars = ((AccessorBossBarHud)client.inGameHud.getBossBarHud()).zyrix$bossBars().values();
      if (bars.isEmpty()) {
         STATE.clear();
         return;
      }

      long now = System.nanoTime();
      float dt = lastFrame == 0L ? 0.016F : Math.min(0.1F, (float)(now - lastFrame) / 1.0E9F);
      float time = (float)(now % 1_000_000_000L) / 1.0E9F + (float)(now / 1_000_000_000L % 1000L);
      lastFrame = now;
      float scale = UiScale.current().factor();
      int width = client.getWindow().getScaledWidth();
      int height = client.getWindow().getScaledHeight();
      float center = (float)width / 2.0F;
      float y = 4.0F;
      int shown = 0;
      List<ClientBossBar> list = new ArrayList<>(bars);
      STATE.keySet().removeIf(id -> list.stream().noneMatch(b -> b.getUuid().equals(id)));

      for (ClientBossBar bar : list) {
         if (shown >= MAX_BARS || y + BAR_H * scale > (float)height / 3.0F + BAR_H * scale) {
            break;
         }

         float target = Math.max(0.0F, Math.min(1.0F, bar.getPercent()));
         float[] state = STATE.computeIfAbsent(bar.getUuid(), id -> new float[]{target, time});
         state[0] = KynexHudMath.smooth(state[0], target, 10.0F, dt);
         float appear = Math.max(0.0F, Math.min(1.0F, (time - state[1]) / 0.25F));
         float nameW = client.textRenderer.getWidth(bar.getName());
         float barW = Math.max(170.0F, nameW + 30.0F);
         float x = center - barW * scale / 2.0F;
         float barY = y - (1.0F - appear) * 5.0F;
         int color = barColor(bar.getColor());
         float progress = state[0];
         Opacity.with(appear, () -> {
            RasterStack.pushLane(context, x, barY, barW * scale, BAR_H * scale, 8.0F * scale, 0.62F, 0.34F, false, Theme.ACCENT, false);
            context.getMatrices().pushMatrix();

            try {
               context.getMatrices().translate(x, barY);
               context.getMatrices().scale(scale, scale);
               int textColor = (Math.max(4, Math.round(255.0F * appear)) << 24) | 0xFFFFFF;
               context.drawTextWithShadow(client.textRenderer, bar.getName(), Math.round((barW - nameW) / 2.0F), 5, textColor);
               float trackX = 12.0F;
               float trackW = barW - 24.0F;
               float trackY = 16.5F;
               float fillW = Math.max(3.5F, trackW * progress);
               Draw.rect(context, trackX, trackY, trackW, 3.5F, 1.75F, Colors.withAlpha(0xFFFFFFFF, 0.13F));
               if (progress > 0.001F) {
                  float glow = 0.22F + 0.08F * (float)Math.sin(time * 3.0F);
                  Draw.rect(context, trackX - 1.5F, trackY - 1.5F, fillW + 3.0F, 6.5F, 3.25F, Colors.withAlpha(color, glow));
                  Draw.rect(context, trackX, trackY, fillW, 3.5F, 1.75F, color);
                  Draw.rect(context, trackX + 1.0F, trackY + 0.4F, Math.max(0.0F, fillW - 2.0F), 0.9F, 0.45F, Colors.withAlpha(0xFFFFFFFF, 0.38F));
               }

               int notches = notches(bar.getStyle());
               for (int i = 1; i < notches; i++) {
                  Draw.rect(context, trackX + trackW * (float)i / (float)notches - 0.4F, trackY, 0.8F, 3.5F, 0.0F, Colors.withAlpha(0xFF000000, 0.35F));
               }
            } finally {
               context.getMatrices().popMatrix();
            }
         });
         y += 28.0F * scale;
         shown++;
      }

      int overflow = bars.size() - shown;
      if (overflow > 0) {
         String label = Integer.toString(overflow);
         float labelW = com.zyrix.kynex.render.Text.width(label, 6.0F * scale);
         float pillW = labelW + 12.0F * scale;
         float pillH = 11.0F * scale;
         float pillX = center - pillW / 2.0F;
         RasterStack.pushLane(context, pillX, y, pillW, pillH, pillH / 2.0F, 0.6F, 0.3F, false, Theme.ACCENT, false);
         KynexHudMath.textCenter(context, label, center, y + pillH / 2.0F, 6.0F * scale, Colors.withAlpha(Theme.TEXT, 0.85F));
      }
   }

   private static int barColor(BossBar.Color color) {
      return switch (color) {
         case PINK -> 0xFFF472B6;
         case BLUE -> 0xFF60A5FA;
         case RED -> 0xFFF87171;
         case GREEN -> 0xFF4ADE80;
         case YELLOW -> 0xFFFACC15;
         case PURPLE -> 0xFFC084FC;
         case WHITE -> 0xFFE5E7EB;
      };
   }

   private static int notches(BossBar.Style style) {
      return switch (style) {
         case PROGRESS -> 0;
         case NOTCHED_6 -> 6;
         case NOTCHED_10 -> 10;
         case NOTCHED_12 -> 12;
         case NOTCHED_20 -> 20;
      };
   }
}
