package com.zyrix.client.mixins;

import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Kynex LevelRendererAccessor port: the entity-outline framebuffer. */
@Mixin({WorldRenderer.class})
public interface LevelRendererAccessor {
   @Accessor("entityOutlineFramebuffer")
   Framebuffer zyrix$getEntityOutlineTarget();
}
