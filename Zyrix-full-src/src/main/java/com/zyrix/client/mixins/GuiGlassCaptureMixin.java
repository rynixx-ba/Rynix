package com.zyrix.client.mixins;

import com.zyrix.client.render.KawaseGpu;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kynex GuiGlassCaptureMixin port: the head of the GUI render pass is the
 * glass-capture point - every frosted surface (ClickGUI backdrop, window
 * glass, HUD panels) samples the ONE shared kawase chain snapshot taken here
 * (Kynex: RasterStack.tintEdge). The frame stamp is bumped from
 * MixinGameRenderer per frame; this marks the gui pass for the chain.
 */
@Mixin({GuiRenderer.class})
public abstract class GuiGlassCaptureMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"}
   )
   private void kynex$captureGlassBackdrop(CallbackInfo callbackInfo) {
      KawaseGpu.beginGuiPass();
      // The ported Kynex glass pipeline: run the shared downsample chain
      // once per GUI pass (Kynex RasterStack.tintEdge).
      com.zyrix.kynex.render.ui.RasterStack.tintEdge();
   }
}
