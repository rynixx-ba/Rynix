package com.zyrix.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.zyrix.client.gui.ThemeEngine;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.gl.GpuSampler;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public class KawaseGpu {
   // Explicit GL diagnostics: any FBO / shader failure in the blur chain is
   // logged ONCE with the pass location so latest.log points at the exact
   // pass (Kynex-style GL_FRAMEBUFFER_COMPLETE / GL_COMPILE_STATUS visibility;
   // MC logs pipeline compile errors itself, the kawase passes surface here).
   private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("ZyrixBlur");
   private static boolean blurFailureLogged;
   // Pre-built render-pass names: the blur chain runs 8 down + 8 up + 1 final pass
   // every frame, so the names must never be re-concatenated per pass per frame.
   private static final String[] KAWASE_DOWN_PASS_NAMES = new String[8];
   private static final String[] KAWASE_UP_PASS_NAMES = new String[8];
   private static final String KAWASE_FINAL_PASS_NAME = "zyrixclient:kawase_final";

   // ===== Shared once-per-frame blur FBO (Kynex GuiGlassCaptureMixin port) =====
   // ONE chain run per frame serves every consumer of the frosted backdrop: the
   // ClickGUI fullscreen dim-blur, the window glass and the HUD glass panels.
   // beginFrame() is bumped at the head of every frame render from
   // MixinGameRenderer; the first getSharedBlur of the frame runs the chain and
   // every later call with the same size / strength reuses the cached view, so
   // stacked glass elements (window + TargetHUD + Notifications) never run the
   // blur chain twice. getSharedDown() exposes the lightly blurred pass-0 view
   // for the Sharp Glass composite.
   private static KawaseGpu shared;
   private static long sharedFrameStamp = -1L;
   private static int sharedWidth = -1;
   private static int sharedHeight = -1;
   private static float sharedStrength = -1.0F;
   private long lastFrameStamp = -1L;

   /** Bumped once per frame by MixinGameRenderer; separates frame N from N+1 in the shared cache. */
   public static void beginFrame() {
      sharedFrameStamp++;
   }

   // Gui-pass capture stamp (Kynex GuiGlassCaptureMixin seam): bumped at the
   // head of every GUI render pass so glass consumers can tell a fresh GUI
   // pass from a reused frame snapshot.
   private static int guiPassStamp;

   /** Kynex GuiGlassCaptureMixin hook: marks the head of a GUI render pass. */
   public static void beginGuiPass() {
      guiPassStamp++;
   }

   /** Current GUI pass stamp (the glass capture point of the frame). */
   public static int getGuiPassStamp() {
      return guiPassStamp;
   }

   /**
    * Shared blur: returns this frame's blurred view of the main framebuffer,
    * running the kawase chain at most once per frame for identical parameters.
    * Null while the blur radius is effectively off.
    */
   public static GpuTextureView getSharedBlur(GpuTexture gpuTexture, GpuTextureView gpuTextureView, int width, int height, float strength) {
      if (ThemeEngine.getBlurRadius() <= 0.5F) {
         return null;
      } else if (gpuTexture != null && gpuTextureView != null && width > 0 && height > 0) {
         if (shared == null) {
            shared = new KawaseGpu();
         }

         if (shared.textureView != null
            && shared.lastFrameStamp == sharedFrameStamp
            && sharedWidth == width
            && sharedHeight == height
            && sharedStrength == strength) {
            return shared.textureView;
         }

         try {
            GpuTextureView result = shared.getKawaseFinal(gpuTexture, gpuTextureView, width, height, 4, strength);
            if (result != null) {
               shared.lastFrameStamp = sharedFrameStamp;
               sharedWidth = width;
               sharedHeight = height;
               sharedStrength = strength;
            }

            return result;
         } catch (Throwable throwable) {
            // FBO / shader failure in the chain: log once, fail safe to no
            // glass blur for the session instead of crashing the frame.
            if (!blurFailureLogged) {
               blurFailureLogged = true;
               shared.textureView = null;
               LOGGER.error("[Zyrix] Shared kawase blur chain failed at {}x{} (strength {}) - glass blur disabled for this session", width, height, strength, throwable);
            }

            return null;
         }
      } else {
         return null;
      }
   }

   /** The lightly blurred pass-0 view of the last shared chain run (Sharp Glass layer). */
   public static GpuTextureView getSharedDown() {
      return shared != null && shared.kawaseDummyGpuTextureViews != null ? shared.kawaseDummyGpuTextureViews[0] : null;
   }

   static {
      for (int i = 0; i < 8; i++) {
         KAWASE_DOWN_PASS_NAMES[i] = "zyrixclient:kawase_down_" + i;
         KAWASE_UP_PASS_NAMES[i] = "zyrixclient:kawase_up_" + i;
      }
   }

   private GpuBuffer gpuBuffer;
   private int[] kawaseDummyTable;
   private int[] kawaseFinalTable;
   private int[] kawaseFinalValues;
   private static final Vector4f VECTOR4F = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   private ByteBuffer memAlloc;
   private static final Vector3f VECTOR3F = new Vector3f(0.0F, 0.0F, 0.0F);
   private boolean kawaseDummyFlag;
   private static final Matrix4f MATRIX4F = new Matrix4f();
   private GpuTexture[] kawaseDummyGpuTextures;
   private GpuSampler sampler;
   private int framebufferWidth;
   private GpuTextureView[] kawaseZyrixclientGpuTextureViews;
   private GpuBuffer buffer;
   private GpuTextureView[] kawaseDummyGpuTextureViews;
   private int[] kawaseGpuTable;
   private GpuTexture texture;
   private int framebufferHeight;
   private GpuTextureView textureView;
   private GpuTexture[] kawaseGpuGpuTextures;

   private static GpuBuffer getBuffer(String bufferText) {
      ByteBuffer memAlloc = MemoryUtil.memAlloc(4);

      GpuBuffer buffer;
      try {
         memAlloc.putInt(0);
         memAlloc.flip();
         buffer = RenderSystem.getDevice().createBuffer(() -> bufferText, 32, memAlloc);
      } finally {
         MemoryUtil.memFree(memAlloc);
      }

      return buffer;
   }

   private void handleDynamicSampler(
      CommandEncoder commandEncoder, RenderPipeline renderPipeline, GpuTextureView gpuTextureView, GpuTextureView gpuTextureView2, int dynamicSamplerValue, int dynamicSamplerValue2, float kawaseFinalValue, String dynamicSamplerText
   ) {
      if (gpuTextureView != null && gpuTextureView2 != null) {
         this.handleAllocMem(dynamicSamplerValue, dynamicSamplerValue2, kawaseFinalValue);
         this.handleBufferAlloc(commandEncoder);
         GpuBufferSlice write = RenderSystem.getDynamicUniforms().write(RenderSystem.getModelViewMatrix(), VECTOR4F, VECTOR3F, MATRIX4F);

         try (RenderPass renderPass = commandEncoder.createRenderPass(() -> dynamicSamplerText, gpuTextureView2, OptionalInt.of(0))) {
            renderPass.setPipeline(renderPipeline);
            renderPass.setVertexBuffer(0, this.gpuBuffer);
            renderPass.bindTexture("Sampler0", gpuTextureView, this.sampler);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", write);
            renderPass.setUniform("KawaseData", this.buffer);
            renderPass.draw(0, 6);
         }
      }
   }

   public GpuTextureView getKawaseFinal(GpuTexture gpuTexture, GpuTextureView gpuTextureView, int kawaseFinalLimit, int kawaseFinalLimit2, int kawaseFinalBound, float kawaseFinalValue) {
      if (ThemeEngine.getBlurRadius() <= 0.5F) {
         // Blur effectively off (a 0 blur radius preset, a 0 blur radius or Reduce
         // Motion): skip every down/up pass and the final composite so no GPU time
         // is spent at all.
         return null;
      } else if (gpuTexture != null && gpuTextureView != null && kawaseFinalLimit > 0 && kawaseFinalLimit2 > 0) {
         // The whole chain runs DOWNSAMPLED to 1/4 screen resolution (width / 4,
         // height / 4). A window blur is a low-frequency image, so the quarter-res
         // chain is visually identical while every pass fills a sixteenth of the
         // pixels - Liquid Glass keeps its look at a fraction of the GPU cost, which
         // restores high FPS on mobile / integrated GPUs (GL4ES, ANGLE).
         int baseDivisor = 4;
         int baseWidth = Math.max(1, kawaseFinalLimit / baseDivisor);
         int baseHeight = Math.max(1, kawaseFinalLimit2 / baseDivisor);
         this.updateKawaseDummy();
         this.handleTextureKawase(baseWidth, baseHeight);
         // Kynex deep-frosted model: a real multi-pass chain. 3 down + 3 up
         // passes at quarter res make the world behind the glass read as a
         // heavy frosted blur (Kynex GuiGlassCaptureMixin runs the same
         // down/up pyramid); 1 pass stays "sharp glass"-readable.
         kawaseFinalBound = 3;
         // Skip redundant passes: once the deepest mip level would fall under ~8px,
         // the extra pass adds GPU time but nothing visible to the blur.
         while (kawaseFinalBound > 1
            && (baseWidth >> kawaseFinalBound - 1 < 8 || baseHeight >> kawaseFinalBound - 1 < 8)) {
            kawaseFinalBound--;
         }

         CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
         GpuTextureView gpuTextureView2 = gpuTextureView;
         int dynamicSamplerValue = kawaseFinalLimit;
         int sourceTexture2 = kawaseFinalLimit2;

         for (int i = 0; i < kawaseFinalBound; i++) {
            this.handleDynamicSampler(
               commandEncoder,
               SamplerBuilderUtils.REGISTER,
               gpuTextureView2,
               this.kawaseDummyGpuTextureViews[i],
               dynamicSamplerValue,
               sourceTexture2,
               kawaseFinalValue,
               KAWASE_DOWN_PASS_NAMES[i]
            );
            gpuTextureView2 = this.kawaseDummyGpuTextureViews[i];
            dynamicSamplerValue = this.kawaseFinalTable[i];
            sourceTexture2 = this.kawaseDummyTable[i];
         }

         for (int j = kawaseFinalBound - 1; j >= 0; j--) {
            this.handleDynamicSampler(
               commandEncoder,
               SamplerBuilderUtils.KAWASE_FINAL_PIPELINE,
               gpuTextureView2,
               this.kawaseZyrixclientGpuTextureViews[j],
               dynamicSamplerValue,
               sourceTexture2,
               kawaseFinalValue,
               KAWASE_UP_PASS_NAMES[j]
            );
            gpuTextureView2 = this.kawaseZyrixclientGpuTextureViews[j];
            dynamicSamplerValue = this.kawaseFinalValues[j];
            sourceTexture2 = this.kawaseGpuTable[j];
         }

         this.handleDynamicSampler(commandEncoder, SamplerBuilderUtils.KAWASE_FINAL_PIPELINE, gpuTextureView2, this.textureView, dynamicSamplerValue, sourceTexture2, kawaseFinalValue, KAWASE_FINAL_PASS_NAME);
         return this.textureView;
      } else {
         return null;
      }
   }

   private void handleAllocMem(int allocMemValue, int allocMemValue2, float kawaseFinalValue) {
      this.memAlloc.clear();
      this.memAlloc.putFloat(allocMemValue);
      this.memAlloc.putFloat(allocMemValue2);
      this.memAlloc.putFloat(kawaseFinalValue);
      this.memAlloc.putFloat(0.0F);
      this.memAlloc.flip();
   }

   private void updateKawaseDummy() {
      if (!this.kawaseDummyFlag) {
         this.memAlloc = MemoryUtil.memAlloc(16);
         this.gpuBuffer = getBuffer("zyrixclient:kawase_dummy_vertex");
         this.sampler = RenderSystem.getDevice()
            .createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.empty());
         this.kawaseDummyGpuTextures = new GpuTexture[8];
         this.kawaseDummyGpuTextureViews = new GpuTextureView[8];
         this.kawaseGpuGpuTextures = new GpuTexture[8];
         this.kawaseZyrixclientGpuTextureViews = new GpuTextureView[8];
         this.kawaseFinalTable = new int[8];
         this.kawaseDummyTable = new int[8];
         this.kawaseFinalValues = new int[8];
         this.kawaseGpuTable = new int[8];
         this.kawaseDummyFlag = true;
      }
   }

   private void handleBufferAlloc(CommandEncoder commandEncoder) {
      int remaining = this.memAlloc.remaining();
      if (this.buffer == null || this.buffer.size() < remaining) {
         if (this.buffer != null) {
            this.buffer.close();
         }

         this.buffer = RenderSystem.getDevice().createBuffer(() -> "zyrixclient:kawase_uniform", 136, remaining);
      }

      commandEncoder.writeToBuffer(this.buffer.slice(), this.memAlloc);
   }

   public void updateBufferMem() {
      this.updateKawaseGpu();
      if (this.sampler != null) {
         this.sampler.close();
         this.sampler = null;
      }

      if (this.buffer != null) {
         this.buffer.close();
         this.buffer = null;
      }

      if (this.gpuBuffer != null) {
         this.gpuBuffer.close();
         this.gpuBuffer = null;
      }

      if (this.memAlloc != null) {
         MemoryUtil.memFree(this.memAlloc);
         this.memAlloc = null;
      }

      this.kawaseDummyFlag = false;
   }

   private void handleTextureKawase(int baseWidth, int baseHeight) {
      // The FBO chain is rebuilt ONLY when the (downsampled) viewport size changes -
      // blur radius animation / lerp never touches these textures. Level i runs at
      // base >> i, and the final composite texture is the base resolution as well.
      if (baseWidth != this.framebufferWidth || baseHeight != this.framebufferHeight || this.texture == null) {
         this.updateKawaseGpu();
         this.texture = RenderSystem.getDevice().createTexture(() -> "zyrixclient:kawase_final", 13, TextureFormat.RGBA8, baseWidth, baseHeight, 1, 1);
         this.textureView = RenderSystem.getDevice().createTextureView(this.texture);

         for (int i = 0; i < 8; i++) {
            int levelIndex = i;
            int levelWidth = Math.max(1, baseWidth >> i);
            int levelHeight = Math.max(1, baseHeight >> i);
            this.kawaseFinalTable[i] = levelWidth;
            this.kawaseDummyTable[i] = levelHeight;
            this.kawaseFinalValues[i] = levelWidth;
            this.kawaseGpuTable[i] = levelHeight;
            this.kawaseDummyGpuTextures[i] = RenderSystem.getDevice()
               .createTexture(() -> "zyrixclient:kawase_down_" + levelIndex, 13, TextureFormat.RGBA8, levelWidth, levelHeight, 1, 1);
            this.kawaseDummyGpuTextureViews[i] = RenderSystem.getDevice().createTextureView(this.kawaseDummyGpuTextures[i]);
            this.kawaseGpuGpuTextures[i] = RenderSystem.getDevice()
               .createTexture(() -> "zyrixclient:kawase_up_" + levelIndex, 13, TextureFormat.RGBA8, levelWidth, levelHeight, 1, 1);
            this.kawaseZyrixclientGpuTextureViews[i] = RenderSystem.getDevice().createTextureView(this.kawaseGpuGpuTextures[i]);
         }

         this.framebufferWidth = baseWidth;
         this.framebufferHeight = baseHeight;
      }
   }

   private void updateKawaseGpu() {
      if (this.textureView != null) {
         this.textureView.close();
         this.textureView = null;
      }

      if (this.texture != null) {
         this.texture.close();
         this.texture = null;
      }

      if (this.kawaseDummyGpuTextureViews != null) {
         for (int i = 0; i < 8; i++) {
            if (this.kawaseDummyGpuTextureViews[i] != null) {
               this.kawaseDummyGpuTextureViews[i].close();
               this.kawaseDummyGpuTextureViews[i] = null;
            }

            if (this.kawaseDummyGpuTextures[i] != null) {
               this.kawaseDummyGpuTextures[i].close();
               this.kawaseDummyGpuTextures[i] = null;
            }

            if (this.kawaseZyrixclientGpuTextureViews[i] != null) {
               this.kawaseZyrixclientGpuTextureViews[i].close();
               this.kawaseZyrixclientGpuTextureViews[i] = null;
            }

            if (this.kawaseGpuGpuTextures[i] != null) {
               this.kawaseGpuGpuTextures[i].close();
               this.kawaseGpuGpuTextures[i] = null;
            }
         }
      }

      this.framebufferWidth = 0;
      this.framebufferHeight = 0;
   }
}
