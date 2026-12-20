package com.zyrix.client.gui;

import com.zyrix.client.categories.theme.ThemeCustomizer;
import java.awt.Color;

/**
 * Smooth theme engine for the ClickGUI.
 *
 * Holds one current and one target value for the six theme channels (primary
 * accent, secondary accent, background, surface, border glow, blur radius) and
 * eases every channel towards its target with a frame-rate independent
 * exponential filter (see {@link #lerpColor(int, int, float)} and
 * {@link #updateFrame()}). {@link #getAccent(int)} additionally applies the
 * accent mode (STATIC / GRADIENT_WAVE / BREATHING) so module cards can paint a
 * vertical wave or a breathing pulse.
 *
 * Two quick toggles ride on top of the channels:
 * <ul>
 * <li><b>RGB Flow</b> overrides the static accent colors with a smooth,
 * phase-shifted HSV rainbow wave ({@link #getSyncedAccent(float)}); the wave
 * is shared with the HUD ArrayList / Watermark so both stay color-synced in
 * real time, and the global GUI accent (borders, toggles, sliders) follows it
 * through MatrixEspUtils.</li>
 * <li><b>Reduce Motion</b> freezes every animated color wave, snaps the color
 * transitions to {@code speed = 1.0F} (instant) and disables the background
 * effects, maximising FPS during combat.</li>
 * </ul>
 *
 * All state is static and every getter is allocation-free, so it is safe to
 * call from per-frame render() code. When no preset is active (CUSTOM) the
 * engine tracks the values of the Theme Customizer settings.
 */
public final class ThemeEngine {
   public enum AccentMode {
      STATIC, GRADIENT_WAVE, BREATHING
   }

   private static final float COLOR_INTERP_SPEED = 9.0F;
   private static final float BLUR_INTERP_SPEED = 5.0F;
   private static final float WAVE_LENGTH = 170.0F;
   private static final float WAVE_SPEED = 1.6F;
   private static final float BREATH_SPEED = 0.9F;
   private static final float BREATH_MIN = 0.78F;
   private static final float BLUR_SKIP_THRESHOLD = 0.5F;
   private static final float RGB_WAVE_SPEED = 0.11F;
   private static final float RGB_WAVE_PHASE_PER_PIXEL = 0.0011F;
   private static final float RGB_WAVE_MIN_SATURATION = 0.6F;

   // Current (interpolated) channel values. Defaults mirror the stock look.
   private static int currentPrimary = 0xFFFF7518;
   private static int currentSecondary = 0xFF9B5AFF;
   private static int currentBackground = 0xFF090B0E;
   private static int currentSurface = 0xFF101319;
   private static int currentBorderGlow = 0x59FF7518;
   private static float currentBlur = 2.5F;

   // Target channel values the engine eases towards.
   private static int targetPrimary = 0xFFFF7518;
   private static int targetSecondary = 0xFF9B5AFF;
   private static int targetBackground = 0xFF090B0E;
   private static int targetSurface = 0xFF101319;
   private static int targetBorderGlow = 0x59FF7518;
   private static float targetBlur = 2.5F;

   private static AccentMode accentMode = AccentMode.STATIC;
   private static ThemePreset activePreset = ThemePreset.CUSTOM;
   private static boolean engineDrivingSettings;
   private static boolean isApplyingPreset;
   private static long lastFrameNano;
   private static boolean rgbFlowEnabled;
   private static boolean reduceMotionEnabled;
   private static long motionFreezeNano;

   // Surface material ("Liquid Glass" system). Kept strictly separate from the five
   // color channels and the preset: changing the surface or the glass tuning updates
   // the engine in place (smoothly, per frame) and never flips the preset to CUSTOM.
   private static SurfaceStyle surfaceStyle = SurfaceStyle.FROSTED;
   private static float glassOpacity = 0.75F;
   private static float specularRim = 0.7F;

   private ThemeEngine() {
   }

   /** Frame-rate independent ARGB interpolation between two colors. */
   public static int lerpColor(int from, int to, float factor) {
      if (factor < 0.0F) {
         factor = 0.0F;
      } else if (factor > 1.0F) {
         factor = 1.0F;
      }

      int fromA = from >>> 24 & 0xFF;
      int fromR = from >> 16 & 0xFF;
      int fromG = from >> 8 & 0xFF;
      int fromB = from & 0xFF;
      int toA = to >>> 24 & 0xFF;
      int toR = to >> 16 & 0xFF;
      int toG = to >> 8 & 0xFF;
      int toB = to & 0xFF;
      int a = Math.round(fromA + (toA - fromA) * factor);
      int r = Math.round(fromR + (toR - fromR) * factor);
      int g = Math.round(fromG + (toG - fromG) * factor);
      int b = Math.round(fromB + (toB - fromB) * factor);
      if (Math.abs(toA - fromA) <= 1) {
         a = toA;
      }

      if (Math.abs(toR - fromR) <= 1) {
         r = toR;
      }

      if (Math.abs(toG - fromG) <= 1) {
         g = toG;
      }

      if (Math.abs(toB - fromB) <= 1) {
         b = toB;
      }

      return a << 24 | r << 16 | g << 8 | b;
   }

   /**
    * Advances the interpolation of every channel once per frame; dt comes from the frame clock.
    * Reduce Motion snaps every channel instantly by using speed = 1.0F.
    */
   public static void updateFrame() {
      long nanoTime = System.nanoTime();
      if (lastFrameNano == 0L) {
         lastFrameNano = nanoTime;
      } else {
         float deltaTime = (float)(nanoTime - lastFrameNano) / 1.0E9F;
         lastFrameNano = nanoTime;
         if (deltaTime > 0.0F) {
            if (deltaTime > 0.05F) {
               deltaTime = 0.05F;
            }

            if (reduceMotionEnabled) {
               currentPrimary = targetPrimary;
               currentSecondary = targetSecondary;
               currentBackground = targetBackground;
               currentSurface = targetSurface;
               currentBorderGlow = targetBorderGlow;
               currentBlur = targetBlur;
            } else {
               float colorFactor = 1.0F - (float)Math.exp(-COLOR_INTERP_SPEED * deltaTime);
               float blurFactor = 1.0F - (float)Math.exp(-BLUR_INTERP_SPEED * deltaTime);
               currentPrimary = lerpColor(currentPrimary, targetPrimary, colorFactor);
               currentSecondary = lerpColor(currentSecondary, targetSecondary, colorFactor);
               currentBackground = lerpColor(currentBackground, targetBackground, colorFactor);
               currentSurface = lerpColor(currentSurface, targetSurface, colorFactor);
               currentBorderGlow = lerpColor(currentBorderGlow, targetBorderGlow, colorFactor);
               currentBlur += (targetBlur - currentBlur) * blurFactor;
               if (Math.abs(targetBlur - currentBlur) < 0.01F) {
                  currentBlur = targetBlur;
               }
            }
         }
      }
   }

   /** Resets the frame clock so a freshly opened screen does not lerp over a long gap. */
   public static void resetFrameClock() {
      lastFrameNano = 0L;
   }

   /**
    * Points every channel target at a curated preset. While the preset is being
    * applied the {@code isApplyingPreset} guard is up, so the settings writes
    * that follow (main color / blur radius sync) stay silent and can never be
    * mistaken for a manual edit that would flip the preset to CUSTOM.
    */
   public static void applyPreset(ThemePreset preset) {
      setApplyingPreset(true);

      try {
         activePreset = preset;
         if (preset != ThemePreset.CUSTOM) {
            targetPrimary = preset.getPrimary();
            targetSecondary = preset.getSecondary();
            targetBackground = preset.getBackground();
            targetSurface = preset.getSurface();
            targetBorderGlow = preset.getBorderGlow();
            targetBlur = preset.getBlurRadius();
         } else {
            applyCustomTargets();
         }
      } finally {
         setApplyingPreset(false);
      }
   }

   /** Points every channel target at the current Theme Customizer values (CUSTOM mode). */
   public static void applyCustomTargets() {
      ThemeCustomizer singleton = ThemeCustomizer.singleton;
      if (singleton != null) {
         int mainColor = singleton.main.getColor();
         targetPrimary = 0xFF000000 | mainColor & 0xFFFFFF;
         targetSecondary = singleton.secondary.getColor();
         targetBorderGlow = 0x59 << 24 | mainColor & 0xFFFFFF;
         targetBlur = (float)singleton.blurStrength.getValue();
      }

      targetBackground = 0xFF090B0E;
      targetSurface = 0xFF101319;
   }

   /**
    * Called when the user manually edits a color or the blur slider (color
    * picker, blur slider, palette click) while a preset is active: the preset
    * switches itself to CUSTOM so the manual values win and the Theme
    * Customizer enum follows. While a preset is being applied or saved settings
    * are being loaded the call stays silent (guard up, no CUSTOM flip).
    */
   public static void notifyManualEdit() {
      if (isApplyingPreset || engineDrivingSettings) {
         return;
      }

      if (activePreset != ThemePreset.CUSTOM) {
         activePreset = ThemePreset.CUSTOM;
         ThemeCustomizer singleton = ThemeCustomizer.singleton;
         if (singleton != null && !singleton.themePreset.getCurrentOption().equals(ThemePreset.CUSTOM.getDisplayName())) {
            singleton.themePreset.handle(ThemePreset.CUSTOM.getDisplayName());
         }
      }

      applyCustomTargets();
   }

   /**
    * Restores engine targets from persisted settings after modules.json was
    * applied. Never writes settings; the {@code isApplyingPreset} guard stays
    * up for the whole load so nothing can read the restored color / blur
    * values as a manual edit that would overwrite the active preset to CUSTOM.
    */
   public static void onSettingsLoaded(ThemeCustomizer themeCustomizer) {
      setApplyingPreset(true);

      try {
         ThemePreset preset = ThemePreset.fromDisplayName(themeCustomizer.themePreset.getCurrentOption());
         if (preset != ThemePreset.CUSTOM) {
            activePreset = preset;
            targetPrimary = preset.getPrimary();
            targetSecondary = preset.getSecondary();
            targetBackground = preset.getBackground();
            targetSurface = preset.getSurface();
            targetBorderGlow = preset.getBorderGlow();
            targetBlur = preset.getBlurRadius();
         } else {
            applyCustomTargets();
         }

         setAccentModeName(themeCustomizer.accentMode.getCurrentOption());
         setRgbFlowEnabled(themeCustomizer.rgbFlow.isEnabled());
         setReduceMotionEnabled(themeCustomizer.reduceMotion.isEnabled());
         GuiBackgroundEffect.setActiveName(themeCustomizer.backgroundEffect.getCurrentOption());
         setSurfaceStyleName(themeCustomizer.surfaceStyle.getCurrentOption());
         setGlassOpacity((float)themeCustomizer.glassOpacity.getValue());
         setSpecularRim((float)themeCustomizer.specularRim.getValue());
         resetFrameClock();
      } finally {
         setApplyingPreset(false);
      }
   }

   /** Maps the "Accent Mode" option text onto the engine mode; unknown text keeps the current mode. */
   public static void setAccentModeName(String accentModeText) {
      if ("Gradient Wave".equalsIgnoreCase(accentModeText)) {
         accentMode = AccentMode.GRADIENT_WAVE;
      } else if ("Breathing".equalsIgnoreCase(accentModeText)) {
         accentMode = AccentMode.BREATHING;
      } else if ("Static".equalsIgnoreCase(accentModeText)) {
         accentMode = AccentMode.STATIC;
      }
   }

   /** Effective accent for a row at screen y: STATIC flat color, GRADIENT_WAVE vertical wave, BREATHING pulse, RGB Flow rainbow. */
   public static int getAccent(int y) {
      if (rgbFlowEnabled && !reduceMotionEnabled) {
         return getSyncedAccent(y);
      } else {
         AccentMode mode = accentMode;
         if (reduceMotionEnabled) {
            return currentPrimary;
         } else if (mode == AccentMode.STATIC) {
            return currentPrimary;
         } else if (mode == AccentMode.BREATHING) {
            float pulse = 0.5F + 0.5F * (float)Math.sin(motionClockSeconds() * 6.283185307179586D * BREATH_SPEED);
            return scaleBrightness(currentPrimary, BREATH_MIN + (1.0F - BREATH_MIN) * pulse);
         } else {
            float phase = motionClockSeconds() * 6.283185307179586F * WAVE_SPEED + y / WAVE_LENGTH * 6.283185307179586F;
            float wave = 0.5F + 0.5F * (float)Math.sin(phase);
            return lerpColor(currentPrimary, currentSecondary, wave);
         }
      }
   }

   /**
    * Real-time synced accent for the HUD (ArrayList rows, Watermark) and any
    * ClickGUI element that wants the flow color: with RGB Flow active it rides
    * a smooth, phase-shifted HSV rainbow wave (the hue drifts with
    * {@code yOffset} so stacked rows form a gradient), otherwise it returns the
    * static primary accent. Reduce Motion freezes the wave in place.
    * Allocation-free, safe to call per frame and per row.
    */
   public static int getSyncedAccent(float yOffset) {
      if (rgbFlowEnabled && !reduceMotionEnabled) {
         float hue = motionClockSeconds() * RGB_WAVE_SPEED + yOffset * RGB_WAVE_PHASE_PER_PIXEL;
         int r = currentPrimary >> 16 & 0xFF;
         int g = currentPrimary >> 8 & 0xFF;
         int b = currentPrimary & 0xFF;
         int max = Math.max(r, Math.max(g, b));
         int min = Math.min(r, Math.min(g, b));
         float saturation = max == 0 ? 0.0F : (float)(max - min) / (float)max;
         if (saturation < RGB_WAVE_MIN_SATURATION) {
            saturation = RGB_WAVE_MIN_SATURATION;
         }

         return Color.HSBtoRGB(hue, saturation, 1.0F);
      } else {
         return currentPrimary;
      }
   }

   /** True while the RGB Flow wave should ride the accents (flow on and motion not reduced). */
   public static boolean isRgbFlow() {
      return rgbFlowEnabled && !reduceMotionEnabled;
   }

   public static boolean isRgbFlowEnabled() {
      return rgbFlowEnabled;
   }

   public static void setRgbFlowEnabled(boolean rgbFlow) {
      rgbFlowEnabled = rgbFlow;
   }

   /** Reduce Motion: freezes waves, snaps transitions and disables the background effects. */
   public static boolean isReduceMotion() {
      return reduceMotionEnabled;
   }

   public static void setReduceMotionEnabled(boolean reduceMotion) {
      reduceMotionEnabled = reduceMotion;
      if (reduceMotion) {
         motionFreezeNano = 0L;
      }
   }

   /** Animation clock in seconds; freezes at one instant while Reduce Motion is on. */
   private static float motionClockSeconds() {
      long nanoTime = System.nanoTime();
      if (reduceMotionEnabled) {
         if (motionFreezeNano == 0L) {
            motionFreezeNano = nanoTime;
         }

         return (float)motionFreezeNano / 1.0E9F;
      } else {
         motionFreezeNano = 0L;
         return (float)nanoTime / 1.0E9F;
      }
   }

   private static int scaleBrightness(int argb, float factor) {
      int r = Math.min(255, Math.round((argb >> 16 & 0xFF) * factor));
      int g = Math.min(255, Math.round((argb >> 8 & 0xFF) * factor));
      int b = Math.min(255, Math.round((argb & 0xFF) * factor));
      return argb & 0xFF000000 | r << 16 | g << 8 | b;
   }

   /** Blur radius behind the ClickGUI, already smoothed. KawaseGpu skips the blur pass entirely at <= 0.5. */
   public static float getBlurRadius() {
      // SOLID is a high-contrast opaque surface: the effective blur radius is forced
      // to 0 so KawaseGpu bails out early and no GPU time is spent at all. Reduce
      // Motion also skips the FBO blur chain completely (mobile / integrated GPU
      // fast path): the window renders as fast translucent glass with the
      // dual-layer specular border drawn directly, without any FBO passes.
      // Every other surface keeps the user's (preset) blur radius untouched.
      return surfaceStyle == SurfaceStyle.SOLID || reduceMotionEnabled ? 0.0F : currentBlur;
   }

   /** True while the Kawase FBO blur chain actually runs this frame (SOLID and Reduce Motion skip it entirely). */
   private static boolean isBlurChainActive() {
      return surfaceStyle != SurfaceStyle.SOLID && !reduceMotionEnabled && currentBlur > BLUR_SKIP_THRESHOLD;
   }

   /** True while the user's blur radius is above the skip threshold AND the chain is not skipped (SOLID / Reduce Motion). */
   public static boolean isBlurEnabled() {
      return isBlurChainActive();
   }

   public static int getPrimaryAccent() {
      return currentPrimary;
   }

   public static int getSecondaryAccent() {
      return currentSecondary;
   }

   public static int getBackgroundColor() {
      return currentBackground;
   }

   public static int getSurfaceColor() {
      return currentSurface;
   }

   public static int getBorderGlowColor() {
      return currentBorderGlow;
   }

   /**
    * ClickGUI window fill color: Kynex deep frosted dark-slate glass. The base is
    * the fixed Kynex charcoal/indigo slate rgb(13, 15, 23) - it NEVER follows the
    * theme background (which would red-wash the window) - at rgba(13,15,23,0.88)
    * while the frosted blur chain (Acrylic) is active and the deeper 0.96 fill
    * when it is bypassed, so the glass stays readable over the sharp game.
    */
   public static int getWindowFill(boolean modernFlag) {
      if (!modernFlag) {
         return 0xFF0D0F17;
      } else {
         // 0.88 over the live blur, 0.96 when the chain is off (Reduce Motion,
         // SOLID surface, blur radius 0): same look with and without the FBO.
         int fillAlpha = (int)(0.88F * 255.0F);
         if (!isBlurChainActive()) {
            fillAlpha = (int)(0.96F * 255.0F);
         }

         // The Glass Opacity slider still scales the fill slightly (0.5x..1x)
         // without ever letting it go fully transparent.
         int scaled = (int)(fillAlpha * Math.max(0.5F, glassOpacity));
         if (scaled < 12) {
            scaled = 12;
         }

         if (scaled > 255) {
            scaled = 255;
         }

         return scaled << 24 | 0x0D0F17;
      }
   }

   public static AccentMode getAccentMode() {
      return accentMode;
   }

   /** Active surface material of the ClickGUI window (Liquid Glass system). */
   public static SurfaceStyle getSurfaceStyle() {
      return surfaceStyle;
   }

   public static void setSurfaceStyle(SurfaceStyle style) {
      surfaceStyle = style == null ? SurfaceStyle.FROSTED : style;
   }

   /** Maps the "Surface" option text onto the engine style; unknown text keeps the current surface. */
   public static void setSurfaceStyleName(String surfaceText) {
      SurfaceStyle style = SurfaceStyle.fromDisplayName(surfaceText);
      if (!style.getDisplayName().equalsIgnoreCase(surfaceText == null ? "" : surfaceText)) {
         // keep the current surface for unknown text (fromDisplayName defaults to FROSTED)
         return;
      }

      setSurfaceStyle(style);
   }

   /** Glass Opacity slider (0.15 - 1.0): scales the translucency of the glass surfaces. */
   public static float getGlassOpacity() {
      return glassOpacity;
   }

   public static void setGlassOpacity(float glassOpacityValue) {
      glassOpacity = glassOpacityValue < 0.15F ? 0.15F : (glassOpacityValue > 1.0F ? 1.0F : glassOpacityValue);
   }

   /** Specular Rim slider (0.0 - 1.0): scales the dual-layer rim highlight of Liquid Glass. */
   public static float getSpecularRim() {
      return specularRim;
   }

   public static void setSpecularRim(float specularRimValue) {
      specularRim = specularRimValue < 0.0F ? 0.0F : (specularRimValue > 1.0F ? 1.0F : specularRimValue);
   }

   public static ThemePreset getActivePreset() {
      return activePreset;
   }

   /** True while the engine itself is pushing preset values into the settings (suppresses manual-edit detection). */
   public static boolean isEngineDrivingSettings() {
      return engineDrivingSettings;
   }

   /** True while a preset is being applied or saved settings are being loaded (silent settings writes, no CUSTOM flip). */
   public static boolean isApplyingPreset() {
      return isApplyingPreset;
   }

   public static void setApplyingPreset(boolean applyingPreset) {
      isApplyingPreset = applyingPreset;
   }

   public static void setEngineDrivingSettings(boolean engineDriving) {
      engineDrivingSettings = engineDriving;
   }
}
