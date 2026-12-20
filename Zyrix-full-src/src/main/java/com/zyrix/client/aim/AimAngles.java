package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** Target angles (yaw/pitch in degrees) toward one aim point. Deobf of Orchard UnidentifiedClass0141. */
@Environment(EnvType.CLIENT)
record AimAngles(float targetYaw, float targetPitch) {
}
