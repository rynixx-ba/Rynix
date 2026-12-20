package com.zyrix.client.mixins;

import java.util.Map;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ItemCooldownManager.class})
public interface AccessorItemCooldownManager {
   @Accessor("entries")
   Map<Identifier, ?> zyrixGetEntries();

   @Accessor("tick")
   int zyrixGetTick();
}
