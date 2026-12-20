package com.zyrix.kynex.render.state;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fc;

/**
 * Kynex render.state.QuadBatch port: the frosted-glass quad. Bits encoding
 * (from RasterStack.pushLane): radius*4 | lane<<8 | alpha63<<11 |
 * border63<<17 | borderFlag<<23; uv1 = mouse*4, uv2 = size*4.
 *
 * <p>Three material modes share the same vertex packing:
 * <ul>
 * <li>{@link #SOLID_MODE} - plain slate panel (no blur chain available).</li>
 * <li>{@link #GLASS_MODE} - frosted Kynex glass ({@code kynex_glass.fsh}).</li>
 * <li>{@link #LIQUID_MODE} - Liquid Glass ({@code kynex_liquid.fsh}): bezel
 * refraction with chromatic dispersion, fresnel rim, liquid caustics and
 * pointer light; bits 8..10 carry the animation phase high bits and the
 * vertex color alpha byte carries the phase low byte.</li>
 * </ul>
 */
public record QuadBatch(Matrix3x2fc pose, float x, float y, float width, float height, float bits, int accent, float mouseX, float mouseY, TextureSetup textures, int mode, ScreenRect scissorArea) implements SimpleGuiElementRenderState {
   public static final int SOLID_MODE = 0;
   public static final int GLASS_MODE = 1;
   public static final int LIQUID_MODE = 2;
   private static final RenderPipeline SOLID = build(SOLID_MODE);
   private static final RenderPipeline GLASS = build(GLASS_MODE);
   private static final RenderPipeline LIQUID = build(LIQUID_MODE);

   private static RenderPipeline build(int mode) {
      boolean glass = mode != SOLID_MODE;
      boolean liquid = mode == LIQUID_MODE;
      RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
         .withLocation("pipeline/kynex_" + (liquid ? "liquid" : (glass ? "glass" : "glass_solid")))
         .withVertexShader(Identifier.of("zyrixclient", "core/kynex_glass"))
         .withFragmentShader(Identifier.of("zyrixclient", liquid ? "core/kynex_liquid" : "core/kynex_glass"))
         .withVertexFormat(PrismLattice.GLASS_FORMAT, DrawMode.QUADS)
         .withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA))
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withSampler("Sampler0");
      if (glass) {
         builder = builder.withSampler("Sampler1").withSampler("Sampler2").withShaderDefine("KYNEX_GLASS", 1);
      } else {
         builder = builder.withShaderDefine("KYNEX_GLASS", 0);
      }

      return RenderPipelines.register(builder.build());
   }

   public void setupVertices(VertexConsumer consumer) {
      int mouseXi = Math.round(Math.clamp(this.mouseX, -8000.0F, 8000.0F) * 4.0F);
      int mouseYi = Math.round(Math.clamp(this.mouseY, -8000.0F, 8000.0F) * 4.0F);
      int wi = Math.round(this.width * 4.0F);
      int hi = Math.round(this.height * 4.0F);
      float[][] corners = new float[][]{{0.0F, 0.0F}, {0.0F, this.height}, {this.width, this.height}, {this.width, 0.0F}};

      for (float[] corner : corners) {
         consumer.vertex(this.pose, this.x + corner[0], this.y + corner[1])
            .color(this.accent)
            .texture(corner[0], corner[1])
            .overlay(mouseXi, mouseYi)
            .light(wi, hi)
            .lineWidth(this.bits);
      }
   }

   public RenderPipeline pipeline() {
      return this.mode == LIQUID_MODE ? LIQUID : (this.mode == GLASS_MODE ? GLASS : SOLID);
   }

   public TextureSetup textureSetup() {
      return this.textures;
   }

   public ScreenRect bounds() {
      return new ScreenRect(
         (int)Math.floor((double)this.x) - 1,
         (int)Math.floor((double)this.y) - 1,
         (int)Math.ceil((double)this.width) + 2,
         (int)Math.ceil((double)this.height) + 2).transform(this.pose);
   }
}
