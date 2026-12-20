package com.zyrix.client.hud;

import com.zyrix.client.categories.theme.ThemeCustomizer;
import com.zyrix.client.gui.MatrixPeekUtilsRender;
import com.zyrix.client.gui.ThemeEngine;
import com.zyrix.client.render.KawaseGpu;
import com.zyrix.client.render.ZyrixRoundedUtils;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Shared Kynex glass panel primitive: one rounded panel with the shared
 * once-per-frame kawase blur as its backdrop (the GuiGlassCaptureMixin /
 * MaskPass equivalent for HUD elements). The 7 ClickGUI glassmorphism pills
 * drive it live: "Always" is the master switch, Acrylic / Sharp Glass scale
 * the blur strength.
 */
public final class GlassPanels {
   private static final int PANEL_FILL = 0x94141414;
   private static final int PANEL_BORDER = 0x33FFFFFF;

   private GlassPanels() {
   }

   /** Glass master switch from the Theme Customizer ("Always" pill). */
   public static boolean isGlassEnabled() {
      ThemeCustomizer theme = ThemeCustomizer.singleton;
      return theme != null && theme.glassAlways.isEnabled();
   }

   /**
    * Draws a frosted glass panel: the blurred game behind the panel (from the
    * shared blur FBO), then a translucent fill and a soft 1px border.
    */
   public static void drawGlassPanel(DrawContext context, MatrixStack matrixStack, float x, float y, float w, float h, float radius) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (isGlassEnabled() && ThemeEngine.isBlurEnabled() && client.getFramebuffer() != null) {
         ThemeCustomizer theme = ThemeCustomizer.singleton;
         float radiusSetting = ThemeEngine.getBlurRadius();
         float strength = theme.glassSharp.isEnabled()
            ? radiusSetting * 0.6F
            : (theme.glassAcrylic.isEnabled() ? radiusSetting * 2.0F : radiusSetting);
         GpuTextureView blur = KawaseGpu.getSharedBlur(
            client.getFramebuffer().getColorAttachment(),
            client.getFramebuffer().getColorAttachmentView(),
            client.getWindow().getFramebufferWidth(),
            client.getWindow().getFramebufferHeight(),
            strength
         );
         if (blur != null) {
            float sw = ZyrixRoundedUtils.scaledWidth > 0.0F ? ZyrixRoundedUtils.scaledWidth : (float)client.getWindow().getScaledWidth();
            float sh = ZyrixRoundedUtils.scaledHeight > 0.0F ? ZyrixRoundedUtils.scaledHeight : (float)client.getWindow().getScaledHeight();
            ZyrixRoundedUtils.handleTextureColor(
               matrixStack.peek().getPositionMatrix(),
               x,
               y,
               x + w,
               y + h,
               x / sw,
               1.0F - y / sh,
               (x + w) / sw,
               1.0F - (y + h) / sh,
               blur,
               radius,
               0.86F
            );
         }
      }

      MatrixPeekUtilsRender.render(context, (int)x, (int)y, (int)w, (int)h, (int)radius, PANEL_FILL, PANEL_BORDER);
   }
}
