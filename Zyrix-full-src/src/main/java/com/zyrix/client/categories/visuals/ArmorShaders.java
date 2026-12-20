package com.zyrix.client.categories.visuals;

import ai.auth.Module;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.gui.ThemeEngine;
import com.zyrix.client.utils.IconsPngType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;

/**
 * Kynex ArmorShaders port: a live color tint over every rendered armor piece,
 * driven by the Kynex preset palette (or the live theme accent) with an
 * opacity blend, separately for your own armor and everyone else's.
 *
 * The tint is applied in MixinArmorFeatureRenderer by replacing the color
 * multiplier EquipmentRenderer.render receives for each armor layer.
 */
public class ArmorShaders extends Module {
   private static ArmorShaders instance;
   private final EnumSetting preset;
   private final DoubleSetting opacity;
   private final BooleanSetting tintSelf;
   private final BooleanSetting tintOthers;

   /** The Kynex preset palette (8 preset colors from Kynex's ArmorShaders). */
   private static final int[] PRESET_COLORS = new int[]{
      12576511, // Ice
      14264575, // Pearl
      3932134, // Sage
      16738747, // Rose
      9063423, // Sky
      15133682, // Lilac
      2879743, // Slate
      10476543  // Amber
   };
   private static final String[] PRESET_NAMES = new String[]{
      "Theme", "Ice", "Pearl", "Sage", "Rose", "Sky", "Lilac", "Slate", "Amber"
   };

   public ArmorShaders() {
      super("ArmorShaders", IconsPngType.VISUAL);
      this.preset = new EnumSetting("Preset Color", "Armor tint color - Theme rides the live client accent", "Theme", PRESET_NAMES);
      this.opacity = new DoubleSetting("Opacity", "How strongly the tint colors the armor", 0.35, 0.05, 1.0, 0.05);
      this.tintSelf = new BooleanSetting("Tint Own Armor", "Apply the tint to your own armor", true);
      this.tintOthers = new BooleanSetting("Tint Others", "Apply the tint to every other player's armor", true);
      this.addSettings(new ConfigSetting[]{this.preset, this.opacity, this.tintSelf, this.tintOthers});
      instance = this;
   }

   /**
    * The blended RGB tint multiplier for an armor layer being rendered on the
    * given render state, or 0xFFFFFF (no tint) when the module is off or the
    * state is excluded. Called from MixinArmorFeatureRenderer.
    */
   public static int tintFor(Object renderState) {
      ArmorShaders shaders = instance;
      MinecraftClient client = MinecraftClient.getInstance();
      if (shaders == null || !shaders.isEnabled() || client.player == null) {
         return 0xFFFFFF;
      } else {
         boolean self = false;
         if (renderState instanceof PlayerEntityRenderState playerState && playerState.playerName != null) {
            self = playerState.playerName.getString().equals(client.player.getName().getString());
         }

         if (self ? !shaders.tintSelf.isEnabled() : !shaders.tintOthers.isEnabled()) {
            return 0xFFFFFF;
         } else {
            int color = shaders.activeColor();
            float blend = (float)shaders.opacity.getValue();
            int r = Math.round(255.0F + ((color >> 16 & 0xFF) - 255) * blend);
            int g = Math.round(255.0F + ((color >> 8 & 0xFF) - 255) * blend);
            int b = Math.round(255.0F + ((color & 0xFF) - 255) * blend);
            return r << 16 | g << 8 | b;
         }
      }
   }

   private int activeColor() {
      int index = this.preset.getCurrentIndex();
      return index <= 0 ? (ThemeEngine.getPrimaryAccent() & 0xFFFFFF) : PRESET_COLORS[index - 1];
   }
}
