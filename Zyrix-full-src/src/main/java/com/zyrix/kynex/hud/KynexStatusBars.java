package com.zyrix.kynex.hud;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.categories.combat.KillAura;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Kynex CustomStatusBars port (dev.koifih.client.module.impl.hud.CustomStatusBars):
 * the glass health / absorption / armor / target-health / air / hunger bars
 * above the hotbar, the 182px experience bar and the level pill. Two layouts
 * (wide = 77px bars, compact = 42px bars) exactly like Kynex's enum setting.
 */
public final class KynexStatusBars {
   private static final int HEALTH = 0xFFE5364B;
   private static final int HEALTH_LOW = 0xFFFF6B81;
   private static final int FROZEN = 0xFF7FE3FF;
   private static final int WITHER = 0xFF7A55A8;
   private static final int POISON = 0xFF3FD07A;
   private static final int ARMOR = 0xFFBFD3E6;
   private static final int FOOD = 0xFFF5A623;
   private static final int HUNGER = 0xFF9CAF3A;
   private static final int AIR = 0xFF4FD8FF;
   private static final int TARGET = 0xFFE07A5F;
   private static final int ABSORPTION = 0xFFF5C542;
   private static final int SATURATION = 0xFFFFF2B0;
   private static final int LAG = 0xFFFFE3E8;
   private static final int XP_FALLBACK = 0xFF7CFC6A;
   private static final boolean COMPACT = false;

   private static float lagHealth = -1.0F;
   private static float lagTimer;
   private static float lagFood = -1.0F;
   private static float lagXp = -1.0F;
   private static float warmFrame;
   private static long lastFrame;

   private KynexStatusBars() {
   }

   public static void render(DrawContext context, MinecraftClient client) {
      if (client.player == null || client.world == null) {
         return;
      }

      long now = System.nanoTime();
      float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastFrame) / 1.0E9F);
      lastFrame = now;
      warmFrame = (warmFrame + dt) % 3600.0F;
      PlayerEntity player = client.player;
      int w = client.getWindow().getScaledWidth();
      int h = client.getWindow().getScaledHeight();
      float center = (float)w / 2.0F;
      LivingEntity target = target(client);

      float health = player.getHealth();
      float maxHealth = Math.max(1.0F, player.getMaxHealth());
      float absorption = player.getAbsorptionAmount();
      if (lagHealth < 0.0F) {
         lagHealth = health;
      }

      lagHealth = KynexHudMath.smooth(lagHealth, health, 12.0F, dt);
      if (health < lagHealth) {
         lagTimer -= dt;
         if (lagTimer <= 0.0F) {
            lagTimer = 0.35F;
            lagHealth = KynexHudMath.smooth(lagHealth, health, 4.0F, dt);
         }
      } else {
         lagHealth = health;
         lagTimer = 0.35F;
      }

      int healthColor = player.isFrozen() ? FROZEN : (player.hasStatusEffect(StatusEffects.WITHER) ? WITHER : (player.hasStatusEffect(StatusEffects.POISON) ? POISON : HEALTH));
      if (health <= 6.0F) {
         healthColor = KynexHudMath.lerpColor(healthColor, HEALTH_LOW, 0.35F * (0.5F + 0.5F * (float)Math.sin((double)warmFrame * 6.0)));
      }

      String healthText = Math.round(health) + (absorption > 0.0F ? "" + Math.round(absorption) : "");
      int armor = player.getArmor();
      boolean air = player.isSubmergedInWater() || player.getAir() < player.getMaxAir();
      float airFrac = Math.max(0.0F, Math.min(1.0F, (float)player.getAir() / (float)Math.max(1, player.getMaxAir())));
      float food = (float)player.getHungerManager().getFoodLevel();
      float saturation = player.getHungerManager().getSaturationLevel();
      lagFood = KynexHudMath.smooth(lagFood < 0.0F ? food : lagFood, food, 12.0F, dt);

      if (COMPACT) {
         float barY = (float)h - 37.0F;
         bar(context, center - 91.0F, barY, 42.0F, 9.0F, health / maxHealth, lagHealth / maxHealth, absorption / maxHealth, healthColor, healthText);
         if (armor > 0) {
            bar(context, center - 46.0F, barY + 1.0F, 30.0F, 7.0F, (float)armor / 20.0F, -1.0F, 0.0F, ARMOR, Integer.toString(armor));
         }

         if (target != null) {
            bar(context, center + 49.0F, barY, 42.0F, 9.0F, target.getHealth() / Math.max(1.0F, target.getMaxHealth()), -1.0F, 0.0F, TARGET, Integer.toString(Math.round(target.getHealth())));
         } else {
            foodBar(context, center + 49.0F, barY, 42.0F, 9.0F, player.hasStatusEffect(StatusEffects.HUNGER) ? HUNGER : FOOD, saturation);
         }

         if (air) {
            bar(context, center + 16.0F, barY + 1.0F, 30.0F, 7.0F, airFrac, -1.0F, 0.0F, AIR, null);
         }
      } else {
         float barY = (float)h - 37.0F;
         bar(context, center - 91.0F, barY, 77.0F, 7.0F, health / maxHealth, lagHealth / maxHealth, absorption / maxHealth, healthColor, healthText);
         if (armor > 0) {
            bar(context, center - 91.0F, barY - 7.0F, 77.0F, 5.0F, (float)armor / 20.0F, -1.0F, 0.0F, ARMOR, null);
         }

         if (target != null) {
            bar(context, center + 14.0F, barY, 77.0F, 7.0F, target.getHealth() / Math.max(1.0F, target.getMaxHealth()), -1.0F, 0.0F, TARGET, Integer.toString(Math.round(target.getHealth())));
         } else {
            foodBar(context, center + 14.0F, barY, 77.0F, 7.0F, player.hasStatusEffect(StatusEffects.HUNGER) ? HUNGER : FOOD, saturation);
         }

         if (air) {
            bar(context, center + 14.0F, barY - 7.0F, 77.0F, 5.0F, airFrac, -1.0F, 0.0F, AIR, null);
         }
      }

      // experience bar + level pill
      lagXp = KynexHudMath.smooth(lagXp < 0.0F ? player.experienceProgress : lagXp, player.experienceProgress, 12.0F, dt);
      float xpY = (float)h - 27.0F;
      int xpColor = Theme.ACCENT;
      RasterStack.pushLane(context, center - 91.0F, xpY, 182.0F, 3.0F, 1.5F, 0.72F, 0.2F, false, Theme.ACCENT, false);
      if (lagXp > 0.0F) {
         float fill = 180.0F * Math.max(0.0F, Math.min(1.0F, lagXp));
         Draw.rect(context, center - 90.0F, xpY + 0.5F, fill, 2.0F, 1.0F, xpColor);
         Draw.rect(context, center - 90.0F + fill - 2.0F, xpY - 0.5F, 4.0F, 4.0F, 2.0F, Colors.withAlpha(xpColor, 0.45F));
      }

      String level = Integer.toString(player.experienceLevel);
      float levelW = Math.max(18.0F, com.zyrix.kynex.render.Text.width(level, 6.5F) + 10.0F);
      float levelH = 9.0F;
      float levelX = center - levelW / 2.0F;
      float levelY = (float)h - 37.0F;
      RasterStack.pushLane(context, levelX, levelY, levelW, levelH, levelH / 2.0F, 0.8F, 0.6F, false, Theme.ACCENT, false);
      Draw.rect(context, levelX, levelY, levelW, levelH, levelH / 2.0F, Colors.withAlpha(xpColor, 0.28F));
      label(context, level, center, levelY + levelH / 2.0F, 6.5F);
   }

   private static LivingEntity target(MinecraftClient client) {
      Module module = ModuleRegistry.getModule(KillAura.class);
      if (module instanceof KillAura killAura && killAura.isEnabled()) {
         LivingEntity current = killAura.getCurrentTarget();
         if (current != null && current.isAlive()) {
            return current;
         }
      }

      return client.targetedEntity instanceof LivingEntity living && living != client.player ? living : null;
   }

   private static void foodBar(DrawContext context, float x, float y, float w, float h, int color, float saturation) {
      bar(context, x, y, w, h, lagFood / 20.0F, -1.0F, 0.0F, color, Integer.toString(Math.round(lagFood)));
      if (saturation > 0.0F) {
         float alpha = 0.55F + 0.3F * (float)Math.sin((double)warmFrame * 3.0);
         Draw.rect(context, x + 1.5F, y + 1.0F, (w - 3.0F) * Math.max(0.0F, Math.min(1.0F, saturation / 20.0F)), 1.0F, 0.5F, Colors.withAlpha(SATURATION, alpha));
      }
   }

   private static void bar(DrawContext context, float x, float y, float w, float h, float fraction, float lag, float absorption, int color, String text) {
      float r = h / 2.0F;
      float innerW = w - 2.0F;
      RasterStack.pushLane(context, x, y, w, h, r, 0.72F, 0.25F, false, Theme.ACCENT, false);
      float frac = Math.max(0.0F, Math.min(1.0F, fraction));
      if (lag > frac) {
         Draw.rect(context, x + 1.0F, y + 1.0F, innerW * Math.min(1.0F, lag), h - 2.0F, Math.max(0.5F, r - 1.0F), Colors.withAlpha(LAG, 0.45F));
      }

      if (frac > 0.0F) {
         float fill = Math.max(h - 2.0F, innerW * frac);
         Draw.rect(context, x + 1.0F, y + 1.0F, fill, h - 2.0F, Math.max(0.5F, r - 1.0F), color);
         Draw.rect(context, x + 1.5F, y + 1.0F, Math.max(0.0F, fill - 1.0F), (h - 2.0F) * 0.4F, Math.max(0.5F, r - 1.0F), Colors.withAlpha(0xFFFFFFFF, 0.22F));
      }

      if (absorption > 0.0F) {
         Draw.rect(context, x + 1.0F, y + h - 2.5F, innerW * Math.min(1.0F, absorption), 1.5F, 0.75F, ABSORPTION);
      }

      if (text != null && h >= 7.0F) {
         float size = h >= 9.0F ? 6.0F : 5.5F;
         label(context, text, x + w - 3.0F - com.zyrix.kynex.render.Text.width(text, size) + com.zyrix.kynex.render.Text.width(text, size) * 0.5F, y + h / 2.0F, size);
      }
   }

   private static void label(DrawContext context, String text, float centerX, float centerY, float size) {
      KynexHudMath.textCenter(context, text, centerX + 0.5F, centerY + 0.5F, size, Colors.withAlpha(0xFF000000, 0.55F));
      KynexHudMath.textCenter(context, text, centerX, centerY, size, 0xFFFFFFFF);
   }
}
