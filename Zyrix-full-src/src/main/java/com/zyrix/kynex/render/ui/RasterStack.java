package com.zyrix.kynex.render.ui;

import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.gl.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.zyrix.kynex.hud.KynexHudState;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.state.QuadBatch;
import com.zyrix.kynex.render.state.Submit;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.clickgui.GlassTuning;
import com.zyrix.kynex.ui.kynex.StencilCache;
import com.zyrix.kynex.util.Colors;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Kynex render.ui.RasterStack port: the frosted-glass pipeline.
 * tintEdge (GuiGlassCaptureMixin, head of the GUI pass) runs the shared
 * downsample chain once; flushAtlas/blendMip/pushLane submit glass quads that
 * sample that blurred view with the accent ramp texture and a 1px border.
 */
public final class RasterStack {
   private static final Logger LOGGER = LoggerFactory.getLogger("ZyrixKynexGlass");
   private static com.zyrix.kynex.render.post.KernelGraph chain;
   private static GpuTextureView blurView;
   private static GpuTextureView sharpView;
   private static boolean captureFailed;
   private static GpuTexture rampTexture;
   private static GpuTextureView rampView;
   private static int rampVersion = -1;
   private static float rampRefraction = -1.0F;
   /** Liquid Glass animation loop: one full liquid phase cycle every 9 seconds. */
   private static final long LIQUID_LOOP_MS = 9000L;
   private static final Map<Long, Hover> HOVERERS = new HashMap<>();

   private RasterStack() {
   }

   /** Kynex tintEdge: run the shared blur chain for this GUI pass. */
   public static void tintEdge() {
      if (captureFailed) {
         return;
      }

      MinecraftClient client = MinecraftClient.getInstance();
      int quality = StencilCache.quality();
      boolean guiWantsGlass = client.currentScreen instanceof Screen && KynexHudState.isClickGuiOpen();
      boolean hudWantsGlass = client.world != null && !client.options.hudHidden && KynexHudState.anyGlassHud();
      if (quality != 0 && (guiWantsGlass || hudWantsGlass)) {
         try {
            if (chain == null) {
               chain = new com.zyrix.kynex.render.post.KernelGraph("kynex_glass");
            }

            net.minecraft.client.gl.Framebuffer main = client.getFramebuffer();
            if (main != null && main.getColorAttachmentView() != null) {
               float strength = (quality == 3 ? 3.0F : 10.0F) * Math.max(0.1F, StencilCache.setting(0));
               CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
               blurView = chain.packBand(encoder, main.getColorAttachmentView(), main.textureWidth, main.textureHeight, strength);
               sharpView = chain.blendGlyph();
            }
         } catch (RuntimeException exception) {
            captureFailed = true;
            LOGGER.error("[Zyrix] Kynex glass capture chain failed - glass falls back to solid panels", exception);
         }
      }
   }

   /** Kynex flushAtlas: a glass panel (hover alpha animation disabled). */
   public static void flushAtlas(DrawContext context, float x, float y, float width, float height, float radius, float alpha, float border, boolean borderOn) {
      pushLane(context, x, y, width, height, radius, alpha, border, borderOn, Theme.ACCENT, false);
   }

   /** Kynex blendMip: a glass panel with the hover zoom animation. */
   public static void blendMip(DrawContext context, float x, float y, float width, float height, float radius, float alpha) {
      pushLane(context, x, y, width, height, radius, -1.0F, alpha, true, Theme.ACCENT, true);
   }

   /** Kynex pushLane: THE glass quad submission. */
   public static void pushLane(DrawContext context, float x, float y, float width, float height, float radius, float alpha, float border, boolean borderOn, int accent, boolean hoverZoom) {
      int quality = StencilCache.quality();
      Matrix3x2f pose = new Matrix3x2f(context.getMatrices());
      Vector2f mouse = mouse();
      Vector2f local = new Matrix3x2f(context.getMatrices()).invert(new Matrix3x2f()).transformPosition(mouse, new Vector2f());
      if (alpha < 0.0F || hoverZoom) {
         boolean hovered = local.x >= x && local.x < x + width && local.y >= y && local.y < y + height;
         Hover hover = hoverer(x, y, width, height);
         if (alpha < 0.0F) {
            alpha = hover.alpha(hovered);
         }

         if (hoverZoom) {
            // GLFW_MOUSE_BUTTON_LEFT is 0 - InputUtil.isKeyPressed would call
            // glfwGetKey(0) and spam "Invalid key 0" GL errors every frame.
            boolean held = org.lwjgl.glfw.GLFW.glfwGetMouseButton(MinecraftClient.getInstance().getWindow().getHandle(), org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) == 1;
            float zoom = hover.zoom(hovered && held);
            float insetX = width * (1.0F - zoom) * 0.5F;
            float insetY = height * (1.0F - zoom) * 0.5F;
            x += insetX;
            y += insetY;
            width -= 2.0F * insetX;
            height -= 2.0F * insetY;
         }
      }

      // Kynex bits: radius*4 | quality<<8 | alpha63<<11 | border63<<17 | flag<<23
      float bits = (float)Math.round(Math.clamp(radius, 0.0F, 63.75F) * 4.0F)
         + 256.0F * (float)quality
         + 2048.0F * (float)Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 63.0F)
         + 131072.0F * (float)Math.round(Math.clamp(border, 0.0F, 1.0F) * 63.0F)
         + (borderOn ? 8388608.0F : 0.0F);
      int accentColor = Opacity.apply(0xFF000000 | accent & 0xFFFFFF);
      GpuTextureView ramp = ramp();
      if (ramp != null && blurView != null) {
         boolean textured = quality != 0;
         TextureSetup textures = textured
            ? new TextureSetup(blurView, sharpView != null ? sharpView : blurView, ramp, sampler(FilterMode.LINEAR), sampler(FilterMode.LINEAR), sampler(FilterMode.NEAREST))
            : TextureSetup.of(ramp, sampler(FilterMode.NEAREST));
         Submit.submit(context, new QuadBatch(pose, x, y, width, height, bits, accentColor, local.x, local.y, textures, textured ? QuadBatch.GLASS_MODE : QuadBatch.SOLID_MODE, Scissor.current()));
      } else if (ramp != null) {
         // No blur chain this session: the panel still renders as the solid
         // slate glass (ramp tint + border) instead of vanishing.
         Submit.submit(context, new QuadBatch(pose, x, y, width, height, bits, accentColor, local.x, local.y, TextureSetup.of(ramp, sampler(FilterMode.NEAREST)), QuadBatch.SOLID_MODE, Scissor.current()));
      }

      lightGlass(context, x, y, width, height, radius, 0.80F * Math.clamp(alpha, 0.0F, 1.0F));
   }

   /**
    * Light mode: the glass shaders are dark by design, so every lane gets a
    * frosted-light wash on top. Keeps dark text (Theme.TEXT) readable on
    * cards, panels, the HUD pill and toasts without touching the shaders.
    */
   private static void lightGlass(DrawContext context, float x, float y, float width, float height, float radius, float strength) {
      if (Theme.mode() == Theme.Mode.LIGHT && strength > 0.0F) {
         float inset = 1.0F;
         float r = Math.max(0.0F, radius - inset);
         Draw.rect(context, x + inset, y + inset, width - 2.0F * inset, height - 2.0F * inset, r, Colors.withAlpha(0xFFF6F7FB, Math.min(1.0F, strength)));
      }
   }

   /**
    * Liquid Glass: the Kynex "Liquid Glass" surface material. Submits one
    * refractive quad ({@code kynex_liquid.fsh}) that bends the blurred backdrop
    * through a rounded lens bezel (with chromatic dispersion), lights the rim
    * with a white top-left key reflection and an accent bottom-right
    * counter-light, and drifts slow caustics through the glass.
    *
    * <p>Same packed bits as {@link #pushLane}; bits 8..10 carry the high bits
    * of the liquid animation phase and the vertex color alpha byte carries the
    * low byte (the shader reads neither as opacity). The panel itself fades
    * with the active {@link Opacity} mask so entrances / list reveals stay smooth.
    */
   public static void pushLiquid(DrawContext context, float x, float y, float width, float height, float radius, float alpha, float rim, boolean borderOn, int accent) {
      GpuTextureView ramp = ramp();
      if (ramp == null || blurView == null || StencilCache.quality() == 0) {
         // No blur chain this pass: keep the plain frosted lane so the panel never vanishes.
         pushLane(context, x, y, width, height, radius, alpha, rim, borderOn, accent, false);
         return;
      }

      Matrix3x2f pose = new Matrix3x2f(context.getMatrices());
      Vector2f mouse = mouse();
      Vector2f local = new Matrix3x2f(context.getMatrices()).invert(new Matrix3x2f()).transformPosition(mouse, new Vector2f());

      float mask = (float)(Opacity.apply(0xFFFFFFFF) >>> 24) / 255.0F;
      float glassAlpha = Math.clamp(alpha * mask, 0.0F, 1.0F);
      int phase = (int)((System.currentTimeMillis() % LIQUID_LOOP_MS) * 2048L / LIQUID_LOOP_MS);

      float bits = (float)Math.round(Math.clamp(radius, 0.0F, 63.75F) * 4.0F)
         + 256.0F * (float)(phase >> 8)
         + 2048.0F * (float)Math.round(glassAlpha * 63.0F)
         + 131072.0F * (float)Math.round(Math.clamp(rim, 0.0F, 1.0F) * 63.0F)
         + (borderOn ? 8388608.0F : 0.0F);
      int accentColor = (phase & 0xFF) << 24 | accent & 0xFFFFFF;
      TextureSetup textures = new TextureSetup(blurView, sharpView != null ? sharpView : blurView, ramp, sampler(FilterMode.LINEAR), sampler(FilterMode.LINEAR), sampler(FilterMode.NEAREST));
      Submit.submit(context, new QuadBatch(pose, x, y, width, height, bits, accentColor, local.x, local.y, textures, QuadBatch.LIQUID_MODE, Scissor.current()));
      lightGlass(context, x, y, width, height, radius, 0.68F * glassAlpha);
   }

   /** Kynex foldCurve: the Acrylic gate. */
   public static boolean acrylicOn() {
      return StencilCache.acrylic();
   }

   /** The 2x1 ramp texture encoding the glass settings (Kynex shiftRing). */
   private static GpuTextureView ramp() {
      try {
         if (rampTexture == null) {
            rampTexture = RenderSystem.getDevice().createTexture(() -> "kynex_glass_ramp", 5, com.mojang.blaze3d.textures.TextureFormat.RGBA8, 2, 1, 1, 1);
            rampView = RenderSystem.getDevice().createTextureView(rampTexture);
         }

         if (rampVersion != StencilCache.version() || rampRefraction != GlassTuning.refraction()) {
            int a = encode(StencilCache.setting(1), StencilCache.setting(2), StencilCache.setting(3), StencilCache.setting(4));
            // texel 1: blend flag + Liquid Glass refraction strength (0 .. 2.0 encoded)
            int b = encode(StencilCache.setting(0), GlassTuning.refraction(), 0.0F, 2.0F);
            net.minecraft.client.texture.NativeImage image = new net.minecraft.client.texture.NativeImage(2, 1, false);

            try {
               image.setColorArgb(0, 0, a);
               image.setColorArgb(1, 0, b);
               RenderSystem.getDevice().createCommandEncoder().writeToTexture(rampTexture, image);
            } finally {
               image.close();
            }

            rampVersion = StencilCache.version();
            rampRefraction = GlassTuning.refraction();
         }

         return rampView;
      } catch (RuntimeException exception) {
         if (!captureFailed) {
            captureFailed = true;
            LOGGER.error("[Zyrix] Kynex glass ramp texture failed", exception);
         }

         return null;
      }
   }

   /** Kynex emitRing: a setting quantised into a ramp byte. */
   private static int encode(float a, float b, float c, float d) {
      int ra = Math.round(Math.clamp(a * 0.5F, 0.0F, 1.0F) * 255.0F);
      int rb = Math.round(Math.clamp(b * 0.5F, 0.0F, 1.0F) * 255.0F);
      int rc = Math.round(Math.clamp(c * 0.5F, 0.0F, 1.0F) * 255.0F);
      int rd = Math.round(Math.clamp(d * 0.5F, 0.0F, 1.0F) * 255.0F);
      return rd << 24 | rc << 16 | rb << 8 | ra;
   }

   private static GpuSampler sampler(FilterMode filter) {
      return RenderSystem.getDevice().createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, filter, filter, 1, OptionalDouble.empty());
   }

   private static Vector2f mouse() {
      MinecraftClient client = MinecraftClient.getInstance();
      net.minecraft.client.util.Window window = client.getWindow();
      return new Vector2f(
         (float)(client.mouse.getX() * (double)window.getScaledWidth() / (double)Math.max(1, window.getFramebufferWidth())),
         (float)(client.mouse.getY() * (double)window.getScaledHeight() / (double)Math.max(1, window.getFramebufferHeight())));
   }

   /** Kynex advanceLane: one hover animator per glass panel rect. */
   private static Hover hoverer(float x, float y, float width, float height) {
      if (HOVERERS.size() > 512) {
         HOVERERS.clear();
      }

      long key = (long)Math.round(x) << 48 ^ (long)Math.round(y) << 32 ^ (long)Math.round(width) << 16 ^ (long)Math.round(height);
      return HOVERERS.computeIfAbsent(key, ignored -> new Hover());
   }

   /** Kynex RasterStack.SpanScheduler port. */
   private static final class Hover {
      private final HaloStore alpha = new HaloStore(0.0F, 140);
      private final HaloStore zoom = new HaloStore(1.0F, 260, 90, HaloStore.MipClock.EASE_OUT_BACK, HaloStore.MipClock.EASE_OUT_CUBIC);

      float alpha(boolean hovered) {
         this.alpha.to(hovered ? 1.0F : 0.0F);
         return this.alpha.current();
      }

      float zoom(boolean pressed) {
         this.zoom.to(pressed ? 0.985F : 1.0F);
         return this.zoom.current();
      }
   }
}
