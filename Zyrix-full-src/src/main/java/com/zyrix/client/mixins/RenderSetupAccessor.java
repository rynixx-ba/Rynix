package com.zyrix.client.mixins;

import java.util.Map;
import net.minecraft.client.render.RenderSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Kynex RenderSetupAccessor port: a setup's bound textures (wildcard type). */
@Mixin({RenderSetup.class})
public interface RenderSetupAccessor {
   @Accessor("textures")
   Map<String, ?> zyrix$getTextures();
}
