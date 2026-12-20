package com.zyrix.kynex.render.state;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.zyrix.kynex.render.font.Fonts;
import net.minecraft.client.gl.RenderPipelines;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import net.minecraft.util.Identifier;

/**
 * Kynex render.state.PrismLattice port: every custom GUI pipeline of the
 * Kynex engine. The original GLSL is locked inside Kynex's AES-GCM
 * assets.bin, so the shaders here are re-authored to the exact same vertex
 * packing (UV0 = local px, UV1 = radius/shape, UV2 = size, LineWidth = bits).
 */
public final class PrismLattice {
   /** GUI quad: position, color, local px, radius/shape (int2), size (int2). */
   public static final VertexFormat GUI_FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION)
      .add("Color", VertexFormatElement.COLOR)
      .add("UV0", VertexFormatElement.UV0)
      .add("UV1", VertexFormatElement.UV1)
      .add("UV2", VertexFormatElement.UV2)
      .build();
   /** Glass quad: GUI_FORMAT + the packed bits channel (radius/alpha/border). */
   public static final VertexFormat GLASS_FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION)
      .add("Color", VertexFormatElement.COLOR)
      .add("UV0", VertexFormatElement.UV0)
      .add("UV1", VertexFormatElement.UV1)
      .add("UV2", VertexFormatElement.UV2)
      .add("LineWidth", VertexFormatElement.LINE_WIDTH)
      .build();

   private static final BlendFunction TRANSLUCENT = new BlendFunction(
      SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
   private static final BlendFunction PREMULTIPLIED = new BlendFunction(
      SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);

   /** Rounded rect with per-corner gradient (shape define 0 = plain). */
   public static final RenderPipeline sparseRing;
   /** Rounded rect rendered as a hue bar (shape define 1). */
   public static final RenderPipeline outerCurve;
   /** Rounded rect rendered as a saturation/value square (shape define 2). */
   public static final RenderPipeline innerGrain;
   /** Styled SDF shape (TintState packing: radius/8 + size/8) - fills, strokes, lines. */
   public static final RenderPipeline frontHalo;
   /** MSDF text: 2-color horizontal glyph gradient + backdrop bytes. */
   public static final RenderPipeline TEXT;
   /** MSDF icon layers (premultiplied alpha). */
   public static final RenderPipeline ICON;
   /** The stepped glass stack (Kynex ModuleList row shape). */
   public static final RenderPipeline baseRamp;
   /** Position + color + UV0 + UV2 quad (animated shade + radial blobs). */
   public static final VertexFormat SHADE_FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION)
      .add("Color", VertexFormatElement.COLOR)
      .add("UV0", VertexFormatElement.UV0)
      .add("UV2", VertexFormatElement.UV2)
      .build();
   /** The animated ClickGUI window gradient backdrop. */
   public static final RenderPipeline shade;
   /** Radial gradient blobs. */
   public static final RenderPipeline blob;

   /** Plain colored quad (the Kynex ChromaLedger / debug quads). */
   public static final RenderPipeline midBand;

   private PrismLattice() {
   }

   private static RenderPipeline.Builder gui(String name, VertexFormat format) {
      return RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
         .withLocation("pipeline/kynex_" + name)
         .withVertexShader(Identifier.of("zyrixclient", "core/kynex_" + name))
         .withFragmentShader(Identifier.of("zyrixclient", "core/kynex_" + name))
         .withVertexFormat(format, DrawMode.QUADS)
         .withBlend(TRANSLUCENT)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withDepthWrite(false)
         .withCull(false);
   }

   private static RenderPipeline rect(String name, int shape) {
      return RenderPipelines.register(
         gui(name, GUI_FORMAT).withShaderDefine("KYNEX_SHAPE", shape).build());
   }

   static {
      sparseRing = rect("rect", 0);
      outerCurve = rect("rect", 1);
      innerGrain = rect("rect", 2);
      frontHalo = RenderPipelines.register(gui("tint", GUI_FORMAT).build());
      TEXT = RenderPipelines.register(
         gui("text", GUI_FORMAT).withSampler("Sampler0").withShaderDefine("KYNEX_DISTANCE_RANGE", Fonts.DISTANCE_RANGE).build());
      ICON = RenderPipelines.register(
         gui("text", GUI_FORMAT).withSampler("Sampler0").withShaderDefine("KYNEX_DISTANCE_RANGE", Fonts.DISTANCE_RANGE)
            .withShaderDefine("KYNEX_PREMULTIPLIED", 1).withBlend(PREMULTIPLIED).build());
      baseRamp = RenderPipelines.register(gui("spline", GLASS_FORMAT).build());
      shade = RenderPipelines.register(gui("shade", SHADE_FORMAT).build());
      blob = RenderPipelines.register(gui("blob", SHADE_FORMAT).build());
      midBand = RenderPipelines.register(gui("plain", VertexFormat.builder()
         .add("Position", VertexFormatElement.POSITION)
         .add("Color", VertexFormatElement.COLOR).build()).build());
   }
}
