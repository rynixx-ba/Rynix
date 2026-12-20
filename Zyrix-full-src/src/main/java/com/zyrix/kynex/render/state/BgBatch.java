package com.zyrix.kynex.render.state;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import com.zyrix.kynex.render.Scissor;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

/**
 * Kynex ClickGUI animated background quad ({@code kynex_bg.fsh}). One quad
 * covers the window and draws the selected style procedurally, rounded to the
 * window shape and blended premultiplied-additive so the glows add light
 * without darkening the glass underneath.
 *
 * <p>Packing (GLASS_FORMAT): Color = accent rgb, UV0 = local px,
 * UV1 = (secondary 0xRRGGBB, cornerRadius*4), UV2 = size*4, LineWidth = bits:
 * {@code style | intensity63 << 3 | phase14 << 9}.
 */
public record BgBatch(Matrix3x2fc pose, float x, float y, float width, float height, int accent, int secondary, float radius, float bits, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public static final int STYLE_MINIMAL = 0;
   public static final int STYLE_GRADIENT = 1;
   public static final int STYLE_AURORA = 2;
   public static final int STYLE_EMBER = 3;
   public static final int STYLE_CYBER_GRID = 4;
   public static final int STYLE_SAKURA = 5;
   private static final RenderPipeline BG = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
         .withLocation("pipeline/kynex_bg")
         .withVertexShader(Identifier.of("zyrixclient", "core/kynex_bg"))
         .withFragmentShader(Identifier.of("zyrixclient", "core/kynex_bg"))
         .withVertexFormat(PrismLattice.GLASS_FORMAT, DrawMode.QUADS)
         .withBlend(new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA))
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .build());

   /** Queues one background quad for the window rect. */
   public static void submit(DrawContext context, float x, float y, float width, float height, float radius, int style, float intensity, float phase, int accent, int secondary) {
      float bits = (float)style
         + 8.0F * (float)Math.round(Math.clamp(intensity, 0.0F, 1.0F) * 63.0F)
         + 512.0F * (float)Math.round(Math.clamp(phase, 0.0F, 1.0F) * 16383.0F);
      Submit.submit(
         context,
         new BgBatch(
            new Matrix3x2f(context.getMatrices()),
            x,
            y,
            width,
            height,
            0xFF000000 | accent & 0xFFFFFF,
            0xFF000000 | secondary & 0xFFFFFF,
            radius,
            bits,
            Scissor.current()
         )
      );
   }

   public void setupVertices(VertexConsumer consumer) {
      int secondaryRgb = this.secondary & 0xFFFFFF;
      int radius4 = Math.round(Math.clamp(this.radius, 0.0F, 63.75F) * 4.0F);
      int wi = Math.round(this.width * 4.0F);
      int hi = Math.round(this.height * 4.0F);
      float[][] corners = new float[][]{{0.0F, 0.0F}, {0.0F, this.height}, {this.width, this.height}, {this.width, 0.0F}};

      for (float[] corner : corners) {
         consumer.vertex(this.pose, this.x + corner[0], this.y + corner[1])
            .color(this.accent)
            .texture(corner[0], corner[1])
            .overlay(secondaryRgb, radius4)
            .light(wi, hi)
            .lineWidth(this.bits);
      }
   }

   public RenderPipeline pipeline() {
      return BG;
   }

   public TextureSetup textureSetup() {
      return TextureSetup.empty();
   }

   public ScreenRect bounds() {
      return new ScreenRect(
         (int)Math.floor((double)this.x) - 1,
         (int)Math.floor((double)this.y) - 1,
         (int)Math.ceil((double)this.width) + 2,
         (int)Math.ceil((double)this.height) + 2).transform(this.pose);
   }
}
