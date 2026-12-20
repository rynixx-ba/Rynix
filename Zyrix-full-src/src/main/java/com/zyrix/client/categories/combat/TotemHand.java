package com.zyrix.client.categories.combat;

import ai.auth.Module;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.IntegerSetting;
import com.zyrix.client.inventory.InventorySelectedUtils;
import com.zyrix.client.utils.AutoVanish;
import com.zyrix.client.utils.ExplosionDamage;
import com.zyrix.client.utils.IconsPngType;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;

/**
 * Puts a totem in the main hand when it pops, when the inventory opens, or when explosion
 * damage is predicted. Ported from Echo's TotemHand.
 *
 * Not ported: Echo's hotbar slot lock while protecting (needs a selected-slot hook Zyrix does
 * not expose). Damage prediction ignores difficulty scaling and, for crystals, block cover
 * (worst case, same as Echo).
 */
public class TotemHand extends Module {
   private static final double CRYSTAL_RANGE = 12.0;
   private static final int ANCHOR_RANGE = 10;
   private static final int ANCHOR_SCAN_INTERVAL_TICKS = 3;
   private static final int EVENT_POP = 35;

   private final BooleanSetting onPop = new BooleanSetting("On Pop", "Select a hotbar totem when your totem pops", true);
   private final BooleanSetting predictive = new BooleanSetting("Predictive", "Select a hotbar totem when a nearby explosion would hurt you enough", true);
   private final BooleanSetting crystals = new BooleanSetting("Crystals", "Predict end crystal damage within 12 blocks", true);
   private final BooleanSetting anchors = new BooleanSetting("Anchors", "Predict charged respawn anchor damage within 10 blocks", true);
   private final BooleanSetting killable = new BooleanSetting("Killable", "Only react when the predicted damage is at least your health plus absorption", false);
   private final IntegerSetting minDamage = new IntegerSetting("Min Damage", "Predicted damage (half-hearts) that triggers the swap when Killable is off. Default is uncalibrated.", 12, 1, 40);
   private final BooleanSetting swapBackOnSafe = new BooleanSetting("Swap Back On Safe", "Return to the previous slot once no dangerous explosion is predicted", true);
   private final BooleanSetting onInventoryOpen = new BooleanSetting("On Inventory Open", "Select a hotbar totem when you open the inventory", false);
   private final BooleanSetting swapBackOnClose = new BooleanSetting("Swap Back On Close", "Return to the previous slot when the inventory closes", true);
   private final IntegerSetting inventoryChance = new IntegerSetting("Inventory Chance", "Chance (percent) that opening the inventory selects a totem", 100, 0, 100);

   private volatile EntityStatusS2CPacket pendingStatus;
   private boolean inventoryWasOpen;
   private int slotBeforeInventory = -1;
   private int inventoryTotemSlot = -1;
   private int slotBeforePrediction = -1;
   private int predictionTotemSlot = -1;
   private boolean protecting;
   private int anchorScanTick;
   private boolean anchorThreat;

   public TotemHand() {
      super("Totem Hand", IconsPngType.COMBAT);
      this.addSettings(new ConfigSetting[]{
         this.onPop, this.predictive, this.crystals, this.anchors, this.killable, this.minDamage,
         this.swapBackOnSafe, this.onInventoryOpen, this.swapBackOnClose, this.inventoryChance
      });
   }

   @Override
   protected void onEnable() {
      this.resetState();
   }

   @Override
   protected void onDisable() {
      this.resetState();
   }

   public boolean isExplosionThreatPresent() {
      if (!this.isEnabled() || mc.player == null || mc.world == null || !this.predictive.isEnabled()) {
         return false;
      }
      return !mc.player.isCreative() && !mc.player.isSpectator() && this.hasDangerousExplosion();
   }

   public boolean isProtectingMainHand() {
      return this.isEnabled() && this.protecting;
   }

   @Override
   protected void onPacketReceive(AutoVanish event) {
      // Network thread: only remember the packet, resolve the entity on the client tick.
      if (this.onPop.isEnabled() && event.packet instanceof EntityStatusS2CPacket status && status.getStatus() == EVENT_POP) {
         this.pendingStatus = status;
      }
   }

   @Override
   protected void onReset() {
      if (mc.player == null || mc.world == null || mc.interactionManager == null) {
         this.resetState();
         return;
      }
      if (mc.player.isDead() || com.zyrix.client.categories.combat.AutoInventoryTotem.isHandSwapSlotActive()) {
         return;
      }
      this.handlePop();
      this.handleInventory();
      this.handlePrediction();
   }

   // ---- on pop -----------------------------------------------------------------------------

   private void handlePop() {
      EntityStatusS2CPacket status = this.pendingStatus;
      this.pendingStatus = null;
      if (status == null || !this.onPop.isEnabled()) {
         return;
      }
      Entity entity = status.getEntity(mc.world);
      if (entity != mc.player) {
         return;
      }
      int slot = this.findTotemSlot();
      if (slot != -1) {
         InventorySelectedUtils.handleSelectedSlot(slot);
      }
   }

   // ---- inventory open ---------------------------------------------------------------------

   private void handleInventory() {
      boolean open = mc.currentScreen instanceof InventoryScreen;
      if (open == this.inventoryWasOpen) {
         return;
      }
      this.inventoryWasOpen = open;

      if (!open) {
         int previous = this.slotBeforeInventory;
         int totem = this.inventoryTotemSlot;
         this.slotBeforeInventory = -1;
         this.inventoryTotemSlot = -1;
         if (this.swapBackOnClose.isEnabled() && previous >= 0 && previous <= 8
            && mc.player.getInventory().getSelectedSlot() == totem) {
            InventorySelectedUtils.handleSelectedSlot(previous);
         }
         return;
      }

      this.slotBeforeInventory = -1;
      this.inventoryTotemSlot = -1;
      if (!this.onInventoryOpen.isEnabled()) {
         return;
      }
      if (ThreadLocalRandom.current().nextDouble() * 100.0 >= this.inventoryChance.getValue()) {
         return;
      }
      int slot = this.findTotemSlot();
      if (slot == -1) {
         return;
      }
      int current = mc.player.getInventory().getSelectedSlot();
      if (this.swapBackOnClose.isEnabled() && slot != current) {
         this.slotBeforeInventory = current;
         this.inventoryTotemSlot = slot;
      }
      InventorySelectedUtils.handleSelectedSlot(slot);
   }

   // ---- explosion prediction ---------------------------------------------------------------

   private void handlePrediction() {
      boolean danger = this.predictive.isEnabled()
         && !mc.player.isCreative()
         && !mc.player.isSpectator()
         && this.hasDangerousExplosion();

      if (!danger) {
         if (this.protecting && this.swapBackOnSafe.isEnabled() && this.slotBeforePrediction >= 0
            && mc.player.getInventory().getSelectedSlot() == this.predictionTotemSlot) {
            InventorySelectedUtils.handleSelectedSlot(this.slotBeforePrediction);
         }
         this.clearPrediction();
         return;
      }

      boolean holdingTotem = mc.player.getMainHandStack().isOf(Items.TOTEM_OF_UNDYING);
      if (!holdingTotem) {
         int slot = this.findTotemSlot();
         if (slot != -1) {
            if (this.slotBeforePrediction == -1) {
               this.slotBeforePrediction = mc.player.getInventory().getSelectedSlot();
            }
            this.predictionTotemSlot = slot;
            InventorySelectedUtils.handleSelectedSlot(slot);
         }
         this.protecting = slot != -1;
      } else {
         this.protecting = true;
      }
   }

   private boolean hasDangerousExplosion() {
      float threshold = this.killable.isEnabled()
         ? mc.player.getHealth() + mc.player.getAbsorptionAmount()
         : this.minDamage.getValue();

      if (this.crystals.isEnabled()) {
         for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof EndCrystalEntity)) {
               continue;
            }
            if (mc.player.squaredDistanceTo(entity) > CRYSTAL_RANGE * CRYSTAL_RANGE) {
               continue;
            }
            if (ExplosionDamage.crystalDamage(mc.player, entity.getEntityPos()) >= threshold) {
               return true;
            }
         }
      }

      if (this.anchors.isEnabled()) {
         if (this.anchorScanTick++ % ANCHOR_SCAN_INTERVAL_TICKS == 0) {
            this.anchorThreat = this.scanAnchors(threshold);
         }
         return this.anchorThreat;
      }
      this.anchorThreat = false;
      return false;
   }

   private boolean scanAnchors(float threshold) {
      BlockPos center = mc.player.getBlockPos();
      for (BlockPos pos : BlockPos.iterate(
         center.add(-ANCHOR_RANGE, -ANCHOR_RANGE, -ANCHOR_RANGE),
         center.add(ANCHOR_RANGE, ANCHOR_RANGE, ANCHOR_RANGE))) {
         if (!mc.world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) {
            continue;
         }
         if (mc.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES) == 0) {
            continue;
         }
         // The anchor only explodes where it does not work as a spawn point.
         if (mc.world.getEnvironmentAttributes().getAttributeValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS_GAMEPLAY, pos)) {
            continue;
         }
         if (ExplosionDamage.anchorDamage(mc.player, pos.toImmutable(), null) >= threshold) {
            return true;
         }
      }
      return false;
   }

   // ---- helpers ----------------------------------------------------------------------------

   private int findTotemSlot() {
      for (int slot = 0; slot < 9; slot++) {
         if (mc.player.getInventory().getStack(slot).isOf(Items.TOTEM_OF_UNDYING)) {
            return slot;
         }
      }
      return -1;
   }

   private void clearPrediction() {
      this.protecting = false;
      this.slotBeforePrediction = -1;
      this.predictionTotemSlot = -1;
   }

   private void resetState() {
      this.pendingStatus = null;
      this.inventoryWasOpen = false;
      this.slotBeforeInventory = -1;
      this.inventoryTotemSlot = -1;
      this.anchorScanTick = 0;
      this.anchorThreat = false;
      this.clearPrediction();
   }
}
