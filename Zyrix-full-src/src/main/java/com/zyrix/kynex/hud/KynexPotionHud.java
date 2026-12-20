package com.zyrix.kynex.hud;

import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;

/**
 * Kynex PotionHUD port (dev.koifih.client.module.impl.hud.PotionHUD, 3.3.6):
 * the left-center list of active effects. Defaults match Kynex: Soft Card
 * style (20px frosted pills), Hide Vanilla Icons = true, Show Icon = true,
 * Sort By Duration = true, Compact = false, Background = false.
 *
 * Columns are fixed: icon (18px) | name + roman numeral ("Strength II") |
 * right-aligned timer column ("2:15", "∞" for infinite effects).
 */
public final class KynexPotionHud {
   private static final boolean SOFT_CARD = true;
   private static final boolean SHOW_ICON = true;
   private static final boolean SORT_BY_DURATION = true;
   private static final boolean COMPACT = false;
   private static final boolean BACKGROUND = false;
   private static final int HARMFUL_TEXT = 0xFFFFC2C2;

   private static final Map<Identifier, float[]> ROWS = new HashMap<>();
   private static long lastFrame;
   private static float pulseTime;

   private KynexPotionHud() {
   }

   public static void render(DrawContext context, MinecraftClient client, int width, int height) {
      if (client.player == null) {
         return;
      }

      List<StatusEffectInstance> effects = new ArrayList<>(client.player.getStatusEffects());
      KynexHudState.setHudElement("potions", !effects.isEmpty());
      if (effects.isEmpty()) {
         ROWS.clear();
         return;
      }

      long now = System.nanoTime();
      float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastFrame) / 1.0E9F);
      lastFrame = now;
      pulseTime = (pulseTime + dt) % 3600.0F;
      float s = UiScale.current().factor();
      if (SORT_BY_DURATION) {
         effects.sort(Comparator.comparingInt(e -> isInfinite(e) ? Integer.MAX_VALUE : e.getDuration()));
      } else {
         effects.sort(Comparator.comparing(e -> e.getEffectType().value().getName().getString()));
      }

      boolean compact = COMPACT;
      boolean showIcon = SHOW_ICON || compact;
      float rowH = (compact ? 16.0F : 20.0F) * s;
      float gap = SOFT_CARD ? 0.0F : 3.0F * s;
      float pad = 4.0F * s;
      float iconW = showIcon ? 18.0F * s + (compact ? 4.0F : 5.0F) * s : 0.0F;
      float nameColW = 0.0F;
      float timerColW = 0.0F;
      float[] reveals = new float[effects.size()];
      for (int i = 0; i < effects.size(); i++) {
         StatusEffectInstance effect = effects.get(i);
         if (!compact) {
            nameColW = Math.max(nameColW, Text.width(label(effect), 7.5F * s));
         }
         timerColW = Math.max(timerColW, timerWidth(client, effect, s));
         Identifier key = effectKey(effect);
         float[] state = ROWS.computeIfAbsent(key, k -> new float[]{0.0F});
         state[0] = Math.min(1.0F, state[0] + dt * 7.5F);
         reveals[i] = state[0];
      }

      ROWS.keySet().removeIf(key -> effects.stream().noneMatch(e -> effectKey(e).equals(key)));
      float panelW = pad + iconW + (compact ? 0.0F : nameColW + 10.0F * s) + timerColW + 6.0F * s;
      float totalH = effects.size() * rowH + (effects.size() - 1) * gap + (SOFT_CARD ? 0.0F : 2.0F * pad);
      float x = 4.0F;
      float y = (float)height / 2.0F - totalH / 2.0F;
      if (BACKGROUND && !SOFT_CARD) {
         RasterStack.pushLane(context, x, y, panelW + 2.0F * pad, totalH, 9.0F * s, 0.78F, 0.30F, false, Theme.ACCENT, false);
      }

      float rowY = y + (SOFT_CARD ? 0.0F : pad);
      for (int i = 0; i < effects.size(); i++) {
         StatusEffectInstance effect = effects.get(i);
         float reveal = KynexHudMath.easeOutBack(reveals[i]);
         float alpha = Math.max(0.0F, Math.min(1.0F, reveals[i]));
         float slide = (1.0F - reveal) * 6.0F * s;
         float rx = SOFT_CARD ? x : x + pad;
         float ry = rowY + slide;
         float rowW = panelW;
         float cardY = rowY + slide;
         if (SOFT_CARD) {
            Opacity.with(alpha, () -> RasterStack.pushLane(context, x, cardY, rowW, rowH, rowH / 2.0F, 0.62F, 0.30F, false, Theme.ACCENT, false));
         }

         float midY = ry + rowH / 2.0F;
         float iconX = rx + pad;
         if (showIcon) {
            Identifier sprite = InGameHud.getEffectTexture(effect.getEffectType());
            int icon = Math.round(18.0F * s * (compact ? 0.8F : 1.0F));
            if (sprite != null) {
               context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, sprite, Math.round(iconX), Math.round(midY - (float)icon / 2.0F), icon, icon);
            }
         }

         float labelX = iconX + iconW;
         if (!compact) {
            boolean beneficial = effect.getEffectType().value().isBeneficial();
            String labelText = label(effect);
            Opacity.with(alpha, () -> KynexHudMath.textLeft(context, labelText, labelX, midY, 7.5F * s, beneficial ? 0xFFFFFFFF : HARMFUL_TEXT));
         }

         int timerColor = Colors.withAlpha(Theme.TEXT, 0.7F);
         if (!isInfinite(effect) && effect.getDuration() <= 200) {
            int base = effect.getDuration() <= 100 ? 0xFFF87171 : 0xFFF5A623;
            timerColor = Colors.withAlpha(base, 0.65F + 0.35F * (float)Math.sin((double)pulseTime * 7.0));
         }

         float timerX = rx + rowW - 6.0F * s - timerWidth(client, effect, s);
         int finalTimerColor = timerColor;
         float finalTimerX = timerX;
         Opacity.with(alpha, () -> {
            if (isInfinite(effect)) {
               drawInfinity(context, client, finalTimerX, midY, s, finalTimerColor);
            } else {
               KynexHudMath.textLeft(context, timer(effect), finalTimerX, midY, 6.5F * s, finalTimerColor);
            }
         });
         rowY += rowH + gap;
      }
   }

   private static float timerWidth(MinecraftClient client, StatusEffectInstance effect, float s) {
      if (isInfinite(effect)) {
         return (float)client.textRenderer.getWidth("∞") * (6.5F * s / 9.0F);
      }
      return Text.width(timer(effect), 6.5F * s);
   }

   /** The MSDF atlas has no U+221E glyph, so the infinity sign uses the vanilla font at the same size. */
   private static void drawInfinity(DrawContext context, MinecraftClient client, float x, float centerY, float s, int color) {
      float k = 6.5F * s / 9.0F;
      context.getMatrices().pushMatrix();
      try {
         context.getMatrices().translate(x, centerY - 4.5F * k);
         context.getMatrices().scale(k, k);
         context.drawText(client.textRenderer, "∞", 0, 0, color, false);
      } finally {
         context.getMatrices().popMatrix();
      }
   }

   private static boolean isInfinite(StatusEffectInstance effect) {
      return effect.isInfinite() || effect.getDuration() <= 0;
   }

   private static Identifier effectKey(StatusEffectInstance effect) {
      Identifier id = net.minecraft.registry.Registries.STATUS_EFFECT.getId(effect.getEffectType().value());
      return id == null ? Identifier.of("minecraft", "unknown") : id;
   }

   private static String label(StatusEffectInstance effect) {
      String name = effect.getEffectType().value().getName().getString();
      return effect.getAmplifier() <= 0 ? name : name + " " + roman(effect.getAmplifier() + 1);
   }

   private static String roman(int value) {
      String[] numerals = new String[]{"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
      return value >= 1 && value <= 10 ? numerals[value] : Integer.toString(value);
   }

   private static String timer(StatusEffectInstance effect) {
      return isInfinite(effect) ? "∞" : clock(effect.getDuration() / 20);
   }

   private static String clock(int seconds) {
      int h = seconds / 3600;
      int m = seconds / 60 % 60;
      int s = seconds % 60;
      return h > 0 ? String.format("%d:%02d:%02d", h, m, s) : String.format("%d:%02d", m, s);
   }
}
