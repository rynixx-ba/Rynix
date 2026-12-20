package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Point;
import com.zyrix.kynex.render.Rect;
import com.zyrix.kynex.util.Maths;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

/** Kynex render.state.ChromaLedger port: a plain 4-point colored quad. */
public record ChromaLedger(Matrix3x2fc pose, Point a, Point b, Point c, Point d, int color, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public ChromaLedger(Matrix3x2fc pose, Point a, Point b, Point c, Point d, int color, ScreenRect scissorArea) {
      this.pose = pose;
      this.a = a;
      this.b = b;
      this.c = c;
      this.d = d;
      this.color = color;
      this.scissorArea = scissorArea;
   }

   public void setupVertices(VertexConsumer consumer) {
      consumer.vertex(this.pose, this.a.x(), this.a.y()).color(this.color);
      consumer.vertex(this.pose, this.b.x(), this.b.y()).color(this.color);
      consumer.vertex(this.pose, this.c.x(), this.c.y()).color(this.color);
      consumer.vertex(this.pose, this.d.x(), this.d.y()).color(this.color);
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return PrismLattice.midBand;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.empty();
   }

   public ScreenRect bounds() {
      Rect rect = new Rect(
         Maths.min(this.a.x(), this.b.x(), this.c.x(), this.d.x()),
         Maths.min(this.a.y(), this.b.y(), this.c.y(), this.d.y()),
         Maths.max(this.a.x(), this.b.x(), this.c.x(), this.d.x()),
         Maths.max(this.a.y(), this.b.y(), this.c.y(), this.d.y()));
      return TintState.bounds(rect, this.pose);
   }
}
