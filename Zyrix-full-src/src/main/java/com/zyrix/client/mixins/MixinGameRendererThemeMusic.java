package com.zyrix.client.mixins;

import com.zyrix.client.config.ThemeMusicPlayer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public class MixinGameRendererThemeMusic {
   @Inject(
      method = {"method_3192(Lnet/minecraft/class_9779;Z)V"},
      at = {@At("HEAD")}
   )
   private void zyrix$themeMusicFrame(RenderTickCounter renderTickCounter, boolean zyrixthemeMusicFlag, CallbackInfo callbackInfo) {
      ThemeMusicPlayer.tickMusicSafely();
   }
}
