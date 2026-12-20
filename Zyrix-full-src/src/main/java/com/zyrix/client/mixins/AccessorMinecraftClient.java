package com.zyrix.client.mixins;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({MinecraftClient.class})
public interface AccessorMinecraftClient {
   @Invoker("doAttack")
   boolean zyrixDoAttack();

   @Accessor("attackCooldown")
   void zyrixSetAttackCooldown(int zyrixAttackValue);

   @Accessor("attackCooldown")
   int zyrixGetAttackCooldown();

   @Accessor("itemUseCooldown")
   int zyrixGetItemUseCooldown();
}
