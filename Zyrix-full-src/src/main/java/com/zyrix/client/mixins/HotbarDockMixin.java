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
 * Kynex HotbarDockMixin port: the vanilla hotbar is suppressed whenever the
 * Kynex frosted-glass CustomHotbar element is active (ShowHUD renders its own
 * dock - 182x22 r9 glass with interpolated slot selection). Kynex hides only
 * the hotbar background sprites; Zyrix cancels the whole hotbar pass because
 * the dock draws its own items too.
 */
@Mixin(value = {InGameHud.class}, priority = 1100)
public abstract class HotbarDockMixin {
   @Inject(
      at = {@At("HEAD")},
      cancellable = true,
      method = {"method_1759(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V"}
   )
   private void kynex$liftVanillaHotbar(DrawContext context, RenderTickCounter renderTickCounter, CallbackInfo callbackInfo) {
      if (ShowHUD.isSpectatorHidden()) {
         callbackInfo.cancel();
      }
   }
}
