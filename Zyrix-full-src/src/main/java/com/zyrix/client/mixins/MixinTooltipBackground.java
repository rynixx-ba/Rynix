package com.zyrix.client.mixins;

import com.zyrix.kynex.ui.screen.KynexTooltip;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps the vanilla purple tooltip frame for the Kynex glass card. */
@Mixin(TooltipBackgroundRenderer.class)
public class MixinTooltipBackground {
   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private static void zyrixGlassTooltip(DrawContext context, int x, int y, int width, int height, Identifier texture, CallbackInfo callbackInfo) {
      if (KynexTooltip.renderCard(context, x, y, width, height)) {
         callbackInfo.cancel();
      }
   }
}
