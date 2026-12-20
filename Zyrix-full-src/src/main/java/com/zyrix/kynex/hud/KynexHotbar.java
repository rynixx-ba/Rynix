package com.zyrix.kynex.hud;

import com.zyrix.client.inventory.DrawMatricesUtils;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;

/**
 * Kynex CustomHotbar port (dev.koifih.client.module.impl.hud.CustomHotbar):
 * the 182x22 frosted-glass dock with an interpolated slot selection, optional
 * slot separators and the offhand dock. The vanilla hotbar pass is cancelled
 * by HotbarDockMixin (ShowHUD.isSpectatorHidden seam), so the items are drawn
 * here on top of the glass.
 */
public final class KynexHotbar {
   private static final boolean SLOT_DIVIDERS = false;
   private static final boolean SELECTOR_GLOW = true;
   private static float nextRing = -1.0F;
   private static long baseHalo;

   private KynexHotbar() {
   }

   public static void render(DrawContext context, MinecraftClient client) {
      if (client.player == null) {
         return;
      }

      float s = UiScale.current().factor();
      int width = client.getWindow().getScaledWidth();
      int height = client.getWindow().getScaledHeight();
      float x = (float)width / 2.0F - 91.0F * s;
      float y = (float)height - 22.0F * s;
      float radius = 9.0F * s;
      RasterStack.pushLane(context, x, y, 182.0F * s, 22.0F * s, radius, 0.55F, 0.25F, false, Theme.ACCENT, false);
      if (SLOT_DIVIDERS) {
         for (int i = 1; i < 9; i++) {
            Draw.rect(context, x + (1.0F + (float)i * 20.0F) * s, y + 5.0F * s, 0.5F * s, 12.0F * s, 0.0F, Colors.withAlpha(Theme.TEXT, 0.08F));
         }
      }

      PlayerInventory inventory = client.player.getInventory();
      int selected = inventory.getSelectedSlot();
      long now = System.nanoTime();
      float dt = baseHalo == 0L ? 0.0F : Math.min(0.1F, (float)(now - baseHalo) / 1.0E9F);
      baseHalo = now;
      if (nextRing < 0.0F) {
         nextRing = (float)selected;
      } else {
         nextRing = KynexHudMath.smooth(nextRing, (float)selected, 18.0F, dt);
         if (Math.abs((float)selected - nextRing) < 0.002F) {
            nextRing = (float)selected;
         }
      }

      float selX = x + 1.0F * s + nextRing * 20.0F * s;
      float selR = Math.max(3.0F * s, radius - 2.0F * s);
      RasterStack.pushLane(context, selX, y + 1.0F * s, 20.0F * s, 20.0F * s, selR, 0.6F, SELECTOR_GLOW ? 1.0F : 0.35F, true, Theme.ACCENT, false);
      Draw.rect(context, selX, y + 1.0F * s, 20.0F * s, 20.0F * s, selR, Colors.withAlpha(Theme.ACCENT, SELECTOR_GLOW ? 0.22F : 0.12F));

      for (int i = 0; i < 9; i++) {
         ItemStack stack = inventory.getStack(i);
         if (!stack.isEmpty()) {
            DrawMatricesUtils.renderMatricesMatrix(context, stack, Math.round(x + (3.0F + (float)i * 20.0F) * s), Math.round(y + 3.0F * s), Math.round(16.0F * s));
            if (stack.getCount() > 1) {
               String count = Integer.toString(stack.getCount());
               KynexHudMath.textRight(context, count, x + ((float)i + 1.0F) * 20.0F * s + 1.0F * s - 2.0F * s, y + 14.0F * s, 7.0F * s, Theme.TEXT);
            }
         }
      }

      if (!client.player.getOffHandStack().isEmpty()) {
         boolean left = client.player.getMainArm().getOpposite() == Arm.LEFT;
         float offX = left ? (float)width / 2.0F - 120.0F * s : (float)width / 2.0F + 98.0F * s;
         RasterStack.pushLane(context, offX, y, 22.0F * s, 22.0F * s, radius, 0.55F, 0.25F, false, Theme.ACCENT, false);
         DrawMatricesUtils.renderMatricesMatrix(context, client.player.getOffHandStack(), Math.round(offX + 3.0F * s), Math.round(y + 3.0F * s), Math.round(16.0F * s));
      }
   }
}
