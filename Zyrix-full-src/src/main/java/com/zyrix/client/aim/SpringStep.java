package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** One integration step of the aim spring: next angle plus new velocity. Deobf of Orchard UnidentifiedClass0195. */
@Environment(EnvType.CLIENT)
record SpringStep(float nextAngle, float velocity) {
}
