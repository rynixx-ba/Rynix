package com.zyrix.kynex.hud;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/**
 * Kynex minimal crosshair: four thin arms with a soft dark outline for bright
 * backgrounds, a light dynamic gap while moving / swinging, and a short accent
 * tint on hit. Toggle lives on KynexHudRenderer (setCrosshair); the vanilla
 * crosshair is suppressed by MixinInGameHud only while this one is active.
 */
public final class KynexCrosshair {
   private static final long HIT_TINT_MS = 180L;
   private static long hitUntilMs;
   private static long lastFrameNanos;
   private static float spread;

   private KynexCrosshair() {
   }

   public static boolean isEnabled() {
      return KynexHudRenderer.isCrosshairOn();
   }

   public static void setEnabled(boolean value) {
      KynexHudRenderer.setCrosshair(value);
   }

   /** Called when the local player lands an attack; starts the accent hitmarker. */
   public static void onAttack(Entity target) {
      if (target != null) {
         hitUntilMs = System.currentTimeMillis() + HIT_TINT_MS;
      }
   }

   /** True while the custom crosshair replaces the vanilla one. */
   public static boolean shouldHideVanilla() {
      return isEnabled() && KynexHudRenderer.isActive();
   }

   public static void render(DrawContext context, MinecraftClient client, float tickDelta) {
      if (!isEnabled() || !KynexHudRenderer.isActive() || client.player == null || client.currentScreen != null
         || client.options.getPerspective() == null || !client.options.getPerspective().isFirstPerson()
         || client.player.isSpectator() || client.getDebugHud().shouldShowDebugHud()) {
         spread = 0.0F;
         return;
      }

      long nowNanos = System.nanoTime();
      float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float)(nowNanos - lastFrameNanos) / 1.0E9F);
      lastFrameNanos = nowNanos;
      long nowMs = System.currentTimeMillis();
      float hit = Math.clamp((float)(hitUntilMs - nowMs) / (float)HIT_TINT_MS, 0.0F, 1.0F);

      Vec3d velocity = client.player.getVelocity();
      double speed = Math.hypot(velocity.x, velocity.z);
      boolean active = client.player.isSprinting() || speed > 0.06 || client.player.handSwinging || hit > 0.0F;
      spread = KynexHudMath.smooth(spread, active ? 1.0F : 0.0F, 14.0F, dt);
      if (Math.abs(spread) < 0.002F) {
         spread = 0.0F;
      }

      // Step aside while a server Title/Subtitle is on screen so the crosshair
      // never cuts through the big title text; fades back smoothly afterwards.
      float titleAlpha = KynexOverlayBar.titleAlpha();
      float titleFade = 1.0F - Math.clamp((titleAlpha - 0.10F) / 0.35F, 0.0F, 1.0F);
      if (titleFade <= 0.02F) {
         return;
      }

      float s = UiScale.current().factor();
      float cx = (float)client.getWindow().getScaledWidth() * 0.5F;
      float cy = (float)client.getWindow().getScaledHeight() * 0.5F;
      float gap = 4.0F * s + 2.5F * s * spread;
      float length = 8.0F * s;
      float thickness = Math.max(2.5F, 2.5F * s);
      float dot = Math.max(2.0F, 2.0F * s);
      float pad = 0.75F * s;
      int outline = Colors.withAlpha(0xFF000000, 0.52F);
      int color = Colors.lerp(0xFFFFFFFF, Theme.ACCENT, hit * 0.9F);

      final float drawX = cx;
      final float drawY = cy;
      Opacity.with(titleFade, () -> {
         // top / bottom
         arm(context, drawX - thickness * 0.5F, drawY - gap - length, thickness, length, pad, outline, color);
         arm(context, drawX - thickness * 0.5F, drawY + gap, thickness, length, pad, outline, color);
         // left / right
         arm(context, drawX - gap - length, drawY - thickness * 0.5F, length, thickness, pad, outline, color);
         arm(context, drawX + gap, drawY - thickness * 0.5F, length, thickness, pad, outline, color);

         // centre dot
         Draw.rect(context, drawX - dot * 0.5F - pad, drawY - dot * 0.5F - pad, dot + pad * 2.0F, dot + pad * 2.0F, (dot + pad * 2.0F) * 0.5F, outline);
         Draw.rect(context, drawX - dot * 0.5F, drawY - dot * 0.5F, dot, dot, dot * 0.5F, color);
      });
   }

   private static void arm(DrawContext context, float x, float y, float width, float height, float pad, int outline, int color) {
      Draw.rect(context, x - pad, y - pad, width + pad * 2.0F, height + pad * 2.0F, Math.min(width, height) * 0.5F + pad, outline);
      Draw.rect(context, x, y, width, height, Math.min(width, height) * 0.5F, color);
   }
}
