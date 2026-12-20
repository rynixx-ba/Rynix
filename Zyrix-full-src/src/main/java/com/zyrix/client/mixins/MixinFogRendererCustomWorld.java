package com.zyrix.client.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.nio.ByteBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.zyrix.client.categories.visuals.CustomWorld;

@Mixin({FogRenderer.class})
public class MixinFogRendererCustomWorld {
   @Unique
   private static Vector4f zyrix$color(int zyrixcolorValue) {
      return new Vector4f((zyrixcolorValue >> 16 & 0xFF) / 255.0F, (zyrixcolorValue >> 8 & 0xFF) / 255.0F, (zyrixcolorValue & 0xFF) / 255.0F, (zyrixcolorValue >>> 24 & 0xFF) / 255.0F);
   }

   @Inject(
      method = {"method_62185(Lnet/minecraft/class_4184;FLnet/minecraft/class_638;IF)Lorg/joml/Vector4f;"},
      at = {@At("TAIL")},
      cancellable = true
   )
   private void zyrix$fogColor(Camera camera, float zyrixfogColorValue, ClientWorld clientWorld, int zyrixfogColorValue2, float zyrixfogColorValue3, CallbackInfoReturnable<Vector4f> callbackInfoReturnable) {
      CustomWorld cw = CustomWorld.getCustomWorld();
      if (cw != null && cw.isBase()) {
         callbackInfoReturnable.setReturnValue(zyrix$color(cw.getFogColor()));
      }
   }

   @WrapOperation(
      method = {"method_3211(Lnet/minecraft/class_4184;ILnet/minecraft/class_9779;FLnet/minecraft/class_638;)Lorg/joml/Vector4f;"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_758;method_71110(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
      )},
      require = 0
   )
   private void zyrix$worldFog(
      FogRenderer fogRenderer,
      ByteBuffer byteBuffer,
      int zyrixworldFogValue,
      Vector4f vector4f,
      float zyrixworldFogValue2,
      float zyrixworldFogValue3,
      float zyrixworldFogValue4,
      float zyrixworldFogValue5,
      float zyrixworldFogValue6,
      float zyrixworldFogValue7,
      Operation<Void> operation
   ) {
      CustomWorld cw = CustomWorld.getCustomWorld();
      if (cw != null && cw.isBase()) {
         float end = cw.getFogEnd();
         float start = Math.min(cw.getAmount(), end);
         operation.call(new Object[]{fogRenderer, byteBuffer, zyrixworldFogValue, zyrix$color(cw.getFogColor()), start, end, start, end, end, end});
      } else {
         operation.call(
            new Object[]{fogRenderer, byteBuffer, zyrixworldFogValue, vector4f, zyrixworldFogValue2, zyrixworldFogValue3, zyrixworldFogValue4, zyrixworldFogValue5, zyrixworldFogValue6, zyrixworldFogValue7}
         );
      }
   }
}
