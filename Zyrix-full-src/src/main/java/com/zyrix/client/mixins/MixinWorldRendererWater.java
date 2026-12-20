package com.zyrix.client.mixins;

import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.zyrix.client.utils.WaterZyrixUtils;

@Mixin({WorldRenderer.class})
public abstract class MixinWorldRendererWater {
   @Inject(
      method = {"method_3295(IIIZ)V"},
      at = {@At("HEAD")},
      require = 0
   )
   private void zyrix$waterSectionDirty(int zyrixwaterSectionValue, int zyrixwaterSectionValue2, int zyrixwaterSectionValue3, boolean zyrixwaterSectionFlag, CallbackInfo callbackInfo) {
      WaterZyrixUtils.handleChunkHash(zyrixwaterSectionValue, zyrixwaterSectionValue2, zyrixwaterSectionValue3);
   }
}
