package com.zyrix.kynex.render;

import com.zyrix.client.utils.IconsPngType;

/**
 * Kynex render.StencilTable port: the vector icon set (each icon is 3 stacked
 * MSDF glyph layers in the adin atlas, codepoint = ordinal * 3 + 1..3). The
 * first 31 entries match adin-0.1's AdinIcon exactly; the 6 port-only entries
 * (FPS/USER/ALERT/MACROS/CROWN/STAR) are not in the adin-0.1 atlas and fall
 * back to the white category PNG via {@link #pngIcon()}.
 */
public enum StencilTable {
   COMBAT("C"),
   MOVEMENT("M"),
   RENDER("R"),
   HUD("H"),
   PLAYER("P"),
   MISC("X"),
   FRIENDS("F"),
   CONFIGS("K"),
   SETTINGS("S"),
   LANGUAGE("L"),
   SIZE("Z"),
   UNITS("U"),
   TOOLTIPS("T"),
   PREVIEW("W"),
   KEYBINDS("B"),
   LIGHT("Y"),
   DARK("N"),
   PLAY("A"),
   TOGGLE("O"),
   HOLD("D"),
   IDLE("I"),
   WALK("E"),
   SNEAK("Q"),
   SWIM("V"),
   FLY("G"),
   SNOW("j"),
   RAIN("r"),
   THUNDER("t"),
   NETHER("n"),
   END("e"),
   DEEP_DARK("d"),
   FPS("f"),
   USER("u"),
   ALERT("a"),
   MACROS("m"),
   CROWN("w"),
   STAR("s");

   /** Kynex codepoint of this icon's first of 3 layers (adin atlas). */
   public int kynexCodepoint() {
      return this.ordinal() * 3 + 1;
   }

   /**
    * The white PNG fallback for the port-only icons that are NOT part of the
    * adin-0.1 atlas (93 glyphs): USER / MACROS / STAR and friends fall back
    * to the category PNG drawn via drawTexture.
    */
   public IconsPngType pngIcon() {
      return switch (this) {
         case USER -> IconsPngType.NETWORK;
         case MACROS -> IconsPngType.BOTS;
         case STAR -> IconsPngType.FAVORITES;
         default -> null;
      };
   }

   /** Fallback glyph (letter key) in the ported MSDF icon atlas. */
   public final String fallbackGlyph;

   StencilTable(String fallbackGlyph) {
      this.fallbackGlyph = fallbackGlyph;
   }
}
