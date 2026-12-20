package com.zyrix.kynex.render.state;

import java.util.List;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;
import com.zyrix.kynex.render.Rect;

/**
 * Kynex render.state.MipIndex port: radial gradient blobs (radius-coded UV0,
 * screen position in UV2).
 */
public record MipIndex(Matrix3x2fc pose, List<Blob> blobs, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public MipIndex(Matrix3x2fc pose, List<Blob> blobs, ScreenRect scissorArea) {
      this.pose = pose;
      this.blobs = blobs;
      this.scissorArea = scissorArea;
   }

   public void setupVertices(VertexConsumer consumer) {
      float width = 620.0F;
      float height = 360.0F;

      for (Blob blob : this.blobs) {
         this.blob(consumer, 0.0F, 0.0F, blob);
         this.blob(consumer, 0.0F, height, blob);
         this.blob(consumer, width, height, blob);
         this.blob(consumer, width, 0.0F, blob);
      }
   }

   private void blob(VertexConsumer consumer, float x, float y, Blob blob) {
      consumer.vertex(this.pose, x, y)
         .texture((x - blob.x()) / blob.radius(), (y - blob.y()) / blob.radius())
         .light((int)x, (int)y)
         .color(blob.color());
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return PrismLattice.blob;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.empty();
   }

   public ScreenRect bounds() {
      return TintState.bounds(new Rect(0.0F, 0.0F, 620.0F, 360.0F), this.pose);
   }

   /** Kynex KernelStore.SamplerIndex port. */
   public record Blob(float x, float y, float radius, int color) {
   }
}
