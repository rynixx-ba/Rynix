package com.zyrix.client.mixins;

import com.zyrix.client.categories.visuals.ShowHUD;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kynex BossBarMixin port: the vanilla boss bars are suppressed while a
 * custom glass boss-bar element is active (ShowHUD seam).
 */
@Mixin({BossBarHud.class})
public abstract class BossBarMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"render(Lnet/minecraft/client/gui/DrawContext;)V"},
      cancellable = true
   )
   private void kynex$glassBossBars(DrawContext context, CallbackInfo callbackInfo) {
      if (ShowHUD.isCustomBossBarActive()) {
         callbackInfo.cancel();
      }
   }
}
