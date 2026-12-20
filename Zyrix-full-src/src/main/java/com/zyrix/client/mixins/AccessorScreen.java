package com.zyrix.client.mixins;

import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes Screen.addDrawableChild to mixins that inject extra buttons. */
@Mixin(Screen.class)
public interface AccessorScreen {
   @Invoker("addDrawableChild")
   <T extends Element & Drawable & Selectable> T zyrix$addDrawableChild(T widget);
}
