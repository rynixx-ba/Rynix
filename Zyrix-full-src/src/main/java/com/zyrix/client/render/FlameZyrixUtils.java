package com.zyrix.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.ShapeIndexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.BuiltBuffer.DrawParameters;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import ai.auth.Module;
import com.zyrix.client.utils.MinimalSharpUtils;

public final class FlameZyrixUtils {
   private static GpuBuffer gpuBuffer;
   public static final RenderPipeline build = RenderPipeline.builder()
      .withLocation(Identifier.of("zyrixclient", "pipeline/flame"))
      .withVertexShader(Identifier.of("zyrixclient", "core/zyrix_flame"))
      .withFragmentShader(Identifier.of("zyrixclient", "core/zyrix_flame"))
      .withVertexFormat(VertexFormats.POSITION, DrawMode.QUADS)
      .withUniform("ZyrixFlame", UniformType.UNIFORM_BUFFER)
      .withBlend(BlendFunction.TRANSLUCENT)
      .withCull(false)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withDepthWrite(false)
      .build();
   private static GpuBuffer deviceCreate;
   private static final Matrix4f MATRIX4F = new Matrix4f();
   private static boolean flameZyrixActive;
   private static final ByteBuffer order = ByteBuffer.allocateDirect(96).order(ByteOrder.nativeOrder());

   public static void updateRegisterBuild() {
      if (MinimalSharpUtils.canFlagForFlag(flameZyrixActive)) {
         flameZyrixActive = true;
         RenderPipelines.register(build);
      }
   }

   private static GpuBuffer getDeviceCreate(GpuBuffer deviceCreate, String deviceCreateText, int deviceCreateValue, int remaining) {
      if (deviceCreate != null && deviceCreate.size() >= remaining) {
         return deviceCreate;
      } else {
         if (deviceCreate != null) {
            deviceCreate.close();
         }

         return RenderSystem.getDevice().createBuffer(() -> deviceCreateText, deviceCreateValue, remaining);
      }
   }

   private FlameZyrixUtils() {
   }

   public static boolean canFlag(
      float flameZyrixValue,
      float flameZyrixFactor,
      float panelSamplerValue,
      float flameZyrixBound,
      float flameZyrixValue3,
      float flameZyrixValue4,
      float flameZyrixValue5,
      float flameZyrixValue6,
      float flameZyrixValue7,
      float flameZyrixValue8,
      float flameZyrixValue9,
      float flameZyrixValue10,
      float flameZyrixValue11,
      float flameZyrixValue12,
      float flameZyrixValue13,
      float flameZyrixValue14,
      float flameZyrixValue15,
      float flameZyrixValue16,
      float flameZyrixValue17,
      float flameZyrixValue18,
      float flameZyrixValue19,
      float flameZyrixValue20
   ) {
      return MinimalSharpUtils.isBoolean(
         () -> {
            updateRegisterBuild();
            float flameZyrixValue21 = flameZyrixFactor * (1.0F - flameZyrixValue20);
            float flameZyrixValue22 = panelSamplerValue / Math.max(1.0F, flameZyrixBound);
            ByteBuffer order2 = order;
            order2.putFloat(0, flameZyrixValue);
            order2.putFloat(4, flameZyrixFactor);
            order2.putFloat(8, panelSamplerValue);
            order2.putFloat(12, flameZyrixBound);
            order2.putFloat(16, flameZyrixValue3);
            order2.putFloat(20, flameZyrixValue4);
            order2.putFloat(24, flameZyrixValue5);
            order2.putFloat(28, flameZyrixValue6);
            order2.putFloat(32, flameZyrixValue7);
            order2.putFloat(36, flameZyrixValue8);
            order2.putFloat(40, flameZyrixValue9);
            order2.putFloat(44, 1.0F);
            order2.putFloat(48, flameZyrixValue10);
            order2.putFloat(52, flameZyrixValue11);
            order2.putFloat(56, flameZyrixValue12);
            order2.putFloat(60, flameZyrixValue13);
            order2.putFloat(64, flameZyrixValue14);
            order2.putFloat(68, flameZyrixValue15);
            order2.putFloat(72, flameZyrixValue16);
            order2.putFloat(76, flameZyrixValue17);
            order2.putFloat(80, flameZyrixValue18);
            order2.putFloat(84, flameZyrixValue19);
            order2.putFloat(88, flameZyrixValue22);
            order2.putFloat(92, flameZyrixValue20);
            BufferBuilder begin = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION);
            begin.vertex(MATRIX4F, 0.0F, flameZyrixValue21, 0.0F);
            begin.vertex(MATRIX4F, 0.0F, flameZyrixFactor, 0.0F);
            begin.vertex(MATRIX4F, flameZyrixValue, flameZyrixFactor, 0.0F);
            begin.vertex(MATRIX4F, flameZyrixValue, flameZyrixValue21, 0.0F);
            GpuDevice device = RenderSystem.getDevice();

            try (BuiltBuffer end = begin.end()) {
               DrawParameters drawParameters = end.getDrawParameters();
               ByteBuffer buffer = end.getBuffer();
               int remaining = buffer.remaining();
               deviceCreate = getDeviceCreate(deviceCreate, "zyrix_flame_vtx", 40, remaining);
               gpuBuffer = getDeviceCreate(gpuBuffer, "zyrix_flame_ubo", 136, 96);
               ShapeIndexBuffer sequentialBuffer = RenderSystem.getSequentialBuffer(DrawMode.QUADS);
               GpuBuffer indexBuffer = sequentialBuffer.getIndexBuffer(drawParameters.indexCount());
               Framebuffer framebuffer = Module.mc.getFramebuffer();
               CommandEncoder commandEncoder = device.createCommandEncoder();
               commandEncoder.writeToBuffer(deviceCreate.slice(0L, remaining), buffer);
               commandEncoder.writeToBuffer(gpuBuffer.slice(0L, 96L), order2);

               try (RenderPass renderPass = commandEncoder.createRenderPass(
                     () -> "zyrix_flame", framebuffer.getColorAttachmentView(), OptionalInt.empty(), framebuffer.getDepthAttachmentView(), OptionalDouble.empty()
                  )) {
                  renderPass.setPipeline(build);
                  MatrixWindowUtils.handleDequeScissor(renderPass);
                  renderPass.setUniform("ZyrixFlame", gpuBuffer);
                  renderPass.setVertexBuffer(0, deviceCreate);
                  renderPass.setIndexBuffer(indexBuffer, sequentialBuffer.getIndexType());
                  renderPass.drawIndexed(0, 0, drawParameters.indexCount(), 1);
               }
            }

            return true;
         }
      );
   }
}
