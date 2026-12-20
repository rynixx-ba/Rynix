package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Rect;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

/**
 * Kynex render.state.ShadeStack port: the animated gradient backdrop of the
 * ClickGUI window (620x360 design space, style index + time in UV0).
 */
public record ShadeStack(Matrix3x2fc pose, int style, float seconds, int accent, int secondaryRgb, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public ShadeStack(Matrix3x2fc pose, int style, float seconds, int accent, int secondaryRgb, ScreenRect scissorArea) {
      this.pose = pose;
      this.style = style;
      this.seconds = seconds;
      this.accent = accent;
      this.secondaryRgb = secondaryRgb;
      this.scissorArea = scissorArea;
   }

   public void setupVertices(VertexConsumer consumer) {
      float time = (float)this.style * 2000.0F + this.seconds % 1000.0F;
      float width = 620.0F;
      float height = 360.0F;
      int secondary = this.secondaryRgb & 0xFFFFFF;
      consumer.vertex(this.pose, 0.0F, 0.0F).texture(time, (float)secondary).light(0, 0).color(this.accent);
      consumer.vertex(this.pose, 0.0F, height).texture(time, (float)secondary).light(0, (int)height).color(this.accent);
      consumer.vertex(this.pose, width, height).texture(time, (float)secondary).light((int)width, (int)height).color(this.accent);
      consumer.vertex(this.pose, width, 0.0F).texture(time, (float)secondary).light((int)width, 0).color(this.accent);
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return PrismLattice.shade;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.empty();
   }

   public ScreenRect bounds() {
      return TintState.bounds(new Rect(0.0F, 0.0F, 620.0F, 360.0F), this.pose);
   }
}
