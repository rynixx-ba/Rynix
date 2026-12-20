package com.zyrix.client.mixins;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Kynex RenderTypeAccessor port: a render layer's setup state. */
@Mixin({RenderLayer.class})
public interface RenderTypeAccessor {
   @Accessor("renderSetup")
   RenderSetup zyrix$getSetup();
}
