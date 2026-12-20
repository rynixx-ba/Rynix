package com.zyrix.client.mixins;

import com.zyrix.client.categories.visuals.ShowHUD;
import com.zyrix.kynex.hud.KynexChat;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Matches the ChatScreen input bar with the glass CustomChat history card:
 * same x, width, corner radius, fill alpha and border as the card above, and
 * the same 12px text padding for the input field.
 */
@Mixin({ChatScreen.class})
public abstract class ChatScreenMixin {
   private static final float INPUT_HEIGHT = 18.0F;
   private static final float INPUT_BOTTOM_MARGIN = 2.0F;

   @Shadow
   protected TextFieldWidget chatField;

   @Inject(
      at = {@At("TAIL")},
      method = {"init()V"}
   )
   private void kynex$padChatField(CallbackInfo callbackInfo) {
      if (ShowHUD.isCustomChatActive() && this.chatField != null) {
         MinecraftClient client = MinecraftClient.getInstance();
         int h = client.getWindow().getScaledHeight();
         float cardW = KynexChat.cardWidth(client);
         this.chatField.setX(Math.round(KynexChat.CARD_X + KynexChat.PAD_X));
         this.chatField.setY(h - 15);
         this.chatField.setWidth(Math.round(cardW - KynexChat.PAD_X * 2.0F));
      }
   }

   @Redirect(
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"
      )},
      method = {"render(Lnet/minecraft/client/gui/DrawContext;IIF)V"}
   )
   private void kynex$chatInputBackground(DrawContext context, int x1, int y1, int x2, int y2, int color) {
      if (ShowHUD.isCustomChatActive()) {
         MinecraftClient client = MinecraftClient.getInstance();
         int h = client.getWindow().getScaledHeight();
         float cardW = KynexChat.cardWidth(client);
         float laneY = (float)h - INPUT_BOTTOM_MARGIN - INPUT_HEIGHT;
         RasterStack.pushLane(context, KynexChat.CARD_X, laneY, cardW, INPUT_HEIGHT,
            KynexChat.CORNER_RADIUS, 0.90F, 0.45F, true, Theme.ACCENT, false);
      } else {
         context.fill(x1, y1, x2, y2, color);
      }
   }
}
