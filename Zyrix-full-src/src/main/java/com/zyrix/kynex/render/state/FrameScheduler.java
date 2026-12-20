package com.zyrix.kynex.render.state;

import com.zyrix.kynex.render.Rect;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2fc;

/** Kynex render.state.FrameScheduler port: an anti-aliased polygon ribbon. */
public record FrameScheduler(Matrix3x2fc pose, TextureSetup textureSetup, float[] xy, int count, float half, boolean closed, int color, ScreenRect scissorArea, ScreenRect bounds) implements SimpleGuiElementRenderState {
   public FrameScheduler(Matrix3x2fc pose, TextureSetup textureSetup, float[] xy, int count, float half, boolean closed, int color, ScreenRect scissorArea, ScreenRect bounds) {
      this.pose = pose;
      this.textureSetup = textureSetup;
      this.xy = xy;
      this.count = count;
      this.half = half;
      this.closed = closed;
      this.color = color;
      this.scissorArea = scissorArea;
      this.bounds = bounds;
   }

   public static FrameScheduler of(Matrix3x2fc pose, TextureSetup textureSetup, float[] xy, int count, float half, boolean closed, int color, ScreenRect scissor) {
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;

      for (int i = 0; i < count; i++) {
         minX = Math.min(minX, xy[2 * i]);
         maxX = Math.max(maxX, xy[2 * i]);
         minY = Math.min(minY, xy[2 * i + 1]);
         maxY = Math.max(maxY, xy[2 * i + 1]);
      }

      float pad = half * 2.0F;
      return new FrameScheduler(pose, textureSetup, xy, count, half, closed, color, scissor, TintState.bounds(new Rect(minX - pad, minY - pad, maxX + pad, maxY + pad), pose));
   }

   /** Kynex offsets: per-vertex outward normals scaled to the ribbon half width. */
   public static float[] offsets(float[] xy, int count, boolean closed, float half) {
      float[] offsets = new float[count * 2];

      for (int i = 0; i < count; i++) {
         int previous = i - 1;
         int next = i + 1;
         if (closed) {
            previous = Math.floorMod(previous, count);
            next %= count;
         }

         float nx = 0.0F;
         float ny = 0.0F;
         float[] before = previous >= 0 ? edge(xy, previous, i) : null;
         float[] after = next < count ? edge(xy, i, next) : null;
         if (before != null) {
            nx += before[0];
            ny += before[1];
         }

         if (after != null) {
            nx += after[0];
            ny += after[1];
         }

         float length = (float)Math.hypot((double)nx, (double)ny);
         if (length < 1.0E-5F) {
            float[] fallback = after != null ? after : before;
            nx = fallback == null ? 0.0F : fallback[0];
            ny = fallback == null ? 1.0F : fallback[1];
            length = 1.0F;
         }

         nx /= length;
         ny /= length;
         float[] direction = after != null ? after : before;
         float parallel = direction == null ? 1.0F : Math.max(0.5F, nx * direction[0] + ny * direction[1]);
         offsets[2 * i] = nx * half / parallel;
         offsets[2 * i + 1] = ny * half / parallel;
      }

      return offsets;
   }

   private static float[] edge(float[] xy, int from, int to) {
      float dx = xy[2 * to] - xy[2 * from];
      float dy = xy[2 * to + 1] - xy[2 * from + 1];
      float length = (float)Math.hypot((double)dx, (double)dy);
      return length < 1.0E-5F ? new float[]{0.0F, 0.0F} : new float[]{-dy / length, dx / length};
   }

   public void setupVertices(VertexConsumer consumer) {
      float[] offsets = offsets(this.xy, this.count, this.closed, this.half);
      int segments = this.closed ? this.count : this.count - 1;

      for (int i = 0; i < segments; i++) {
         int next = (i + 1) % this.count;
         consumer.vertex(this.pose, this.xy[2 * i] + offsets[2 * i], this.xy[2 * i + 1] + offsets[2 * i + 1]).texture(0.0F, 0.0F).color(this.color);
         consumer.vertex(this.pose, this.xy[2 * i] - offsets[2 * i], this.xy[2 * i + 1] - offsets[2 * i + 1]).texture(0.0F, 1.0F).color(this.color);
         consumer.vertex(this.pose, this.xy[2 * next] - offsets[2 * next], this.xy[2 * next + 1] - offsets[2 * next + 1]).texture(1.0F, 1.0F).color(this.color);
         consumer.vertex(this.pose, this.xy[2 * next] + offsets[2 * next], this.xy[2 * next + 1] + offsets[2 * next + 1]).texture(1.0F, 0.0F).color(this.color);
      }
   }

   public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
      return RenderPipelines.GUI_TEXTURED;
   }
}
