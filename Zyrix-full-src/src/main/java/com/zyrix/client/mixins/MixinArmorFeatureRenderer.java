package com.zyrix.client.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zyrix.client.categories.visuals.ArmorShaders;
import net.minecraft.client.model.Model;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.equipment.EquipmentModel;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Kynex ArmorShaders hook: every armor layer render passes a color
 * multiplier into EquipmentRenderer.render - replacing it with the blended
 * ArmorShaders tint (0xFFFFFF = untouched) tints the whole armor piece live.
 *
 * Signature mirrors MixinCapeFeatureRenderer: the receiver comes first, the
 * handler returns void and the Operation is Operation<Void> (the wrapped
 * method is void). A wrong return type makes the whole class transformation
 * fail at startup and kills the resource reload (black title screen).
 */
@Mixin({ArmorFeatureRenderer.class})
public abstract class MixinArmorFeatureRenderer {
   @WrapOperation(
      method = {"renderArmor"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/entity/equipment/EquipmentRenderer;render(Lnet/minecraft/client/render/entity/equipment/EquipmentModel$LayerType;Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;II)V"
      )}
   )
   private void zyrix$armorTint(
      EquipmentRenderer equipmentRenderer,
      EquipmentModel.LayerType layerType,
      RegistryKey<?> asset,
      Model<?> model,
      Object renderState,
      ItemStack stack,
      MatrixStack matrices,
      OrderedRenderCommandQueue queue,
      int light,
      int color,
      Operation<Void> operation
   ) {
      int tint = ArmorShaders.tintFor(renderState);
      operation.call(
         new Object[]{equipmentRenderer, layerType, asset, model, renderState, stack, matrices, queue, light, tint != 0xFFFFFF ? tint : color}
      );
   }
}
