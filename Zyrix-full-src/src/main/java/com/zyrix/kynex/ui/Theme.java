package com.zyrix.kynex.ui;

import com.zyrix.kynex.util.Colors;

/**
 * Kynex ui.Theme port: the whole palette (DARK / LIGHT), animated mode and
 * accent transitions, the extreme-light accent phasing into surfaces
 * (MAIN 0.025, SIDEBAR 0.035, ROW 0.045) and the Kynex default accent
 * (0xB8DDB0). Chroma / custom-theme inputs are adapted to Zyrix's ThemeEngine.
 */
public final class Theme {
   public static final int DEFAULT_ACCENT = 0x22D3EE;
   public static int ACCENT;
   public static int SECONDARY;
   public static int ON_ACCENT;
   public static int TEXT;
   public static int MUTED;
   public static int DIM;
   public static int SIDEBAR;
   public static int MAIN;
   public static int ROW;
   public static int OVERLAY;
   public static int FIELD;
   public static int CONTROL;
   public static int CONTROL_ACTIVE;
   public static int TRACK;
   public static int POPUP;
   public static int POPUP_BORDER;
   public static int TOGGLE_OFF;
   public static int TOGGLE_OFF_BORDER;
   public static int THUMB_OFF;
   private static final Palette[] COLORS = Palette.values();
   private static final int[] current;
   private static final int[] target;
   private static final HaloStore modeBlend = new HaloStore(1.0F, 220);
   private static final HaloStore accentBlend = new HaloStore(1.0F, 120);
   private static int accentRgb;
   private static int accentFrom;
   private static int accentTo;
   private static Mode mode;

   private Theme() {
   }

   public static Mode mode() {
      return mode;
   }

   /** Kynex setMode: blend every palette entry to the new mode. */
   public static void setMode(Mode newMode) {
      if (newMode != mode) {
         float blend = modeBlend.current();

         for (Palette palette : COLORS) {
            current[palette.ordinal()] = Colors.lerp(current[palette.ordinal()], target[palette.ordinal()], blend);
            target[palette.ordinal()] = palette.in(newMode);
         }

         mode = newMode;
         modeBlend.snap(0.0F);
         modeBlend.to(1.0F);
         setAccent(accentRgb);
      }
   }

   public static int accentRgb() {
      return accentRgb;
   }

   /** Kynex setAccent: animate the accent (and its darkened light-mode twin). */
   public static void setAccent(int rgb) {
      accentRgb = Colors.rgb(rgb);
      accentFrom = ACCENT;
      accentTo = Colors.opaque(mode == Mode.LIGHT ? Colors.darken(accentRgb, 0.28F) : accentRgb);
      accentBlend.snap(0.0F);
      accentBlend.to(1.0F);
   }

   /** Kynex update: run once per frame before any drawing. */
   public static void update() {
      float blend = modeBlend.current();
      ACCENT = Colors.lerp(accentFrom, accentTo, accentBlend.current());
      ON_ACCENT = lane(Palette.ON_ACCENT, blend);
      TEXT = lane(Palette.TEXT, blend);
      MUTED = lane(Palette.MUTED, blend);
      DIM = lane(Palette.DIM, blend);
      SIDEBAR = lane(Palette.SIDEBAR, blend);
      MAIN = lane(Palette.MAIN, blend);
      ROW = lane(Palette.ROW, blend);
      OVERLAY = lane(Palette.OVERLAY, blend);
      FIELD = lane(Palette.FIELD, blend);
      CONTROL = lane(Palette.CONTROL, blend);
      CONTROL_ACTIVE = lane(Palette.CONTROL_ACTIVE, blend);
      TRACK = lane(Palette.TRACK, blend);
      POPUP = lane(Palette.POPUP, blend);
      POPUP_BORDER = lane(Palette.POPUP_BORDER, blend);
      TOGGLE_OFF = lane(Palette.TOGGLE_OFF, blend);
      TOGGLE_OFF_BORDER = lane(Palette.TOGGLE_OFF_BORDER, blend);
      THUMB_OFF = lane(Palette.THUMB_OFF, blend);
      // The extreme-light accent phasing from Theme.java (0.025 / 0.035 / 0.045).
      SIDEBAR = Colors.lerp(SIDEBAR, ACCENT, 0.035F);
      MAIN = Colors.lerp(MAIN, ACCENT, 0.025F);
      ROW = Colors.lerp(ROW, ACCENT, 0.045F);
      POPUP_BORDER = Colors.lerp(POPUP, ACCENT, 0.25F);
      // The light-mode twin follows the ANIMATED accent (not its target), so
      // theme switches / RGB Flow keep SECONDARY in sync with ACCENT.
      SECONDARY = mode == Mode.LIGHT ? Colors.opaque(Colors.darken(Colors.rgb(ACCENT), 0.28F)) : ACCENT;
   }

   private static int lane(Palette palette, float blend) {
      return Colors.lerp(current[palette.ordinal()], target[palette.ordinal()], blend);
   }

   static {
      current = new int[COLORS.length];
      target = new int[COLORS.length];
      accentRgb = DEFAULT_ACCENT;
      mode = Mode.DARK;

      for (Palette palette : COLORS) {
         current[palette.ordinal()] = palette.in(mode);
         target[palette.ordinal()] = palette.in(mode);
      }

      accentFrom = Colors.opaque(DEFAULT_ACCENT);
      accentTo = accentFrom;
      update();
   }

   public enum Mode {
      DARK,
      LIGHT
   }

   private enum Palette {
      ON_ACCENT(0xFF100800, 0xFF100800),
      TEXT(0xFFEAEAF2, 0xFF131323),
      MUTED(0xFFA5B2BF, 0xFF55555C),
      DIM(0xFFB4B4B8, 0xFFA0A0A4),
      SIDEBAR(0xFF0A0C12, 0xFFE8E9EE),
      MAIN(0xFF101218, 0xFFF2F3F7),
      ROW(0xFF171A22, 0xFFFDFDFF),
      OVERLAY(0xFF171B24, 0xFFFFFFFF),
      FIELD(0xFF131419, 0xFFE4E6EB),
      CONTROL(0xFF282C3A, 0xFFD9DBE2),
      CONTROL_ACTIVE(0xFF3C4257, 0xFFC0C4D0),
      TRACK(0xFF334155, 0xFFD5D9E2),
      POPUP(0xFF20242E, 0xFFFFFFFF),
      POPUP_BORDER(0x00000000, 0xFFC9CBE2),
      TOGGLE_OFF(0xFF171B24, 0xFFE3E4EA),
      TOGGLE_OFF_BORDER(0xFF2A2E3D, 0xFFC3C5CF),
      THUMB_OFF(0xFF474C5C, 0xFF7B7B88);

      private final int dark;
      private final int light;

      Palette(int dark, int light) {
         this.dark = dark;
         this.light = light;
      }

      int in(Mode mode) {
         return mode == Mode.LIGHT ? this.light : this.dark;
      }
   }
}
