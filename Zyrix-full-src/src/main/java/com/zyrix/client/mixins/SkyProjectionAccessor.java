package com.zyrix.client.mixins;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RawProjectionMatrix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Kynex SkyProjectionAccessor port: the level projection buffer. */
@Mixin({GameRenderer.class})
public interface SkyProjectionAccessor {
   @Accessor("worldProjectionMatrix")
   RawProjectionMatrix zyrix$getLevelProjectionMatrixBuffer();
}
