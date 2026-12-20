package com.zyrix.client.gui;

import java.util.Random;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumer;

/**
 * Independent backdrop effects for the ClickGUI window (rendered right after
 * the background / blur pass and before the module cards), selectable via the
 * "Background Effect" setting independently of the active color preset.
 *
 * <ul>
 * <li>{@link BackgroundEffect#MINIMAL} - clean translucent/solid backdrop with
 * zero animated shaders or particles.</li>
 * <li>{@link BackgroundEffect#GRADIENT} - subtle dual-tone ambient corner
 * glow built from the primary and secondary colors.</li>
 * <li>{@link BackgroundEffect#AURORA} - smooth layered sine-wave light ribbons
 * drifting horizontally across the backdrop.</li>
 * <li>{@link BackgroundEffect#EMBER} - rising glowing embers with subtle
 * horizontal drift and an alpha fade near the top.</li>
 * <li>{@link BackgroundEffect#CYBER_GRID} - a perspective 3D scrolling neon
 * grid along the lower portion of the window.</li>
 * <li>{@link BackgroundEffect#SAKURA} - gently drifting, rotating petals
 * falling diagonally across the backdrop.</li>
 * </ul>
 *
 * Every effect is tinted dynamically with the active ThemeEngine primary /
 * secondary colors (and rides the RGB Flow wave when it is on). Rendering is
 * strictly clipped to the GUI bounds with the same scissor idiom used by
 * MatrixScissor / ScissorMax (context.enableScissor / disableScissor, which
 * the MixinDrawContext hook intersects with any parent scissor), and all
 * particle state lives in pre-allocated primitive {@code float[]} pools so no
 * object, list or shader is ever instantiated inside the render path. Reduce
 * Motion disables every animated pass with a single boolean check; the two
 * static backdrops (MINIMAL, GRADIENT) keep rendering because nothing moves.
 */
public final class GuiBackgroundEffect {
   public enum BackgroundEffect {
      MINIMAL, GRADIENT, AURORA, EMBER, CYBER_GRID, SAKURA
   }

   private static final int EMBER_COUNT = 34;
   private static final int PETAL_COUNT = 24;
   private static final int AURORA_RIBBONS = 3;
   private static final int AURORA_SEGMENTS = 26;
   private static final int GRID_ROWS = 8;
   private static final int GRID_COLUMNS = 11;
   private static final int GRADIENT_COLUMNS = 16;
   private static final int GRADIENT_ROWS = 9;
   private static final int GRADIENT_CORNER_LAYERS = 3;

   private static final float EMBER_MIN_RISE = 16.0F;
   private static final float EMBER_MAX_RISE = 38.0F;
   private static final float EMBER_MIN_SIZE = 1.6F;
   private static final float EMBER_MAX_SIZE = 3.4F;
   private static final float PETAL_MIN_FALL = 9.0F;
   private static final float PETAL_MAX_FALL = 19.0F;
   private static final float PETAL_MIN_SIZE = 3.2F;
   private static final float PETAL_MAX_SIZE = 5.6F;
   private static final float TWO_PI = 6.2831855F;

   // Pre-allocated ember pool: x, y, rise speed, sine phase, size and the primary/secondary mix.
   private static final float[] EMBER_X = new float[EMBER_COUNT];
   private static final float[] EMBER_Y = new float[EMBER_COUNT];
   private static final float[] EMBER_RISE = new float[EMBER_COUNT];
   private static final float[] EMBER_PHASE = new float[EMBER_COUNT];
   private static final float[] EMBER_SIZE = new float[EMBER_COUNT];
   private static final float[] EMBER_MIX = new float[EMBER_COUNT];

   // Pre-allocated sakura pool: x, y, rotation, rotation speed, drift, fall speed, size and mix.
   private static final float[] PETAL_X = new float[PETAL_COUNT];
   private static final float[] PETAL_Y = new float[PETAL_COUNT];
   private static final float[] PETAL_ROT = new float[PETAL_COUNT];
   private static final float[] PETAL_ROT_SPEED = new float[PETAL_COUNT];
   private static final float[] PETAL_DRIFT = new float[PETAL_COUNT];
   private static final float[] PETAL_FALL = new float[PETAL_COUNT];
   private static final float[] PETAL_SIZE = new float[PETAL_COUNT];
   private static final float[] PETAL_MIX = new float[PETAL_COUNT];

   private static final Random POOL_RANDOM = new Random(70242373L);

   private static BackgroundEffect activeEffect = BackgroundEffect.MINIMAL;
   private static boolean poolsInitialized;
   private static float effectTime;
   private static long lastFrameNano;
   private static float alphaMultiplier = 1.0F;

   private GuiBackgroundEffect() {
   }

   /** Maps the "Background Effect" option text onto the enum; unknown text keeps the current effect. */
   public static void setActiveName(String effectName) {
      if ("Aurora".equalsIgnoreCase(effectName)) {
         setActiveEffect(BackgroundEffect.AURORA);
      } else if ("Ember".equalsIgnoreCase(effectName)) {
         setActiveEffect(BackgroundEffect.EMBER);
      } else if ("Cyber Grid".equalsIgnoreCase(effectName)) {
         setActiveEffect(BackgroundEffect.CYBER_GRID);
      } else if ("Sakura".equalsIgnoreCase(effectName)) {
         setActiveEffect(BackgroundEffect.SAKURA);
      } else if ("Gradient".equalsIgnoreCase(effectName)) {
         setActiveEffect(BackgroundEffect.GRADIENT);
      } else if ("Minimal".equalsIgnoreCase(effectName) || "None".equalsIgnoreCase(effectName)) {
         setActiveEffect(BackgroundEffect.MINIMAL);
      }
   }

   public static void setActiveEffect(BackgroundEffect effect) {
      activeEffect = effect == null ? BackgroundEffect.MINIMAL : effect;
      lastFrameNano = 0L;
   }

   public static BackgroundEffect getActiveEffect() {
      return activeEffect;
   }

   /** True while the effect animates anything (the static MINIMAL / GRADIENT backdrops do not). */
   private static boolean isAnimatedEffect(BackgroundEffect effect) {
      return effect == BackgroundEffect.AURORA || effect == BackgroundEffect.EMBER || effect == BackgroundEffect.CYBER_GRID || effect == BackgroundEffect.SAKURA;
   }

   /**
    * Renders the active effect inside the ClickGUI window, right after the
    * background / blur pass and before the module cards. Strictly clipped to
    * the given GUI bounds (MatrixScissor / ScissorMax scissor idiom).
    * {@code entranceAlpha} fades the effect in with the window entrance.
    * Reduce Motion skips every animated pass entirely to maximise FPS.
    */
   public static void renderBackgroundEffect(DrawContext context, float x, float y, float width, float height, float entranceAlpha) {
      BackgroundEffect effect = activeEffect;
      if (width > 4.0F && height > 4.0F) {
         if (isAnimatedEffect(effect) && ThemeEngine.isReduceMotion()) {
            // Reduce Motion: the animated effect passes are disabled entirely.
            lastFrameNano = 0L;
            return;
         }

         float deltaTime = 0.0F;
         if (isAnimatedEffect(effect)) {
            long nanoTime = System.nanoTime();
            if (lastFrameNano != 0L) {
               deltaTime = (float)(nanoTime - lastFrameNano) / 1.0E9F;
               if (deltaTime > 0.05F) {
                  deltaTime = 0.05F;
               }
            }

            lastFrameNano = nanoTime;
            effectTime += deltaTime;
         }

         alphaMultiplier = entranceAlpha < 0.0F ? 0.0F : (entranceAlpha > 1.0F ? 1.0F : entranceAlpha);
         if (alphaMultiplier > 0.002F) {
            ensurePools();
            context.enableScissor(Math.round(x), Math.round(y), Math.round(x + width), Math.round(y + height));

            try {
               switch (effect) {
                  case MINIMAL:
                     renderMinimal(x, y, width, height);
                     break;
                  case GRADIENT:
                     renderGradient(x, y, width, height);
                     break;
                  case AURORA:
                     renderAurora(x, y, width, height);
                     break;
                  case EMBER:
                     renderEmbers(x, y, width, height, deltaTime);
                     break;
                  case CYBER_GRID:
                     renderCyberGrid(x, y, width, height);
                     break;
                  case SAKURA:
                     renderPetals(x, y, width, height, deltaTime);
                     break;
                  default:
                     break;
               }
            } finally {
               context.disableScissor();
            }
         }
      }
   }

   private static void ensurePools() {
      if (!poolsInitialized) {
         poolsInitialized = true;

         for (int i = 0; i < EMBER_COUNT; i++) {
            EMBER_X[i] = POOL_RANDOM.nextFloat();
            EMBER_Y[i] = POOL_RANDOM.nextFloat();
            EMBER_RISE[i] = EMBER_MIN_RISE + POOL_RANDOM.nextFloat() * (EMBER_MAX_RISE - EMBER_MIN_RISE);
            EMBER_PHASE[i] = POOL_RANDOM.nextFloat() * TWO_PI;
            EMBER_SIZE[i] = EMBER_MIN_SIZE + POOL_RANDOM.nextFloat() * (EMBER_MAX_SIZE - EMBER_MIN_SIZE);
            EMBER_MIX[i] = POOL_RANDOM.nextFloat();
         }

         for (int i = 0; i < PETAL_COUNT; i++) {
            PETAL_X[i] = POOL_RANDOM.nextFloat();
            PETAL_Y[i] = POOL_RANDOM.nextFloat();
            PETAL_ROT[i] = POOL_RANDOM.nextFloat() * TWO_PI;
            PETAL_ROT_SPEED[i] = (POOL_RANDOM.nextFloat() - 0.5F) * 1.9F;
            PETAL_DRIFT[i] = 8.0F + POOL_RANDOM.nextFloat() * 16.0F;
            PETAL_FALL[i] = PETAL_MIN_FALL + POOL_RANDOM.nextFloat() * (PETAL_MAX_FALL - PETAL_MIN_FALL);
            PETAL_SIZE[i] = PETAL_MIN_SIZE + POOL_RANDOM.nextFloat() * (PETAL_MAX_SIZE - PETAL_MIN_SIZE);
            PETAL_MIX[i] = POOL_RANDOM.nextFloat();
         }
      }
   }

   /** Clean translucent backdrop with zero animated shaders or particles. */
   private static void renderMinimal(float x, float y, float width, float height) {
      VertexConsumer quads = VertexGuiUtils.getQuads();
      int washColor = ThemeEngine.lerpColor(ThemeEngine.getBackgroundColor(), ThemeEngine.getSurfaceColor(), 0.35F);
      int washAlpha = (int)(24.0F * alphaMultiplier);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + width - 2.0F, y + height - 2.0F, washColor & 0xFFFFFF | washAlpha << 24);

      int edgeColor = ThemeEngine.getSurfaceColor();
      int edgeAlpha = (int)(13.0F * alphaMultiplier);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + width - 2.0F, y + 5.0F, edgeColor & 0xFFFFFF | edgeAlpha << 24);
      VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + height - 5.0F, x + width - 2.0F, y + height - 2.0F, edgeColor & 0xFFFFFF | edgeAlpha << 24);
      VertexGuiUtils.updateBufferClose();
   }

   /** Subtle dual-tone ambient corner glow built from the primary and secondary colors. */
   private static void renderGradient(float x, float y, float width, float height) {
      VertexConsumer quads = VertexGuiUtils.getQuads();
      int primaryColor = ThemeEngine.isRgbFlow() ? ThemeEngine.getSyncedAccent(0.0F) : ThemeEngine.getPrimaryAccent();
      int secondaryColor = ThemeEngine.isRgbFlow() ? ThemeEngine.getSyncedAccent(height) : ThemeEngine.getSecondaryAccent();

      // Smooth diagonal wash from the primary (top left) to the secondary (bottom right).
      int cellAlpha = (int)(16.0F * alphaMultiplier);

      for (int row = 0; row < GRADIENT_ROWS; row++) {
         float cellY1 = y + height * row / GRADIENT_ROWS;
         float cellY2 = y + height * (row + 1) / GRADIENT_ROWS;

         for (int column = 0; column < GRADIENT_COLUMNS; column++) {
            float cellX1 = x + width * column / GRADIENT_COLUMNS;
            float cellX2 = x + width * (column + 1) / GRADIENT_COLUMNS;
            float mix = (float)(column + row) / (float)(GRADIENT_COLUMNS + GRADIENT_ROWS - 2);
            int cellColor = ThemeEngine.lerpColor(primaryColor, secondaryColor, mix);
            VertexGuiUtils.handleVertexColor(quads, cellX1, cellY1, cellX2, cellY2, cellColor & 0xFFFFFF | cellAlpha << 24);
         }
      }

      // Layered corner anchor glows: primary at the top left, secondary at the bottom right.
      for (int layer = 0; layer < GRADIENT_CORNER_LAYERS; layer++) {
         float layerScale = 1.0F - layer * 0.3F;
         int layerAlpha = (int)((10.0F + 9.0F * layer) * alphaMultiplier);
         float glowWidth = width * 0.3F * layerScale;
         float glowHeight = height * 0.3F * layerScale;
         VertexGuiUtils.handleVertexColor(quads, x + 2.0F, y + 2.0F, x + 2.0F + glowWidth, y + 2.0F + glowHeight, primaryColor & 0xFFFFFF | layerAlpha << 24);
         VertexGuiUtils.handleVertexColor(
            quads, x + width - 2.0F - glowWidth, y + height - 2.0F - glowHeight, x + width - 2.0F, y + height - 2.0F, secondaryColor & 0xFFFFFF | layerAlpha << 24
         );
      }

      VertexGuiUtils.updateBufferClose();
   }

   /** Layered sine-wave light ribbons drifting horizontally across the backdrop. */
   private static void renderAurora(float x, float y, float width, float height) {
      VertexConsumer quads = VertexGuiUtils.getQuads();

      for (int ribbon = 0; ribbon < AURORA_RIBBONS; ribbon++) {
         float ribbonY = y + height * (0.22F + 0.2F * ribbon);
         float amplitude = height * (0.05F + 0.035F * ribbon);
         float wavelength = width * (0.9F + 0.35F * ribbon);
         float frequency = TWO_PI / Math.max(1.0F, wavelength);
         float phase = effectTime * (0.32F + 0.11F * ribbon) + ribbon * 2.1F;
         float halfThickness = height * (0.085F - 0.018F * ribbon);
         int ribbonColor = ribbon == 0
            ? ThemeEngine.getPrimaryAccent()
            : (ribbon == 1 ? ThemeEngine.getSecondaryAccent() : ThemeEngine.lerpColor(ThemeEngine.getPrimaryAccent(), ThemeEngine.getSecondaryAccent(), 0.5F));
         int haloAlpha = (int)(22.0F * alphaMultiplier);
         int coreAlpha = (int)(46.0F * alphaMultiplier);

         for (int segment = 0; segment < AURORA_SEGMENTS; segment++) {
            float x1 = x + width * segment / AURORA_SEGMENTS;
            float x2 = x + width * (segment + 1) / AURORA_SEGMENTS;
            float center1 = ribbonY + (float)Math.sin(x1 * frequency + phase) * amplitude;
            float center2 = ribbonY + (float)Math.sin(x2 * frequency + phase) * amplitude;
            VertexGuiUtils.handleVertexColor(quads, x1, center1 - halfThickness * 1.9F, x2, center2 + halfThickness * 1.9F, ribbonColor & 0xFFFFFF | haloAlpha << 24);
            VertexGuiUtils.handleVertexColor(quads, x1, center1 - halfThickness, x2, center2 + halfThickness, ribbonColor & 0xFFFFFF | coreAlpha << 24);
         }
      }

      VertexGuiUtils.updateBufferClose();
   }

   /** Rising glowing embers with subtle horizontal drift and an alpha fade near the top. */
   private static void renderEmbers(float x, float y, float width, float height, float deltaTime) {
      VertexConsumer quads = VertexGuiUtils.getQuads();
      float fadeTop = height * 0.32F;

      for (int i = 0; i < EMBER_COUNT; i++) {
         float emberY = y + EMBER_Y[i] * height - EMBER_RISE[i] * deltaTime;
         float fade = (emberY - y) / fadeTop;
         if (fade > 1.0F) {
            fade = 1.0F;
         }

         if (fade <= 0.002F) {
            EMBER_Y[i] = 1.0F;
            EMBER_X[i] = POOL_RANDOM.nextFloat();
            EMBER_PHASE[i] = POOL_RANDOM.nextFloat() * TWO_PI;
            EMBER_MIX[i] = POOL_RANDOM.nextFloat();
         } else {
            EMBER_Y[i] = (emberY - y) / height;
            float emberX = x + EMBER_X[i] * width + (float)Math.sin(effectTime * 1.4F + EMBER_PHASE[i]) * width * 0.02F;
            float size = EMBER_SIZE[i];
            int emberColor = ThemeEngine.isRgbFlow()
               ? ThemeEngine.getSyncedAccent(emberY)
               : ThemeEngine.lerpColor(ThemeEngine.getPrimaryAccent(), ThemeEngine.getSecondaryAccent(), EMBER_MIX[i]);
            int coreAlpha = (int)(190.0F * fade * alphaMultiplier);
            int haloAlpha = (int)(58.0F * fade * alphaMultiplier);
            VertexGuiUtils.handleVertexColor(quads, emberX - size * 2.2F, emberY - size * 2.2F, emberX + size * 2.2F, emberY + size * 2.2F, emberColor & 0xFFFFFF | haloAlpha << 24);
            VertexGuiUtils.handleVertexColor(quads, emberX - size, emberY - size, emberX + size, emberY + size, emberColor & 0xFFFFFF | coreAlpha << 24);
         }
      }

      VertexGuiUtils.updateBufferClose();
   }

   /** Perspective 3D scrolling neon grid along the lower portion of the window. */
   private static void renderCyberGrid(float x, float y, float width, float height) {
      float horizonY = y + height * 0.46F;
      float bottomY = y + height - 3.0F;
      float vanishX = x + width * 0.5F;
      VertexConsumer quads = VertexGuiUtils.getQuads();
      int primaryColor = ThemeEngine.getPrimaryAccent();
      int secondaryColor = ThemeEngine.getSecondaryAccent();
      float scroll = effectTime * 0.55F % 1.0F;

      for (int row = 0; row < GRID_ROWS; row++) {
         float progress = (row + scroll) / GRID_ROWS;
         if (progress >= 1.0F) {
            progress -= 1.0F;
         }

         float perspective = progress * progress * (3.0F - 2.0F * progress);
         float lineY = horizonY + (bottomY - horizonY) * perspective;
         float lineThickness = 0.6F + 1.0F * perspective;
         int lineAlpha = (int)((30.0F + 92.0F * perspective) * alphaMultiplier);
         VertexGuiUtils.handleVertexColor(
            quads, x + 2.0F, lineY - lineThickness * 0.5F, x + width - 2.0F, lineY + lineThickness * 0.5F, primaryColor & 0xFFFFFF | lineAlpha << 24
         );
      }

      for (int column = 0; column < GRID_COLUMNS; column++) {
         float bottomX = x + width * column / (float)(GRID_COLUMNS - 1);
         float dirX = bottomX - vanishX;
         float dirY = bottomY - horizonY;
         float length = (float)Math.sqrt(dirX * dirX + dirY * dirY);
         if (length > 1.0E-4F) {
            float perpX = -dirY / length * 0.55F;
            float perpY = dirX / length * 0.55F;
            float nearness = (column == 0 || column == GRID_COLUMNS - 1) ? 1.0F : 0.72F;
            int lineAlpha = (int)(44.0F * nearness * alphaMultiplier);
            VertexGuiUtils.handleVertexColor(
               quads, vanishX + perpX, horizonY + perpY, bottomX + perpX, bottomY + perpY, secondaryColor & 0xFFFFFF | lineAlpha << 24
            );
            VertexGuiUtils.handleVertexColor(
               quads, vanishX - perpX, horizonY - perpY, bottomX - perpX, bottomY - perpY, secondaryColor & 0xFFFFFF | lineAlpha << 24
            );
         }
      }

      VertexGuiUtils.updateBufferClose();
   }

   /** Gently drifting, rotating petals falling diagonally across the backdrop. */
   private static void renderPetals(float x, float y, float width, float height, float deltaTime) {
      VertexConsumer quads = VertexGuiUtils.getQuads();

      for (int i = 0; i < PETAL_COUNT; i++) {
         float petalX = x + PETAL_X[i] * width + PETAL_DRIFT[i] * deltaTime;
         float petalY = y + PETAL_Y[i] * height + PETAL_FALL[i] * deltaTime;
         PETAL_ROT[i] += PETAL_ROT_SPEED[i] * deltaTime;
         if (petalY > y + height + 6.0F || petalX > x + width + 8.0F) {
            PETAL_Y[i] = -0.04F - POOL_RANDOM.nextFloat() * 0.08F;
            PETAL_X[i] = POOL_RANDOM.nextFloat() * 1.15F - 0.1F;
            PETAL_ROT[i] = POOL_RANDOM.nextFloat() * TWO_PI;
            PETAL_MIX[i] = POOL_RANDOM.nextFloat();
         } else {
            PETAL_X[i] = (petalX - x) / width;
            PETAL_Y[i] = (petalY - y) / height;
            float cos = (float)Math.cos(PETAL_ROT[i]);
            float sin = (float)Math.sin(PETAL_ROT[i]);
            float halfLong = PETAL_SIZE[i];
            float halfShort = PETAL_SIZE[i] * 0.55F;
            float longX = halfLong * cos;
            float longY = halfLong * sin;
            float shortX = halfShort * -sin;
            float shortY = halfShort * cos;
            int petalColor = ThemeEngine.isRgbFlow()
               ? ThemeEngine.getSyncedAccent(petalY)
               : ThemeEngine.lerpColor(ThemeEngine.getPrimaryAccent(), ThemeEngine.getSecondaryAccent(), PETAL_MIX[i]);
            int petalAlpha = (int)(105.0F * alphaMultiplier) << 24;
            int coreAlpha = (int)(58.0F * alphaMultiplier) << 24;
            VertexGuiUtils.handleVertexColor(
               quads,
               petalX - longX,
               petalY - longY,
               petalX + shortX,
               petalY + shortY,
               petalX + longX,
               petalY + longY,
               petalX - shortX,
               petalY - shortY,
               petalColor & 0xFFFFFF | petalAlpha
            );
            VertexGuiUtils.handleVertexColor(
               quads,
               petalX - longX * 0.45F,
               petalY - longY * 0.45F,
               petalX + shortX * 0.45F,
               petalY + shortY * 0.45F,
               petalX + longX * 0.45F,
               petalY + longY * 0.45F,
               petalX - shortX * 0.45F,
               petalY - shortY * 0.45F,
               petalColor & 0xFFFFFF | coreAlpha
            );
         }
      }

      VertexGuiUtils.updateBufferClose();
   }
}
