package com.zyrix.client.mixins;

import ai.auth.ModuleRegistry;
import com.zyrix.client.categories.misc.AutoDrain;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BucketItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells AutoDrain about fluid that a bucket pours on the client, so the module does not pick up right away what the
 * player just placed. The vanilla pour runs through interactItem and BucketItem.use, never through interactBlock, so
 * the placeFluid call is the one point every pour goes through.
 */
@Mixin({BucketItem.class})
public abstract class MixinBucketItemAutoDrain {
   @Inject(
      method = {"method_7731(Lnet/minecraft/class_1309;Lnet/minecraft/class_1937;Lnet/minecraft/class_2338;Lnet/minecraft/class_3965;)Z"},
      at = {@At("RETURN")}
   )
   private void zyrixOnPlaceFluid(LivingEntity entity, World world, BlockPos pos, BlockHitResult hitResult, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      if (callbackInfoReturnable.getReturnValueZ() && world.isClient()) {
         AutoDrain autoDrain = (AutoDrain)ModuleRegistry.getModule(AutoDrain.class);
         if (autoDrain != null && autoDrain.isEnabled()) {
            autoDrain.onFluidPlaced(pos);
         }
      }
   }
}
