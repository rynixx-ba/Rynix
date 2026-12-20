package com.zyrix.client.utils;

import com.zyrix.client.gui.MatrixMatricesScreen;
import com.zyrix.client.gui.MatrixPeekUtilsRender;
import com.zyrix.client.mixins.AccessorInventoryScreen;
import com.zyrix.client.render.ZyrixRoundedUtils;
import java.awt.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.zyrix.client.categories.misc.SkinProtect;
import com.zyrix.client.categories.misc.CustomSkin;

public final class QuaternionfRotateZyrixclient {
   private double lastAngleDegrees;
   private boolean quaternionfRotateActive;
   private float zyrixclientScaleAmount;
   private double quaternionfRotateAmount;
   private float bodyYawOffsetDegrees = 0.0F;

   public boolean canAmountFlag(double amount, double amount2, int quaternionfRotateValue, int quaternionfRotateValue2, int quaternionfRotateValue3, int quaternionfRotateValue4, int quaternionfRotateValue5) {
      if (quaternionfRotateValue5 == 0 && amount >= quaternionfRotateValue && amount <= quaternionfRotateValue + quaternionfRotateValue3 && amount2 >= quaternionfRotateValue2 && amount2 <= quaternionfRotateValue2 + quaternionfRotateValue4) {
         this.quaternionfRotateActive = true;
         this.lastAngleDegrees = amount;
         this.quaternionfRotateAmount = amount2;
         return true;
      } else {
         return false;
      }
   }

   public void renderZyrixclientScale(DrawContext context, int zyrixclientScaleValue, int editValue, int releaseRightLimit, int n4, int zyrixclientValue) {
      MatrixPeekUtilsRender.renderMatrixStack(context, zyrixclientScaleValue, editValue, releaseRightLimit, n4, 6, ZyrixRoundedUtils.getPanelOverlay(new Color(255, 255, 255, 18).getRGB()));
      MatrixPeekUtilsRender.renderMatrixStack(context, zyrixclientScaleValue + 1, editValue + 1, releaseRightLimit - 2, n4 - 2, 5, ZyrixRoundedUtils.getPanelOverlay(new Color(12, 12, 16, 236).getRGB()));
      MinecraftClient instance = MinecraftClient.getInstance();
      if (instance.player != null) {
         if (!MatrixMatricesScreen.isMatrixMatricesActive()) {
            int max5 = Math.max(20, (int)(n4 * 0.46F));
            int zyrixclientValue2 = SkinProtect.zyrixclientValue;
            SkinProtect.zyrixclientValue = zyrixclientValue;
            int value = CustomSkin.scaleValue;
            CustomSkin.scaleValue = -2;

            try {
               EntityRenderState zyrixBuildEntityState = AccessorInventoryScreen.zyrixBuildEntityState(instance.player);
               Quaternionf rotateZ = new Quaternionf().rotateZ((float) Math.PI);
               Quaternionf rotateX = new Quaternionf().rotateX(this.zyrixclientScaleAmount * (float) (Math.PI / 180.0));
               rotateZ.mul(rotateX);
               if (zyrixBuildEntityState instanceof LivingEntityRenderState livingEntityRenderState) {
                  livingEntityRenderState.bodyYaw = 180.0F + this.bodyYawOffsetDegrees;
                  livingEntityRenderState.relativeHeadYaw = 0.0F;
                  livingEntityRenderState.pitch = 0.0F;
                  if (livingEntityRenderState.baseScale != 0.0F) {
                     livingEntityRenderState.width = livingEntityRenderState.width / livingEntityRenderState.baseScale;
                     livingEntityRenderState.height = livingEntityRenderState.height / livingEntityRenderState.baseScale;
                     livingEntityRenderState.baseScale = 1.0F;
                  }
               }

               Vector3f vector3f = new Vector3f(0.0F, zyrixBuildEntityState.height / 2.0F, 0.0F);
               context.addEntity(zyrixBuildEntityState, max5, vector3f, rotateZ, rotateX, zyrixclientScaleValue + 2, editValue + 2, zyrixclientScaleValue + releaseRightLimit - 2, editValue + n4 - 2);
            } catch (Exception e) {
            } finally {
               SkinProtect.zyrixclientValue = zyrixclientValue2;
               CustomSkin.scaleValue = value;
            }
         }
      }
   }

   public void handleAmountFlag(double amount, double amount2) {
      if (this.quaternionfRotateActive) {
         this.bodyYawOffsetDegrees = RotateQuaternionfUtils.getAmount(this.bodyYawOffsetDegrees + RotateQuaternionfUtils.getAmount(amount - this.lastAngleDegrees));
         this.zyrixclientScaleAmount = RotateQuaternionfUtils.getAmountForFloat(this.zyrixclientScaleAmount + RotateQuaternionfUtils.getAmountForDouble(amount2 - this.quaternionfRotateAmount));
         this.lastAngleDegrees = amount;
         this.quaternionfRotateAmount = amount2;
      }
   }

   public QuaternionfRotateZyrixclient() {
      this.zyrixclientScaleAmount = 0.0F;
      this.quaternionfRotateActive = false;
   }

   public void updateFlag() {
      this.quaternionfRotateActive = false;
   }
}
