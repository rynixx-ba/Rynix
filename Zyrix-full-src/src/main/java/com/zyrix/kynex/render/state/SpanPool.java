package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Rect;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

/** Kynex render.state.SpanPool port: textured span with a horizontal fade. */
public record SpanPool(Matrix3x2fc pose, TextureSetup textureSetup, float u0, float fade, int color, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public SpanPool(Matrix3x2fc pose, TextureSetup textureSetup, float u0, float fade, int color, ScreenRect scissorArea) {
      this.pose = pose;
      this.textureSetup = textureSetup;
      this.u0 = u0;
      this.fade = fade;
      this.color = color;
      this.scissorArea = scissorArea;
   }

   public void setupVertices(VertexConsumer consumer) {
      int rgb = this.color & 0xFFFFFF;
      this.segment(consumer, 0.0F, this.fade, rgb, this.color);
      this.segment(consumer, this.fade, 1.0F, this.color, this.color);
   }

   private void segment(VertexConsumer consumer, float x0, float x1, int leftColor, int rightColor) {
      float u0 = this.uv(x0);
      float u1 = this.uv(x1);
      consumer.vertex(this.pose, x0, 0.0F).texture(u0, 0.0F).color(leftColor);
      consumer.vertex(this.pose, x0, 1.0F).texture(u0, 1.0F).color(leftColor);
      consumer.vertex(this.pose, x1, 1.0F).texture(u1, 1.0F).color(rightColor);
      consumer.vertex(this.pose, x1, 0.0F).texture(u1, 0.0F).color(rightColor);
   }

   private float uv(float x) {
      return this.u0 + x * (1.0F - this.u0);
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return RenderPipelines.GUI_TEXTURED;
   }

   public ScreenRect bounds() {
      return TintState.bounds(new Rect(0.0F, 0.0F, 1.0F, 1.0F), this.pose);
   }
}
