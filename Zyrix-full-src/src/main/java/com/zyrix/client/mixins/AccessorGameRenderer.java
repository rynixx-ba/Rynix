package com.zyrix.client.mixins;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.ProjectionMatrix3;
import net.minecraft.client.render.RawProjectionMatrix;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({GameRenderer.class})
public interface AccessorGameRenderer {
   @Accessor("guiRenderer")
   GuiRenderer zyrixGuiRenderer();

   @Accessor("fogRenderer")
   FogRenderer zyrixFogRenderer();

   // Kynex GameRendererAccessor port: the HUD projection and the view bobbing
   // invokers (Kynex: hudProjection / bobHurt / bobView).

   @Accessor("hudProjectionMatrix")
   ProjectionMatrix3 zyrix$getHudProjection();

   @Accessor("worldProjectionMatrix")
   RawProjectionMatrix zyrix$getWorldProjection();

   @Invoker("tiltViewWhenHurt")
   void zyrix$tiltViewWhenHurt(MatrixStack matrices, float tickDelta);

   @Invoker("bobView")
   void zyrix$bobView(MatrixStack matrices, float tickDelta);
}
