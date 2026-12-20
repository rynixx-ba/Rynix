package com.zyrix.kynex.render.post;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.gl.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;

/**
 * Kynex render.post.KernelGraph port: the downsample blur chain behind every
 * glass surface (pass 0 blur 1px, pass i blur i-0.5px, half-res ping-pong
 * targets). Runs once per GUI pass from RasterStack.tintEdge
 * (GuiGlassCaptureMixin). The original GLSL is assets.bin-locked; kynex_blur
 * implements the same texel-offset kawase downsample the packing implies.
 */
public final class KernelGraph {
   private static final RenderPipeline BLUR = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
         .withLocation("pipeline/kynex_blur")
         .withVertexShader(Identifier.of("zyrixclient", "core/kynex_blur"))
         .withFragmentShader(Identifier.of("zyrixclient", "core/kynex_blur"))
         .withUniform("KynexBlur", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withBlend(new BlendFunction(SourceFactor.ONE, DestFactor.ZERO, SourceFactor.ONE, DestFactor.ZERO))
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(VertexFormats.EMPTY, DrawMode.TRIANGLES)
         .build());

   private final String name;
   private final Target down = new Target();
   private final Target first = new Target();
   private final Target second = new Target();
   private int passCount;
   private GpuBuffer vertexBuffer;
   private GpuBuffer uniformBuffer;
   private GpuSampler sampler;

   /** A lazily (re)sized half-res blur target. */
   private static final class Target {
      private GpuTexture texture;
      private GpuTextureView view;
      private int width;
      private int height;

      private GpuTextureView ensure(String name, int width, int height) {
         if (this.texture == null || this.width != width || this.height != height) {
            if (this.view != null) {
               this.view.close();
               this.view = null;
            }

            if (this.texture != null) {
               this.texture.close();
               this.texture = null;
            }

            this.texture = RenderSystem.getDevice().createTexture(() -> name, 13, TextureFormat.RGBA8, width, height, 1, 1);
            this.view = RenderSystem.getDevice().createTextureView(this.texture);
            this.width = width;
            this.height = height;
         }

         return this.view;
      }
   }

   public KernelGraph(String name) {
      this.name = name;
   }

   /** Kynex lerpSpan: the pass count for a blur strength. */
   public static int passes(float strength) {
      return Math.clamp((int)Math.ceil(Math.sqrt((double)strength)), 1, 8);
   }

   /** Kynex packBand: blur the source view and return the blurred result. */
   public GpuTextureView packBand(CommandEncoder encoder, GpuTextureView source, int width, int height, float strength) {
      int hw = (width + 1) / 2;
      int hh = (height + 1) / 2;
      this.down.ensure(this.name + "_down", hw, hh);
      this.first.ensure(this.name + "_first", hw, hh);
      this.second.ensure(this.name + "_second", hw, hh);
      this.passCount = passes(strength);
      this.run(encoder, this.down.view, source, 1.0F, hw, hh);
      GpuTextureView result = this.down.view;

      for (int i = 1; i <= this.passCount; ++i) {
         GpuTextureView target = (i & 1) == 1 ? this.first.view : this.second.view;
         this.run(encoder, target, result, (float)i - 0.5F, hw, hh);
         result = target;
      }

      return result;
   }

   /** Kynex blendGlyph: the lightly blurred pass-0 view (sharp glass layer). */
   public GpuTextureView blendGlyph() {
      return this.down.view;
   }

   private void run(CommandEncoder encoder, GpuTextureView target, GpuTextureView source, float radius, int width, int height) {
      GpuBuffer uniformBuf = this.uniform(encoder, width, height, radius);

      try (RenderPass renderPass = encoder.createRenderPass(() -> this.name, target, OptionalInt.of(0))) {
         renderPass.setPipeline(BLUR);
         renderPass.setVertexBuffer(0, this.vertexBuffer());
         renderPass.bindTexture("Sampler0", source, this.sampler());
         RenderSystem.bindDefaultUniforms(renderPass);
         renderPass.setUniform("KynexBlur", uniformBuf);
         renderPass.draw(0, 3);
      }
   }

   private GpuBuffer uniform(CommandEncoder encoder, int width, int height, float radius) {
      ByteBuffer data = MemoryUtil.memAlloc(16);

      try {
         data.putFloat((float)width).putFloat((float)height).putFloat(radius).putFloat(0.0F);
         data.flip();
         if (this.uniformBuffer == null) {
            this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> this.name + "_uniform", 136, data);
         }

         encoder.writeToBuffer(this.uniformBuffer.slice(), data);
         return this.uniformBuffer;
      } finally {
         MemoryUtil.memFree(data);
      }
   }

   private GpuBuffer vertexBuffer() {
      if (this.vertexBuffer == null) {
         ByteBuffer vertices = MemoryUtil.memAlloc(4);

         try {
            vertices.putInt(0);
            vertices.flip();
            this.vertexBuffer = RenderSystem.getDevice().createBuffer(() -> this.name + "_vertex", 32, vertices);
         } finally {
            MemoryUtil.memFree(vertices);
         }
      }

      return this.vertexBuffer;
   }

   private GpuSampler sampler() {
      if (this.sampler == null) {
         this.sampler = RenderSystem.getDevice().createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.empty());
      }

      return this.sampler;
   }
}
