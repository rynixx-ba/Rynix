package com.zyrix.client.gui;

import com.zyrix.client.ZyrixClient;
import com.zyrix.client.categories.theme.ThemeCustomizer;
import com.zyrix.client.render.CardMatrixUtils;
import com.zyrix.client.render.ZyrixRoundedUtils;
import com.zyrix.client.render.MatrixEspUtils;
import com.zyrix.client.render.VertexTextureFont;
import java.awt.Color;
import net.minecraft.client.gui.DrawContext;
import com.zyrix.client.utils.PaletteBase;

public class ThemeWhole {
   private static final ThemePreset[] CARD_PRESETS = ThemePreset.values();
   private static final int CARD_COUNT = CARD_PRESETS.length;
   private static final int GRID_COLUMNS = 4;
   private static final int CARD_GAP_X = 6;
   private static final int CARD_GAP_Y = 9;
   private static final int SWATCH_COUNT = 5;
   private static final int SWATCH_GAP = 3;
   private static final int SWATCH_PADDING = 4;
   private static final int SWATCH_HEIGHT = 15;
   private static final int SWATCH_BOTTOM_PADDING = 5;
   private static final int NAME_TO_SWATCH_GAP = 7;

   private float frameDeltaSeconds;
   private int paletteValue;
   private final float[] paletteAmounts;
   private final PaletteBase paletteBase;
   private long lastNanoTime;
   private int panelX;
   private int paletteWholeValue;
   private int themeWholeValue;
   private final float[] paletteWholeTable = new float[CARD_COUNT];
   private final int[][] releaseRightInts;
   private int releaseRightValue;
   private long lastNanoTimePaletteWhole;
   private int paletteWholeValuePaletteWhol;

   private static int getValue(int themeWholeValue, int themeWholeValue2, float themeWholeValue3) {
      return 0xFF000000 | getValue(themeWholeValue | 0xFF000000, themeWholeValue2 | 0xFF000000, (double)themeWholeValue3) & 16777215;
   }

   public void handlePaletteWhole(int paletteWholeValue, int editClusterValue, int paletteValue, int value) {
      this.paletteWholeValuePaletteWhol = paletteWholeValue;
      this.paletteWholeValue = editClusterValue;
      this.paletteValue = paletteValue;
      this.themeWholeValue = value;
   }

   private static float getMax(float themeWholeLimit) {
      return themeWholeLimit < 0.0F ? 0.0F : (themeWholeLimit > 1.0F ? 1.0F : themeWholeLimit);
   }

   private static boolean canFlag(int mouseX, int mouseY, int boxX, int boxY, int boxWidth, int boxHeight) {
      return mouseX >= boxX && mouseX <= boxX + boxWidth && mouseY >= boxY && mouseY <= boxY + boxHeight;
   }

   private static int getValue(int themeWholeValue) {
      return 0xFF000000 | themeWholeValue & 16777215;
   }

   private float getMin(float current, float target, float speed) {
      float eased = current + (target - current) * (1.0F - (float)Math.exp(-speed * this.frameDeltaSeconds));
      return Math.abs(target - eased) < 0.0015F ? target : eased;
   }

   private static int getActivePresetIndex() {
      ThemePreset activePreset = ThemeEngine.getActivePreset();

      for (int i = 0; i < CARD_COUNT; i++) {
         if (CARD_PRESETS[i] == activePreset) {
            return i;
         }
      }

      return -1;
   }

   public void renderPaletteWhole(DrawContext context, int panelX, int panelY) {
      this.panelX = panelX;
      this.releaseRightValue = panelY;
      int instance = getActivePresetIndex();
      long nanoTime = System.nanoTime();
      boolean paletteWholeFlag = this.lastNanoTime == 0L || nanoTime - this.lastNanoTime > 250000000L;
      this.frameDeltaSeconds = paletteWholeFlag ? 0.0F : Math.min((float)(nanoTime - this.lastNanoTime) / 1.0E9F, 0.05F);
      this.lastNanoTime = nanoTime;
      if (paletteWholeFlag) {
         this.lastNanoTimePaletteWhole = nanoTime;

         for (int i = 0; i < this.paletteWholeTable.length; i++) {
            this.paletteWholeTable[i] = 0.0F;
            this.paletteAmounts[i] = i == instance ? 1.0F : 0.0F;
         }
      }

      float millis = (float)(nanoTime - this.lastNanoTimePaletteWhole) / 1000000.0F;
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int paletteWholeValue = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
      fontRenderer.handleForStringFloat("Click a preset card to theme the whole client", this.paletteWholeValuePaletteWhol + 2, this.paletteWholeValue + 1, new Color(-7630437, true));
      int paletteWholeValue2 = this.paletteWholeValue + paletteWholeValue + 12;
      int texturesIconsFactor = (this.paletteValue - 4 - 18) / GRID_COLUMNS;
      int paletteWholeValue4 = this.getValue();

      for (int j = 0; j < CARD_COUNT; j++) {
         int paletteWholeFactor = j % GRID_COLUMNS;
         int paletteWholeFactor2 = j / GRID_COLUMNS;
         int paletteWholeValue5 = this.paletteWholeValuePaletteWhol + 2 + paletteWholeFactor * (texturesIconsFactor + CARD_GAP_X);
         int paletteWholeValue6 = paletteWholeValue2 + paletteWholeFactor2 * (paletteWholeValue4 + CARD_GAP_Y);
         float releaseRightBound = getAmount(getMax((millis - j * 28.0F) / 300.0F));
         this.renderReleaseRight(context, fontRenderer, j, paletteWholeValue5, paletteWholeValue6, texturesIconsFactor, paletteWholeValue4, paletteWholeValue, j == instance, releaseRightBound);
      }
   }

   private static int getValue(int themeWholeValue, float themeWholeValue2) {
      return getValue(themeWholeValue, -1, themeWholeValue2);
   }

   private int getRendererFont() {
      return (int)ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzBrown();
   }

   private int getValue() {
      return this.getRendererFont() + NAME_TO_SWATCH_GAP + SWATCH_HEIGHT + SWATCH_BOTTOM_PADDING;
   }

   private void renderReleaseRight(DrawContext context, VertexTextureFont vertexTextureFont, int index, int releaseRightValue, int releaseRightValue2, int texturesIconsFactor, int releaseRightValue4, int releaseRightValue5, boolean releaseRightFlag, float releaseRightBound) {
      ThemePreset preset = CARD_PRESETS[index];
      float glfwLimit = releaseRightValue2 + (1.0F - releaseRightBound) * 10.0F;
      boolean canFlag2 = canFlag(this.panelX, this.releaseRightValue, releaseRightValue - 2, Math.round(glfwLimit) - 2, texturesIconsFactor + 4, releaseRightValue4 + 4);
      float pilotStatusBound = this.paletteWholeTable[index] = this.getMin(this.paletteWholeTable[index], canFlag2 ? 1.0F : 0.0F, canFlag2 ? 14.0F : 9.0F);
      float themeWholeLimit = this.paletteAmounts[index] = this.getMin(this.paletteAmounts[index], releaseRightFlag ? 1.0F : 0.0F, 9.0F);
      float f13 = glfwLimit;
      float matrixPeekValue = releaseRightValue - 2.0F;
      float amountMax = f13 - 2.0F;
      float revOffset = texturesIconsFactor + 4.0F;
      float fontOffset = releaseRightValue4 + 4.0F;
      float panelOverlay = ZyrixRoundedUtils.getPanelOverlay(Math.max(1.0E-4F, releaseRightBound));

      try {
         float releaseRightLimit = Math.max(themeWholeLimit * 0.16F, pilotStatusBound * 0.15F);
         if (releaseRightLimit > 0.004F) {
            MatrixPeekUtilsRender.renderMatrixPeekForDrawContextFloat(
               context, matrixPeekValue, amountMax, revOffset, fontOffset, 7.0F, getValueForIntFloat(ThemeEngine.getAccent(releaseRightValue2), releaseRightLimit), 7.0F, 0.42F
            );
         }

         int releaseRightValue10 = getValue(234881023, MatrixPeekUtilsRender.getReleaseRight(0.8), (double)(pilotStatusBound * 0.8F));
         int matrixStackValue = getValue(releaseRightValue10, -805306368 | ThemeEngine.getAccent(releaseRightValue2) & 16777215, (double)themeWholeLimit);
         int releaseRightValue12 = CardMatrixUtils.getValue(-15723751, -1, 0.02 + 0.06 * Math.max(pilotStatusBound, themeWholeLimit));
         MatrixPeekUtilsRender.renderForDrawContextFloat(context, matrixPeekValue, amountMax, revOffset, fontOffset, 6.0F, releaseRightValue12, matrixStackValue);
         int releaseRightValue13 = getValue(getValue(-7630437, -920587, (double)pilotStatusBound), getValue(MatrixEspUtils.releaseRightValue, 0.3F), (double)themeWholeLimit);
         vertexTextureFont.handleForStringFloat(vertexTextureFont.formatText(preset.getDisplayName(), texturesIconsFactor - 8), releaseRightValue + 1, f13, new Color(releaseRightValue13, true));
         if (themeWholeLimit > 0.01F) {
            MatrixPeekUtilsRender.renderMatrixPeek(
               context, releaseRightValue + texturesIconsFactor - 5.0F, f13 + 1.0F, 4.0F, 4.0F, 2.0F, getValueForIntFloat(ThemeEngine.getAccent(releaseRightValue2), themeWholeLimit)
            );
         }

         float releaseRightValue14 = f13 + releaseRightValue5 + NAME_TO_SWATCH_GAP;
         float innerWidth = texturesIconsFactor - SWATCH_PADDING * 2 - SWATCH_GAP * (SWATCH_COUNT - 1);
         float swatchWidth = innerWidth / SWATCH_COUNT;

         for (int j = 0; j < SWATCH_COUNT; j++) {
            float swatchX = releaseRightValue + SWATCH_PADDING + j * (swatchWidth + SWATCH_GAP);
            int swatchColor = preset == ThemePreset.CUSTOM ? getCustomSwatch(j) : preset.getSwatch(j);
            MatrixPeekUtilsRender.renderMatrixPeek(
               context, swatchX, releaseRightValue14, swatchWidth, SWATCH_HEIGHT, 2.5F, getValue(swatchColor, 0.12F * pilotStatusBound)
            );
         }

         int[] releaseRightValues = this.releaseRightInts[index];
         releaseRightValues[0] = releaseRightValue - 2;
         releaseRightValues[1] = Math.round(glfwLimit) - 2;
         releaseRightValues[2] = texturesIconsFactor + 4;
         releaseRightValues[3] = releaseRightValue4 + 4;
      } finally {
         ZyrixRoundedUtils.handlePanelOverlay(panelOverlay);
      }
   }

   /** CUSTOM card swatches preview the live engine channels so they always match the current look. */
   private static int getCustomSwatch(int swatchIndex) {
      switch (swatchIndex) {
         case 0:
            return ThemeEngine.getPrimaryAccent();
         case 1:
            return ThemeEngine.getSecondaryAccent();
         case 2:
            return ThemeEngine.getBackgroundColor();
         case 3:
            return ThemeEngine.getSurfaceColor();
         default:
            return ThemeEngine.getBorderGlowColor();
      }
   }

   private static int getValueForIntFloat(int themeWholeValue, float themeWholeLimit) {
      int round = Math.round(255.0F * getMax(themeWholeLimit));
      return round << 24 | themeWholeValue & 16777215;
   }

   public boolean canTheme(double mouseX, double mouseY, int button) {
      if (button != 0) {
         return false;
      } else {
         int mouseX2 = (int)mouseX;
         int mouseY2 = (int)mouseY;

         for (int i = 0; i < CARD_COUNT; i++) {
            int[] themeValues = this.releaseRightInts[i];
            if (themeValues[2] > 0 && canFlag(mouseX2, mouseY2, themeValues[0], themeValues[1], themeValues[2], themeValues[3])) {
               applyPresetCard(CARD_PRESETS[i]);
               return true;
            }
         }

         return false;
      }
   }

   /**
    * Applies a preset card click: the Theme Preset enum setting is switched so
    * the regular ThemeCustomizer tick sync drives the main color / blur
    * settings (with the engine-driving suppression and the applied toast),
    * and the engine targets move right now so the smooth transition starts on
    * this frame already.
    */
   private static void applyPresetCard(ThemePreset preset) {
      ThemeCustomizer singleton = ThemeCustomizer.singleton;
      if (singleton != null) {
         MatrixEspUtils.updateFlag();
         singleton.themePreset.handle(preset.getDisplayName());
         MatrixEspUtils.updateFlagTime();
         ThemeEngine.applyPreset(preset);
      }
   }

   private static float getAmount(float themeWholeValue) {
      themeWholeValue = getMax(themeWholeValue);
      float themeWholeFactor = 1.0F - themeWholeValue;
      return 1.0F - themeWholeFactor * themeWholeFactor * themeWholeFactor;
   }

   private static int getValue(int themeWholeValue, int themeWholeValue2, double themeWholeFactor) {
      themeWholeFactor = Math.max(0.0, Math.min(1.0, themeWholeFactor));
      int themeWholeValue3 = themeWholeValue >> 24 & 0xFF;
      int themeWholeValue4 = themeWholeValue >> 16 & 0xFF;
      int themeWholeValue5 = themeWholeValue >> 8 & 0xFF;
      int themeWholeValue6 = themeWholeValue & 0xFF;
      int themeWholeValue7 = themeWholeValue2 >> 24 & 0xFF;
      int themeWholeValue8 = themeWholeValue2 >> 16 & 0xFF;
      int themeWholeValue9 = themeWholeValue2 >> 8 & 0xFF;
      int themeWholeValue10 = themeWholeValue2 & 0xFF;
      return (int)(themeWholeValue3 + (themeWholeValue7 - themeWholeValue3) * themeWholeFactor) << 24
         | (int)(themeWholeValue4 + (themeWholeValue8 - themeWholeValue4) * themeWholeFactor) << 16
         | (int)(themeWholeValue5 + (themeWholeValue9 - themeWholeValue5) * themeWholeFactor) << 8
         | (int)(themeWholeValue6 + (themeWholeValue10 - themeWholeValue6) * themeWholeFactor);
   }

   public int getValueInt() {
      int themeWholeFactor = (CARD_COUNT + GRID_COLUMNS - 1) / GRID_COLUMNS;
      return this.getRendererFont() + 12 + themeWholeFactor * this.getValue() + (themeWholeFactor - 1) * CARD_GAP_Y + 2 + 2;
   }

   public ThemeWhole(PaletteBase paletteBase, int paletteWholeValue, int paletteWholeValue2, int paletteValue, int value) {
      this.paletteAmounts = new float[CARD_COUNT];
      this.releaseRightInts = new int[CARD_COUNT][4];
      this.frameDeltaSeconds = 0.0F;
      this.lastNanoTime = 0L;
      this.lastNanoTimePaletteWhole = 0L;
      this.paletteBase = paletteBase;
      this.paletteWholeValuePaletteWhol = paletteWholeValue;
      this.paletteWholeValue = paletteWholeValue2;
      this.paletteValue = paletteValue;
      this.themeWholeValue = value;
   }
}
