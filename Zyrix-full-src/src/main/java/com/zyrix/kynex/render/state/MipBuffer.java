package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Edges;
import com.zyrix.kynex.render.Rect;
import com.zyrix.kynex.render.Style;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

/** Kynex render.state.MipBuffer port: styled rect (fill + stroke + corner marks). */
public record MipBuffer(Matrix3x2fc pose, Rect rect, Style style, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   private static final float CORNER_FRACTION = 0.25F;

   public MipBuffer(Matrix3x2fc pose, Rect rect, Style style, ScreenRect scissorArea) {
      this.pose = pose;
      this.rect = rect;
      this.style = style;
      this.scissorArea = scissorArea;
   }

   public void setupVertices(VertexConsumer consumer) {
      if (this.style.hasFill()) {
         TintState.fill(consumer, this.pose, this.rect, this.style.fill());
      }

      if (this.style.edges() == Edges.CORNERED) {
         float corner = Math.min(this.rect.width(), this.rect.height()) * CORNER_FRACTION;
         float ring = (this.style.outlineWidth() - this.style.strokeWidth()) * 0.5F;
         if (this.style.hasOutline()) {
            TintState.corners(consumer, this.pose, this.rect, this.style.outlineWidth(), corner + ring, this.style.outline());
         }

         if (this.style.hasStroke()) {
            TintState.corners(consumer, this.pose, this.rect, this.style.strokeWidth(), corner, this.style.stroke());
         }
      } else {
         if (this.style.hasOutline()) {
            TintState.band(consumer, this.pose, this.rect, this.style.outlineWidth(), this.style.outline());
         }

         if (this.style.hasStroke()) {
            TintState.band(consumer, this.pose, this.rect, this.style.strokeWidth(), this.style.stroke());
         }
      }
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return PrismLattice.frontHalo;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.empty();
   }

   public ScreenRect bounds() {
      return TintState.bounds(this.rect.expand(this.style.widestStroke() * 0.5F), this.pose);
   }
}
