package com.zyrix.kynex.hud;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.categories.combat.KillAura;
import com.zyrix.client.inventory.DrawMatricesUtils;
import com.zyrix.client.render.VertexConsumerUtilsVector;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/**
 * Kynex TargetHUD port (dev.koifih.client.module.impl.hud.TargetHUD, 3.3.6):
 * a 128x38 r7 card anchored above every active combat target's head
 * (KillAura target + crosshair target). Skin face or initial letter, 83px
 * health bar with damage trail and gloss, gold absorption bar, hurt flash
 * tint, 50ms follow smoothing and far-to-near depth ordering.
 */
public final class KynexTargetHud {
   private static final float W = 134.0F;
   private static final float H = 38.0F;
   private static final float R = 7.0F;
   private static final float PAD = 6.0F;
   private static final float HEAD = 26.0F;
   private static final float HEAD_R = 7.0F;
   /** 8px right padding so the health number never touches the card edge. */
   private static final float RIGHT_EDGE = W - 8.0F;
   private static final float BAR_W = RIGHT_EDGE - 39.0F;
   private static final float BAR_H = 4.0F;
   private static final float ABS_H = 2.0F;
   private static final float TEXT_X = 39.0F;
   private static final float NAME_Y = 11.5F;
   private static final float BAR_Y = 20.5F;
   private static final float ABS_Y = 28.0F;
   private static final float NAME_SIZE = 8.0F;
   private static final float NUM_SIZE = 7.0F;
   private static final float FOLLOW_MS = 50.0F;
   private static final int GOLD = 0xFFFACC15;
   private static final int CRIMSON = 0xFFF87171;
   private static final int HURT_TINT = 0xFFFF7A7A;

   private static final class Card {
      float appear;
      float lagHealth = 1.0F;
      float sx = Float.NaN;
      float sy = Float.NaN;
      double depth;
      LivingEntity target;
   }

   private static final Map<Integer, Card> CARDS = new HashMap<>();
   private static final Map<EntityType<?>, ItemStack> EGG_CACHE = new HashMap<>();
   private static long lastFrameNano;

   private KynexTargetHud() {
   }

   public static void render(DrawContext context, MinecraftClient client, float tickDelta) {
      if (client.currentScreen != null && !(client.currentScreen instanceof ChatScreen) && !(client.currentScreen instanceof com.zyrix.kynex.ui.clickgui.ClickGui)) {
         return;
      }

      List<LivingEntity> targets = new ArrayList<>(3);
      Module module = ModuleRegistry.getModule(KillAura.class);
      if (module instanceof KillAura killAura && killAura.isEnabled()) {
         add(targets, killAura.getCurrentTarget());
      }

      if (client.targetedEntity instanceof LivingEntity crosshair && !(crosshair instanceof ArmorStandEntity)) {
         add(targets, crosshair);
      }

      if (targets.isEmpty()) {
         CARDS.clear();
         return;
      }

      long nowNano = System.nanoTime();
      float dt = lastFrameNano == 0L ? 0.05F : Math.min(0.1F, (float)(nowNano - lastFrameNano) / 1.0E9F);
      lastFrameNano = nowNano;
      CARDS.keySet().removeIf(id -> targets.stream().noneMatch(t -> t.getId() == id));
      float scale = UiScale.current().factor();
      int width = client.getWindow().getScaledWidth();
      int height = client.getWindow().getScaledHeight();
      List<Card> visible = new ArrayList<>(targets.size());
      for (LivingEntity target : targets) {
         Card card = CARDS.computeIfAbsent(target.getId(), id -> new Card());
         card.target = target;
         float max = Math.max(1.0F, target.getMaxHealth());
         float fraction = Math.max(0.0F, Math.min(1.0F, target.getHealth() / max));
         card.lagHealth = KynexHudMath.smooth(card.lagHealth, fraction, 10.0F, dt);
         card.appear = Math.min(1.0F, card.appear + dt * 6.0F);
         Vec3d pos = target.getLerpedPos(tickDelta);
         Vec3d screen = VertexConsumerUtilsVector.getWindowFramebuffer(new Vec3d(pos.x, pos.y + (double)target.getHeight() * 0.75, pos.z));
         if (screen == null || screen.z < -1.0 || screen.z > 1.0) {
            continue;
         }
         float cx = (float)screen.x;
         float cy = (float)screen.y - H * scale / 2.0F;
         if (cx > (float)width || cx + W * scale < 0.0F || cy > (float)height || cy + H * scale < 0.0F) {
            continue;
         }
         float follow = 1.0F - (float)Math.exp(-dt * 1000.0F / FOLLOW_MS);
         card.sx = Float.isNaN(card.sx) ? cx : card.sx + (cx - card.sx) * follow;
         card.sy = Float.isNaN(card.sy) ? cy : card.sy + (cy - card.sy) * follow;
         card.depth = client.player == null ? 0.0 : client.player.squaredDistanceTo(pos);
         visible.add(card);
      }

      // Kynex sorts cards far-to-near so the closest target is drawn on top.
      visible.sort(Comparator.comparingDouble((Card c) -> c.depth).reversed());
      for (Card card : visible) {
         drawCard(context, card.target, card, card.sx, card.sy, scale);
      }
   }

   private static void add(List<LivingEntity> targets, LivingEntity target) {
      if (target != null && target.isAlive() && MinecraftClient.getInstance().player != target && !targets.contains(target)) {
         targets.add(target);
      }
   }

   private static void drawCard(DrawContext context, LivingEntity target, Card card, float x, float y, float s) {
      float appear = KynexHudMath.easeOutBack(card.appear);
      float cy = y + (1.0F - appear) * 4.0F * s;
      float hurt = target.hurtTime > 0 ? Math.max(0.0F, Math.min(1.0F, (float)target.hurtTime / (float)Math.max(1, target.maxHurtTime))) : 0.0F;
      int tint = KynexHudMath.lerpColor(Theme.ACCENT, CRIMSON, hurt) & 0xFFFFFF;
      Opacity.with(appear, () -> {
         RasterStack.pushLane(context, x, cy, W * s, H * s, R * s, 0.88F, 0.3F + 0.4F * hurt, false, tint, false);
         float headX = x + PAD * s;
         float headY = cy + PAD * s;
         Identifier skinTexture = null;
         if (target instanceof AbstractClientPlayerEntity player) {
            SkinTextures skin = player.getSkin();
            if (skin != null && skin.body() != null) {
               skinTexture = skin.body().texturePath();
            }
         }

         ItemStack egg = skinTexture == null ? spawnEgg(target) : ItemStack.EMPTY;
         if (skinTexture != null) {
            int tintColor = KynexHudMath.lerpColor(0xFFFFFFFF, HURT_TINT, hurt * 0.8F);
            context.drawTexture(
               RenderPipelines.GUI_TEXTURED,
               skinTexture,
               Math.round(headX),
               Math.round(headY),
               8.0F,
               8.0F,
               Math.round(HEAD * s),
               Math.round(HEAD * s),
               8,
               8,
               64,
               64,
               Opacity.apply(tintColor)
            );
         } else if (!egg.isEmpty()) {
            // mob avatar: its spawn egg icon (recognisable face) inside a subtle plate
            Draw.rect(context, headX, headY, HEAD * s, HEAD * s, HEAD_R * s, Colors.withAlpha(0xFFFFFFFF, 0.10F));
            Draw.bordered(context, headX, headY, HEAD * s, HEAD * s, HEAD_R * s, 0x00000000, Colors.withAlpha(Theme.TEXT, 0.14F));
            float eggScale = HEAD * s / 16.0F;
            context.getMatrices().pushMatrix();
            try {
               context.getMatrices().translate(headX, headY);
               context.getMatrices().scale(eggScale, eggScale);
               DrawMatricesUtils.renderMatricesMatrix(context, egg, 0, 0, 16);
            } finally {
               context.getMatrices().popMatrix();
            }
         } else {
            Draw.rect(context, headX, headY, HEAD * s, HEAD * s, HEAD_R * s, Colors.withAlpha(KynexHudMath.lerpColor(Theme.ACCENT, CRIMSON, hurt), 0.3F));
            String name = target.getName().getString();
            String initial = name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
            KynexHudMath.textCenter(context, initial, headX + HEAD * s * 0.5F, headY + HEAD * s * 0.5F, 11.0F * s, Theme.TEXT);
         }

         float health = Math.max(0.0F, target.getHealth());
         float max = Math.max(1.0F, target.getMaxHealth());
         float fraction = Math.max(0.0F, Math.min(1.0F, health / max));
         float absorption = Math.max(0.0F, target.getAbsorptionAmount());
         String healthText = String.format(Locale.ROOT, "%.1f", health);
         String absText = absorption > 0.05F ? String.format(Locale.ROOT, "%.1f", absorption) : "";
         float absW = absText.isEmpty() ? 0.0F : Text.width(absText, NUM_SIZE * s);
         float healthW = Text.width(healthText, NUM_SIZE * s);
         float rightEdge = x + RIGHT_EDGE * s;
         float numLeft = rightEdge - absW - healthW;
         KynexHudMath.textLeft(context, healthText, numLeft, cy + NAME_Y * s, NUM_SIZE * s, Colors.withAlpha(Theme.TEXT, 0.9F));
         if (!absText.isEmpty()) {
            KynexHudMath.textLeft(context, absText, rightEdge - absW, cy + NAME_Y * s, NUM_SIZE * s, GOLD);
         }

         String name = Text.fit(target.getName().getString(), Math.max(8.0F, numLeft - (x + TEXT_X * s) - 5.0F * s), NAME_SIZE * s);
         KynexHudMath.textLeft(context, name, x + TEXT_X * s, cy + NAME_Y * s, NAME_SIZE * s, Theme.TEXT);

         float barX = x + TEXT_X * s;
         float barY = cy + BAR_Y * s;
         float barW = BAR_W * s;
         float barH = BAR_H * s;
         Draw.rect(context, barX, barY, barW, barH, barH * 0.5F, Colors.withAlpha(0xFFFFFFFF, 0.12F));
         if (hurt > 0.0F) {
            Draw.rect(context, barX - 1.5F * s, barY - 1.5F * s, barW + 3.0F * s, barH + 3.0F * s, 3.5F * s, Colors.withAlpha(CRIMSON, 0.35F * hurt));
         }

         float lag = Math.max(0.0F, Math.min(1.0F, card.lagHealth));
         if (lag - fraction > 0.002F) {
            Draw.rect(context, barX, barY, Math.max(4.0F * s, barW * lag), barH, barH * 0.5F, Colors.withAlpha(0xFFFFFFFF, 0.55F));
         }

         if (fraction > 0.001F) {
            float fill = Math.max(4.0F * s, barW * fraction);
            Draw.rect(context, barX, barY, fill, barH, barH * 0.5F, barColor(fraction));
            Draw.rect(context, barX + 1.0F * s, barY + 1.0F * s, Math.max(0.0F, fill - 2.0F * s), 0.9F * s, 0.45F * s, Colors.withAlpha(0xFFFFFFFF, 0.35F));
         }

         float absY = cy + ABS_Y * s;
         float absFrac = Math.min(1.0F, absorption / max);
         Draw.rect(context, barX, absY, barW, ABS_H * s, ABS_H * s * 0.5F, Colors.withAlpha(0xFFFFFFFF, 0.08F));
         if (absFrac > 0.0F) {
            Draw.rect(context, barX, absY, Math.max(2.0F * s, barW * absFrac), ABS_H * s, ABS_H * s * 0.5F, GOLD);
         }
      });
   }

   private static ItemStack spawnEgg(LivingEntity target) {
      return EGG_CACHE.computeIfAbsent(target.getType(), type -> {
         SpawnEggItem egg = SpawnEggItem.forEntity(type);
         return egg == null ? ItemStack.EMPTY : new ItemStack(egg);
      });
   }

   static int barColor(float fraction) {
      if (fraction < 0.25F) {
         return CRIMSON;
      } else {
         return fraction >= 0.5F ? Colors.lerp(0xFFF5A623, 0xFF34D399, (fraction - 0.5F) / 0.5F) : Colors.lerp(CRIMSON, 0xFFF5A623, (fraction - 0.25F) / 0.25F);
      }
   }
}
