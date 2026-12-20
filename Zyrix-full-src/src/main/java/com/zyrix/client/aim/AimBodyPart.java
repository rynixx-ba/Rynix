package com.zyrix.client.aim;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Vertical band of a hitbox the aim engine can aim at.
 *
 * <p>Deobfuscated from Orchard "AutoMaceAimPart" (kept 1:1, only renamed and moved into
 * {@code com.zyrix.client.aim}). Each part carries the relative Y range of the entity box it
 * covers; the ranges overlap slightly so a hit point near a band border keeps scoring the
 * closer part.</p>
 */
@Environment(EnvType.CLIENT)
public enum AimBodyPart {
   CHEST("Chest", 0.58, 0.38, 0.72),
   HEAD("Head", 0.88, 0.72, 1.0),
   LEGS("Legs", 0.24, 0.0, 0.38);

   private final double preferredHeight; // field1124: fraction of box height used when this part is the priority part
   private final double minHeight; // field0227: lower bound of the band
   private final String displayText; // field2578
   private final double maxHeight; // field2942: upper bound of the band

   private AimBodyPart(String displayText, double preferredHeight, double minHeight, double maxHeight) {
      this.displayText = displayText;
      this.preferredHeight = preferredHeight;
      this.minHeight = minHeight;
      this.maxHeight = maxHeight;
   }

   @Override
   public String toString() {
      return this.displayText;
   }

   /** Fraction of the entity height where the preferred aim point of this part sits. */
   double preferredHeight() {
      return this.preferredHeight;
   }

   /** Lower bound of the band (fraction of entity height). */
   double minHeight() {
      return this.minHeight;
   }

   /** Upper bound of the band (fraction of entity height). */
   double maxHeight() {
      return this.maxHeight;
   }

   /** Null-safe lookup used by configs that may carry no part. */
   static AimBodyPart safePart(AimBodyPart part) {
      return part == null ? CHEST : part;
   }
}
