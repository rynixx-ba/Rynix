package com.zyrix.client.categories.misc;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.SkinTextures;

/**
 * Client-only fake player entity.
 *
 * Always spawns with a UNIQUE random UUID: ClientWorld.addEntity ->
 * EntityIndex.add logs "Duplicate entity UUID" and silently returns without
 * registering the entity, which is exactly what happened when the fake player
 * reused the local player's GameProfile ("Copy Skin" made it invisible).
 *
 * When a skin override is supplied it is returned from getSkin(), because the
 * skin of a remote player is normally looked up by UUID through the tab-list
 * (PlayerListEntry), and a random UUID is never listed there - it would always
 * render with the default Steve/Alex skin.
 */
public class FakePlayerEntity extends OtherClientPlayerEntity {
   private final SkinTextures overrideSkin;

   public FakePlayerEntity(ClientWorld world, GameProfile profile, SkinTextures overrideSkin) {
      super(world, profile);
      this.overrideSkin = overrideSkin;
   }

   @Override
   public SkinTextures getSkin() {
      return this.overrideSkin != null ? this.overrideSkin : super.getSkin();
   }
}
