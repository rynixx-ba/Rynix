package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Rect;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

/** Kynex render.state.GradientBatch port: an anti-aliased line. */
public record GradientBatch(Matrix3x2fc pose, float x0, float y0, float x1, float y1, float width, int color, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public GradientBatch(Matrix3x2fc pose, float x0, float y0, float x1, float y1, float width, int color, ScreenRect scissorArea) {
      this.pose = pose;
      this.x0 = x0;
      this.y0 = y0;
      this.x1 = x1;
      this.y1 = y1;
      this.width = width;
      this.color = color;
      this.scissorArea = scissorArea;
   }

   public void setupVertices(VertexConsumer consumer) {
      TintState.line(consumer, this.pose, this.x0, this.y0, this.x1, this.y1, this.width, this.color);
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return PrismLattice.frontHalo;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.empty();
   }

   public ScreenRect bounds() {
      return TintState.bounds(Rect.of(this.x0, this.y0, this.x1, this.y1).expand(this.width * 0.5F), this.pose);
   }
}
