package com.zyrix.client.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zyrix.client.categories.visuals.ShowHUD;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kynex StatusBarsMixin port: while a custom status-bar element is active the
 * vanilla health / hunger / experience bars are suppressed. The gate is the
 * ShowHUD CustomStatusBars seam ({@link ShowHUD#isCustomBarsActive()}) - the
 * Kynex visual module itself is not ported yet, so vanilla bars keep rendering.
 */
@Mixin(value = {InGameHud.class}, priority = 1100)
public abstract class StatusBarsMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"method_1760(Lnet/minecraft/class_332;)V"},
      cancellable = true,
      require = 0
   )
   private void kynex$customStatusBars(DrawContext drawContext, CallbackInfo callbackInfo) {
      if (ShowHUD.isCustomBarsActive()) {
         callbackInfo.cancel();
      }
   }

   @ModifyExpressionValue(
      method = {"method_55805(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V", "method_70842()Lnet/minecraft/class_329$class_11220;"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_636;method_2913()Z"
      )}
   )
   private boolean kynex$customExperienceBar(boolean original) {
      return original && !ShowHUD.isCustomBarsActive();
   }
}
