package com.zyrix.client.mixins;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({InGameHud.class})
public interface AccessorInGameHud {
   @Accessor("overlayMessage")
   Text zyrix$overlayMessage();

   @Accessor("overlayRemaining")
   int zyrix$overlayRemaining();

   @Accessor("overlayTinted")
   boolean zyrix$overlayTinted();

   @Accessor("title")
   Text zyrix$title();

   @Accessor("subtitle")
   Text zyrix$subtitle();

   @Accessor("titleRemainTicks")
   int zyrix$titleRemainTicks();

   @Accessor("titleFadeInTicks")
   int zyrix$titleFadeInTicks();

   @Accessor("titleStayTicks")
   int zyrix$titleStayTicks();

   @Accessor("titleFadeOutTicks")
   int zyrix$titleFadeOutTicks();
}
