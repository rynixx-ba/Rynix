package com.zyrix.client.render;

import com.zyrix.client.ZyrixClient;
import com.zyrix.client.config.MsdfFontData;
import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.awt.Color;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import com.zyrix.client.utils.CardStatusUtilsFlag;

public class ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture extends VertexTextureFont {
   private  float abcdefghijklmnopqrstuvwxyzBrownAmount;
   private static float zyrixfontParsedAmount;
   private static final Identifier identifier = Identifier.of("zyrixclient", "font/msdf_zyrixfont");
   private static ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph zyrixfontParsedGlyph;
   /** Atlas distance range of the installed MSDF font (Kynex Comfortaa = 4.0). */
   private static float zyrixfontDistanceRange = 25.0F;
   private static NativeImage readZyrixfontParsed;
   private static final Map<Integer, ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph> ZYRIXFONT_ZYRIXCLIENT_MAP = new HashMap<>();
   private boolean fontBufferActive;
   private final boolean brownActive;
   private  float brownAmount;
   private static final Map<Long, Float> ZYRIXFONT_PNG_MAP = new HashMap<>();
   private static float parsedZyrixfontAmount;
   private static final String QUICK_BROWN_FOX = "The quick brown fox ABCDEFGHIJKLMNOPQRSTUVWXYZ abcdefghijklmnopqrstuvwxyz 0123456789";
   private static final ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph[] zyrixfontZyrixclientGlyphs = new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph[256];
   private static boolean zyrixfontPngFlag;
   private static boolean zyrixfontJsonFlag = false;
   private BufferBuilder bufferBuilder;
   private static boolean zyrixfontParsedActive = false;
   private  float metricsFont;
   private static boolean fontMsdfFlag = false;

   private void handleFontBuffer(String[] strings, float[] fontBufferValues, float[] fontBufferValues2, float fontBufferValue, int fontBufferLimit, Color color) {
      MatrixStack matrixStack = ZyrixClient.fontManager.getMatrixStack();
      Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
      float redScaled = color.getRed() / 255.0F;
      float greenScaled = color.getGreen() / 255.0F;
      float blueScaled = color.getBlue() / 255.0F;
      float fontBufferValue2 = color.getAlpha() / 255.0F * ZyrixRoundedUtils.panelOverlayAmount;
      BufferBuilder bufferBuilder = this.fontBufferActive ? this.bufferBuilder : null;

      for (int i = 0; i < fontBufferLimit; i++) {
         String orDefault = CardStatusUtilsFlag.getOrDefault(strings[i]);
         if (orDefault != null && !orDefault.isEmpty()) {
            updateMsdfTexture();
            if (!fontMsdfFlag) {
               break;
            }

            bufferBuilder = this.getAmountAbcdefghijklmnopqrstuvwxyz(bufferBuilder, positionMatrix, orDefault, fontBufferValues[i], fontBufferValues2 == null ? fontBufferValue : fontBufferValues2[i], redScaled, greenScaled, blueScaled, fontBufferValue2);
         }
      }

      if (this.fontBufferActive) {
         this.bufferBuilder = bufferBuilder;
      } else {
         if (bufferBuilder != null) {
            ZyrixRoundedUtils.handleTextureView(bufferBuilder.end(), identifier, zyrixfontDistanceRange);
         }
      }
   }

   public ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture(float zyrixfontTextureValue) {
      super(getAsStream(), zyrixfontTextureValue);

      boolean flag;
      try {
         updateZyrixfontParsed();
         float zyrixfontTextureValue2 = super.getAbcdefghijklmnopqrstuvwxyzZyrixfont("The quick brown fox ABCDEFGHIJKLMNOPQRSTUVWXYZ abcdefghijklmnopqrstuvwxyz 0123456789");
         float zyrixfontZyrixclient = getZyrixfontZyrixclient("The quick brown fox ABCDEFGHIJKLMNOPQRSTUVWXYZ abcdefghijklmnopqrstuvwxyz 0123456789");
         this.brownAmount = (
               zyrixfontZyrixclient > 0.0F ? zyrixfontTextureValue2 / zyrixfontZyrixclient : super.getAbcdefghijklmnopqrstuvwxyzBrown() / zyrixfontParsedAmount
            )
            * 1.0F;
         this.abcdefghijklmnopqrstuvwxyzBrownAmount = super.getAbcdefghijklmnopqrstuvwxyzBrown();
         this.metricsFont = this.getMetricsFont();
         flag = !zyrixfontParsedActive;
      } catch (Throwable e) {
         e.printStackTrace();
         flag = false;
      }

      this.brownActive = flag;
   }

   @Override
   public float getAbcdefghijklmnopqrstuvwxyzBrownBrownActive() {
      return this.brownActive ? 0.716F * this.brownAmount : super.getAbcdefghijklmnopqrstuvwxyzBrownBrownActive();
   }

   @Override
   public void handleFlag(String[] texts, float[] zyrixfontTextureValues, int zyrixfontTextureValue, float vertexTextureValue, Color color) {
      if (!this.brownActive) {
         super.handleFlag(texts, zyrixfontTextureValues, zyrixfontTextureValue, vertexTextureValue, color);
      } else {
         this.handleFontBuffer(texts, zyrixfontTextureValues, null, vertexTextureValue, zyrixfontTextureValue, color);
      }
   }

   @Override
   public void handleForStringFloat(String zyrixfontTextureText, float zyrixfontTextureValue, float f13, Color color) {
      this.handleFontBuffer(zyrixfontTextureText, zyrixfontTextureValue, f13, color);
   }

   public void updateBufferBuilder() {
      BufferBuilder bufferBuilder = this.bufferBuilder;
      this.fontBufferActive = false;
      this.bufferBuilder = null;
      if (bufferBuilder != null) {
         ZyrixRoundedUtils.handleTextureView(bufferBuilder.end(), identifier, zyrixfontDistanceRange);
      }
   }

   @Override
   public void handleFlag(String[] strings, float[] zyrixfontTextureValues, float[] zyrixfontTextureValues2, int zyrixfontTextureValue, Color color) {
      if (!this.brownActive) {
         super.handleFlag(strings, zyrixfontTextureValues, zyrixfontTextureValues2, zyrixfontTextureValue, color);
      } else {
         this.handleFontBuffer(strings, zyrixfontTextureValues, zyrixfontTextureValues2, 0.0F, zyrixfontTextureValue, color);
      }
   }

   public boolean isFlagBuffer() {
      if (this.brownActive && !this.fontBufferActive) {
         this.fontBufferActive = true;
         this.bufferBuilder = null;
         return true;
      } else {
         return false;
      }
   }

   @Override
   public int getAbcdefghijklmnopqrstuvwxyzBrown(int brownValue, int boxHeight) {
      return !this.brownActive
         ? super.getAbcdefghijklmnopqrstuvwxyzBrown(brownValue, boxHeight)
         : Math.round(brownValue + boxHeight / 2.0F - (this.metricsFont - 0.716F * this.brownAmount / 2.0F));
   }

   private static long getTime(int zyrixfontTextureValue, int charAt) {
      return (long)zyrixfontTextureValue << 32 | charAt & 4294967295L;
   }

   @Override
   public float getAbcdefghijklmnopqrstuvwxyzZyrixfont(String zyrixfontText) {
      zyrixfontText = CardStatusUtilsFlag.getOrDefault(zyrixfontText);
      if (!this.brownActive) {
         return super.getAbcdefghijklmnopqrstuvwxyzZyrixfont(zyrixfontText);
      } else if (zyrixfontText != null && !zyrixfontText.isEmpty()) {
         float zyrixfontTotal = 0.0F;
         int zyrixfontValue = -1;

         for (int i = 0; i < zyrixfontText.length(); i++) {
            char charAt = zyrixfontText.charAt(i);
            ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph zyrixfontZyrixclient = getZyrixfontZyrixclient(charAt);
            if (zyrixfontZyrixclient == null) {
               zyrixfontValue = charAt;
            } else {
               if (zyrixfontPngFlag && zyrixfontValue != -1) {
                  Float zyrixfont_png_map = ZYRIXFONT_PNG_MAP.get(getTime(zyrixfontValue, charAt));
                  if (zyrixfont_png_map != null) {
                     zyrixfontTotal += zyrixfont_png_map * this.brownAmount;
                  }
               }

               zyrixfontTotal += zyrixfontZyrixclient.zyrixfontAmount * this.brownAmount;
               zyrixfontValue = charAt;
            }
         }

         return zyrixfontTotal;
      } else {
         return 0.0F;
      }
   }

   @Override
   public float getAbcdefghijklmnopqrstuvwxyzBrown() {
      return this.brownActive ? this.abcdefghijklmnopqrstuvwxyzBrownAmount : super.getAbcdefghijklmnopqrstuvwxyzBrown();
   }

   private static ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph getZyrixfontZyrixclient(int index) {
      ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph zyrixfontZyrixclient = index < 256 ? zyrixfontZyrixclientGlyphs[index] : ZYRIXFONT_ZYRIXCLIENT_MAP.get(index);
      if (zyrixfontZyrixclient == null && index != 32) {
         zyrixfontZyrixclient = zyrixfontParsedGlyph;
      }

      return zyrixfontZyrixclient;
   }

   private static synchronized void updateZyrixfontParsed()  throws java.io.IOException {
      if (!zyrixfontJsonFlag && !zyrixfontParsedActive) {
         try {
            MsdfFontData fromJson4;
            try (InputStream resourceAsStream = ZyrixClient.class.getClassLoader().getResourceAsStream("assets/zyrixclient/fonts/zyrixfont.json")) {
               if (resourceAsStream == null) {
                  throw new IllegalStateException("zyrixfont.json missing from resources");
               }

               fromJson4 = (MsdfFontData)new Gson().fromJson(new InputStreamReader(resourceAsStream, StandardCharsets.UTF_8), MsdfFontData.class);
            }

            if (fromJson4 != null && fromJson4.class172 != null && fromJson4.class245 != null && fromJson4.parsedZyrixfontItems != null) {
               zyrixfontParsedAmount = fromJson4.class245.parsedZyrixfontAmount;
               parsedZyrixfontAmount = fromJson4.class245.parsedZyrixfontAmount2;
               zyrixfontDistanceRange = fromJson4.class172.amount > 0.0F ? fromJson4.class172.amount : 25.0F;
               float parsedZyrixfontAmount2 = fromJson4.class172.parsedZyrixfontAmount;
               float parsedZyrixfontAmount22 = fromJson4.class172.parsedZyrixfontAmount2;

               for (MsdfFontData.Glyph glyph : fromJson4.parsedZyrixfontItems) {
                  ZYRIXFONT_ZYRIXCLIENT_MAP.put(glyph.value, new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph(glyph, parsedZyrixfontAmount2, parsedZyrixfontAmount22));
               }

               if (fromJson4.items != null) {
                  for (MsdfFontData.Kerning kerning : fromJson4.items) {
                     ZYRIXFONT_PNG_MAP.put(getTime(kerning.value, kerning.value2), kerning.amount);
                  }
               }

               for (int i = 0; i < zyrixfontZyrixclientGlyphs.length; i++) {
                  zyrixfontZyrixclientGlyphs[i] = ZYRIXFONT_ZYRIXCLIENT_MAP.get(i);
               }

               zyrixfontParsedGlyph = ZYRIXFONT_ZYRIXCLIENT_MAP.get(63);
               zyrixfontPngFlag = !ZYRIXFONT_PNG_MAP.isEmpty();

               try (InputStream resourceAsStream2 = ZyrixClient.class.getClassLoader().getResourceAsStream("assets/zyrixclient/fonts/zyrixfont.png")) {
                  if (resourceAsStream2 == null) {
                     throw new IllegalStateException("zyrixfont.png missing from resources");
                  }

                  readZyrixfontParsed = NativeImage.read(resourceAsStream2);
               }

               zyrixfontJsonFlag = true;
            } else {
               throw new IllegalStateException("zyrixfont.json parsed empty");
            }
         } catch (Throwable e) {
            zyrixfontParsedActive = true;
            throw e;
         }
      }
   }

   private void handleFontBuffer(String fontBufferText, float fontBufferValue, float f13, Color color) {
      fontBufferText = CardStatusUtilsFlag.getOrDefault(fontBufferText);
      if (!this.brownActive) {
         super.handleForStringFloat(fontBufferText, fontBufferValue, f13, color);
      } else if (fontBufferText != null && !fontBufferText.isEmpty()) {
         updateMsdfTexture();
         if (fontMsdfFlag) {
            MatrixStack matrixStack = ZyrixClient.fontManager.getMatrixStack();
            Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
            float redScaled = color.getRed() / 255.0F;
            float greenScaled = color.getGreen() / 255.0F;
            float blueScaled = color.getBlue() / 255.0F;
            float fontBufferValue3 = color.getAlpha() / 255.0F * ZyrixRoundedUtils.panelOverlayAmount;
            BufferBuilder bufferBuilder = this.getAmountAbcdefghijklmnopqrstuvwxyz(this.fontBufferActive ? this.bufferBuilder : null, positionMatrix, fontBufferText, fontBufferValue, f13, redScaled, greenScaled, blueScaled, fontBufferValue3);
            if (this.fontBufferActive) {
               this.bufferBuilder = bufferBuilder;
            } else {
               if (bufferBuilder != null) {
                  ZyrixRoundedUtils.handleTextureView(bufferBuilder.end(), identifier, zyrixfontDistanceRange);
               }
            }
         }
      }
   }

   private BufferBuilder getAmountAbcdefghijklmnopqrstuvwxyz(
      BufferBuilder begin2, Matrix4f matrix4f, String zyrixfontTextureText, float zyrixfontTextureValue, float f13, float redScaled, float greenScaled, float blueScaled, float zyrixfontTextureValue6
   ) {
      float zyrixfontTextureValue7 = f13 + this.metricsFont;
      float zyrixfontTextureTotal = zyrixfontTextureValue;
      int charAt8 = -1;

      for (int i = 0; i < zyrixfontTextureText.length(); i++) {
         char charAt = zyrixfontTextureText.charAt(i);
         ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph zyrixfontZyrixclient = getZyrixfontZyrixclient(charAt);
         if (zyrixfontZyrixclient == null) {
            charAt8 = charAt;
         } else {
            if (zyrixfontPngFlag && charAt8 != -1) {
               Float zyrixfont_png_map = ZYRIXFONT_PNG_MAP.get(getTime(charAt8, charAt));
               if (zyrixfont_png_map != null) {
                  zyrixfontTextureTotal += zyrixfont_png_map * this.brownAmount;
               }
            }

            if (zyrixfontZyrixclient.isAmount()) {
               if (begin2 == null) {
                  begin2 = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
               }

               float zyrixfontTextureValue9 = zyrixfontTextureValue7 - zyrixfontZyrixclient.planeTop * this.brownAmount;
               float zyrixfontTextureValue10 = zyrixfontZyrixclient.planeWidth * this.brownAmount;
               float zyrixfontTextureValue11 = zyrixfontZyrixclient.planeHeight * this.brownAmount;
               begin2.vertex(matrix4f, zyrixfontTextureTotal, zyrixfontTextureValue9 + zyrixfontTextureValue11, 0.0F).texture(zyrixfontZyrixclient.textureULeft, zyrixfontZyrixclient.glyphAmount).color(redScaled, greenScaled, blueScaled, zyrixfontTextureValue6);
               begin2.vertex(matrix4f, zyrixfontTextureTotal + zyrixfontTextureValue10, zyrixfontTextureValue9 + zyrixfontTextureValue11, 0.0F).texture(zyrixfontZyrixclient.textureURight, zyrixfontZyrixclient.glyphAmount).color(redScaled, greenScaled, blueScaled, zyrixfontTextureValue6);
               begin2.vertex(matrix4f, zyrixfontTextureTotal + zyrixfontTextureValue10, zyrixfontTextureValue9, 0.0F).texture(zyrixfontZyrixclient.textureURight, zyrixfontZyrixclient.textureVTop).color(redScaled, greenScaled, blueScaled, zyrixfontTextureValue6);
               begin2.vertex(matrix4f, zyrixfontTextureTotal, zyrixfontTextureValue9, 0.0F).texture(zyrixfontZyrixclient.textureULeft, zyrixfontZyrixclient.textureVTop).color(redScaled, greenScaled, blueScaled, zyrixfontTextureValue6);
            }

            zyrixfontTextureTotal += zyrixfontZyrixclient.zyrixfontAmount * this.brownAmount;
            charAt8 = charAt;
         }
      }

      return begin2;
   }

   private static InputStream getAsStream() {
      return ZyrixClient.class.getClassLoader().getResourceAsStream("assets/zyrixclient/font/font.ttf");
   }

   @Override
   public void handle(String zyrixfontTextureText, float zyrixfontTextureValue, float f13, Color color) {
      this.handleFontBuffer(zyrixfontTextureText, zyrixfontTextureValue, f13, color);
   }

   private static float getZyrixfontZyrixclient(String zyrixfontZyrixclientText) {
      float zyrixfontZyrixclient = 0.0F;
      int zyrixfontZyrixclientValue = -1;

      for (int i = 0; i < zyrixfontZyrixclientText.length(); i++) {
         char charAt = zyrixfontZyrixclientText.charAt(i);
         ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture.Glyph zyrixfont_zyrixclient_map = ZYRIXFONT_ZYRIXCLIENT_MAP.get(Integer.valueOf(charAt));
         if (zyrixfont_zyrixclient_map == null && charAt != ' ') {
            zyrixfont_zyrixclient_map = ZYRIXFONT_ZYRIXCLIENT_MAP.get(63);
         }

         if (zyrixfont_zyrixclient_map == null) {
            zyrixfontZyrixclientValue = charAt;
         } else {
            if (zyrixfontZyrixclientValue != -1) {
               Float zyrixfont_png_map = ZYRIXFONT_PNG_MAP.get(getTime(zyrixfontZyrixclientValue, charAt));
               if (zyrixfont_png_map != null) {
                  zyrixfontZyrixclient += zyrixfont_png_map;
               }
            }

            zyrixfontZyrixclient += zyrixfont_zyrixclient_map.zyrixfontAmount;
            zyrixfontZyrixclientValue = charAt;
         }
      }

      return zyrixfontZyrixclient;
   }

   private static void updateMsdfTexture() {
      if (!fontMsdfFlag && readZyrixfontParsed != null) {
         NativeImageBackedTexture nativeImageBackedTexture = new NativeImageBackedTexture(() -> "zyrix_msdf_zyrixfont", readZyrixfontParsed);
         MinecraftClient.getInstance().getTextureManager().registerTexture(identifier, nativeImageBackedTexture);
         fontMsdfFlag = true;
      }
   }

   private static final class Glyph {
      final float textureVTop;
      final float zyrixfontAmount;
      final float glyphAmount;
      final float textureULeft;
      final float planeHeight;
      final float textureURight;
      final float planeWidth;
      final float planeTop;

      boolean isAmount() {
         return this.planeWidth > 0.0F && this.planeHeight > 0.0F && (this.textureURight != this.textureULeft || this.glyphAmount != this.textureVTop);
      }

      Glyph(MsdfFontData.Glyph glyph, float glyphDivisor, float glyphDivisor2) {
         this.zyrixfontAmount = glyph.amount;
         MsdfFontData.Bounds class1912 = glyph.class1912;
         if (class1912 != null) {
            this.textureULeft = class1912.amount4 / glyphDivisor;
            this.textureURight = class1912.amount3 / glyphDivisor;
            this.textureVTop = 1.0F - class1912.amount2 / glyphDivisor2;
            this.glyphAmount = 1.0F - class1912.amount / glyphDivisor2;
         } else {
            this.textureULeft = this.textureURight = this.textureVTop = this.glyphAmount = 0.0F;
         }

         MsdfFontData.Bounds class191 = glyph.class191;
         if (class191 != null) {
            this.planeWidth = class191.amount3 - class191.amount4;
            this.planeHeight = class191.amount2 - class191.amount;
            this.planeTop = class191.amount2;
         } else {
            this.planeWidth = this.planeHeight = this.planeTop = 0.0F;
         }
      }
   }
}
