package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Rect;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

/** Kynex render.state.KynexLogoState port: a 0..1 UV textured quad. */
public record KynexLogoState(Matrix3x2fc pose, TextureSetup textureSetup, float u0, float v0, float u1, float v1, int color, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public KynexLogoState(Matrix3x2fc pose, TextureSetup textureSetup, float u0, float v0, float u1, float v1, int color, ScreenRect scissorArea) {
      this.pose = pose;
      this.textureSetup = textureSetup;
      this.u0 = u0;
      this.v0 = v0;
      this.u1 = u1;
      this.v1 = v1;
      this.color = color;
      this.scissorArea = scissorArea;
   }

   public void setupVertices(VertexConsumer consumer) {
      consumer.vertex(this.pose, 0.0F, 0.0F).texture(this.u0, this.v0).color(this.color);
      consumer.vertex(this.pose, 0.0F, 1.0F).texture(this.u0, this.v1).color(this.color);
      consumer.vertex(this.pose, 1.0F, 1.0F).texture(this.u1, this.v1).color(this.color);
      consumer.vertex(this.pose, 1.0F, 0.0F).texture(this.u1, this.v0).color(this.color);
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED;
   }

   public ScreenRect bounds() {
      return TintState.bounds(new Rect(0.0F, 0.0F, 1.0F, 1.0F), this.pose);
   }
}
