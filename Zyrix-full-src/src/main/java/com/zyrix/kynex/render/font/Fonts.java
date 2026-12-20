package com.zyrix.kynex.render.font;

import java.util.List;

/**
 * Kynex render.font.Fonts port. comfortaa-bold ships its real atlas; the icon
 * and brand atlases are locked in Kynex's AES-GCM assets.bin, so those load
 * the ported MSDF icon atlas (zyrixclient namespace) as their texture source
 * while keeping the Kynex API.
 */
public final class Fonts {
   public static final Font COMFORTAA_BOLD = Font.load("fonts/comfortaa-bold", 63);
   /**
    * The real adin-0.1 icon atlases (93 glyphs, codepoint = icon ordinal * 3
    * + 1..3), top-origin exactly like the adin-0.1 Font engine expects, so
    * the 3-layer category icons finally draw from the original art.
    */
   public static final Font ADIN_ICONS = Font.load("icons/adin", 1);
   public static final Font ADIN_ICONS_SMALL = Font.load("icons/adin_small", 1);
   public static final Font MATERIAL_ICONS = Font.load("icons/material", 63);
   /** Ported icon atlas (letter-keyed glyphs) still backing the ported brand paths. */
   public static final Font ICON_ATLAS = Font.loadAtlas("fonts/hud/icon", 63);
   public static final Font LOGO = ICON_ATLAS;
   public static final Font LOGO_SMALL = ICON_ATLAS;
   public static final List<Font> ALL = List.of(COMFORTAA_BOLD, ADIN_ICONS, ADIN_ICONS_SMALL, MATERIAL_ICONS, ICON_ATLAS);
   public static final float DISTANCE_RANGE = COMFORTAA_BOLD.distanceRange();

   private Fonts() {
   }
}
