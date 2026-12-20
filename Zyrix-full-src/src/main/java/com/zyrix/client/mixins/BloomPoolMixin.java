package com.zyrix.client.mixins;

import com.zyrix.client.gui.GlassIntroPass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Kynex BloomPoolMixin port: the screen handed to the game is routed through
 * the glass intro pass. Kynex swaps ClickGui for a one-frame MaskPass warmup;
 * Zyrix's equivalent resets the blur-fallback flag every time the ClickGUI
 * opens so the frosted FBO chain retries fresh (no stale flat fallback).
 */
@Mixin({MinecraftClient.class})
public abstract class BloomPoolMixin {
   @ModifyVariable(
      method = {"setScreen(Lnet/minecraft/client/gui/screen/Screen;)V"},
      at = {@At("HEAD")},
      argsOnly = true
   )
   private Screen kynex$glassIntroPass(Screen screen) {
      return GlassIntroPass.wrap(screen);
   }
}
