package com.zyrix.client.utils;

import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Android / Mojo Launcher (Pojav-family) compatibility helpers.
 *
 * These launchers run the game on a ported OpenJDK build that is
 * headless-only: java.desktop classes exist, but anything that needs a real
 * display (Swing windows, Toolkit, AWT clipboard) throws HeadlessException,
 * desktop-only helpers (Discord IPC) do not exist, and Windows binaries
 * (attrib, powershell) are obviously absent.
 *
 * Every feature that depends on such an environment must be guarded through
 * this class so the client keeps working instead of crashing on startup.
 */
public final class AndroidCompat {
   private static final String TAG = "[ZyrixClient/Android]";
   private static volatile Boolean android;
   private static volatile Boolean awtFontsUsable;

   private AndroidCompat() {
   }

   /** True when running inside an Android launcher (Mojo/Pojav/Zalith/...). */
   public static boolean isAndroid() {
      Boolean cached = android;
      if (cached != null) {
         return cached;
      }

      boolean detected = false;
      try {
         String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
         if (os.contains("linux")) {
            // Android ships this file on every device; desktop Linux never does.
            detected = Files.exists(Path.of("/system/build.prop"));
            if (!detected) {
               detected = Files.exists(Path.of("/system/etc/init"));
            }
         }
         if (!detected) {
            // Launchers may expose a marker property; harmless if absent.
            detected = System.getProperty("java.vendor", "").toLowerCase(java.util.Locale.ROOT).contains("android")
               || System.getProperty("java.vm.vendor", "").toLowerCase(java.util.Locale.ROOT).contains("android");
         }
      } catch (Throwable t) {
         detected = false;
      }

      android = detected;
      if (detected) {
         log("Android launcher environment detected - compatibility mode enabled");
      }
      return detected;
   }

   /** True when the current JRE is known to be headless (no display server). */
   public static boolean isHeadless() {
      try {
         return GraphicsEnvironment.isHeadless();
      } catch (Throwable t) {
         // GraphicsEnvironment itself missing/broken: assume headless.
         return true;
      }
   }

   /**
    * Probes whether AWT can rasterize text offscreen (BufferedImage +
    * Graphics2D + Font). On headless-only mobile JRE builds this normally
    * works, but a stripped or broken fontmanager must not take the whole
    * client down, so the font engine falls back to the MSDF path when this
    * returns false.
    */
   public static boolean isAwtFontsUsable() {
      Boolean cached = awtFontsUsable;
      if (cached != null) {
         return cached;
      }

      boolean usable = false;
      try {
         usable = probeAwtFonts();
      } catch (Throwable t) {
         log("AWT font probe failed (" + t + ") - using built-in fallback fonts");
         usable = false;
      }

      awtFontsUsable = usable;
      return usable;
   }

   private static boolean probeAwtFonts() {
      try {
         BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
         Graphics2D graphics = image.createGraphics();
         try {
            graphics.drawString("Zyrix probe 0123", 2.0F, 30.0F);
            graphics.getFontMetrics();
         } finally {
            graphics.dispose();
         }
         return true;
      } catch (Throwable t) {
         return false;
      }
   }

   /** Also checks that a bundled TrueType font can be parsed by AWT. */
   public static boolean isAwtTtfLoadingUsable() {
      if (!isAwtFontsUsable()) {
         return false;
      }

      try (InputStream stream = AndroidCompat.class.getClassLoader().getResourceAsStream("assets/zyrixclient/font/font.ttf")) {
         if (stream == null) {
            return false;
         }
         java.awt.Font font = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, stream);
         return font != null && font.getSize2D() > 0.0F;
      } catch (Throwable t) {
         return false;
      }
   }

   public static void log(String message) {
      System.out.println(TAG + " " + message);
   }

   /**
    * Persistent zoom factor for the main ClickGUI (MatrixMatricesScreen).
    *
    * The GUI is a fixed 620x360 design centred on the logical screen. On
    * desktop resolutions it already spans ~65% of the width, but on small
    * phone screens (Mojo/Pojav render around 720p at GUI scale 1) it only
    * spans ~48% and glyphs rasterize too small, which looks tiny and blurry.
    * Zooming around the screen centre brings it to ~70% width and keeps text
    * sharp; input coordinates are converted through the same factor, so
    * clicks stay aligned.
    *
    * Returns 1.0 when no zoom is needed (desktop / already-large layouts).
    */
   public static float getGuiZoomFactor(int logicalWidth) {
      if (logicalWidth <= 0) {
         return 1.0F;
      }
      float factor = logicalWidth * 0.70F / 620.0F;
      if (factor <= 1.1F) {
         return 1.0F;
      }
      return Math.min(factor, 1.6F);
   }

   /**
    * Extra scale factor for HUD elements on short screens.
    *
    * ShowHUD renders at an effective integer scale (1 on sub-960p screens
    * after the earlier fix), which is too small and soft on phones. The HUD
    * pipeline already supports fractional rendering through its divisor
    * matrix, so a 1.5x factor here yields a crisp medium size. 1080p+
    * screens are unchanged.
    */
   public static float getHudScaleFactor(int framebufferHeight) {
      return framebufferHeight > 0 && framebufferHeight < 960 ? 1.5F : 1.0F;
   }
}
