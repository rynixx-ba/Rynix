package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Internal tuning profile of the aim engine.
 *
 * <p>Deobfuscated from Orchard "AimRotationProfile" (renamed, 1:1). DEVELOPER is the profile
 * KillAura uses; it enables the extended humanization layers (variance envelopes, ramps,
 * noise states, tighter lock multipliers).</p>
 */
@Environment(EnvType.CLIENT)
public enum AimRotationProfile {
   NORMAL,
   DEVELOPER
}
