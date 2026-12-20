package com.zyrix.client.mixins;

import com.zyrix.client.categories.visuals.ShowHUD;
import com.zyrix.kynex.hud.KynexChat;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kynex ChatMixin port: the vanilla chat renderer is replaced by the glass
 * CustomChat card (rounded background, 3px text inset, fade, duplicate
 * stacking, mention highlight) while the Kynex HUD is active.
 */
@Mixin({ChatHud.class})
public abstract class ChatMixin {
   @Shadow
   @Final
   private List<ChatHudLine> messages;
   @Shadow
   private int scrolledLines;

   @Shadow
   private int getWidth() {
      throw new AssertionError();
   }

   @Shadow
   private double getChatScale() {
      throw new AssertionError();
   }

   @Shadow
   private int getLineHeight() {
      throw new AssertionError();
   }

   @Shadow
   public abstract int getVisibleLineCount();

   @Inject(
      at = {@At("HEAD")},
      method = {"render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V"},
      cancellable = true,
      require = 0
   )
   private void kynex$customChat(
      DrawContext context, TextRenderer textRenderer, int ticks, int mouseX, int mouseY, boolean focused, boolean hasShiftDown, CallbackInfo callbackInfo
   ) {
      if (ShowHUD.isCustomChatActive()
         && KynexChat.render(
            context,
            textRenderer,
            ticks,
            focused,
            this.messages,
            this.scrolledLines,
            this.getChatScale(),
            this.getWidth(),
            this.getLineHeight(),
            this.getVisibleLineCount()
         )) {
         callbackInfo.cancel();
      }
   }
}
