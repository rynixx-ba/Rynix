package com.zyrix.client.mixins;

import com.zyrix.kynex.ui.screen.KynexHudEditorScreen;
import com.zyrix.kynex.ui.screen.KynexPauseMenu;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Routes the vanilla pause menu through the Kynex glass pause-menu skin. */
@Mixin(GameMenuScreen.class)
public class MixinGameMenuScreen {
   @Inject(method = "init", at = @At("TAIL"))
   private void zyrixPauseEditorButton(CallbackInfo callbackInfo) {
      if (KynexPauseMenu.active()) {
         Screen screen = (Screen)(Object)this;
         ButtonWidget button = ButtonWidget.builder(net.minecraft.text.Text.literal("HUD Editor"),
            widget -> MinecraftClient.getInstance().setScreen(new KynexHudEditorScreen(screen)))
            .dimensions(screen.width / 2 - 60, screen.height - 32, 120, 20)
            .build();
         ((AccessorScreen)screen).zyrix$addDrawableChild(button);
      }
   }

   @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
   private void zyrixPauseBackdrop(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo callbackInfo) {
      if (KynexPauseMenu.active()) {
         KynexPauseMenu.renderBackdrop(context, ((Screen)(Object)this).width, ((Screen)(Object)this).height);
         callbackInfo.cancel();
      }
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void zyrixPauseOverlay(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo callbackInfo) {
      KynexPauseMenu.render((Screen)(Object)this, context, mouseX, mouseY, delta);
   }
}
