package com.zyrix.client.mixins;

import com.zyrix.client.categories.visuals.ShowHUD;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kynex ChatHistoryMixin port: chat history survives disconnects while the
 * "Chat History" element is on (Kynex CustomChat keepsHistory behavior).
 */
@Mixin({ChatHud.class})
public abstract class ChatHistoryMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"clear(Z)V"},
      cancellable = true
   )
   private void kynex$keepChatHistory(boolean history, CallbackInfo callbackInfo) {
      if (ShowHUD.isChatHistoryKept()) {
         callbackInfo.cancel();
      }
   }
}
