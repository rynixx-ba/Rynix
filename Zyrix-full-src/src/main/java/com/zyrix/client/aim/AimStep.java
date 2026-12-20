package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** Yaw/pitch step after post-adjustments (curve correction, overshoot). Deobf of Orchard UnidentifiedClass0103. */
@Environment(EnvType.CLIENT)
record AimStep(float yaw, float pitch) {
}
