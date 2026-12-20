package com.zyrix.client.mixins;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.zyrix.client.categories.visuals.NoFarmLag;

@Mixin({Entity.class})
public class MixinEntityFarmLag {
   @WrapWithCondition(
      method = {"method_5746()V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1937;method_8406(Lnet/minecraft/class_2394;DDDDDD)V"
      )}
   )
   private boolean zyrix$noFarmLagSplash(World world, ParticleEffect particleEffect, double zyrixnoFarmValue, double zyrixnoFarmValue2, double zyrixnoFarmValue3, double zyrixnoFarmValue4, double zyrixnoFarmValue5, double zyrixnoFarmValue6) {
      if (!world.isClient()) {
         return true;
      } else {
         NoFarmLag module = NoFarmLag.getNoFarmLag();
         return module == null || !module.canBase((Entity)((net.minecraft.entity.Entity) (Object) (this)));
      }
   }
}
