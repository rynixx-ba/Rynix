package com.zyrix.client.mixins;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo.TextureAsset;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.zyrix.client.categories.misc.Capes;
import com.zyrix.client.categories.misc.SkinProtect;
import com.zyrix.client.utils.EmitVertex;
import com.zyrix.client.utils.SubmitMatrixApi;

@Mixin({AbstractClientPlayerEntity.class})
public class MixinAbstractClientPlayerEntity implements SubmitMatrixApi {
   @Unique
   private EmitVertex zyrix$capeFrame;

   @Override
   public EmitVertex zyrix$capeFrame() {
      return this.zyrix$capeFrame;
   }

   @Override
   public void zyrix$capeFrame(EmitVertex zyrixcapeFrame) {
      this.zyrix$capeFrame = zyrixcapeFrame;
   }

   @Inject(
      method = {"method_52814()Lnet/minecraft/class_8685;"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void zyrixCosmeticsOverride(CallbackInfoReturnable<SkinTextures> callbackInfoReturnable) {
      AbstractClientPlayerEntity self = (AbstractClientPlayerEntity)((net.minecraft.client.network.AbstractClientPlayerEntity) (Object) (this));
      SkinTextures orig = (SkinTextures)callbackInfoReturnable.getReturnValue();
      if (orig != null) {
         SkinTextures skin = SkinProtect.getZyrixclientInstance(self);
         Identifier cape = Capes.getIdentifierInstance(self);
         if (skin != null || cape != null) {
            TextureAsset body = skin != null ? skin.body() : orig.body();
            PlayerSkinType model = skin != null ? skin.model() : orig.model();
            TextureAsset capeAsset = cape != null ? Capes.getIfAbsent(cape) : orig.cape();
            callbackInfoReturnable.setReturnValue(SkinTextures.create(body, capeAsset, orig.elytra(), model));
         }
      }
   }
}
