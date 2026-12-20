package com.zyrix.kynex.render.screen;

import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.state.ChromaLedger;
import com.zyrix.kynex.render.state.GradientBatch;
import com.zyrix.kynex.render.state.MipBuffer;
import com.zyrix.kynex.render.state.Submit;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.joml.Matrix3x2f;

/**
 * Kynex render.screen.RingBuffer port: renders a ScreenBuffer through the
 * engine and drives the Kynex HUD layer. The Kynex event bus
 * (ScreenRenderEvent / HudRenderEvent) is replaced by a direct hook the
 * ported HUD renderer calls once per frame.
 */
public final class RingBuffer {
   private RingBuffer() {
   }

   /** Kynex emitBloom: flush a recorded overlay buffer. */
   public static void emitBloom(DrawContext context, ScreenBuffer buffer) {
      if (!buffer.isEmpty()) {
         Matrix3x2f pose = new Matrix3x2f(context.getMatrices());

         for (ScreenBuffer.Shape shape : buffer.shapes()) {
            Submit.submit(context, new MipBuffer(pose, shape.bounds(), Opacity.apply(shape.style()), Scissor.current()));
         }

         for (ScreenBuffer.Quad quad : buffer.quads()) {
            Submit.submit(context, new ChromaLedger(pose, quad.a(), quad.b(), quad.c(), quad.d(), Opacity.apply(quad.color()), Scissor.current()));
         }

         for (ScreenBuffer.Line line : buffer.lines()) {
            Submit.submit(context, new GradientBatch(pose, line.x0(), line.y0(), line.x1(), line.y1(), line.width(), Opacity.apply(line.color()), Scissor.current()));
         }
      }
   }

   /** Kynex blendBloom: the HUD layer entry (called by the ported HUD hook). */
   public static void renderHud(DrawContext context, RenderTickCounter tickCounter) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.world != null) {
         com.zyrix.kynex.hud.KynexHudRenderer.render(context, tickCounter.getTickProgress(true));
      }
   }
}
