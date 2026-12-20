package com.zyrix.client.mixins;

import com.zyrix.client.categories.visuals.ShowHUD;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kynex PotionHudMixin port: the vanilla status-effect overlay is suppressed
 * while the Kynex PotionHUD element renders its own glass effect rows.
 */
@Mixin(value = {InGameHud.class}, priority = 1100)
public abstract class PotionHudMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"method_1765(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V"},
      cancellable = true
   )
   private void kynex$hideVanillaEffects(DrawContext drawContext, RenderTickCounter renderTickCounter, CallbackInfo callbackInfo) {
      if (ShowHUD.isPotionHudActive()) {
         callbackInfo.cancel();
      }
   }
}
