package com.zyrix.client.gui;

/**
 * Curated looks for the whole ClickGUI. Every preset pins all five theme
 * channels (primary accent, secondary accent, background, surface and border
 * glow) plus the blur radius, and every card in the Theme panel previews
 * them as five rounded swatch boxes. CUSTOM is the free-form mode the engine
 * drops into as soon as the user edits a color or the blur slider while a
 * preset is active.
 */
public enum ThemePreset {
   // --- The 16 Kynex presets (exact accent / swatch / dark colors ported from
   // Kynex 3.3.6 Theme.java). Channel mapping: primary = Kynex accent (a),
   // secondary = Kynex third swatch (c), background = Kynex dark (d),
   // surface = d lifted 10% toward white, glow = a at 0x59 alpha. ---
   CYBERPUNK("Cyberpunk", 0xFF00E5FF, 0xFF7B2FFF, 0xFF0B1026, 0xFF23283C, 0x5900E5FF, 3.0F),
   ULTRAVIOLET("Ultraviolet", 0xFFB026FF, 0xFF6A00F4, 0xFF14002E, 0xFF2C1A43, 0x59B026FF, 3.0F),
   TOXIC("Toxic", 0xFF39FF14, 0xFF00FFA3, 0xFF0A1F0D, 0xFF223525, 0x5939FF14, 3.0F),
   INFERNO("Inferno", 0xFFFF6B00, 0xFFFFC400, 0xFF1F0800, 0xFF35211A, 0x59FF6B00, 3.0F),
   OCEAN("Ocean", 0xFF00C8FF, 0xFF7B9EFF, 0xFF081832, 0xFF212F46, 0x5900C8FF, 4.0F),
   BLOODMOON("Bloodmoon", 0xFFFF0033, 0xFFB00020, 0xFF1A0008, 0xFF311A21, 0x59FF0033, 3.0F),
   AURORA("Aurora", 0xFF00FFC6, 0xFF6A5CFF, 0xFF041F24, 0xFF1D353A, 0x5900FFC6, 3.5F),
   BUBBLEGUM("Bubblegum", 0xFFFF4FD8, 0xFFB44FFF, 0xFF2B0B3F, 0xFF402352, 0x59FF4FD8, 3.0F),
   LIMELIGHT("Limelight", 0xFFB6FF00, 0xFF00FF7B, 0xFF141F00, 0xFF2C351A, 0x59B6FF00, 3.0F),
   SUNSET("Sunset", 0xFFFF006E, 0xFFB02EFF, 0xFF1A0022, 0xFF311A38, 0x59FF006E, 3.0F),
   ELECTRIC("Electric", 0xFF2D6BFF, 0xFF5C7BFF, 0xFF06122E, 0xFF1F2A43, 0x592D6BFF, 3.0F),
   VELVET("Velvet", 0xFF6366F1, 0xFF5A18C8, 0xFF160033, 0xFF2D1A47, 0x596366F1, 3.0F),
   GOLDEN("Golden", 0xFFFFC400, 0xFFFF9E00, 0xFF241900, 0xFF3A301A, 0x59FFC400, 2.5F),
   EMERALD("Emerald", 0xFF00E58A, 0xFF00A86B, 0xFF04241A, 0xFF1D3A31, 0x5900E58A, 3.0F),
   PEONY("Peony", 0xFFFF2ECC, 0xFF00E0FF, 0xFF16003A, 0xFF2D1A4E, 0x59FF2ECC, 3.5F),
   CRIMSON("Crimson", 0xFFFF3860, 0xFFD00000, 0xFF1A0006, 0xFF311A1F, 0x59FF3860, 3.0F),
   // --- Zyrix legacy presets kept alongside the Kynex set. ---
   GLACIER("Glacier", 0xFF8FE3FF, 0xFF4FA8D8, 0xFF0A1016, 0xFF101A24, 0x598FE3FF, 4.0F),
   NEBULA("Nebula", 0xFFB14AFF, 0xFF3DD6D0, 0xFF0A0714, 0xFF140E24, 0x59B14AFF, 3.5F),
   GOLDRUSH("Goldrush", 0xFFFFC93C, 0xFFFF8A00, 0xFF0F0C08, 0xFF1A150E, 0x59FFC93C, 2.5F),
   PLASMA("Plasma", 0xFFFF3DF2, 0xFF00D5FF, 0xFF0D0712, 0xFF160E20, 0x59FF3DF2, 3.5F),
   ODINXON("Odinxon", 0xFF5B8CFF, 0xFFB8D4FF, 0xFF070A12, 0xFF0D1220, 0x595B8CFF, 2.0F),
   CUSTOM("Custom", 0xFF6366F1, 0xFF8B5CF6, 0xFF090B0E, 0xFF101319, 0x596366F1, 2.5F);

   /** The 16 Kynex presets in grid order (first card = index 0, row-major 4x4). */
   public static final ThemePreset[] KYNEX_GRID = new ThemePreset[]{
      CYBERPUNK, ULTRAVIOLET, TOXIC, INFERNO,
      OCEAN, BLOODMOON, AURORA, BUBBLEGUM,
      LIMELIGHT, SUNSET, ELECTRIC, VELVET,
      GOLDEN, EMERALD, PEONY, CRIMSON
   };

   /** The legacy Zyrix presets that are not part of the Kynex 4x4 grid. */
   public static final ThemePreset[] LEGACY_EXTRA = new ThemePreset[]{
      GLACIER, NEBULA, GOLDRUSH, PLASMA, ODINXON
   };

   private final String presetName;
   private final int primaryAccent;
   private final int secondaryAccent;
   private final int backgroundColor;
   private final int surfaceColor;
   private final int borderGlowColor;
   private final float blurRadius;

   private ThemePreset(String presetName, int primaryAccent, int secondaryAccent, int backgroundColor, int surfaceColor, int borderGlowColor, float blurRadius) {
      this.presetName = presetName;
      this.primaryAccent = primaryAccent;
      this.secondaryAccent = secondaryAccent;
      this.backgroundColor = backgroundColor;
      this.surfaceColor = surfaceColor;
      this.borderGlowColor = borderGlowColor;
      this.blurRadius = blurRadius;
   }

   public String getDisplayName() {
      return this.presetName;
   }

   public int getPrimary() {
      return this.primaryAccent;
   }

   public int getSecondary() {
      return this.secondaryAccent;
   }

   public int getBackground() {
      return this.backgroundColor;
   }

   public int getSurface() {
      return this.surfaceColor;
   }

   public int getBorderGlow() {
      return this.borderGlowColor;
   }

   public float getBlurRadius() {
      return this.blurRadius;
   }

   /** @return the swatch color shown by a preset card: 0 primary, 1 secondary, 2 background, 3 surface, 4 glow. */
   public int getSwatch(int swatchIndex) {
      switch (swatchIndex) {
         case 0:
            return this.primaryAccent;
         case 1:
            return this.secondaryAccent;
         case 2:
            return this.backgroundColor;
         case 3:
            return this.surfaceColor;
         default:
            return this.borderGlowColor;
      }
   }

   /** @return the preset matching the Theme Customizer option text, CUSTOM for anything unknown. */
   public static ThemePreset fromDisplayName(String displayName) {
      for (ThemePreset preset : values()) {
         if (preset.presetName.equalsIgnoreCase(displayName)) {
            return preset;
         }
      }

      return CUSTOM;
   }
}
