package com.zyrix.client.mixins;

import com.zyrix.kynex.hud.KynexHudRenderer;
import com.zyrix.kynex.ui.screen.KynexTitleScreen;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.LogoDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SplashTextRenderer;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Custom Kynex title screen: animated glass background, logo plate, glass buttons. */
@Mixin(TitleScreen.class)
public class MixinTitleScreen {
   @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
   private void zyrixTitleBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo callbackInfo) {
      if (KynexHudRenderer.isMasterOn()) {
         Screen screen = (Screen)(Object)this;
         KynexTitleScreen.renderBackground(context, screen.width, screen.height);
         callbackInfo.cancel();
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void zyrixTitleOverlay(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo callbackInfo) {
      Screen screen = (Screen)(Object)this;
      KynexTitleScreen.renderOverlay(screen, context, screen.width, screen.height, mouseX, mouseY, delta);
   }

   /** Kynex title screen: hide the vanilla Minecraft logo (the ZYRIX plate replaces it). */
   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/LogoDrawer;draw(Lnet/minecraft/client/gui/DrawContext;IF)V"))
   private void zyrixTitleHideVanillaLogo(LogoDrawer drawer, DrawContext context, int width, float alpha) {
      if (!KynexHudRenderer.isMasterOn()) {
         drawer.draw(context, width, alpha);
      }
   }

   /** Kynex title screen: hide the yellow vanilla splash text behind the logo plate. */
   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/SplashTextRenderer;render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/client/font/TextRenderer;F)V"))
   private void zyrixTitleHideSplash(SplashTextRenderer splash, DrawContext context, int width, TextRenderer textRenderer, float alpha) {
      if (!KynexHudRenderer.isMasterOn()) {
         splash.render(context, width, textRenderer, alpha);
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void zyrixTitleClick(Click click, boolean doubled, CallbackInfoReturnable<Boolean> callbackInfo) {
      if (KynexTitleScreen.mouseClicked((Screen)(Object)this, click)) {
         callbackInfo.setReturnValue(true);
      }
   }
}
