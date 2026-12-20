package com.zyrix.client.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumer;

/**
 * Surface material of the ClickGUI window ("Liquid Glass" system), independent of the
 * active color preset. Every style only changes how the window surface is composed -
 * the five color channels and the active preset stay exactly as they are, and switching
 * a surface never flips the preset to CUSTOM and never calls Screen.init().
 *
 * <ul>
 * <li>{@link #SOLID} - high-contrast opaque backdrop; the blur radius is forced to 0
 * so the whole {@code KawaseGpu} pass is skipped for maximum FPS.</li>
 * <li>{@link #FROSTED} - balanced translucent glass with the medium Kawase blur of the
 * active preset and a subtle border.</li>
 * <li>{@link #LIQUID_GLASS} - high-clarity translucent glass (alpha ~0.35-0.48) with a
 * soft blur and a crisp dual-layer specular rim: a bright top-left reflection plus a
 * subtle bottom-right theme glow, both scaled by the Specular Rim slider.</li>
 * <li>{@link #CLEAR} - ultra-transparent glass (alpha ~0.18-0.25) with a sharp 1px
 * theme border and faint contrast bands so text stays legible over bright sky/snow.</li>
 * <li>{@link #TINTED} - deeply color-infused translucent glass tinted toward the active
 * ThemeEngine primary / secondary palette.</li>
 * </ul>
 *
 * All state lives in {@link ThemeEngine} (active style, Glass Opacity, Specular Rim);
 * this enum is allocation-free and safe to call from per-frame render code.
 */
public enum SurfaceStyle {
   SOLID("Solid", 1.0F),
   FROSTED("Frosted", 0.62F),
   LIQUID_GLASS("Liquid Glass", 0.45F),
   CLEAR("Clear", 0.22F),
   TINTED("Tinted", 0.48F);

   private final String displayName;
   private final float baseAlpha;

   private SurfaceStyle(String displayName, float baseAlpha) {
      this.displayName = displayName;
      this.baseAlpha = baseAlpha;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   /** @return the preset matching the Theme Customizer option text, FROSTED for anything unknown. */
   public static SurfaceStyle fromDisplayName(String displayName) {
      for (SurfaceStyle style : values()) {
         if (style.displayName.equalsIgnoreCase(displayName)) {
            return style;
         }
      }

      return FROSTED;
   }

   /** True when this surface is fully opaque and the blur pass is skipped entirely. */
   public boolean isOpaque() {
      return this == SOLID;
   }

   /**
    * Window fill alpha (0-1) for this surface. The Glass Opacity slider (0.15-1.0)
    * scales how much of the base translucency survives; SOLID is always opaque.
    */
   public float getFillAlpha(float glassOpacity, boolean blurActive) {
      if (this == SOLID) {
         return 1.0F;
      } else {
         float opacity = glassOpacity < 0.15F ? 0.15F : (glassOpacity > 1.0F ? 1.0F : glassOpacity);
         if (this == FROSTED) {
            // The stock frosted look: deeper fill when the blur is bypassed so the
            // panel stays readable, exactly like the pre-surface behavior.
            float base = blurActive ? 0.55F : 0.88F;
            return Math.min(1.0F, base * (0.55F + 0.45F * opacity));
         } else {
            float base = this.baseAlpha * (0.4F + 0.6F * opacity);
            return Math.max(0.1F, Math.min(0.92F, base));
         }
      }
   }

   /**
    * Renders the surface-specific glass layer of the ClickGUI window: the specular rim
    * of LIQUID_GLASS, the sharp 1px border and legibility bands of CLEAR, the tint of
    * TINTED and the subtle frame of FROSTED. SOLID needs no layer. Strictly clipped
    * to the given bounds (MatrixScissor / ScissorMax idiom) and allocation-free.
    */
   public static void renderSurfaceOverlay(
      DrawContext context, SurfaceStyle style, float x, float y, float width, float height, float glassOpacity, float specularRim, float entranceAlpha
   ) {
      if (style != SOLID && width > 4.0F && height > 4.0F && entranceAlpha > 0.002F) {
         float rim = specularRim < 0.0F ? 0.0F : (specularRim > 1.0F ? 1.0F : specularRim);
         int primaryColor = ThemeEngine.getPrimaryAccent();
         int secondaryColor = ThemeEngine.getSecondaryAccent();
         VertexConsumer quads = VertexGuiUtils.getQuads();

         try {
            context.enableScissor(Math.round(x), Math.round(y), Math.round(x + width), Math.round(y + height));

            switch (style) {
               case LIQUID_GLASS:
                  renderSpecularRim(quads, x, y, width, height, rim, entranceAlpha, primaryColor, secondaryColor);
                  break;
               case CLEAR:
                  renderSharpBorder(quads, x, y, width, height, entranceAlpha, primaryColor);
                  renderLegibilityBands(quads, x, y, width, height, entranceAlpha, glassOpacity);
                  break;
               case TINTED:
                  renderTintedFill(quads, x, y, width, height, entranceAlpha, glassOpacity, primaryColor, secondaryColor);
                  renderSharpBorder(quads, x, y, width, height, entranceAlpha * 0.6F, secondaryColor);
                  break;
               case FROSTED:
                  renderFrostFrame(quads, x, y, width, height, entranceAlpha, secondaryColor);
                  break;
               default:
                  break;
            }
         } finally {
            context.disableScissor();
            VertexGuiUtils.updateBufferClose();
         }
      }
   }

   /**
    * Dual-layer specular rim of LIQUID_GLASS: a bright top-left reflection (two thin
    * gradient bands along the top and left edges, white-tinted toward the primary) and
    * a subtle bottom-right theme glow (secondary-tinted bands along the bottom and
    * right edges), both scaled by the Specular Rim slider.
    */
   private static void renderSpecularRim(
      VertexConsumer quads, float x, float y, float width, float height, float rim, float entranceAlpha, int primaryColor, int secondaryColor
   ) {
      float band = 3.0F + 2.0F * rim;
      int reflectColor = ThemeEngine.lerpColor(0xFFFFFFFF, 0xFF000000 | primaryColor & 0xFFFFFF, 0.35F);
      float reflectAlpha = Math.round((52.0F + 74.0F * rim) * entranceAlpha);
      float glowAlpha = Math.round((26.0F + 48.0F * rim) * entranceAlpha);

      // Bright top-left reflection: top edge band, then a weaker left edge band.
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + width - 2.0F, y + 2.0F + band, reflectColor & 0xFFFFFF | (int)reflectAlpha << 24);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + 2.0F + band * 0.6F, y + height - 2.0F, reflectColor & 0xFFFFFF | (int)(reflectAlpha * 0.6F) << 24);
      // Subtle bottom-right theme glow: bottom edge band, then a weaker right edge band.
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + height - 2.0F - band * 0.8F, x + width - 2.0F, y + height - 2.0F, secondaryColor & 0xFFFFFF | (int)glowAlpha << 24);
      VertexGuiUtils.handleVertexColor(quads, x + width - 2.0F - band * 0.6F, y + 2.0F, x + width - 2.0F, y + height - 2.0F, secondaryColor & 0xFFFFFF | (int)(glowAlpha * 0.6F) << 24);
   }

   /** Sharp 1px theme border of CLEAR / TINTED. */
   private static void renderSharpBorder(VertexConsumer quads, float x, float y, float width, float height, float entranceAlpha, int borderColor) {
      int borderAlpha = (int)Math.min(230.0F, 205.0F * entranceAlpha + 25.0F);
      int color = borderColor & 0xFFFFFF | borderAlpha << 24;

      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + width - 2.0F, y + 3.0F, color);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + height - 3.0F, x + width - 2.0F, y + height - 2.0F, color);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + 3.0F, y + height - 2.0F, color);
      VertexGuiUtils.handleVertexColor(quads, x + width - 3.0F, y + 2.0F, x + width - 2.0F, y + height - 2.0F, color);
   }

   /** Faint dark bands along the top and bottom text rows so ultra-clear glass stays legible. */
   private static void renderLegibilityBands(VertexConsumer quads, float x, float y, float width, float height, float entranceAlpha, float glassOpacity) {
      int bandAlpha = (int)(30.0F * entranceAlpha * (0.5F + 0.5F * Math.min(1.0F, glassOpacity / 0.5F)));
      if (bandAlpha > 1) {
         VertexGuiUtils.handleVertexColor(quads, x + 3.0F, y + 3.0F, x + width - 3.0F, y + 22.0F, bandAlpha << 24);
         VertexGuiUtils.handleVertexColor(quads, x + 3.0F, y + height - 22.0F, x + width - 3.0F, y + height - 3.0F, bandAlpha << 24);
      }
   }

   /** Deeply color-infused fill of TINTED, riding a primary/secondary blend. */
   private static void renderTintedFill(
      VertexConsumer quads, float x, float y, float width, float height, float entranceAlpha, float glassOpacity, int primaryColor, int secondaryColor
   ) {
      int tintColor = ThemeEngine.lerpColor(0xFF000000 | primaryColor & 0xFFFFFF, 0xFF000000 | secondaryColor & 0xFFFFFF, 0.5F);
      float tintAlpha = 46.0F * entranceAlpha * (0.4F + 0.6F * (glassOpacity < 0.15F ? 0.15F : glassOpacity));
      VertexGuiUtils.handleVertexColor(quads, x + 3.0F, y + 3.0F, x + width - 3.0F, y + height - 3.0F, tintColor & 0xFFFFFF | (int)tintAlpha << 24);
   }

   /** Subtle frosted frame: a 1px inner border with a faint secondary glow. */
   private static void renderFrostFrame(VertexConsumer quads, float x, float y, float width, float height, float entranceAlpha, int secondaryColor) {
      int frameAlpha = (int)(34.0F * entranceAlpha);
      int color = secondaryColor & 0xFFFFFF | frameAlpha << 24;
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + width - 2.0F, y + 3.0F, color);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + height - 3.0F, x + width - 2.0F, y + height - 2.0F, color);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + 3.0F, y + height - 2.0F, color);
      VertexGuiUtils.handleVertexColor(quads, x + width - 3.0F, y + 2.0F, x + width - 2.0F, y + height - 2.0F, color);
   }
}
