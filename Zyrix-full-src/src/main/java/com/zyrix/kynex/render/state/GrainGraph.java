package com.zyrix.kynex.render.state;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.zyrix.kynex.render.Scissor;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix3x2fc;

/**
 * Kynex render.state.GrainGraph port: the rounded-rect GUI quad (raw radius
 * packing in UV1, size in UV2, per-corner gradient colors).
 */
public record GrainGraph(Matrix3x2fc pose, int x, int y, int width, int height, int radius, int shape, int color, int bottomColor, RenderPipeline pipeline, ScreenRect scissorArea, ScreenRect bounds) implements net.minecraft.client.gui.render.state.SimpleGuiElementRenderState {
   private static final int ANTIALIAS_PADDING = 1;

   public GrainGraph(Matrix3x2fc pose, int x, int y, int width, int height, int radius, int shape, int color, int bottomColor, RenderPipeline pipeline) {
      this(pose, x, y, width, height, radius, shape, color, bottomColor, pipeline, Scissor.current(), bounds(pose, x, y, width, height));
   }

   public GrainGraph(Matrix3x2fc pose, int x, int y, int width, int height, int radius, int shape, int color, int bottomColor, RenderPipeline pipeline, ScreenRect scissorArea, ScreenRect bounds) {
      this.pose = pose;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.radius = radius;
      this.shape = shape;
      this.color = color;
      this.bottomColor = bottomColor;
      this.pipeline = pipeline;
      this.scissorArea = scissorArea;
      this.bounds = bounds;
   }

   private static ScreenRect bounds(Matrix3x2fc pose, int x, int y, int width, int height) {
      return new ScreenRect(x - ANTIALIAS_PADDING, y - ANTIALIAS_PADDING, width + 2, height + 2).transform(pose);
   }

   public void setupVertices(VertexConsumer consumer) {
      this.corner(consumer, -1.0F, -1.0F, this.color);
      this.corner(consumer, -1.0F, (float)(this.height + 1), this.bottomColor);
      this.corner(consumer, (float)(this.width + 1), (float)(this.height + 1), this.bottomColor);
      this.corner(consumer, (float)(this.width + 1), -1.0F, this.color);
   }

   private void corner(VertexConsumer consumer, float uvx, float uvy, int color) {
      consumer.vertex(this.pose, (float)this.x + uvx, (float)this.y + uvy).color(color).texture(uvx, uvy).overlay(this.radius, this.shape).light(this.width, this.height);
   }

   public RenderPipeline pipeline() {
      return this.pipeline;
   }

   public net.minecraft.client.texture.TextureSetup textureSetup() {
      return net.minecraft.client.texture.TextureSetup.empty();
   }
}
