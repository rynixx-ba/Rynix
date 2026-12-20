package com.zyrix.client.utils;

import java.util.List;
import com.zyrix.client.utils.AmountLoft;
import com.zyrix.client.utils.ForeShinScale;
import com.zyrix.client.utils.LoftLatheFlag;
import com.zyrix.client.utils.ForeEar;

public final class ZyrixclientWarm {
   public final float boundsMinZ;
   public final float scaleAmount;
   public final int[] zyrixclientWarmTable;
   public final float zyrixclientWarmAmount;
   public final int partIndex;
   public final float boundsMaxY;
   public final int[] zyrixclientValues;
   public final float[] personCustomTable;
   public final String zyrixclientWarmText;
   public final String[] zyrixclientWarmTexts;
   public final float boundsMaxX;
   public final int zyrixclientValue;
   public final int zyrixclientTextureValue;
   public final int zyrixclientWarmValue;
   public final int listSize;
   public final float[][] vectorEmitFloats;
   public final int personCustomValue;
   public final float boundsMaxZ;

   public boolean canFlag(int zyrixclientWarmValue, int vectorEmitValue) {
      int zyrixclientWarmValue2 = zyrixclientWarmValue;

      while (zyrixclientWarmValue2 >= 0) {
         if (zyrixclientWarmValue2 == vectorEmitValue) {
            return true;
         }

         zyrixclientWarmValue2 = this.zyrixclientWarmTable[zyrixclientWarmValue2];
      }

      return false;
   }

   private static AmountLoft getAmount(float[] zyrixclientWarmValues, int index, AmountLoft amountLoft) {
      amountLoft.matrixM0F = zyrixclientWarmValues[index];
      amountLoft.matrixMFloat = zyrixclientWarmValues[index + 1];
      amountLoft.matrixM02 = zyrixclientWarmValues[index + 2];
      amountLoft.translateX = zyrixclientWarmValues[index + 3];
      amountLoft.matrixM10 = zyrixclientWarmValues[index + 4];
      amountLoft.matrixM11 = zyrixclientWarmValues[index + 5];
      amountLoft.matrixM12 = zyrixclientWarmValues[index + 6];
      amountLoft.translateY = zyrixclientWarmValues[index + 7];
      amountLoft.matrixM20 = zyrixclientWarmValues[index + 8];
      amountLoft.loftAmount = zyrixclientWarmValues[index + 9];
      amountLoft.matrixM22 = zyrixclientWarmValues[index + 10];
      amountLoft.translateZ = zyrixclientWarmValues[index + 11];
      return amountLoft;
   }

   public float getMax() {
      if (this.personCustomValue < 0) {
         return 0.0F;
      } else {
         float zyrixclientWarmValue = this.personCustomTable[3 * this.personCustomValue + 1];
         float zyrixclientWarmBound = 0.0F;

         for (int i = 0; i < this.listSize; i++) {
            if (this.canFlag(i, this.personCustomValue)) {
               float[] zyrixclientWarmValues = this.vectorEmitFloats[i];

               for (int j = 0; j < zyrixclientWarmValues.length; j += 9) {
                  zyrixclientWarmBound = Math.max(zyrixclientWarmBound, zyrixclientWarmValue - zyrixclientWarmValues[j + 1]);
               }
            }
         }

         return zyrixclientWarmBound;
      }
   }

   public void handleAmounts(ForeShinScale foreShinScale, float[] zyrixclientWarmValues) {
      AmountLoft amountLoft = new AmountLoft();
      AmountLoft amountLoft2 = new AmountLoft();

      for (int i = 0; i < this.listSize; i++) {
         float zyrixclientWarmValue = this.personCustomTable[3 * i];
         float zyrixclientWarmValue2 = this.personCustomTable[3 * i + 1];
         float zyrixclientWarmValue3 = this.personCustomTable[3 * i + 2];
         amountLoft2.getAmount()
            .getAmountTranslateX(zyrixclientWarmValue + foreShinScale.offsetX[i], zyrixclientWarmValue2 + foreShinScale.foreShinTable[i], zyrixclientWarmValue3 + foreShinScale.offsetZ[i])
            .getAmount3(foreShinScale.table[i])
            .getAmount(foreShinScale.rotationZ[i])
            .getAmountForFloat(foreShinScale.rotationX[i])
            .getAmountAmountLoft(foreShinScale.scaleX[i], foreShinScale.scaleY[i], foreShinScale.scaleZ[i])
            .getAmountTranslateX(-zyrixclientWarmValue, -zyrixclientWarmValue2, -zyrixclientWarmValue3);
         int zyrixclientWarmValue4 = this.zyrixclientWarmTable[i];
         if (zyrixclientWarmValue4 < 0) {
            amountLoft.getAmount(amountLoft2);
         } else {
            getAmount(zyrixclientWarmValues, zyrixclientWarmValue4 * 21, amountLoft).getAmountForAmountLoft(amountLoft2);
         }

         amountLoft.handleAmount(zyrixclientWarmValues, i * 21);
         amountLoft.handleAmountForFloatArrayInt(zyrixclientWarmValues, i * 21 + 12);
      }
   }

   public int getTexts(String zyrixclientWarmText) {
      for (int i = 0; i < this.listSize; i++) {
         if (this.zyrixclientWarmTexts[i].equals(zyrixclientWarmText)) {
            return i;
         }
      }

      return -1;
   }

   ZyrixclientWarm(String text, LoftLatheFlag loftLatheFlag, int[] zyrixclientWarmValues, List<ForeEar> list, ForeEar foreEar) {
      this.zyrixclientWarmText = text;
      this.zyrixclientValue = loftLatheFlag.atlasWidth;
      this.zyrixclientTextureValue = loftLatheFlag.atlasHeight;
      this.zyrixclientValues = zyrixclientWarmValues != null ? zyrixclientWarmValues : loftLatheFlag.loftLatheTable;
      this.zyrixclientWarmValue = loftLatheFlag.getMax();
      this.listSize = list.size();
      this.zyrixclientWarmTexts = new String[this.listSize];
      this.zyrixclientWarmTable = new int[this.listSize];
      this.personCustomTable = new float[3 * this.listSize];
      this.vectorEmitFloats = new float[this.listSize][];
      int value = 0;
      float amount = Float.MAX_VALUE;
      float wrapDegreesBound = Float.MAX_VALUE;
      float maxValue3 = Float.MAX_VALUE;
      float maxValue4 = -Float.MAX_VALUE;
      float pilotStatusBound = -Float.MAX_VALUE;
      float maxValue6 = -Float.MAX_VALUE;

      for (int i = 0; i < this.listSize; i++) {
         ForeEar atla = (ForeEar)list.get(i);
         this.zyrixclientWarmTexts[i] = atla.foreEarText;
         this.zyrixclientWarmTable[i] = atla.foreEar == null ? -1 : atla.foreEar.boneIndex;
         if (this.zyrixclientWarmTable[i] >= i) {
            throw new IllegalStateException("bone " + atla.foreEarText + " declared before its parent");
         }

         this.personCustomTable[3 * i] = atla.offsetX;
         this.personCustomTable[3 * i + 1] = atla.foreEarAmount;
         this.personCustomTable[3 * i + 2] = atla.shinFootAmount;
         this.vectorEmitFloats[i] = atla.rootTransform.getCopyOf();
         value += atla.rootTransform.getValue();
         float[] zyrixclientWarmValues2 = this.vectorEmitFloats[i];

         for (int j = 0; j < zyrixclientWarmValues2.length; j += 9) {
            amount = Math.min(amount, zyrixclientWarmValues2[j]);
            maxValue4 = Math.max(maxValue4, zyrixclientWarmValues2[j]);
            wrapDegreesBound = Math.min(wrapDegreesBound, zyrixclientWarmValues2[j + 1]);
            pilotStatusBound = Math.max(pilotStatusBound, zyrixclientWarmValues2[j + 1]);
            maxValue3 = Math.min(maxValue3, zyrixclientWarmValues2[j + 2]);
            maxValue6 = Math.max(maxValue6, zyrixclientWarmValues2[j + 2]);
         }
      }

      this.partIndex = value;
      this.personCustomValue = foreEar == null ? -1 : foreEar.boneIndex;
      if (value == 0) {
         maxValue6 = 0.0F;
         pilotStatusBound = 0.0F;
         maxValue4 = 0.0F;
         maxValue3 = 0.0F;
         wrapDegreesBound = 0.0F;
         amount = 0.0F;
      }

      this.boundsMaxX = amount;
      this.zyrixclientWarmAmount = wrapDegreesBound;
      this.boundsMinZ = maxValue3;
      this.scaleAmount = maxValue4;
      this.boundsMaxY = pilotStatusBound;
      this.boundsMaxZ = maxValue6;
   }

   public ForeShinScale getListSize() {
      return new ForeShinScale(this.listSize);
   }

   public float[] getAmounts() {
      return new float[this.listSize * 21];
   }
}
