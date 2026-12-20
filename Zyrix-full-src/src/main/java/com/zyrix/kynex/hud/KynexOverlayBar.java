package com.zyrix.kynex.hud;

import com.zyrix.client.mixins.AccessorInGameHud;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.TextColor;
import org.joml.Matrix3x2fStack;

/**
 * Kynex ActionBar / Title / Subtitle overlay. Vanilla text is hidden by
 * MixinInGameHud while the Kynex HUD is active; this class draws the action
 * bar as a frosted glass pill above the hotbar / status bars and the title
 * pair with a subtle fade + scale animation, preserving server Text colours.
 */
public final class KynexOverlayBar {
   private static final int DEFAULT_TEXT = 0xFFFFFFFF;
   private static final long OVERLAY_FADE_IN_MS = 150L;
   private static final float ACTION_FADE_OUT_TICKS = 20.0F;

   private static net.minecraft.text.Text lastOverlay;
   private static long overlayShownAt;
   /** Current Title/Subtitle alpha (0 when hidden); read by KynexCrosshair. */
   private static float titleAlpha;

   private KynexOverlayBar() {
   }

   /** Alpha of the Title/Subtitle cluster during the last frame (0 when hidden). */
   public static float titleAlpha() {
      return titleAlpha;
   }

   public static void render(DrawContext context, MinecraftClient client, float tickDelta) {
      titleAlpha = 0.0F;
      if (client.inGameHud == null || client.player == null) {
         KynexHudState.setHudElement("overlayBar", false);
         return;
      }

      AccessorInGameHud hud = (AccessorInGameHud)client.inGameHud;
      boolean drawn = false;
      long nowMs = System.currentTimeMillis();
      float s = UiScale.current().factor();
      int width = client.getWindow().getScaledWidth();
      int height = client.getWindow().getScaledHeight();
      float centerX = (float)width * 0.5F;

      // ---- ActionBar: glass pill above the hotbar / status bars ----------
      net.minecraft.text.Text overlay = hud.zyrix$overlayMessage();
      int overlayRemaining = hud.zyrix$overlayRemaining();
      if (overlay != null && overlayRemaining > 0) {
         if (lastOverlay == null || !lastOverlay.equals(overlay)) {
            lastOverlay = overlay;
            overlayShownAt = nowMs;
         }

         float remaining = (float)overlayRemaining - tickDelta;
         float fadeIn = smoothStep(Math.clamp((float)(nowMs - overlayShownAt) / (float)OVERLAY_FADE_IN_MS, 0.0F, 1.0F));
         float fadeOut = smoothStep(Math.clamp(remaining / ACTION_FADE_OUT_TICKS, 0.0F, 1.0F));
         float alpha = fadeIn * fadeOut;
         if (alpha > 0.01F) {
            List<Text.Span> spans = spansOf(overlay, DEFAULT_TEXT);
            float textSize = 7.5F * s;
            float textW = spansWidth(spans, textSize);
            float pillH = 18.0F * s;
            float pillW = Math.max(48.0F * s, textW + 20.0F * s);
            float pillX = centerX - pillW * 0.5F;
            // bottom edge sits above the armor / health / exp stack (h-44*s)
            float pillY = (float)height - 50.0F * s - pillH + (1.0F - fadeIn) * 3.0F * s;
            RasterStack.pushLane(context, pillX, pillY, pillW, pillH, pillH * 0.5F, 0.78F * alpha, 0.35F * alpha, true, Theme.ACCENT, false);
            final float textCenterY = pillY + pillH * 0.5F;
            Opacity.with(alpha, () -> drawSpansCentered(context, spans, centerX, textCenterY, textSize, 0.5F * s));
            drawn = true;
         }
      } else {
         lastOverlay = null;
      }

      // ---- Title / Subtitle: fade + gentle scale -------------------------
      net.minecraft.text.Text title = hud.zyrix$title();
      int titleRemainTicks = hud.zyrix$titleRemainTicks();
      if (title != null && titleRemainTicks > 0) {
         int fadeInTicks = Math.max(1, hud.zyrix$titleFadeInTicks());
         int stayTicks = Math.max(0, hud.zyrix$titleStayTicks());
         int fadeOutTicks = Math.max(1, hud.zyrix$titleFadeOutTicks());
         // Interpolate with the sub-tick remainder (not the integer tick count)
         // and ease the result, so the entrance / exit fades smoothly instead of
         // stepping or flickering once per server tick.
         float remain = (float)titleRemainTicks - tickDelta;
         float rawAlpha = 1.0F;
         if (remain > (float)(fadeOutTicks + stayTicks)) {
            float elapsedIn = (float)(fadeInTicks + stayTicks + fadeOutTicks) - remain;
            rawAlpha = Math.clamp(elapsedIn / (float)fadeInTicks, 0.0F, 1.0F);
         } else if (remain < (float)fadeOutTicks) {
            rawAlpha = Math.clamp(remain / (float)fadeOutTicks, 0.0F, 1.0F);
         }
         float alpha = smoothStep(rawAlpha);
         titleAlpha = alpha;
         if (alpha > 0.01F) {
            float elapsed = (float)(fadeInTicks + stayTicks + fadeOutTicks) - remain;
            float inProgress = Math.clamp(elapsed / (float)fadeInTicks, 0.0F, 1.0F);
            float titleSize = 21.0F * s;
            float subtitleSize = 10.0F * s;
            float titleY = (float)height * 0.5F - 24.0F * s;
            float subtitleY = (float)height * 0.5F;
            float titleScale = 0.94F + 0.06F * KynexHudMath.easeOutCubic(inProgress) + 0.015F * (1.0F - alpha);
            float subtitleScale = 0.96F + 0.04F * KynexHudMath.easeOutCubic(inProgress) + 0.01F * (1.0F - alpha);

            List<Text.Span> titleSpans = spansOf(title, DEFAULT_TEXT);
            net.minecraft.text.Text subtitle = hud.zyrix$subtitle();
            List<Text.Span> subtitleSpans = subtitle == null ? null : spansOf(subtitle, DEFAULT_TEXT);

            // Soft glass pill behind the cluster, so the title never competes
            // with trees / sky behind it. Shares the same alpha as the text.
            float titleW = spansWidth(titleSpans, titleSize) * titleScale;
            float titleH = titleSize * titleScale;
            float clusterTop = titleY - titleH * 0.5F;
            float clusterBottom = titleY + titleH * 0.5F;
            float clusterW = titleW;
            if (subtitleSpans != null) {
               float subtitleW = spansWidth(subtitleSpans, subtitleSize) * subtitleScale;
               float subtitleH = subtitleSize * subtitleScale;
               clusterW = Math.max(clusterW, subtitleW);
               clusterBottom = Math.max(clusterBottom, subtitleY + subtitleH * 0.5F);
            }
            float padX = 16.0F * s;
            float padY = 8.0F * s;
            float pillW = clusterW + padX * 2.0F;
            float pillH = (clusterBottom - clusterTop) + padY * 2.0F;
            float pillX = centerX - pillW * 0.5F;
            float pillY = clusterTop - padY;
            RasterStack.pushLane(context, pillX, pillY, pillW, pillH, Math.min(pillH * 0.5F, 14.0F * s), 0.42F * alpha, 0.26F * alpha, true, Theme.ACCENT, false);

            final float titleCenterY = titleY;
            final float titleScaleValue = titleScale;
            Opacity.with(alpha, () -> drawScaledSpans(context, titleSpans, centerX, titleCenterY, titleSize, titleScaleValue, 0.7F * s));

            if (subtitleSpans != null) {
               final float subtitleCenterY = subtitleY;
               final float subtitleScaleValue = subtitleScale;
               Opacity.with(alpha, () -> drawScaledSpans(context, subtitleSpans, centerX, subtitleCenterY, subtitleSize, subtitleScaleValue, 0.5F * s));
            }

            drawn = true;
         }
      }

      KynexHudState.setHudElement("overlayBar", drawn);
   }

   /** Flattens a server Text tree into coloured spans, preserving style colours. */
   private static List<Text.Span> spansOf(net.minecraft.text.Text text, int defaultColor) {
      List<Text.Span> spans = new ArrayList<>();
      if (text == null) {
         return spans;
      }

      text.visit((style, string) -> {
         if (!string.isEmpty()) {
            TextColor styleColor = style.getColor();
            int color = styleColor == null ? defaultColor : 0xFF000000 | styleColor.getRgb();
            spans.add(new Text.Span(string, color));
         }
         return Optional.empty();
      }, Style.EMPTY);
      return spans;
   }

   private static float spansWidth(List<Text.Span> spans, float size) {
      float width = 0.0F;
      for (Text.Span span : spans) {
         width += Text.width(span.text(), size);
      }
      return width;
   }

   private static void drawSpansCentered(DrawContext context, List<Text.Span> spans, float centerX, float centerY, float size, float shadowOffset) {
      float totalW = spansWidth(spans, size);
      float x = centerX - totalW * 0.5F;
      float baseline = Text.centeredBaseline("", size, centerY);
      // soft shadow first so formatted text stays readable on bright skies
      Text.draw(context, shadowSpans(spans, 0.55F), x + shadowOffset * 0.5F, baseline + shadowOffset, size);
      Text.draw(context, spans, x, baseline, size);
   }

   private static void drawScaledSpans(DrawContext context, List<Text.Span> spans, float centerX, float centerY, float size, float scale, float shadowOffset) {
      Matrix3x2fStack matrices = context.getMatrices();
      matrices.pushMatrix();
      try {
         matrices.translate(centerX, centerY);
         matrices.scale(scale, scale);
         drawSpansCentered(context, spans, 0.0F, 0.0F, size, shadowOffset);
      } finally {
         matrices.popMatrix();
      }
   }

   private static List<Text.Span> shadowSpans(List<Text.Span> spans, float alpha) {
      List<Text.Span> shadow = new ArrayList<>(spans.size());
      int color = Colors.withAlpha(0xFF000000, alpha);
      for (Text.Span span : spans) {
         shadow.add(new Text.Span(span.text(), color));
      }
      return shadow;
   }

   private static float smoothStep(float t) {
      return t * t * (3.0F - 2.0F * t);
   }
}
