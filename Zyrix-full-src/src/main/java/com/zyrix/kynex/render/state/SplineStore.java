package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Scissor;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;
import org.joml.Matrix3x2f;

/**
 * Kynex render.state.SplineStore port: one stepped glass stack row (the
 * ModuleList staircase). LineWidth packs (above+2048)*4096 + (below+2048).
 */
public record SplineStore(Matrix3x2fc pose, GradientBaker row, int color, ScreenRect scissorArea, ScreenRect bounds) implements SimpleGuiElementRenderState {
   public static final int FLUSH_INNER = 1;
   public static final int FLUSH_TOP = 2;
   public static final int NONE = -1;
   private static final int PACK = 4096;
   private static final int BIAS = 2048;
   private static final int ANTIALIAS_PADDING = 1;

   public SplineStore(Matrix3x2fc pose, GradientBaker row, int color) {
      this(pose, row, color, Scissor.current(), bounds(pose, row));
   }

   public SplineStore(Matrix3x2fc pose, GradientBaker row, int color, ScreenRect scissorArea, ScreenRect bounds) {
      this.pose = pose;
      this.row = row;
      this.color = color;
      this.scissorArea = scissorArea;
      this.bounds = bounds;
   }

   private static ScreenRect bounds(Matrix3x2fc pose, GradientBaker row) {
      int extent = Math.max(row.width(), Math.max(row.above(), row.below())) + row.radius() + 1;
      int x = row.mirrored() ? row.innerX() - extent : row.innerX() - 1;
      return new ScreenRect(x, row.y() - 1, extent + 1, row.height() + 2).transform(pose);
   }

   public void setupVertices(VertexConsumer consumer) {
      float uvx0 = (this.row.edges() & 1) != 0 ? 0.0F : -1.0F;
      float extent = (float)(Math.max(this.row.width(), Math.max(this.row.above(), this.row.below())) + this.row.radius() + 1);
      float uvy0 = this.row.first() ? -1.0F : 0.0F;
      float uvy1 = this.row.last() ? (float)(this.row.height() + 1) : (float)this.row.height();
      if (this.row.mirrored()) {
         // mirrored quads reverse the winding: emit the vertices CCW so the
         // glass staircase is never backface-culled
         this.vertex(consumer, uvx0, uvy0);
         this.vertex(consumer, extent, uvy0);
         this.vertex(consumer, extent, uvy1);
         this.vertex(consumer, uvx0, uvy1);
      } else {
         this.vertex(consumer, uvx0, uvy0);
         this.vertex(consumer, uvx0, uvy1);
         this.vertex(consumer, extent, uvy1);
         this.vertex(consumer, extent, uvy0);
      }
   }

   private void vertex(VertexConsumer consumer, float uvx, float uvy) {
      float x = this.row.mirrored() ? (float)this.row.innerX() - uvx : (float)this.row.innerX() + uvx;
      consumer.vertex(this.pose, x, (float)this.row.y() + uvy)
         .color(this.color)
         .texture(uvx, uvy)
         .overlay(this.row.radius(), this.row.edges())
         .light(this.row.width(), this.row.height())
         .lineWidth((float)(this.row.above() + BIAS) * (float)PACK + (float)(this.row.below() + BIAS));
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return PrismLattice.baseRamp;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.empty();
   }

   /** Kynex SplineStore.GradientBaker port. */
   public static record GradientBaker(int innerX, int y, int width, int height, int above, int below, int radius, int edges, boolean mirrored, boolean first, boolean last) {
   }
}
