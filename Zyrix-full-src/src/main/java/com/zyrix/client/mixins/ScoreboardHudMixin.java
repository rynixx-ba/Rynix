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
 * Kynex ScoreboardHudMixin port: the vanilla sidebar is suppressed while a
 * custom scoreboard element is active. Reconciled with Zyrix's
 * MixinScoreboardFakeStats (which hooks the older (DrawContext, Objective)
 * overload): this mixin owns the layer-entry overload.
 */
@Mixin(value = {InGameHud.class}, priority = 1100)
public abstract class ScoreboardHudMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V"},
      cancellable = true,
      require = 0
   )
   private void kynex$customScoreboard(DrawContext drawContext, RenderTickCounter renderTickCounter, CallbackInfo callbackInfo) {
      if (ShowHUD.isCustomScoreboardActive()) {
         callbackInfo.cancel();
      }
   }
}
