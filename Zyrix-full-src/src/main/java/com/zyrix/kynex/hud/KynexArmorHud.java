package com.zyrix.kynex.hud;

import com.zyrix.client.inventory.DrawMatricesUtils;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Kynex ArmorHUD port (dev.koifih.client.module.impl.hud.ArmorHUD, 3.3.6):
 * the bottom-right glass card with one 16px item icon per armour piece, a
 * durability bar, the percentage label, the low-durability warning pulse and
 * the total totem count. Defaults: Horizontal, Percent, Scale 1.0,
 * Background = true, Totem Count = true, Low Durability Warning = true.
 */
public final class KynexArmorHud {
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final boolean VERTICAL = false;
   private static final int DISPLAY_MODE = 0; // 0 = Percent, 1 = Exact, 2 = Bar Only
   private static final boolean SHOW_HELD_ITEMS = false;
   private static final boolean LOW_DURABILITY_WARNING = true;
   private static final float SCALE_SETTING = 1.0F;
   private static final boolean BACKGROUND = true;
   private static final boolean TOTEM_COUNT = true;
   private static final int EMERALD = 0xFF34D399;
   private static final int AMBER = 0xFFF5A623;
   private static final int CRIMSON = 0xFFF87171;
   private static float lastTop = -1.0F;

   private KynexArmorHud() {
   }

   /** Top Y of the last rendered armour card (screen px), or -1 when hidden. */
   public static float lastTop() {
      return lastTop;
   }

   public static void render(DrawContext context, MinecraftClient client, int width, int height) {
      if (client.player == null) {
         return;
      }

      List<ItemStack> stacks = new ArrayList<>();
      for (EquipmentSlot slot : ARMOR_SLOTS) {
         ItemStack stack = client.player.getEquippedStack(slot);
         if (!stack.isEmpty()) {
            stacks.add(stack);
         }
      }

      ItemStack totemStack = ItemStack.EMPTY;
      int totems = 0;
      if (TOTEM_COUNT) {
         PlayerInventory inventory = client.player.getInventory();
         for (ItemStack stack : inventory.getMainStacks()) {
            if (stack.isOf(Items.TOTEM_OF_UNDYING)) {
               totemStack = stack;
               totems += stack.getCount();
            }
         }
         ItemStack offhand = client.player.getOffHandStack();
         if (offhand.isOf(Items.TOTEM_OF_UNDYING)) {
            totemStack = offhand;
            totems += offhand.getCount();
         }
      }

      if (SHOW_HELD_ITEMS) {
         for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            ItemStack stack = client.player.getEquippedStack(slot);
            if (!stack.isEmpty() && (!TOTEM_COUNT || !stack.isOf(Items.TOTEM_OF_UNDYING))) {
               stacks.add(stack);
            }
         }
      }

      if (totems > 0) {
         stacks.add(totemStack);
      }

      KynexHudState.setHudElement("armor", !stacks.isEmpty());
      if (stacks.isEmpty()) {
         lastTop = -1.0F;
         return;
      }

      float s = UiScale.current().factor() * SCALE_SETTING;
      float pad = 4.0F * s;
      float item = 16.0F * s;
      float labelSize = 6.0F * s;
      float gap = 4.0F * s;
      boolean barOnly = DISPLAY_MODE == 2;
      float cellW = VERTICAL ? item + 4.0F * s + (barOnly ? 18.0F * s : Math.max(18.0F * s, Text.width("100%", labelSize) + 2.0F * s)) : Math.max(item, 20.0F * s);
      if (!VERTICAL && DISPLAY_MODE == 1) {
         for (ItemStack stack : stacks) {
            cellW = Math.max(cellW, Text.width(label(stack, 1), labelSize) + 2.0F * s);
         }
      }
      if (VERTICAL && DISPLAY_MODE == 1) {
         for (ItemStack stack : stacks) {
            cellW = Math.max(cellW, item + 4.0F * s + Text.width(label(stack, 1), labelSize) + 2.0F * s);
         }
      }

      float cellH = VERTICAL ? item + 2.0F * s : item + (barOnly ? 4.0F : 11.0F) * s;
      int n = stacks.size();
      float cardW = VERTICAL ? cellW + 2.0F * pad : n * cellW + (n - 1) * gap + 2.0F * pad;
      float cardH = VERTICAL ? n * cellH + (n - 1) * gap + 2.0F * pad : cellH + 2.0F * pad;
      float x = (float)width - 4.0F * s - cardW;
      // Kynex anchors ArmorHUD at END/END 4,40 and Performance at 6,30; Zyrix
      // always shows both, so lift the armour card just above Performance.
      float perfTop = (float)height - 30.0F * s - 64.0F * s;
      float y = Math.min((float)height - 40.0F * s - cardH, perfTop - 4.0F * s - cardH);
      lastTop = y;
      if (BACKGROUND) {
         RasterStack.pushLane(context, x, y, cardW, cardH, 8.0F * s, 0.80F, 0.30F, false, Theme.ACCENT, false);
      }

      float pulse = 0.75F + 0.25F * (float)Math.sin(System.nanoTime() / 1.0E9 * 5.0);
      for (int i = 0; i < n; i++) {
         ItemStack stack = stacks.get(i);
         float cx = VERTICAL ? x + pad : x + pad + i * (cellW + gap);
         float cy = VERTICAL ? y + pad + i * (cellH + gap) : y + pad;
         float fraction = fraction(stack);
         boolean warning = LOW_DURABILITY_WARNING && fraction >= 0.0F && fraction < 0.2F;
         if (BACKGROUND && i > 0) {
            if (VERTICAL) {
               Draw.rect(context, cx, cy - gap * 0.5F, cellW, 0.6F * s, 0.0F, 0x1FFFFFFF);
            } else {
               Draw.rect(context, cx - gap * 0.5F, cy, 0.6F * s, cellH, 0.0F, 0x1FFFFFFF);
            }
         }
         if (warning) {
            Draw.rect(context, cx - 1.5F * s, cy - 1.5F * s, cellW + 3.0F * s, cellH + 3.0F * s, 4.0F * s, Colors.withAlpha(CRIMSON, 0.22F * pulse));
         }

         float iconX = VERTICAL ? cx : cx + (cellW - item) / 2.0F;
         // subtle slot plate behind the icon so dark items (netherite) never
         // sink into the glass background
         float slotX = iconX - 2.0F * s;
         float slotY = cy - 2.0F * s;
         float slot = item + 4.0F * s;
         Draw.rect(context, slotX, slotY, slot, slot, 5.0F * s, Colors.withAlpha(Theme.TEXT, 0.10F));
         Draw.bordered(context, slotX, slotY, slot, slot, 5.0F * s, 0x00000000, Colors.withAlpha(Theme.TEXT, 0.14F));
         DrawMatricesUtils.renderMatricesMatrix(context, stack, Math.round(iconX), Math.round(cy), Math.round(item));
         if (fraction < 0.0F) {
            if (stack == totemStack || stack.getCount() > 1) {
               String count = stack == totemStack ? Integer.toString(totems) : Integer.toString(stack.getCount());
               float labelW = Text.width(count, labelSize);
               float tx = VERTICAL ? cx + item + 4.0F * s : cx + (cellW - labelW) / 2.0F;
               float ty = VERTICAL ? cy + cellH / 2.0F : cy + item + 4.5F * s;
               KynexHudMath.textLeft(context, count, tx, ty, labelSize, stack == totemStack ? 0xFFFFD483 : Theme.TEXT);
            }
         } else {
            int color = barColor(fraction);
            float barX = VERTICAL ? cx + item + 4.0F * s : cx + 1.0F * s;
            float barW = VERTICAL ? cellW - item - 4.0F * s : cellW - 2.0F * s;
            float barY = VERTICAL ? cy + cellH - 3.5F * s : cy + cellH - 1.5F * s;
            float barH = Math.max(1.0F, 1.5F * s);
            Draw.rect(context, barX, barY, barW, barH, barH / 2.0F, Colors.withAlpha(0xFFFFFFFF, 0.14F));
            Draw.rect(context, barX, barY, Math.max(barH, barW * fraction), barH, barH / 2.0F, color);
            if (!barOnly) {
               String text = label(stack, DISPLAY_MODE);
               float labelW = Text.width(text, labelSize);
               int textColor = warning ? Colors.withAlpha(CRIMSON, pulse) : Colors.withAlpha(Theme.TEXT, 0.85F);
               float tx = VERTICAL ? barX : cx + (cellW - labelW) / 2.0F;
               float ty = VERTICAL ? cy + (cellH - 3.5F * s) / 2.0F : cy + item + 4.5F * s;
               KynexHudMath.textLeft(context, text, tx, ty, labelSize, textColor);
            }
         }
      }
   }

   static float fraction(ItemStack stack) {
      return stack.isDamageable() && stack.getMaxDamage() > 0 ? Math.clamp(1.0F - (float)stack.getDamage() / (float)stack.getMaxDamage(), 0.0F, 1.0F) : -1.0F;
   }

   static String label(ItemStack stack, int mode) {
      return mode == 1 ? Integer.toString(stack.getMaxDamage() - stack.getDamage()) : Math.round(fraction(stack) * 100.0F) + "";
   }

   static int barColor(float fraction) {
      if (fraction < 0.25F) {
         return CRIMSON;
      }
      return fraction >= 0.5F ? Colors.lerp(AMBER, EMERALD, (fraction - 0.5F) / 0.5F) : Colors.lerp(CRIMSON, AMBER, (fraction - 0.25F) / 0.25F);
   }
}
