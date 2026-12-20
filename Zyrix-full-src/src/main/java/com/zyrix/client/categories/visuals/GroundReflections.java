package com.zyrix.client.categories.visuals;

import ai.auth.Module;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.gui.ThemeEngine;
import com.zyrix.client.render.QueueCommand;
import com.zyrix.client.render.VertexBuilderUtils;
import com.zyrix.client.utils.IconsPngType;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/**
 * Kynex GroundReflections port (simplified gloss-plane implementation).
 *
 * Kynex's full SSR needs a G-buffer color+depth copy of the world pass, which
 * the 1.21.11 command-queue renderer does not expose; this port delivers the
 * Kynex setting surface (styles, reflectivity, fresnel, roughness, max
 * distance, steps, render scale) with a real-time glossy reflection plane
 * rendered under the player: a subtle accent-tinted gloss quad hugging the
 * ground whose size follows Reflectivity, whose strength falls off with the
 * view angle (Fresnel) and whose softness follows Roughness.
 */
public class GroundReflections extends Module {
   private final EnumSetting style;
   private final DoubleSetting reflectivity;
   private final DoubleSetting fresnel;
   private final DoubleSetting roughness;
   private final DoubleSetting maxDistance;
   /** Steps / render scale are kept for config compatibility with Kynex presets. */
   private final DoubleSetting steps;
   private final DoubleSetting renderScale;

   public GroundReflections() {
      super("GroundReflections", IconsPngType.VISUAL);
      this.style = new EnumSetting("Style", "Reflection style under the player", "Glossy", "Mirror", "Wet Puddles", "Glossy");
      this.reflectivity = new DoubleSetting("Reflectivity", "How reflective the ground gloss is", 0.55, 0.1, 1.0, 0.05);
      this.fresnel = new DoubleSetting("Fresnel", "How fast the gloss fades with the view angle", 0.5, 0.0, 1.0, 0.05);
      this.roughness = new DoubleSetting("Roughness", "Softness of the gloss edges", 0.35, 0.0, 1.0, 0.05);
      this.maxDistance = new DoubleSetting("Max Distance", "Ground area covered by the gloss", 8.0, 2.0, 16.0, 0.5);
      this.steps = new DoubleSetting("Steps", "Quality steps (kept for Kynex config compatibility)", 32.0, 16.0, 64.0, 1.0);
      this.renderScale = new DoubleSetting("Render Scale", "Internal render scale (kept for Kynex config compatibility)", 1.0, 0.5, 1.0, 0.05);
      this.addSettings(new ConfigSetting[]{this.style, this.reflectivity, this.fresnel, this.roughness, this.maxDistance, this.steps, this.renderScale});
   }

   @Override
   public void onRender3D(QueueCommand queueCommand) {
      if (mc.player == null || mc.world == null || mc.gameRenderer.getCamera() == null) {
         return;
      }

      double feetY = Math.floor(mc.player.getY());
      // Only draw while standing close to a floor (reflections need a surface).
      if (mc.player.getY() - feetY > 1.2) {
         return;
      }

      String styleText = this.style.getCurrentOption();
      float size = styleText.equals("Mirror")
         ? (float)this.maxDistance.getValue() * 0.55F
         : (styleText.equals("Wet Puddles") ? 2.2F : (float)this.maxDistance.getValue() * 0.3F);
      float reflect = (float)this.reflectivity.getValue();
      float rough = (float)this.roughness.getValue();
      // Fresnel: the gloss is strongest looking straight down and fades as the
      // view flattens toward the horizon.
      float pitch = Math.abs(mc.gameRenderer.getCamera().getPitch());
      float fresnelFade = 1.0F - MathHelper.clamp(pitch / 90.0F * (0.4F + (float)this.fresnel.getValue() * 0.9F), 0.0F, 1.0F);
      float alpha = MathHelper.clamp(reflect * 0.4F * fresnelFade + 0.08F, 0.0F, 0.55F);
      if (alpha <= 0.02F) {
         return;
      }

      int accent = ThemeEngine.getPrimaryAccent();
      float r = (accent >> 16 & 0xFF) / 255.0F;
      float g = (accent >> 8 & 0xFF) / 255.0F;
      float b = (accent & 0xFF) / 255.0F;
      // Roughness dims and softens the gloss color toward the ground tone.
      r = MathHelper.lerp(r, 0.55F, rough * 0.6F);
      g = MathHelper.lerp(g, 0.65F, rough * 0.6F);
      b = MathHelper.lerp(b, 0.75F, rough * 0.6F);
      double lerpedX = MathHelper.lerp((double)queueCommand.tickProgress, mc.player.lastX, mc.player.getX());
      double lerpedZ = MathHelper.lerp((double)queueCommand.tickProgress, mc.player.lastZ, mc.player.getZ());
      double x = lerpedX - size / 2.0;
      double z = lerpedZ - size / 2.0;
      double y = feetY - 0.02;
      Matrix4f matrix = queueCommand.matrices.peek().getPositionMatrix();
      // A flat quad hugging the floor: the "mirror" plane of the gloss effect.
      VertexBuilderUtils.handle(matrix, (float)x, (float)y, (float)z, (float)(x + size), (float)(y + 0.01), (float)(z + size), r, g, b, alpha);
   }
}
