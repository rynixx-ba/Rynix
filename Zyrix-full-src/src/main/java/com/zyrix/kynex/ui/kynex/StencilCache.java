package com.zyrix.kynex.ui.kynex;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Kynex ui.kynex.StencilCache port: the glass settings (blur strength,
 * brightness, tint, border, shadow + quality lane + toggles), persisted to a
 * config file exactly like Kynex persists its glass pill bar state.
 */
public final class StencilCache {
   /** The pill-bar toggle names (Kynex order). */
   public static final String[] TOGGLE_NAMES = new String[]{"Acrylic", "Glass", "Color Tint", "Glow", "Window Shadow"};
   private static final float[] MIN = new float[]{0.0F, 0.0F, 0.0F, 0.0F, 0.0F};
   private static final float[] MAX = new float[]{2.0F, 2.0F, 2.0F, 1.5F, 2.0F};
   private static final float[] DEFAULTS = new float[]{0.0F, 0.3F, 0.55F, 0.34F, 0.38F};
   private static final long START = System.nanoTime();
   // NOTE: every field load() touches must be declared BEFORE `values = load()`
   // (static initializers run in declaration order).
   private static int quality = 1;
   private static boolean acrylic;
   private static boolean gradient = true;
   private static int version;
   private static final Set<String> disabled = new LinkedHashSet<>();
   private static float[] values = load();

   private StencilCache() {
   }

   /** Kynex traceLane: the quality lane (0..4). */
   public static int quality() {
      return quality;
   }

   /** The Always pill: glass master toggle (quality lane 0 = off). */
   public static boolean always() {
      return quality != 0;
   }

   public static void toggleAlways() {
      setQuality(quality == 0 ? 1 : 0);
   }

   public static void setQuality(int lane) {
      quality = Math.floorMod(lane, 5);
      save();
   }

   /** Kynex sampleQuad: the Acrylic pill. */
   public static boolean acrylic() {
      return acrylic;
   }

   public static void toggleAcrylic() {
      acrylic = !acrylic;
      save();
   }

   /** Kynex warpQuad: the Gradient pill (smooth vs stepped accent). */
   public static boolean gradient() {
      return gradient;
   }

   public static void toggleGradient() {
      gradient = !gradient;
      save();
   }

   /** Kynex foldRing: a glass setting value by index (0 = blur strength). */
   public static float setting(int index) {
      return values[index];
   }

   public static void setSetting(int index, float value) {
      float clamped = Math.clamp(value, MIN[index], MAX[index]);
      if (clamped != values[index]) {
         values[index] = clamped;
         ++version;
         save();
      }
   }

   /** Kynex clampTile: the ramp texture version. */
   public static int version() {
      return version;
   }

   /** Kynex lerpGlyph: a feature disabled in the glass settings. */
   public static boolean isDisabled(String feature) {
      return disabled.contains(feature);
   }

   public static void toggleFeature(String feature) {
      if (!disabled.remove(feature)) {
         disabled.add(feature);
      }

      save();
   }

   public static List<String> disabledFeatures() {
      return List.copyOf(disabled);
   }

   private static float[] load() {
      float[] loaded = Arrays.copyOf(DEFAULTS, DEFAULTS.length);
      quality = 1;
      acrylic = false;
      gradient = true;
      disabled.clear();

      try {
         for (String line : Files.readAllLines(file())) {
            if (line.startsWith("glass=")) {
               String[] parts = line.substring("glass=".length()).split(",");

               for (int i = 0; i < Math.min(5, parts.length); i++) {
                  try {
                     float parsed = Float.parseFloat(parts[i].trim());
                     loaded[i] = Float.isFinite(parsed) ? Math.clamp(parsed, MIN[i], MAX[i]) : DEFAULTS[i];
                  } catch (NumberFormatException ignored) {
                     loaded[i] = DEFAULTS[i];
                  }
               }
            } else if (line.startsWith("quality=")) {
               quality = Math.floorMod(Integer.parseInt(line.substring("quality=".length()).trim()), 5);
            } else if (line.startsWith("acrylic=")) {
               acrylic = "1".equals(line.substring("acrylic=".length()).trim());
            } else if (line.startsWith("gradient=")) {
               gradient = "1".equals(line.substring("gradient=".length()).trim());
            } else if (line.startsWith("off=")) {
               for (String feature : line.substring("off=".length()).split(",")) {
                  if (!feature.isBlank()) {
                     disabled.add(feature.trim());
                  }
               }
            }
         }
      } catch (Exception ignored) {
      }

      return loaded;
   }

   private static void save() {
      ++version;

      try {
         Files.writeString(
            file(),
            "glass=" + values[0] + "," + values[1] + "," + values[2] + "," + values[3] + "," + values[4]
               + "\nquality=" + quality
               + "\nacrylic=" + (acrylic ? 1 : 0)
               + "\ngradient=" + (gradient ? 1 : 0)
               + "\noff=" + String.join(",", disabled) + "\n");
      } catch (IOException ignored) {
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("kynex-glass.txt");
   }
}
