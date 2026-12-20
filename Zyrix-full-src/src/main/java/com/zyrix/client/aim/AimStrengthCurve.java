package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * How strong the aim rotation is and which internal curve/profile to use.
 *
 * <p>Deobfuscated from Orchard "AimStrengthCurve" / "AimRotationProfile" (renamed, 1:1).</p>
 *
 * <p>Zyrix addition: {@link #LOCK_ON} is not an Orchard value. It routes the engine to the hard
 * snap step ({@link AimEngine} stepLockOnAim) instead of any spring path, so only the KillAura
 * "Lock-on" preset passes it.</p>
 */
@Environment(EnvType.CLIENT)
public enum AimStrengthCurve {
   AIM_ASSIST_500,
   AIM_CURVE_NORMAL,
   AIM_CURVE_300,
   /** Zyrix addition: hard lock-on snap (bypasses the springs entirely). */
   LOCK_ON
}
