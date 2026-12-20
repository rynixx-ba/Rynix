package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Additive yaw/pitch offset pair produced by the humanization layers (drift, sway, noise...).
 * Deobf of Orchard UnidentifiedClass0220.
 */
@Environment(EnvType.CLIENT)
record AimNudge(float yaw, float pitch) {
   private static final AimNudge ZERO = new AimNudge(0.0F, 0.0F);

   /** True when the offsets are big enough to be applied (guards against epsilon noise). */
   boolean isActive() {
      return Math.abs(this.yaw) > 1.0E-4F || Math.abs(this.pitch) > 1.0E-4F;
   }

   static AimNudge zero() {
      return ZERO;
   }
}
