package com.zyrix.client.render;

import com.zyrix.client.ZyrixClient;
import com.zyrix.client.config.MsdfFontData;
import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

public final class VertexTexturePeek {
   private boolean textureReadActive;
   private float fontScale;
   private final String descriptor;
   private boolean parsedZyrixfontActive;
   private final Identifier zyrixclient;
   private VertexTexturePeek.Glyph[] zyrixclientClass137sParsedCor;
   private  boolean zyrixclientFlag;
   private static final Map<String, VertexTexturePeek> INSTANCES = new HashMap<>();
   private final Map<Integer, VertexTexturePeek.Glyph> parsedZyrixfontGlyphMap = new HashMap<>();
   private float parsedZyrixfontAmount;
   private final Map<Long, Float> parsedZyrixfontFloatMap = new HashMap<>();
   private int hashShift;
   private long[] zyrixclientTimes;
   private NativeImage readParsedZyrixfont;
   private int parsedZyrixfontValue;
   private float[] zyrixclientAmounts;
   /** Atlas distance range of this HUD font (Kynex Comfortaa = 4.0). */
   private float fontDistanceRange = 25.0F;

   public static VertexTexturePeek getIfAbsent(String ifAbsentText) {
      return INSTANCES.computeIfAbsent(ifAbsentText, VertexTexturePeek::new);
   }

   public static VertexTexturePeek getWave() {
      return getIfAbsent("comfortaa");
   }

   private void updateParsedZyrixfont()  throws java.io.IOException {
      String parsedZyrixfontText = "assets/zyrixclient/fonts/hud/" + this.descriptor + "/";

      MsdfFontData fromJson4;
      try (InputStream asStream = getAsStream(parsedZyrixfontText + "font.json")) {
         if (asStream == null) {
            throw new IllegalStateException("missing " + parsedZyrixfontText + "font.json");
         }

         fromJson4 = (MsdfFontData)new Gson().fromJson(new InputStreamReader(asStream, StandardCharsets.UTF_8), MsdfFontData.class);
      }

      if (fromJson4 != null && fromJson4.class172 != null && fromJson4.class245 != null && fromJson4.parsedZyrixfontItems != null) {
         this.fontScale = fromJson4.class245.parsedZyrixfontAmount;
         this.parsedZyrixfontAmount = fromJson4.class245.parsedZyrixfontAmount2;
         this.fontDistanceRange = fromJson4.class172.amount > 0.0F ? fromJson4.class172.amount : 25.0F;
         float parsedZyrixfontAmount = fromJson4.class172.parsedZyrixfontAmount;
         float parsedZyrixfontAmount2 = fromJson4.class172.parsedZyrixfontAmount2;

         for (MsdfFontData.Glyph glyph : fromJson4.parsedZyrixfontItems) {
            this.parsedZyrixfontGlyphMap.put(glyph.value, new VertexTexturePeek.Glyph(glyph, parsedZyrixfontAmount, parsedZyrixfontAmount2));
         }

         if (fromJson4.items != null) {
            for (MsdfFontData.Kerning kerning : fromJson4.items) {
               this.parsedZyrixfontFloatMap.put(getTime(kerning.value, kerning.value2), kerning.amount);
            }
         }

         try (InputStream asStream2 = getAsStream(parsedZyrixfontText + "font.png")) {
            if (asStream2 == null) {
               throw new IllegalStateException("missing " + parsedZyrixfontText + "font.png");
            }

            this.readParsedZyrixfont = NativeImage.read(asStream2);
         }

         int parsedZyrixfontValue = -1;

         for (int parsedZyrixfontLimit : this.parsedZyrixfontGlyphMap.keySet()) {
            if (parsedZyrixfontLimit >= 0 && parsedZyrixfontLimit <= 65535 && parsedZyrixfontLimit > parsedZyrixfontValue) {
               parsedZyrixfontValue = parsedZyrixfontLimit;
            }
         }

         VertexTexturePeek.Glyph[] zyrixclientClass137s = new VertexTexturePeek.Glyph[parsedZyrixfontValue + 1];

         for (Entry entry : this.parsedZyrixfontGlyphMap.entrySet()) {
            int index = (Integer)entry.getKey();
            if (index >= 0 && index <= 65535) {
               zyrixclientClass137s[index] = (VertexTexturePeek.Glyph)entry.getValue();
            }
         }

         this.zyrixclientClass137sParsedCor = zyrixclientClass137s;
         int value = 0;

         for (long keyItem : this.parsedZyrixfontFloatMap.keySet()) {
            if (keyItem >>> 32 <= 65535L && (keyItem & 4294967295L) <= 65535L) {
               value++;
            }
         }

         int parsedZyrixfontSize = 2;

         while (parsedZyrixfontSize < value * 2) {
            parsedZyrixfontSize <<= 1;
         }

         long[] zyrixclientTimes = new long[parsedZyrixfontSize];
         float[] zyrixclientAmounts = new float[parsedZyrixfontSize];
         Arrays.fill(zyrixclientTimes, Long.MIN_VALUE);
         int value2 = 64 - Integer.numberOfTrailingZeros(parsedZyrixfontSize);

         for (Entry entryItem : this.parsedZyrixfontFloatMap.entrySet()) {
            long parsedZyrixfontValue3 = (Long)entryItem.getKey();
            if (parsedZyrixfontValue3 >>> 32 <= 65535L && (parsedZyrixfontValue3 & 4294967295L) <= 65535L) {
               int index2 = (int)(parsedZyrixfontValue3 * -7046029254386353131L >>> value2);

               while (zyrixclientTimes[index2] != Long.MIN_VALUE) {
                  index2 = index2 + 1 & parsedZyrixfontSize - 1;
               }

               zyrixclientTimes[index2] = parsedZyrixfontValue3;
               zyrixclientAmounts[index2] = (Float)entryItem.getValue();
            }
         }

         this.zyrixclientTimes = zyrixclientTimes;
         this.zyrixclientAmounts = zyrixclientAmounts;
         this.hashShift = value2;
         this.parsedZyrixfontValue = value;
         this.parsedZyrixfontActive = true;
      } else {
         throw new IllegalStateException("empty descriptor: " + this.descriptor);
      }
   }

   public static VertexTexturePeek getSuisse() {
      return getIfAbsent("comfortaa");
   }

   public float getZyrixclientAmounts(String zyrixclientText, float zyrixclientValue) {
      if (this.parsedZyrixfontActive && zyrixclientText != null && !zyrixclientText.isEmpty()) {
         float zyrixclientFactor = getAmount(zyrixclientValue);
         float zyrixclientAmounts = 0.0F;
         int vertexTextureValue = -1;

         for (int i = 0; i < zyrixclientText.length(); i++) {
            char charAt = zyrixclientText.charAt(i);
            VertexTexturePeek.Glyph zyrixclient = this.getZyrixclient(charAt);
            if (zyrixclient == null) {
               vertexTextureValue = charAt;
            } else {
               if (vertexTextureValue != -1) {
                  int zyrixclientTimes = this.getZyrixclientTimes(getTime(vertexTextureValue, charAt));
                  if (zyrixclientTimes >= 0) {
                     zyrixclientAmounts += this.zyrixclientAmounts[zyrixclientTimes] * zyrixclientFactor;
                  }
               }

               zyrixclientAmounts += zyrixclient.zyrixclientAmount * zyrixclientFactor;
               vertexTextureValue = charAt;
            }
         }

         return zyrixclientAmounts;
      } else {
         return 0.0F;
      }
   }

   public void handleAmountPosition(String positionText, float positionValue, float positionValue2, int vertexTextureValue, int positionValue4, float zyrixclientValue) {
      if (this.isZyrixclientFlag() && positionText != null && !positionText.isEmpty()) {
         this.updateTextureRead();
         if (this.textureReadActive) {
            float zyrixclientAmounts = this.getZyrixclientAmounts(positionText, zyrixclientValue);
            if (zyrixclientAmounts <= 0.0F) {
               this.handlePeekEnd(positionText, positionValue, positionValue2, vertexTextureValue, zyrixclientValue);
            } else {
               MatrixStack matrixStack = ZyrixClient.fontManager.getMatrixStack();
               Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
               float positionFactor = getAmount(zyrixclientValue);
               float positionValue6 = positionValue2 + this.parsedZyrixfontAmount * positionFactor;
               float positionTotal = positionValue;
               int charAt7 = -1;
               BufferBuilder bufferBuilder = null;

               for (int i = 0; i < positionText.length(); i++) {
                  char charAt = positionText.charAt(i);
                  VertexTexturePeek.Glyph zyrixclient = this.getZyrixclient(charAt);
                  if (zyrixclient == null) {
                     charAt7 = charAt;
                  } else {
                     if (charAt7 != -1) {
                        int zyrixclientTimes = this.getZyrixclientTimes(getTime(charAt7, charAt));
                        if (zyrixclientTimes >= 0) {
                           positionTotal += this.zyrixclientAmounts[zyrixclientTimes] * positionFactor;
                        }
                     }

                     if (zyrixclient.isAmount()) {
                        if (bufferBuilder == null) {
                           bufferBuilder = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
                        }

                        float positionValue8 = positionValue6 - zyrixclient.glyphOffsetY * positionFactor;
                        float positionValue9 = zyrixclient.glyphAmount * positionFactor;
                        float positionValue10 = zyrixclient.positionAmount * positionFactor;
                        int positionValue11 = getValue(vertexTextureValue, positionValue4, (positionTotal - positionValue) / zyrixclientAmounts);
                        int positionValue12 = getValue(vertexTextureValue, positionValue4, (positionTotal + positionValue9 - positionValue) / zyrixclientAmounts);
                        handleVertexTexture(bufferBuilder, positionMatrix, positionTotal, positionValue8 + positionValue10, zyrixclient.uvLeft, zyrixclient.textureAmount, positionValue11);
                        handleVertexTexture(bufferBuilder, positionMatrix, positionTotal + positionValue9, positionValue8 + positionValue10, zyrixclient.uvRight, zyrixclient.textureAmount, positionValue12);
                        handleVertexTexture(bufferBuilder, positionMatrix, positionTotal + positionValue9, positionValue8, zyrixclient.uvRight, zyrixclient.uvTop, positionValue12);
                        handleVertexTexture(bufferBuilder, positionMatrix, positionTotal, positionValue8, zyrixclient.uvLeft, zyrixclient.uvTop, positionValue11);
                     }

                     positionTotal += zyrixclient.zyrixclientAmount * positionFactor;
                     charAt7 = charAt;
                  }
               }

               if (bufferBuilder != null) {
                  ZyrixRoundedUtils.handleTextureView(bufferBuilder.end(), this.zyrixclient, this.fontDistanceRange);
               }
            }
         }
      }
   }

   private static void handleVertexTexture(BufferBuilder buffer, Matrix4f matrix, float vertexTextureValue, float vertexTextureValue2, float vertexTextureValue3, float vertexTextureValue4, int vertexTextureValue5) {
      float vertexTextureValue6 = (vertexTextureValue5 >>> 24 & 0xFF) / 255.0F * ZyrixRoundedUtils.panelOverlayAmount;
      buffer.vertex(matrix, vertexTextureValue, vertexTextureValue2, 0.0F).texture(vertexTextureValue3, vertexTextureValue4).color((vertexTextureValue5 >> 16 & 0xFF) / 255.0F, (vertexTextureValue5 >> 8 & 0xFF) / 255.0F, (vertexTextureValue5 & 0xFF) / 255.0F, vertexTextureValue6);
   }

   public float getAmountFlag(char ch, float vertexTextureValue) {
      if (!this.parsedZyrixfontActive) {
         return 0.0F;
      } else {
         VertexTexturePeek.Glyph zyrixclient = this.getZyrixclient(ch);
         if (zyrixclient == null) {
            return 0.0F;
         } else {
            float vertexTextureValue2 = 0.0F;
            return vertexTextureValue2 + zyrixclient.zyrixclientAmount * getAmount(vertexTextureValue);
         }
      }
   }

   public static VertexTexturePeek getRegular() {
      return getIfAbsent("comfortaa");
   }

   private BufferBuilder getAmountTexture(
      BufferBuilder amountTexture, Matrix4f matrix4f, String textureText, int textureValue, int textureLimit, float peekEndValue, float textureValue3, float textureFactor, float textureValue4, float textureValue5, float textureValue6, float textureValue7
   ) {
      float x2 = peekEndValue;
      int vertexTextureValue = -1;

      for (int i = textureValue; i < textureLimit; i++) {
         char charAt = textureText.charAt(i);
         VertexTexturePeek.Glyph zyrixclient = this.getZyrixclient(charAt);
         if (zyrixclient == null) {
            vertexTextureValue = charAt;
         } else {
            if (vertexTextureValue != -1) {
               int zyrixclientTimes = this.getZyrixclientTimes(getTime(vertexTextureValue, charAt));
               if (zyrixclientTimes >= 0) {
                  x2 += this.zyrixclientAmounts[zyrixclientTimes] * textureFactor;
               }
            }

            if (zyrixclient.isAmount()) {
               if (amountTexture == null) {
                  amountTexture = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
               }

               float textureValue9 = textureValue3 - zyrixclient.glyphOffsetY * textureFactor;
               float textureValue10 = zyrixclient.glyphAmount * textureFactor;
               float textureValue11 = zyrixclient.positionAmount * textureFactor;
               amountTexture.vertex(matrix4f, x2, textureValue9 + textureValue11, 0.0F).texture(zyrixclient.uvLeft, zyrixclient.textureAmount).color(textureValue4, textureValue5, textureValue6, textureValue7);
               amountTexture.vertex(matrix4f, x2 + textureValue10, textureValue9 + textureValue11, 0.0F).texture(zyrixclient.uvRight, zyrixclient.textureAmount).color(textureValue4, textureValue5, textureValue6, textureValue7);
               amountTexture.vertex(matrix4f, x2 + textureValue10, textureValue9, 0.0F).texture(zyrixclient.uvRight, zyrixclient.uvTop).color(textureValue4, textureValue5, textureValue6, textureValue7);
               amountTexture.vertex(matrix4f, x2, textureValue9, 0.0F).texture(zyrixclient.uvLeft, zyrixclient.uvTop).color(textureValue4, textureValue5, textureValue6, textureValue7);
            }

            x2 += zyrixclient.zyrixclientAmount * textureFactor;
            vertexTextureValue = charAt;
         }
      }

      return amountTexture;
   }

   private int getZyrixclientTimes(long zyrixclientValue) {
      if (this.parsedZyrixfontValue == 0) {
         return -1;
      } else {
         long[] zyrixclientTimes = this.zyrixclientTimes;
         int zyrixclientValue2 = zyrixclientTimes.length - 1;
         int index = (int)(zyrixclientValue * -7046029254386353131L >>> this.hashShift);

         while (true) {
            long zyrixclientValue3 = zyrixclientTimes[index];
            if (zyrixclientValue3 == zyrixclientValue) {
               return index;
            }

            if (zyrixclientValue3 == Long.MIN_VALUE) {
               return -1;
            }

            index = index + 1 & zyrixclientValue2;
         }
      }
   }

   private VertexTexturePeek.Glyph getZyrixclient(int index) {
      return index < this.zyrixclientClass137sParsedCor.length ? this.zyrixclientClass137sParsedCor[index] : null;
   }

   public static VertexTexturePeek getIcon() {
      return getIfAbsent("icon");
   }

   public void handlePeekEnd(String peekEndText, float[] peekEndValues, int peekEndLimit, float peekEndValue, int peekEndValue2, float vertexTextureValue) {
      if (this.isZyrixclientFlag() && peekEndText != null && peekEndLimit > 0) {
         this.updateTextureRead();
         if (this.textureReadActive) {
            MatrixStack matrixStack = ZyrixClient.fontManager.getMatrixStack();
            Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
            float peekEndFactor = getAmount(vertexTextureValue);
            float peekEndValue4 = (peekEndValue2 >>> 24 & 0xFF) / 255.0F * ZyrixRoundedUtils.panelOverlayAmount;
            float peekEndValue5 = (peekEndValue2 >> 16 & 0xFF) / 255.0F;
            float peekEndValue6 = (peekEndValue2 >> 8 & 0xFF) / 255.0F;
            float peekEndValue7 = (peekEndValue2 & 0xFF) / 255.0F;
            float peekEndValue8 = peekEndValue + this.parsedZyrixfontAmount * peekEndFactor;
            BufferBuilder bufferBuilder = null;

            for (int i = 0; i < peekEndLimit; i++) {
               bufferBuilder = this.getAmountTexture(bufferBuilder, positionMatrix, peekEndText, i, i + 1, peekEndValues[i], peekEndValue8, peekEndFactor, peekEndValue5, peekEndValue6, peekEndValue7, peekEndValue4);
            }

            if (bufferBuilder != null) {
               ZyrixRoundedUtils.handleTextureView(bufferBuilder.end(), this.zyrixclient, this.fontDistanceRange);
            }
         }
      }
   }

   private static float getAmount(float vertexTextureValue) {
      return vertexTextureValue * 0.5F;
   }

   private static long getTime(int vertexTextureValue, int charAt) {
      return (long)vertexTextureValue << 32 | charAt & 4294967295L;
   }

   private VertexTexturePeek(String descriptor) {
      this.zyrixclientClass137sParsedCor = new VertexTexturePeek.Glyph[0];
      this.zyrixclientTimes = new long[0];
      this.zyrixclientAmounts = new float[0];
      this.descriptor = descriptor;
      this.zyrixclient = Identifier.of("zyrixclient", "font/hud_" + descriptor);

      try {
         this.updateParsedZyrixfont();
      } catch (Throwable e) {
         this.zyrixclientFlag = true;
         e.printStackTrace();
      }
   }

   private static int getValue(int vertexTextureValue, int vertexTextureValue2, float vertexTextureFactor) {
      vertexTextureFactor = vertexTextureFactor < 0.0F ? 0.0F : (vertexTextureFactor > 1.0F ? 1.0F : vertexTextureFactor);
      int vertexTextureValue3 = vertexTextureValue >>> 24 & 0xFF;
      int vertexTextureValue4 = vertexTextureValue >> 16 & 0xFF;
      int vertexTextureValue5 = vertexTextureValue >> 8 & 0xFF;
      int vertexTextureValue6 = vertexTextureValue & 0xFF;
      int vertexTextureValue7 = vertexTextureValue2 >>> 24 & 0xFF;
      int vertexTextureValue8 = vertexTextureValue2 >> 16 & 0xFF;
      int vertexTextureValue9 = vertexTextureValue2 >> 8 & 0xFF;
      int vertexTextureValue10 = vertexTextureValue2 & 0xFF;
      return (int)(vertexTextureValue3 + (vertexTextureValue7 - vertexTextureValue3) * vertexTextureFactor) << 24
         | (int)(vertexTextureValue4 + (vertexTextureValue8 - vertexTextureValue4) * vertexTextureFactor) << 16
         | (int)(vertexTextureValue5 + (vertexTextureValue9 - vertexTextureValue5) * vertexTextureFactor) << 8
         | (int)(vertexTextureValue6 + (vertexTextureValue10 - vertexTextureValue6) * vertexTextureFactor);
   }

   private void updateTextureRead() {
      if (!this.textureReadActive && this.readParsedZyrixfont != null) {
         NativeImageBackedTexture nativeImageBackedTexture = new NativeImageBackedTexture(() -> "hud_font_" + this.descriptor, this.readParsedZyrixfont);
         MinecraftClient.getInstance().getTextureManager().registerTexture(this.zyrixclient, nativeImageBackedTexture);
         this.textureReadActive = true;
      }
   }

   public void handlePeekEnd(String peekEndText, float peekEndValue, float peekEndValue2, int peekEndValue3, float vertexTextureValue) {
      if (this.isZyrixclientFlag() && peekEndText != null && !peekEndText.isEmpty()) {
         this.updateTextureRead();
         if (this.textureReadActive) {
            MatrixStack matrixStack = ZyrixClient.fontManager.getMatrixStack();
            Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
            float peekEndFactor = getAmount(vertexTextureValue);
            float peekEndValue5 = (peekEndValue3 >>> 24 & 0xFF) / 255.0F * ZyrixRoundedUtils.panelOverlayAmount;
            float peekEndValue6 = (peekEndValue3 >> 16 & 0xFF) / 255.0F;
            float peekEndValue7 = (peekEndValue3 >> 8 & 0xFF) / 255.0F;
            float peekEndValue8 = (peekEndValue3 & 0xFF) / 255.0F;
            float peekEndValue9 = peekEndValue2 + this.parsedZyrixfontAmount * peekEndFactor;
            BufferBuilder amountTexture = this.getAmountTexture(null, positionMatrix, peekEndText, 0, peekEndText.length(), peekEndValue, peekEndValue9, peekEndFactor, peekEndValue6, peekEndValue7, peekEndValue8, peekEndValue5);
            if (amountTexture != null) {
               ZyrixRoundedUtils.handleTextureView(amountTexture.end(), this.zyrixclient, this.fontDistanceRange);
            }
         }
      }
   }

   public void handlePeekEnd(String[] strings, float[] peekEndValues, float[] peekEndValues2, int[] peekEndValues3, int peekEndLimit, float peekEndValue) {
      if (this.isZyrixclientFlag()) {
         MatrixStack matrixStack = ZyrixClient.fontManager.getMatrixStack();
         Matrix4f positionMatrix = matrixStack.peek().getPositionMatrix();
         float peekEndFactor = getAmount(peekEndValue);
         BufferBuilder bufferBuilder = null;

         for (int i = 0; i < peekEndLimit; i++) {
            String peekEndText = strings[i];
            if (peekEndText != null && !peekEndText.isEmpty()) {
               this.updateTextureRead();
               if (!this.textureReadActive) {
                  break;
               }

               int peekEndValue2 = peekEndValues3[i];
               float peekEndValue3 = (peekEndValue2 >>> 24 & 0xFF) / 255.0F * ZyrixRoundedUtils.panelOverlayAmount;
               float peekEndValue4 = (peekEndValue2 >> 16 & 0xFF) / 255.0F;
               float peekEndValue5 = (peekEndValue2 >> 8 & 0xFF) / 255.0F;
               float peekEndValue6 = (peekEndValue2 & 0xFF) / 255.0F;
               float peekEndValue7 = peekEndValues2[i] + this.parsedZyrixfontAmount * peekEndFactor;
               bufferBuilder = this.getAmountTexture(bufferBuilder, positionMatrix, peekEndText, 0, peekEndText.length(), peekEndValues[i], peekEndValue7, peekEndFactor, peekEndValue4, peekEndValue5, peekEndValue6, peekEndValue3);
            }
         }

         if (bufferBuilder != null) {
            ZyrixRoundedUtils.handleTextureView(bufferBuilder.end(), this.zyrixclient, this.fontDistanceRange);
         }
      }
   }

   public boolean isZyrixclientFlag() {
      return this.parsedZyrixfontActive && !this.zyrixclientFlag;
   }

   public float getAmountForFloat(float vertexTextureValue) {
      return this.fontScale * getAmount(vertexTextureValue);
   }

   private static InputStream getAsStream(String streamText) {
      return ZyrixClient.class.getClassLoader().getResourceAsStream(streamText);
   }

   public static VertexTexturePeek getIconsminced() {
      return getIfAbsent("iconsminced");
   }

   public float getAmountParsedZyrixfontAmount(float vertexTextureValue) {
      return this.parsedZyrixfontAmount * getAmount(vertexTextureValue);
   }

   private static final class Glyph {
      final float uvRight;
      final float positionAmount;
      final float textureAmount;
      final float zyrixclientAmount;
      final float glyphAmount;
      final float uvTop;
      final float uvLeft;
      final float glyphOffsetY;

      Glyph(MsdfFontData.Glyph glyph, float glyphDivisor, float glyphDivisor2) {
         this.zyrixclientAmount = glyph.amount;
         MsdfFontData.Bounds class1912 = glyph.class1912;
         if (class1912 != null) {
            this.uvLeft = class1912.amount4 / glyphDivisor;
            this.uvRight = class1912.amount3 / glyphDivisor;
            this.uvTop = 1.0F - class1912.amount2 / glyphDivisor2;
            this.textureAmount = 1.0F - class1912.amount / glyphDivisor2;
         } else {
            this.uvLeft = this.uvRight = this.uvTop = this.textureAmount = 0.0F;
         }

         MsdfFontData.Bounds class191 = glyph.class191;
         if (class191 != null) {
            this.glyphAmount = class191.amount3 - class191.amount4;
            this.positionAmount = class191.amount2 - class191.amount;
            this.glyphOffsetY = class191.amount2;
         } else {
            this.glyphAmount = this.positionAmount = this.glyphOffsetY = 0.0F;
         }
      }

      boolean isAmount() {
         return this.glyphAmount > 0.0F && this.positionAmount > 0.0F && (this.uvRight != this.uvLeft || this.textureAmount != this.uvTop);
      }
   }
}
