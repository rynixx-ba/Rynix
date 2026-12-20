package com.zyrix.client.categories.combat;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.config.IntegerSetting;
import com.zyrix.client.inventory.InventorySelectedUtils;
import com.zyrix.client.inventory.InventoryStackUtilsHandle;
import com.zyrix.client.utils.AutoVanish;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.InventoryPlayer;
import com.zyrix.client.utils.RecentDelayRandomizer;
import java.util.Random;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket.Action;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.s2c.play.InventoryS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class AutoTotem extends Module {
   private static final int OFFHAND_SLOT = 40;
   private static final long RESPAWN_BLOCK_MS = 1500L;
   private static final long FULL_SYNC_BLOCK_MS = 250L;
   private static final long HAND_SWAP_CONFIRM_MS = 600L;
   private static final long CLICK_CONFIRM_MS = 400L;
   private static final long BLAST_SPAM_WINDOW_MS = 600L;
   private static final int MAX_INTERACT_WAIT_TICKS = 2;
   private static final String RESTORE_PREVIOUS = "Previous";
   private static final String RESTORE_SHIELD = "Shield";

   private final Random random = new Random();
   private final RecentDelayRandomizer reactionHistory = new RecentDelayRandomizer(this.random);

   private final BooleanSetting humanize;
   private final IntegerSetting minReaction;
   private final IntegerSetting maxReaction;
   private final BooleanSetting panicReEquip;
   private final BooleanSetting offHandViaHandSwap;
   private final BooleanSetting closeAfterClick;
   private final BooleanSetting keepReserveTotem;
   private final IntegerSetting reserveSlot;
   private final IntegerSetting clickStillTicks;
   private final BooleanSetting healthSwap;
   private final IntegerSetting equipBelow;
   private final IntegerSetting restoreAbove;
   private final EnumSetting restoreItem;

   private int tickCount;
   private boolean offhandHadTotem;
   private boolean reequipPending;
   private boolean popCounted;
   private boolean preferClick;
   private int popStartTick;
   private int reequipAtTick;
   private long lastPopMs;
   private float lastTotalHealth;
   private int lastInteractAge = Integer.MIN_VALUE;
   private Item replacedOffhandItem;
   private Item wantedItem = Items.TOTEM_OF_UNDYING;

   private int handSwapStage;
   private int originalSelectedSlot = -1;
   private int handSwapTotemSlot = -1;
   private long swapSentMs;

   private volatile boolean clickInFlight;
   private long clickSentMs;
   private long nextRestockMs;

   private volatile long lastRespawnMs = -1L;
   private volatile long lastFullSyncMs = -1L;

   private int stillTicks;
   private boolean haveLastPos;
   private double lastX;
   private double lastY;
   private double lastZ;

   public AutoTotem() {
      super("Auto Totem", IconsPngType.COMBAT);
      this.humanize = new BooleanSetting(
         "Humanize",
         "Wait a randomized human-like delay after a pop before re-equipping the off-hand. Consecutive delays are kept two 50 ms buckets apart and rotated, so timing statistics (average, standard deviation, low outliers) stay human. Off = re-equip on the same tick the pop is seen.",
         true
      );
      this.minReaction = new IntegerSetting(
         "Min Reaction",
         "Fastest re-equip delay in ms. Acts on whole ticks (50 ms), rounded UP: 45 = the very next tick.",
         45,
         20,
         500
      );
      this.maxReaction = new IntegerSetting(
         "Max Reaction",
         "Slowest re-equip delay in ms for an isolated pop. Min..Max is the set of 50 ms buckets a reaction can land in; at least 4 buckets are always used (Max below Min + 150 is widened).",
         300,
         60,
         900
      );
      this.panicReEquip = new BooleanSetting(
         "Panic Re-equip",
         "SURVIVAL override: if you take another hit (1+ health lost) while the off-hand is still empty, or a totem pops less than 0.6 s after the previous pop, skip the remaining humanized wait.",
         true
      );
      this.offHandViaHandSwap = new BooleanSetting(
         "Off-hand Via Hand Swap",
         "Refill the off-hand like pressing F: select the hotbar totem, send the vanilla hand-swap, switch back next tick. Needs a totem in the hotbar and no screen open; otherwise an inventory click is used.",
         true
      );
      this.closeAfterClick = new BooleanSetting(
         "Close After Click",
         "Send a bare inventory-close packet after each click made in the player inventory with no screen open, like a player closing the inventory.",
         true
      );
      this.keepReserveTotem = new BooleanSetting(
         "Reserve Slot",
         "Keep a spare totem in the hotbar (the hand-swap source). Restocked from storage with a click, only while you stand still and the off-hand is full.",
         true
      );
      this.reserveSlot = new IntegerSetting(
         "Totem Slot",
         "Preferred reserve hotbar slot (1-9).",
         9,
         1,
         9
      );
      this.clickStillTicks = new IntegerSetting(
         "Click Still Ticks",
         "Inventory clicks (fallback and restock) wait until your position was unchanged for this many ticks. 4 is the value used by Auto Inventory Totem's Move Bypass description; not calibrated for any server. 0 = never wait. A follow-up hit overrides the wait for the off-hand click.",
         4,
         0,
         10
      );
      this.healthSwap = new BooleanSetting(
         "Health Swap",
         "Hold a totem in the off-hand only while your health is low, and put the previous off-hand item (or a shield) back once you heal. Off = always keep a totem in the off-hand.",
         false
      );
      this.equipBelow = new IntegerSetting(
         "Equip Below",
         "Swap a totem into the off-hand at or below this health (half-hearts, absorption not counted). Default is uncalibrated.",
         8,
         1,
         20
      );
      this.restoreAbove = new IntegerSetting(
         "Restore Above",
         "Put the restore item back once health is above this (half-hearts). Between the two values the off-hand is left alone. Default is uncalibrated.",
         14,
         1,
         20
      );
      this.restoreItem = new EnumSetting(
         "Restore Item",
         "Previous = whatever the totem replaced, Shield = always put a shield back",
         RESTORE_PREVIOUS,
         RESTORE_PREVIOUS,
         RESTORE_SHIELD
      );
      this.addSettings(
         new ConfigSetting[]{
            this.humanize,
            this.minReaction,
            this.maxReaction,
            this.panicReEquip,
            this.offHandViaHandSwap,
            this.closeAfterClick,
            this.keepReserveTotem,
            this.reserveSlot,
            this.clickStillTicks,
            this.healthSwap,
            this.equipBelow,
            this.restoreAbove,
            this.restoreItem
         }
      );
   }

   @Override
   public void onEnable() {
      this.resetState();
   }

   @Override
   public void onDisable() {
      this.abortHandSwap();
      this.resetState();
      InventoryStackUtilsHandle.handle(this);
   }

   @Override
   public void onReset() {
      this.tickCount++;
      if (mc.player == null || mc.interactionManager == null || mc.getNetworkHandler() == null || this.isOtherTotemModuleActive()) {
         return;
      }

      if (!mc.player.isAlive() || mc.currentScreen instanceof DeathScreen) {
         this.abortHandSwap();
         this.reequipPending = false;
         this.clickInFlight = false;
         this.offhandHadTotem = false;
         return;
      }

      long now = System.currentTimeMillis();
      this.trackStillness();

      ItemStack offhandStack = mc.player.getInventory().getStack(OFFHAND_SLOT);
      boolean offhandTotem = offhandStack.isOf(Items.TOTEM_OF_UNDYING);
      boolean hadTotem = this.offhandHadTotem;
      this.offhandHadTotem = offhandTotem;

      if (this.handSwapStage != 0) {
         this.advanceHandSwap(now, offhandStack.isOf(this.wantedItem));
         return;
      }

      Item desired = this.chooseOffhandItem(offhandStack);
      if (desired == null) {
         this.reequipPending = false;
         this.clickInFlight = false;
         this.preferClick = false;
         if (!offhandStack.isEmpty()) {
            this.tryRestockReserve(now);
         }

         return;
      }

      this.wantedItem = desired;

      if (this.clickInFlight) {
         if (now - this.clickSentMs < CLICK_CONFIRM_MS) {
            return;
         }

         this.clickInFlight = false;
         this.reequipPending = true;
         this.reequipAtTick = this.tickCount;
      }

      if (!this.reequipPending) {
         boolean proactive = this.healthSwap.isEnabled() && !offhandStack.isEmpty();
         boolean realPop = hadTotem && !proactive;
         this.beginReequip(realPop, proactive, now);
      }

      boolean urgent = this.isTakingFollowUpDamage();
      if (this.tickCount >= this.reequipAtTick || urgent) {
         this.performReequip(now, urgent);
      }
   }

   private Item chooseOffhandItem(ItemStack offhand) {
      if (!this.healthSwap.isEnabled()) {
         this.replacedOffhandItem = null;
         return offhand.isOf(Items.TOTEM_OF_UNDYING) ? null : Items.TOTEM_OF_UNDYING;
      }

      float health = mc.player.getHealth();
      int below = this.equipBelow.getValue();
      boolean low = health <= below;
      boolean healthy = health > Math.max(this.restoreAbove.getValue(), below);

      if (low) {
         if (offhand.isOf(Items.TOTEM_OF_UNDYING)) {
            return null;
         }

         if (!offhand.isEmpty()) {
            this.replacedOffhandItem = offhand.getItem();
         }

         return Items.TOTEM_OF_UNDYING;
      }

      if (healthy) {
         if (this.replacedOffhandItem != null && offhand.isOf(this.replacedOffhandItem)) {
            this.replacedOffhandItem = null;
         }

         if (offhand.isEmpty() || offhand.isOf(Items.TOTEM_OF_UNDYING)) {
            Item restore = RESTORE_SHIELD.equals(this.restoreItem.getCurrentOption()) ? Items.SHIELD : this.replacedOffhandItem;
            if (restore != null && this.hasItemOutsideOffhand(restore) && !this.isExplosionThreatPresent()) {
               return restore;
            }
         }
      }

      return offhand.isEmpty() ? Items.TOTEM_OF_UNDYING : null;
   }

   private boolean isExplosionThreatPresent() {
      return ModuleRegistry.getModule(TotemHand.class) instanceof TotemHand hand && hand.isExplosionThreatPresent();
   }

   private boolean hasItemOutsideOffhand(Item item) {
      PlayerInventory inventory = mc.player.getInventory();
      for (int i = 0; i < 36; i++) {
         if (inventory.getStack(i).isOf(item)) {
            return true;
         }
      }

      return false;
   }

   private void beginReequip(boolean realPop, boolean proactive, long now) {
      this.reequipPending = true;
      this.popStartTick = this.tickCount;
      this.popCounted = realPop;
      this.lastTotalHealth = mc.player.getHealth() + mc.player.getAbsorptionAmount();

      boolean blastSpam = realPop && this.panicReEquip.isEnabled() && this.lastPopMs > 0L && now - this.lastPopMs < BLAST_SPAM_WINDOW_MS;
      if (realPop) {
         this.lastPopMs = now;
      }

      if (proactive) {
         boolean restoring = this.wantedItem != Items.TOTEM_OF_UNDYING;
         this.reequipAtTick = this.tickCount + (restoring && this.humanize.isEnabled()
            ? this.reactionHistory.pickVariedDelay(this.getMinReactionTicks(), this.getMaxReactionTicks())
            : 0);
      } else if (!this.humanize.isEnabled()) {
         this.reequipAtTick = this.tickCount;
      } else if (blastSpam) {
         this.reequipAtTick = this.tickCount + this.reactionHistory.getMinimumExtraTicks();
      } else {
         this.reequipAtTick = this.tickCount + this.reactionHistory.pickVariedDelay(this.getMinReactionTicks(), this.getMaxReactionTicks());
      }
   }

   private void performReequip(long now, boolean urgent) {
      if (this.isSwapBlocked(now)) {
         return;
      }

      int hotbarSlot = this.findHotbarItem(this.wantedItem);
      if (this.offHandViaHandSwap.isEnabled() && !this.preferClick && hotbarSlot != -1 && mc.currentScreen == null) {
         boolean interactedThisTick = this.lastInteractAge == mc.player.age;
         boolean waitedLongEnough = this.tickCount - this.reequipAtTick >= MAX_INTERACT_WAIT_TICKS;
         if (!interactedThisTick || urgent || waitedLongEnough) {
            this.startHandSwap(hotbarSlot, now);
         }

         return;
      }

      this.clickTotemToOffhand(now, urgent);
   }

   private void startHandSwap(int hotbarSlot, long now) {
      this.originalSelectedSlot = mc.player.getInventory().getSelectedSlot();
      this.handSwapTotemSlot = hotbarSlot;
      this.handSwapStage = 1;
      this.swapSentMs = now;
      AutoInventoryTotem.setHandSwapSlotActive(true);
      InventorySelectedUtils.handleSelectedSlot(hotbarSlot);
      mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ORIGIN, Direction.DOWN));
      this.recordReaction();
      this.reequipPending = false;
   }

   private void advanceHandSwap(long now, boolean offhandTotem) {
      if (this.handSwapStage == 1) {
         this.restoreOriginalSlot();
         this.handSwapStage = 2;
      }

      if (offhandTotem) {
         this.finishHandSwap(true);
      } else if (now - this.swapSentMs > HAND_SWAP_CONFIRM_MS) {
         this.finishHandSwap(false);
      }
   }

   private void finishHandSwap(boolean confirmed) {
      this.handSwapStage = 0;
      this.originalSelectedSlot = -1;
      this.handSwapTotemSlot = -1;
      AutoInventoryTotem.setHandSwapSlotActive(false);
      if (!confirmed) {
         this.preferClick = true;
         this.reequipPending = true;
         this.reequipAtTick = this.tickCount;
      }
   }

   private void abortHandSwap() {
      if (this.handSwapStage == 1) {
         this.restoreOriginalSlot();
      }

      this.handSwapStage = 0;
      this.originalSelectedSlot = -1;
      this.handSwapTotemSlot = -1;
      AutoInventoryTotem.setHandSwapSlotActive(false);
   }

   private void restoreOriginalSlot() {
      if (this.originalSelectedSlot >= 0 && this.originalSelectedSlot != this.handSwapTotemSlot && mc.player != null) {
         InventorySelectedUtils.handleSelectedSlot(this.originalSelectedSlot);
      }

      AutoInventoryTotem.setHandSwapSlotActive(false);
   }

   private void clickTotemToOffhand(long now, boolean urgent) {
      int source = this.findClickSource(this.wantedItem);
      if (source == -1) {
         return;
      }

      if (!urgent && this.stillTicks < this.clickStillTicks.getValue()) {
         return;
      }

      ScreenHandler handler = mc.player.currentScreenHandler;
      if (!handler.getCursorStack().isEmpty()) {
         return;
      }

      int handlerSlot = findHandlerSlot(handler, mc.player.getInventory(), source);
      if (handlerSlot == -1 || !InventoryStackUtilsHandle.canFlagForObject(this)) {
         return;
      }

      try {
         mc.interactionManager.clickSlot(handler.syncId, handlerSlot, OFFHAND_SLOT, SlotActionType.SWAP, mc.player);
      } finally {
         InventoryStackUtilsHandle.handle(this);
      }

      this.sendCloseIfNeeded(handler);
      this.clickInFlight = true;
      this.clickSentMs = now;
      this.recordReaction();
      this.reequipPending = false;
   }

   private void tryRestockReserve(long now) {
      if (!this.keepReserveTotem.isEnabled() || now < this.nextRestockMs || this.isSwapBlocked(now)) {
         return;
      }

      if (this.stillTicks < this.clickStillTicks.getValue() || this.findHotbarItem(Items.TOTEM_OF_UNDYING) != -1) {
         return;
      }

      ScreenHandler handler = mc.player.currentScreenHandler;
      if (handler != mc.player.playerScreenHandler || !handler.getCursorStack().isEmpty()) {
         return;
      }

      int storage = this.findStorageItem(Items.TOTEM_OF_UNDYING);
      if (storage == -1 || !InventoryStackUtilsHandle.canFlagForObject(this)) {
         return;
      }

      try {
         mc.interactionManager.clickSlot(handler.syncId, storage, this.getReserveHotbarSlot(), SlotActionType.SWAP, mc.player);
      } finally {
         InventoryStackUtilsHandle.handle(this);
      }

      this.sendCloseIfNeeded(handler);
      this.nextRestockMs = now + 300L + this.random.nextInt(200);
   }

   private void sendCloseIfNeeded(ScreenHandler handler) {
      if (this.closeAfterClick.isEnabled()
         && handler == mc.player.playerScreenHandler
         && !(mc.currentScreen instanceof HandledScreen)
         && mc.getNetworkHandler() != null) {
         mc.getNetworkHandler().sendPacket(new CloseHandledScreenC2SPacket(handler.syncId));
      }
   }

   private void recordReaction() {
      if (this.popCounted) {
         this.popCounted = false;
         this.reactionHistory.recordDelay(this.tickCount - this.popStartTick);
      }
   }

   private boolean isTakingFollowUpDamage() {
      if (!this.panicReEquip.isEnabled() || mc.player == null) {
         return false;
      }

      float total = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      if (total > this.lastTotalHealth) {
         this.lastTotalHealth = total;
         return false;
      }

      return hasHealthDropped(total, this.lastTotalHealth);
   }

   static boolean hasHealthDropped(float current, float baseline) {
      return current <= baseline - 1.0F;
   }

   private boolean isSwapBlocked(long now) {
      if (mc.player == null || mc.player.isSpectator()) {
         return true;
      }

      long respawnMs = this.lastRespawnMs;
      long fullSyncMs = this.lastFullSyncMs;
      return respawnMs > 0L && now - respawnMs < RESPAWN_BLOCK_MS || fullSyncMs > 0L && now - fullSyncMs < FULL_SYNC_BLOCK_MS;
   }

   private boolean isOtherTotemModuleActive() {
      return ModuleRegistry.getModule(AutoInventoryTotem.class) instanceof AutoInventoryTotem other && other.isEnabled();
   }

   private void trackStillness() {
      double x = mc.player.getX();
      double y = mc.player.getY();
      double z = mc.player.getZ();
      if (this.haveLastPos && Math.abs(x - this.lastX) < 1.0E-4 && Math.abs(y - this.lastY) < 1.0E-4 && Math.abs(z - this.lastZ) < 1.0E-4) {
         this.stillTicks++;
      } else {
         this.stillTicks = 0;
      }

      this.lastX = x;
      this.lastY = y;
      this.lastZ = z;
      this.haveLastPos = true;
   }

   private int getMinReactionTicks() {
      return Math.max(1, (this.minReaction.getValue() + 49) / 50);
   }

   private int getMaxReactionTicks() {
      return Math.max(this.getMinReactionTicks() + 3, (this.maxReaction.getValue() + 25) / 50);
   }

   private int getReserveHotbarSlot() {
      return Math.max(0, Math.min(8, this.reserveSlot.getValue() - 1));
   }

   private int findHotbarItem(Item item) {
      PlayerInventory inventory = mc.player.getInventory();
      if (item == Items.TOTEM_OF_UNDYING) {
         int reserve = this.getReserveHotbarSlot();
         if (inventory.getStack(reserve).isOf(item)) {
            return reserve;
         }
      }

      for (int i = 0; i < 9; i++) {
         if (inventory.getStack(i).isOf(item)) {
            return i;
         }
      }

      return -1;
   }

   private int findStorageItem(Item item) {
      PlayerInventory inventory = mc.player.getInventory();
      for (int i = 9; i < 36; i++) {
         if (inventory.getStack(i).isOf(item)) {
            return i;
         }
      }

      return -1;
   }

   private int findClickSource(Item item) {
      int storage = this.findStorageItem(item);
      return storage != -1 ? storage : this.findHotbarItem(item);
   }

   private static int findHandlerSlot(ScreenHandler handler, PlayerInventory inventory, int inventoryIndex) {
      for (Slot slot : handler.slots) {
         if (slot.inventory == inventory && slot.getIndex() == inventoryIndex) {
            return slot.id;
         }
      }

      return -1;
   }

   private void resetState() {
      this.reequipPending = false;
      this.popCounted = false;
      this.preferClick = false;
      this.offhandHadTotem = false;
      this.clickInFlight = false;
      this.reequipAtTick = 0;
      this.popStartTick = 0;
      this.lastPopMs = 0L;
      this.lastTotalHealth = 0.0F;
      this.lastInteractAge = Integer.MIN_VALUE;
      this.replacedOffhandItem = null;
      this.wantedItem = Items.TOTEM_OF_UNDYING;
      this.nextRestockMs = 0L;
      this.stillTicks = 0;
      this.haveLastPos = false;
      this.reactionHistory.reset();
   }

   @Override
   protected void onPacketReceive(AutoVanish packetReceiveEvent) {
      Packet<?> packet = packetReceiveEvent.packet;
      if (packet instanceof InventoryS2CPacket inventoryPacket) {
         if (inventoryPacket.syncId() == 0 && !this.clickInFlight) {
            this.lastFullSyncMs = System.currentTimeMillis();
         }
      } else if (packet instanceof PlayerRespawnS2CPacket) {
         this.lastRespawnMs = System.currentTimeMillis();
      }
   }

   @Override
   protected void onPacketSend(InventoryPlayer packetSendEvent) {
      if (mc.player == null) {
         return;
      }

      Packet<?> packet = packetSendEvent.packet;
      boolean interaction = packet instanceof PlayerInteractEntityC2SPacket
         || packet instanceof PlayerInteractBlockC2SPacket
         || packet instanceof PlayerInteractItemC2SPacket
         || packet instanceof PlayerActionC2SPacket action && action.getAction() != Action.SWAP_ITEM_WITH_OFFHAND;
      if (interaction) {
         this.lastInteractAge = mc.player.age;
      }
   }
}
