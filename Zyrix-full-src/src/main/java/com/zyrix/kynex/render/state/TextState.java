package com.zyrix.kynex.render.state;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.zyrix.kynex.render.Scissor;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

/**
 * Kynex render.state.TextState port: batched MSDF glyphs, two colors per
 * glyph (horizontal gradient) and the backdrop bytes packed into UV1/UV2.
 */
public record TextState(Matrix3x2fc pose, TextureSetup textureSetup, Glyphs glyphs, com.mojang.blaze3d.pipeline.RenderPipeline pipeline, int backdrop, ScreenRect bounds, ScreenRect scissorArea) implements net.minecraft.client.gui.render.state.SimpleGuiElementRenderState {
   private static final Map<Identifier, TextureSetup> SETUPS = new HashMap<>();

   public TextState(Matrix3x2fc pose, TextureSetup textureSetup, Glyphs glyphs, com.mojang.blaze3d.pipeline.RenderPipeline pipeline, int backdrop, ScreenRect bounds, ScreenRect scissorArea) {
      this.pose = pose;
      this.textureSetup = textureSetup;
      this.glyphs = glyphs;
      this.pipeline = pipeline;
      this.backdrop = backdrop;
      this.bounds = bounds;
      this.scissorArea = scissorArea;
   }

   public static TextState of(DrawContext context, Identifier texture, Glyphs glyphs) {
      return pack(context, texture, glyphs, PrismLattice.TEXT, 0);
   }

   public static TextState icon(DrawContext context, Identifier texture, Glyphs glyphs, int backdrop) {
      return pack(context, texture, glyphs, PrismLattice.ICON, backdrop);
   }

   private static TextState pack(DrawContext context, Identifier texture, Glyphs glyphs, com.mojang.blaze3d.pipeline.RenderPipeline pipeline, int backdrop) {
      Matrix3x2f pose = new Matrix3x2f(context.getMatrices());
      ScreenRect bounds = new ScreenRect(
         (int)Math.floor((double)glyphs.minX),
         (int)Math.floor((double)glyphs.minY),
         (int)Math.ceil((double)glyphs.maxX) - (int)Math.floor((double)glyphs.minX),
         (int)Math.ceil((double)glyphs.maxY) - (int)Math.floor((double)glyphs.minY)).transform(pose);
      return new TextState(pose, texture(texture), glyphs, pipeline, backdrop, bounds, Scissor.current());
   }

   public static TextureSetup texture(Identifier id) {
      return SETUPS.computeIfAbsent(id, key -> TextureSetup.of(
         MinecraftClient.getInstance().getTextureManager().getTexture(key).getGlTextureView(),
         RenderSystem.getDevice().createSampler(
            com.mojang.blaze3d.textures.AddressMode.CLAMP_TO_EDGE,
            com.mojang.blaze3d.textures.AddressMode.CLAMP_TO_EDGE,
            FilterMode.LINEAR, FilterMode.LINEAR, 1, java.util.OptionalDouble.empty())));
   }

   public void setupVertices(VertexConsumer consumer) {
      float[] quad = this.glyphs.quads;
      int[] colors = this.glyphs.colors;

      for (int i = 0; i < this.glyphs.count; i++) {
         int base = i * 8;
         int left = colors[i * 2];
         int right = colors[i * 2 + 1];
         this.glyph(consumer, quad[base], quad[base + 1], quad[base + 4], quad[base + 5], left);
         this.glyph(consumer, quad[base], quad[base + 3], quad[base + 4], quad[base + 7], left);
         this.glyph(consumer, quad[base + 2], quad[base + 3], quad[base + 6], quad[base + 7], right);
         this.glyph(consumer, quad[base + 2], quad[base + 1], quad[base + 6], quad[base + 5], right);
      }
   }

   private void glyph(VertexConsumer consumer, float x, float y, float u, float v, int color) {
      consumer.vertex(this.pose, x, y).color(color).texture(u, v).overlay(this.backdrop >> 16 & 255, this.backdrop >> 8 & 255).light(this.backdrop & 255, 0);
   }

   public TextureSetup textureSetup() {
      return this.textureSetup;
   }

   /** Kynex TextState.Glyphs port: growable glyph quad batch. */
   public static final class Glyphs {
      private float[] quads;
      private int[] colors;
      private int count;
      private float minX = Float.POSITIVE_INFINITY;
      private float minY = Float.POSITIVE_INFINITY;
      private float maxX = Float.NEGATIVE_INFINITY;
      private float maxY = Float.NEGATIVE_INFINITY;

      public Glyphs(int expected) {
         this.quads = new float[Math.max(1, expected) * 8];
         this.colors = new int[Math.max(1, expected) * 2];
      }

      public void add(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
         this.add(x0, y0, x1, y1, u0, v0, u1, v1, color, color);
      }

      public void add(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int leftColor, int rightColor) {
         if (this.count * 8 == this.quads.length) {
            this.quads = Arrays.copyOf(this.quads, this.quads.length * 2);
            this.colors = Arrays.copyOf(this.colors, this.colors.length * 2);
         }

         int base = this.count * 8;
         this.quads[base] = x0;
         this.quads[base + 1] = y0;
         this.quads[base + 2] = x1;
         this.quads[base + 3] = y1;
         this.quads[base + 4] = u0;
         this.quads[base + 5] = v0;
         this.quads[base + 6] = u1;
         this.quads[base + 7] = v1;
         this.colors[this.count * 2] = leftColor;
         this.colors[this.count * 2 + 1] = rightColor;
         ++this.count;
         this.minX = Math.min(this.minX, x0);
         this.minY = Math.min(this.minY, y0);
         this.maxX = Math.max(this.maxX, x1);
         this.maxY = Math.max(this.maxY, y1);
      }

      public boolean isEmpty() {
         return this.count == 0;
      }
   }
}
