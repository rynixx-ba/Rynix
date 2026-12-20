package com.zyrix.client.categories.theme;

import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ColorSetting;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.gui.DisabledEnabled;
import com.zyrix.client.gui.GuiBackgroundEffect;
import com.zyrix.client.gui.ThemeEngine;
import com.zyrix.client.gui.ThemePreset;
import com.zyrix.client.render.HalloweenMatrixUtils;
import com.zyrix.client.render.MatrixEspUtils;
import com.zyrix.client.render.SnowVertexUtils;
import ai.auth.Module;
import com.zyrix.client.utils.HalloweenChristmasType;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.PaletteBase;
public class ThemeCustomizer extends Module {
   public final DoubleSetting opacity;
   public final BooleanSetting booleanBase;
   public final DoubleSetting radius;
   public final DoubleSetting doubleHelper;
   public static boolean equals = true;
   public final BooleanSetting musicSongBooleanBase;
   public final ColorSetting main;
   public static boolean modernFlag = false;
   public final DoubleSetting christmasGifts;
   public final BooleanSetting ambientBackground;
   public static boolean booleanValue = true;
   public final PaletteBase paletteBase = new PaletteBase("Palettes", "Curated theme presets \u2014 click one to theme the whole client");
   public final BooleanSetting themeCustomizerBooleanBase;
   public final ColorSetting secondary;
   public static ThemeCustomizer singleton;
   public final BooleanSetting frostedBlur;
   public final ColorSetting primary;
   public final EnumSetting enumHelper;
   public final DoubleSetting intensity;
   public final BooleanSetting ambientAnimation;
   public final DoubleSetting seasonToastYear;
   public final BooleanSetting seeThroughGui;
   public final EnumSetting toggleStyle;
   public final DoubleSetting speed;
   public final EnumSetting ambientColorMode;
   public final EnumSetting themePreset;
   public final EnumSetting accentMode;
   public final BooleanSetting rgbFlow;
   public final BooleanSetting reduceMotion;
   public final EnumSetting backgroundEffect;
   public final BooleanSetting particlesOverCards;
   public final DoubleSetting backgroundIntensity;
   public final DoubleSetting blurStrength;
   public final EnumSetting surfaceStyle;
   public final DoubleSetting glassOpacity;
   public final DoubleSetting specularRim;
   // Kynex glassmorphism toggles (the 7 bottom-bar pills of the ClickGUI).
   public final BooleanSetting glassAlways;
   public final BooleanSetting glassAcrylic;
   public final BooleanSetting glassGradient;
   public final BooleanSetting glassSharp;
   public final BooleanSetting glassAccent;
   public final BooleanSetting glassBorderGlow;
   public final BooleanSetting glassWindowShadow;
   private String cachedPresetName;
   private int cachedMainColor;
   private double cachedBlurStrength;

   @Override
   public void onConfigLoaded() {
      this.updateEnum();
      this.cachedPresetName = this.themePreset.getCurrentOption();
      this.cachedMainColor = this.main.getColor();
      this.cachedBlurStrength = this.blurStrength.getValue();
      ThemeEngine.onSettingsLoaded(this);
   }

   public ThemeCustomizer() {
      super("Theme Customizer", IconsPngType.THEME);
      this.main = new ColorSetting("Main Color", "Accent color for sliders, icons, and highlights", -35560);
      this.themePreset = new EnumSetting(
         "Theme Preset",
         "Curated look for the whole ClickGUI - editing a color or the blur slider switches it to Custom",
         "Custom",
         "Cyberpunk",
         "Ultraviolet",
         "Toxic",
         "Inferno",
         "Ocean",
         "Bloodmoon",
         "Aurora",
         "Bubblegum",
         "Limelight",
         "Sunset",
         "Electric",
         "Velvet",
         "Golden",
         "Emerald",
         "Peony",
         "Crimson",
         "Glacier",
         "Nebula",
         "Goldrush",
         "Plasma",
         "Odinxon",
         "Custom"
      );
      this.accentMode = new EnumSetting("Accent Mode", "How the accent color rides across the module cards", "Static", "Static", "Gradient Wave", "Breathing");
      this.rgbFlow = new BooleanSetting(
         "RGB Flow", "Smooth phase-shifted rainbow wave over every accent - the HUD ArrayList and Watermark stay color-synced in real time", false
      );
      this.reduceMotion = new BooleanSetting(
         "Reduce Motion", "Freezes background effects and color waves and snaps theme transitions for max FPS during combat", false
      );
      this.backgroundEffect = new EnumSetting(
         "Background Effect", "Animated backdrop inside the ClickGUI window, independent of the color preset", "Ember", "Minimal", "Gradient", "Aurora", "Ember", "Cyber Grid", "Sakura"
      );
      this.particlesOverCards = new BooleanSetting("Particles Over Cards", "Ember / Sakura particles drift over the module cards instead of behind them", true);
      this.backgroundIntensity = new DoubleSetting("Background FX", "Strength of the ClickGUI background effect (alpha and particle count)", 1.0, 0.2, 1.0, 0.05);
      this.blurStrength = new DoubleSetting("Blur Radius", "Strength of the frosted-glass blur behind the ClickGUI (0 turns it off and keeps FPS)", 2.5, 0.0, 6.0, 0.25);
      this.surfaceStyle = new EnumSetting(
         "Surface",
         "Surface material of the ClickGUI window - Solid skips the blur entirely for max FPS, the glass styles are scaled by Glass Opacity",
         "Frosted",
         "Solid",
         "Frosted",
         "Liquid Glass",
         "Clear",
         "Tinted"
      );
      this.glassOpacity = new DoubleSetting("Glass Opacity", "How opaque the glass surfaces are (Liquid Glass / Clear / Tinted scale with this)", 0.75, 0.15, 1.0, 0.05);
      this.specularRim = new DoubleSetting("Specular Rim", "Strength of the dual-layer rim highlight of Liquid Glass (0 turns it off)", 0.7, 0.0, 1.0, 0.05);
      // The 7 Kynex glassmorphism pills (bottom bar of the ClickGUI). Every
      // toggle is applied live by the shared blur FBO / glow overlays.
      this.glassAlways = new BooleanSetting(
         "Always", "Master glass switch - the frosted backdrop stays on whenever the ClickGUI or a HUD glass panel is open", true
      );
      this.glassAcrylic = new BooleanSetting("Acrylic", "Heavier acrylic blur (10x radius); off uses the light frosted look", true);
      this.glassGradient = new BooleanSetting("Gradient", "Accent gradient wash across the glass window and top bar", true);
      this.glassSharp = new BooleanSetting("Sharp Glass", "Sharper glass - weak blur blended with a crisp downsample layer", false);
      this.glassAccent = new BooleanSetting("Accent", "Tint the glass toward the theme accent color", true);
      this.glassBorderGlow = new BooleanSetting("Border Glow", "Soft accent glow along the window border", true);
      this.glassWindowShadow = new BooleanSetting("Window Shadow", "Soft drop shadow under the ClickGUI window", true);
      this.toggleStyle = new EnumSetting("Toggle Style", "Switch design used for on/off toggles", "Modern", "Modern", "Classic");
      this.seeThroughGui = new BooleanSetting(
         "See-Through GUI", "Glass ClickGUI \u2014 the window and all module boxes turn translucent so the game shows through", false
      );
      this.frostedBlur = new BooleanSetting("Frosted Blur", "Blur the game behind the See-Through window for a frosted-glass look (needs See-Through on)", true);
      this.ambientBackground = new BooleanSetting("Ambient Background", "Soft themed glow behind the ClickGUI window", true);
      this.intensity = new DoubleSetting("Ambient Intensity", "Brightness of the glow blooms", 0.67, 0.0, 1.0, 0.05);
      this.opacity = new DoubleSetting("Ambient Opacity", "Overall opacity of the ambient layer", 0.6, 0.0, 1.0, 0.05);
      this.radius = new DoubleSetting("Ambient Radius", "Size of the glow blooms", 1.34, 0.5, 2.0, 0.05);
      this.ambientColorMode = new EnumSetting("Ambient Color Mode", "Theme accent, one custom colour, or two", "Theme", "Theme", "Custom", "Two Color");
      this.primary = new ColorSetting("Ambient Primary Color", "First glow colour (Custom / Two Color modes)", -16765185);
      this.secondary = new ColorSetting("Ambient Secondary Color", "Second glow colour (Two Color mode)", -6595841);
      this.ambientAnimation = new BooleanSetting("Ambient Animation", "Very slow drift / pulse of the glow", true);
      this.speed = new DoubleSetting("Ambient Animation Speed", "Drift speed (slow by design)", 2.0, 0.1, 2.0, 0.1);
      this.musicSongBooleanBase = new BooleanSetting(
         HalloweenMatrixUtils.BATS_COBWEBS_TEXT, "Flying bats and cobwebs in the ClickGUI (ends automatically on 2 November)", true
      );
      this.enumHelper = new EnumSetting("Theme Season", "Which seasonal theme to show (Auto follows the date)", "Auto", "Auto", "Halloween", "Christmas");
      this.themeCustomizerBooleanBase = new BooleanSetting(
         SnowVertexUtils.JANUARY_SNOW_TEXT, "Snowfall, fairy lights and frost in the ClickGUI (ends automatically on 2 January)", true
      );
      this.booleanBase = new BooleanSetting("Theme Music", "Plays the seasonal theme song softly while the ClickGUI is open", true);
      this.doubleHelper = new DoubleSetting(
         "Theme Music Volume", "Loudness of the theme song (Minecraft's Master and UI sliders apply too)", 0.4, 0.0, 1.0, 0.05
      );
      this.seasonToastYear = new DoubleSetting("Season Toast Year", "Year the seasonal theme was last announced", 0.0, 0.0, 9999.0, 1.0);
      this.christmasGifts = new DoubleSetting("Christmas Gifts", "Presents Santa has left under the tree this season", 0.0, 0.0, 999999.0, 1.0);
      singleton = this;
      this.addSetting(this.paletteBase);
      this.addSetting(this.main);
      this.addSetting(this.themePreset);
      this.addSetting(this.rgbFlow);
      this.addSetting(this.reduceMotion);
      this.addSetting(this.backgroundEffect);
      this.addSetting(this.particlesOverCards);
      this.addSetting(this.backgroundIntensity);
      this.addSetting(this.accentMode);
      this.addSetting(this.blurStrength);
      this.surfaceStyle.withGroupName("Glass Tuning");
      this.glassOpacity.withGroupName("Glass Tuning");
      this.specularRim.withGroupName("Glass Tuning");
      this.glassAlways.withGroupName("Glassmorphism");
      this.glassAcrylic.withGroupName("Glassmorphism");
      this.glassGradient.withGroupName("Glassmorphism");
      this.glassSharp.withGroupName("Glassmorphism");
      this.glassAccent.withGroupName("Glassmorphism");
      this.glassBorderGlow.withGroupName("Glassmorphism");
      this.glassWindowShadow.withGroupName("Glassmorphism");
      this.addSetting(this.surfaceStyle);
      this.addSetting(this.glassOpacity);
      this.addSetting(this.specularRim);
      this.addSetting(this.glassAlways);
      this.addSetting(this.glassAcrylic);
      this.addSetting(this.glassGradient);
      this.addSetting(this.glassSharp);
      this.addSetting(this.glassAccent);
      this.addSetting(this.glassBorderGlow);
      this.addSetting(this.glassWindowShadow);
      this.addSetting(this.toggleStyle);
      this.addSetting(this.seeThroughGui);
      this.addSetting(this.frostedBlur);
      this.addSetting(this.ambientBackground);
      this.addSetting(this.ambientColorMode);
      this.addSetting(this.primary);
      this.addSetting(this.secondary);
      this.addSetting(this.intensity);
      this.addSetting(this.opacity);
      this.addSetting(this.radius);
      this.addSetting(this.ambientAnimation);
      this.addSetting(this.speed);
      this.addSetting(this.enumHelper);
      this.addSetting(this.musicSongBooleanBase);
      this.addSetting(this.themeCustomizerBooleanBase);
      this.addSetting(this.booleanBase);
      this.addSetting(this.doubleHelper);
      this.seasonToastYear.hideFromList();
      this.addSetting(this.seasonToastYear);
      this.christmasGifts.hideFromList();
      this.addSetting(this.christmasGifts);
      this.setEnabled(true);
      equals = this.toggleStyle.getCurrentOption().equals("Modern");
      modernFlag = this.seeThroughGui.isEnabled();
      booleanValue = this.frostedBlur.isEnabled();
      ThemeEngine.setRgbFlowEnabled(this.rgbFlow.isEnabled());
      ThemeEngine.setReduceMotionEnabled(this.reduceMotion.isEnabled());
      GuiBackgroundEffect.setActiveName(this.backgroundEffect.getCurrentOption());
      MatrixEspUtils.updateFlagTime();
   }

   public void updateEnum() {
      String formatText = this.enumHelper.getCurrentOption();
      String formatHalloweenChristmas = HalloweenChristmasType.formatHalloweenChristmas(formatText, HalloweenChristmasType.isTimeFlag());
      if (!formatHalloweenChristmas.equals(formatText)) {
         this.enumHelper.handle(this.enumHelper.getOptions().indexOf(formatHalloweenChristmas));
      }
   }

   public int getValue() {
      return this.main.getColor();
   }

   @Override
   public void onDisable() {
      this.toggle();
   }

   @Override
   protected void onReset() {
      this.updateEnum();
      equals = this.toggleStyle.getCurrentOption().equals("Modern");
      modernFlag = this.seeThroughGui.isEnabled();
      booleanValue = this.frostedBlur.isEnabled();
      MatrixEspUtils.updateFlagTime();
      this.syncThemeEngine();
   }

   /**
    * Tick sync between the Theme Customizer settings and the ThemeEngine. Applies a newly
    * selected preset to the engine and the accent / blur settings, and switches the preset
    * back to CUSTOM whenever the user manually edits the main color or the blur slider
    * while a preset is active.
    */
   private void syncThemeEngine() {
      String presetName = this.themePreset.getCurrentOption();
      if (!presetName.equals(this.cachedPresetName)) {
         this.cachedPresetName = presetName;
         ThemePreset preset = ThemePreset.fromDisplayName(presetName);
         if (preset != ThemePreset.CUSTOM) {
            // isApplyingPreset guard up: the preset push into the main color /
            // blur settings is a silent programmatic write, never a manual edit.
            ThemeEngine.setApplyingPreset(true);

            try {
               ThemeEngine.applyPreset(preset);
               ThemeEngine.setEngineDrivingSettings(true);

               try {
                  MatrixEspUtils.updateFlag();
                  this.main.setColor(0xFF000000 | preset.getPrimary() & 0xFFFFFF);
                  this.blurStrength.handleMaxAmount((double)preset.getBlurRadius());
                  MatrixEspUtils.updateFlagTime();
               } finally {
                  ThemeEngine.setEngineDrivingSettings(false);
               }
            } finally {
               ThemeEngine.setApplyingPreset(false);
            }

            DisabledEnabled.getInstance().handleDisabledEnabled("Theme", preset.getDisplayName() + " preset applied", true);
         } else {
            ThemeEngine.applyPreset(ThemePreset.CUSTOM);
         }
      } else {
         ThemePreset preset = ThemePreset.fromDisplayName(presetName);
         if (preset != ThemePreset.CUSTOM && !ThemeEngine.isApplyingPreset() && !ThemeEngine.isEngineDrivingSettings()) {
            int mainColor = this.main.getColor();
            double blurValue = this.blurStrength.getValue();
            boolean colorEdited = this.cachedMainColor != 0 && mainColor != this.cachedMainColor;
            boolean blurEdited = this.cachedBlurStrength >= 0.0 && Math.abs(blurValue - this.cachedBlurStrength) > 1.0E-9D;
            if (colorEdited || blurEdited) {
               ThemeEngine.notifyManualEdit();
               this.cachedPresetName = ThemePreset.CUSTOM.getDisplayName();
               DisabledEnabled.getInstance().handleDisabledEnabled("Theme", "Theme preset switched to Custom", true);
            }
         }
      }

      if (ThemePreset.fromDisplayName(this.themePreset.getCurrentOption()) == ThemePreset.CUSTOM) {
         ThemeEngine.applyPreset(ThemePreset.CUSTOM);
      }

      ThemeEngine.setAccentModeName(this.accentMode.getCurrentOption());
      ThemeEngine.setRgbFlowEnabled(this.rgbFlow.isEnabled());
      ThemeEngine.setReduceMotionEnabled(this.reduceMotion.isEnabled());
      GuiBackgroundEffect.setActiveName(this.backgroundEffect.getCurrentOption());

      // Surface material + glass tuning: pushed to the engine smoothly in place.
      // These are NOT preset channels - switching a surface or moving a glass slider
      // never flips the active color preset to CUSTOM and never re-inits the screen.
      ThemeEngine.setSurfaceStyleName(this.surfaceStyle.getCurrentOption());
      ThemeEngine.setGlassOpacity((float)this.glassOpacity.getValue());
      ThemeEngine.setSpecularRim((float)this.specularRim.getValue());

      this.cachedMainColor = this.main.getColor();
      this.cachedBlurStrength = this.blurStrength.getValue();
   }

   @Override
   public boolean isHiddenModule() {
      return true;
   }
}
