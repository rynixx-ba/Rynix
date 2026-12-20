package com.zyrix.client.mixins;

import com.zyrix.kynex.ui.screen.KynexTooltip;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.tooltip.TooltipData;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures the hovered item's name colour so the tooltip card can tint its rarity bar. */
@Mixin(DrawContext.class)
public class MixinDrawContextTooltip {
   @Inject(method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/util/Identifier;)V", at = @At("HEAD"))
   private void zyrixCaptureTooltip(TextRenderer textRenderer, List<Text> lines, Optional<TooltipData> data, int x, int y, Identifier style, CallbackInfo callbackInfo) {
      KynexTooltip.capture(lines);
   }

   @Inject(method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;Ljava/util/Optional;II)V", at = @At("HEAD"))
   private void zyrixCaptureTooltipShort(TextRenderer textRenderer, List<Text> lines, Optional<TooltipData> data, int x, int y, CallbackInfo callbackInfo) {
      KynexTooltip.capture(lines);
   }

   @Inject(method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IILnet/minecraft/util/Identifier;)V", at = @At("HEAD"))
   private void zyrixCaptureTextTooltip(TextRenderer textRenderer, Text text, int x, int y, Identifier style, CallbackInfo callbackInfo) {
      KynexTooltip.capture(text);
   }
}
