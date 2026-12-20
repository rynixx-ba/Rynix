package com.zyrix.client.hud;

import ai.auth.Module;
import com.zyrix.client.ZyrixClient;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.gui.MatrixPeekUtilsRender;
import com.zyrix.client.gui.ThemeEngine;
import com.zyrix.client.gui.TickProgress;
import com.zyrix.client.inventory.DrawMatricesUtils;
import com.zyrix.client.render.MatrixStackUtilsAmount;
import com.zyrix.client.render.VertexTextureFont;
import com.zyrix.client.render.ZyrixRoundedUtils;
import com.zyrix.client.utils.IconsPngType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardEntry;

/**
 * The Kynex-styled modern HUD (Kynex Watermark / ModuleList / TargetHUD /
 * Notifications / ArmorHUD / PotionHUD / CustomHotbar / CustomScoreboard port).
 *
 * Every element renders with the same visual language as the ClickGUI glass:
 * Comfortaa text, ThemeEngine accent colors (RGB-flow synced), rounded pills
 * and - while the shared glass master switch is on - the once-per-frame
 * shared kawase blur FBO as the panel backdrop. All positions follow Kynex's
 * default layout; element toggles are per-element BooleanSettings.
 *
 * CustomHotbar and CustomScoreboard render ON TOP of vanilla, so they default
 * to OFF: enable the vanilla hotbar / scoreboard hiders in ShowHUD when you
 * want the Kynex replacements to stand alone.
 */
public class KynexHud extends Module {
   private static final int TEXT = 0xFFEAEAEA;
   private static final int MUTED = 0xFF858585;
   private static final int PANEL_FILL = 0x94141414;
   private static final int PANEL_BORDER = 0x33FFFFFF;
   private static final float PILL_RADIUS = 7.0F;
   /** Toast lifetime: slide-in 240ms, hold, fade-out the last 450ms. */
   private static final long TOAST_LIFETIME_NANOS = 3000000000L;
   private static final long TOAST_FADE_NANOS = 450000000L;
   private static final long TOAST_SLIDE_NANOS = 240000000L;

   public final BooleanSetting watermark;
   public final BooleanSetting moduleList;
   public final BooleanSetting targetHud;
   public final BooleanSetting notifications;
   public final BooleanSetting armorHud;
   public final BooleanSetting potionHud;
   public final BooleanSetting hotbarHud;
   public final BooleanSetting scoreboardHud;
   public final BooleanSetting glassPanels;
   public final DoubleSetting hudScale;

   /** Live module-list cache: rebuilt only when the enabled set actually changes. */
   private final List<Module> cachedModules = new ArrayList<>();
   private final List<Module> cachedModuleScratch = new ArrayList<>();
   private float[] cachedModuleWidths = new float[16];
   private int cachedModuleVersion = -1;
   private static int enabledModuleVersion = 0;

   public KynexHud() {
      super("Modern HUD", IconsPngType.VISUAL);
      this.watermark = new BooleanSetting("Watermark", "Kynex brand pill with version, FPS and ping (top-left)", true);
      this.moduleList = new BooleanSetting("Module List", "Accent-synced list of enabled modules (top-right)", true);
      this.targetHud = new BooleanSetting("Target HUD", "Live target card while KillAura / CrystalAura / AimAssist is active", true);
      this.notifications = new BooleanSetting("Notifications", "Glass toasts on every module toggle (bottom-right)", true);
      this.armorHud = new BooleanSetting("Armor HUD", "Worn armor pieces with durability bars (above hotbar)", true);
      this.potionHud = new BooleanSetting("Potion HUD", "Active status effects with remaining time (right side)", true);
      this.hotbarHud = new BooleanSetting(
         "Custom Hotbar", "Kynex glass hotbar (renders on top of vanilla - enable the ShowHUD hotbar hider to replace it)", false
      );
      this.scoreboardHud = new BooleanSetting(
         "Custom Scoreboard", "Kynex glass sidebar scoreboard (renders on top of vanilla - hide the vanilla one via ShowHUD)", false
      );
      this.glassPanels = new BooleanSetting(
         "Glass Panels", "Frosted-blur panel backdrops driven by the shared blur FBO (follows the ClickGUI 'Always' glass pill)", true
      );
      this.hudScale = new DoubleSetting("HUD Scale", "Global scale of every modern HUD element", 1.0, 0.5, 1.5, 0.05);
      this.addSetting(this.watermark);
      this.addSetting(this.moduleList);
      this.addSetting(this.targetHud);
      this.addSetting(this.notifications);
      this.addSetting(this.armorHud);
      this.addSetting(this.potionHud);
      this.addSetting(this.hotbarHud);
      this.addSetting(this.scoreboardHud);
      this.addSetting(this.glassPanels);
      this.addSetting(this.hudScale);
      this.setEnabled(true);
   }

   /** Bumped by ModuleRegistry whenever a module flips, so the list cache rebuilds lazily. */
   public static void bumpEnabledVersion() {
      enabledModuleVersion++;
   }

   @Override
   public void onRender2D(TickProgress event) {
      DrawContext context = event.drawContext;
      MinecraftClient client = MinecraftClient.getInstance();
      if (context == null || client.player == null || client.options.hudHidden || client.world == null) {
         return;
      }

      MatrixStack matrixStack = new MatrixStack();
      ZyrixClient.fontManager.setMatrixStack(matrixStack);
      MatrixPeekUtilsRender.handleMatrixStack(matrixStack);
      float scale = (float)this.hudScale.getValue();
      int scaledWidth = client.getWindow().getScaledWidth();
      int scaledHeight = client.getWindow().getScaledHeight();
      VertexTextureFont font = ZyrixClient.fontRenderer();
      VertexTextureFont small = ZyrixClient.fontManager.getSmallFont();
      int accent = ThemeEngine.getPrimaryAccent();

      try {
         if (this.watermark.isEnabled()) {
            this.renderWatermark(context, matrixStack, font, small, client, accent, scale);
         }

         if (this.moduleList.isEnabled()) {
            this.renderModuleList(context, matrixStack, small, scaledWidth, scale);
         }

         if (this.targetHud.isEnabled()) {
            this.renderTargetHud(context, matrixStack, font, small, client, scaledWidth, scaledHeight, accent, scale);
         }

         if (this.notifications.isEnabled()) {
            this.renderNotifications(context, matrixStack, small, scaledWidth, scaledHeight, scale);
         }

         if (this.armorHud.isEnabled()) {
            this.renderArmorHud(context, client, scaledWidth, scaledHeight, accent, scale);
         }

         if (this.potionHud.isEnabled()) {
            this.renderPotionHud(context, matrixStack, small, client, scaledWidth, scale);
         }

         if (this.hotbarHud.isEnabled()) {
            this.renderHotbarHud(context, client, scaledWidth, scaledHeight, accent, scale);
         }

         if (this.scoreboardHud.isEnabled()) {
            this.renderScoreboardHud(context, matrixStack, small, client, scaledWidth, scale);
         }
      } catch (Throwable ignored) {
         // A HUD element must never take the whole frame down: skip the rest
         // of this element pass and let vanilla rendering continue.
      }
   }

   /** Frosted panel backdrop from the shared once-per-frame blur FBO (Kynex glass). */
   private void drawGlassPanel(DrawContext context, MatrixStack matrixStack, float x, float y, float w, float h, float radius) {
      if (this.glassPanels.isEnabled()) {
         GlassPanels.drawGlassPanel(context, matrixStack, x, y, w, h, radius);
      } else {
         MatrixPeekUtilsRender.render(context, (int)x, (int)y, (int)w, (int)h, (int)radius, PANEL_FILL, PANEL_BORDER);
      }
   }

   private void renderWatermark(
      DrawContext context, MatrixStack matrixStack, VertexTextureFont font, VertexTextureFont small, MinecraftClient client, int accent, float scale
   ) {
      float x = 6.0F * scale;
      float y = 6.0F * scale;
      String brand = "ZYRIX";
      String version = "2.1.6";
      int fps = client.getCurrentFps();
      String stats = fps + " fps";
      float brandW = font.getAbcdefghijklmnopqrstuvwxyzZyrixfont(brand);
      float versionW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(version);
      float statsW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(stats);
      float pad = 8.0F * scale;
      float w = pad + brandW + 5.0F + versionW + 7.0F + statsW + pad;
      float h = 20.0F * scale;
      this.drawGlassPanel(context, matrixStack, x, y, w, h, PILL_RADIUS * scale);
      // Accent dot before the brand.
      MatrixPeekUtilsRender.renderMatrixPeek(context, x + pad, y + h / 2.0F - 2.0F, 4.0F, 4.0F, 2.0F, 0xFF000000 | accent & 0xFFFFFF);
      font.handleForStringFloat(brand, x + pad + 7.0F, y + (h - font.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F, new java.awt.Color(TEXT, true));
      small.handleForStringFloat(version, x + pad + 7.0F + brandW + 5.0F, y + (h - small.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F, new java.awt.Color(MUTED, true));
      small.handleForStringFloat(stats, x + pad + 7.0F + brandW + 5.0F + versionW + 7.0F, y + (h - small.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F, new java.awt.Color(TEXT, true));
   }

   private void renderModuleList(DrawContext context, MatrixStack matrixStack, VertexTextureFont small, int scaledWidth, float scale) {
      // Rebuild the cached list only when a module actually flipped.
      if (this.cachedModuleVersion != enabledModuleVersion) {
         this.cachedModuleVersion = enabledModuleVersion;
         List<Module> scratch = this.cachedModuleScratch;
         scratch.clear();

         for (Module module : com.zyrix.client.hud.KynexHud.allModules()) {
            if (module.isEnabled() && !module.isHiddenModule() && module.getName() != null) {
               scratch.add(module);
            }
         }

         scratch.sort(Comparator.comparingDouble(m -> -small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(m.getName())));
         this.cachedModules.clear();
         this.cachedModules.addAll(scratch);
         this.cachedModuleWidths = new float[Math.max(16, this.cachedModules.size())];
         for (int i = 0; i < this.cachedModules.size(); i++) {
            this.cachedModuleWidths[i] = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(this.cachedModules.get(i).getName());
         }
      }

      List<Module> modules = this.cachedModules;
      if (modules.isEmpty()) {
         return;
      }

      float rowH = 13.0F * scale;
      float pitch = 15.0F * scale;
      float pad = 7.0F * scale;
      float right = scaledWidth - 6.0F;
      float y = 6.0F;
      float maxW = 0.0F;
      for (int i = 0; i < modules.size(); i++) {
         maxW = Math.max(maxW, this.cachedModuleWidths[i]);
      }

      for (int i = 0; i < modules.size(); i++) {
         Module module = modules.get(i);
         float w = this.cachedModuleWidths[i] + pad * 2.0F;
         float x = right - w;
         int rowAccent = ThemeEngine.getSyncedAccent(y + rowH / 2.0F);
         MatrixPeekUtilsRender.renderMatrixPeek(
            context, x, y, w, rowH, rowH / 2.0F, ((int)(0.72F * 255.0F) << 24) | 0x141414 & 0xFFFFFF
         );
         // 2px accent bar on the leading edge (Kynex module-row marker).
         MatrixPeekUtilsRender.renderMatrixPeek(context, x, y + 2.0F, 2.0F, rowH - 4.0F, 1.0F, 0xFF000000 | rowAccent & 0xFFFFFF);
         small.handleForStringFloat(module.getName(), x + pad, y + (rowH - small.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 1.0F, new java.awt.Color(TEXT, true));
         y += pitch;
      }
   }

   private void renderTargetHud(
      DrawContext context, MatrixStack matrixStack, VertexTextureFont font, VertexTextureFont small, MinecraftClient client, int scaledWidth, int scaledHeight, int accent, float scale
   ) {
      boolean combatOn = isModuleEnabled("KillAura") || isModuleEnabled("CrystalAura") || isModuleEnabled("AimAssist");
      if (!combatOn) {
         return;
      }

      Entity entity = client.targetedEntity;
      if (!(entity instanceof LivingEntity) || entity == client.player || entity.isRemoved()) {
         return;
      }

      LivingEntity target = (LivingEntity)entity;
      float cardW = 140.0F * scale;
      float cardH = 46.0F * scale;
      float x = scaledWidth - cardW - 10.0F;
      float y = scaledHeight / 2.0F - cardH / 2.0F - 40.0F;
      this.drawGlassPanel(context, matrixStack, x, y, cardW, cardH, PILL_RADIUS * scale);

      String name = target.getName().getString();
      name = small.formatText(name, cardW - 12.0F);
      small.handleForStringFloat(name, x + 7.0F, y + 6.0F, new java.awt.Color(TEXT, true));
      float health = target.getHealth();
      float maxHealth = target.getMaxHealth();
      float barW = cardW - 14.0F;
      float barH = 5.0F * scale;
      float barY = y + 6.0F + 16.0F;
      MatrixPeekUtilsRender.renderMatrixPeek(context, x + 7.0F, barY, barW, barH, barH / 2.0F, 0xCC262626);
      float fillW = Math.max(1.0F, barW * Math.max(0.0F, Math.min(1.0F, health / maxHealth)));
      int healthColor = health / Math.max(1.0F, maxHealth) > 0.35F ? accent : 0xFFFF3860;
      MatrixPeekUtilsRender.renderMatrixPeek(context, x + 7.0F, barY, fillW, barH, barH / 2.0F, 0xFF000000 | healthColor & 0xFFFFFF);
      String stats = Math.round(health) / 2.0F + " HP" + (client.player != null ? "  " + String.format(java.util.Locale.ROOT, "%.1fm", client.player.distanceTo(target)) : "");
      small.handleForStringFloat(stats, x + 7.0F, barY + barH + 4.0F, new java.awt.Color(MUTED, true));
   }

   private void renderNotifications(DrawContext context, MatrixStack matrixStack, VertexTextureFont small, int scaledWidth, int scaledHeight, float scale) {
      List<HudBus.Toast> toasts = HudBus.toasts();
      if (toasts.isEmpty()) {
         return;
      }

      long now = System.nanoTime();
      float toastH = 26.0F * scale;
      float pitch = 30.0F * scale;
      float pad = 8.0F * scale;
      float y = scaledHeight - 8.0F - toastH;
      int index = 0;

      // Newest toast nearest the corner: iterate back-to-front.
      for (int i = toasts.size() - 1; i >= 0; i--) {
         HudBus.Toast toast = toasts.get(i);
         long age = now - toast.createdNanos;
         if (age > TOAST_LIFETIME_NANOS) {
            HudBus.remove(toast);
            continue;
         }

         float slideIn = MatrixStackUtilsAmount.getAmountForFloat((float)age / (float)TOAST_SLIDE_NANOS);
         float fadeOut = age > TOAST_LIFETIME_NANOS - TOAST_FADE_NANOS
            ? (float)(TOAST_LIFETIME_NANOS - age) / (float)TOAST_FADE_NANOS
            : 1.0F;
         float alpha = Math.min(slideIn, fadeOut);
         if (alpha <= 0.01F) {
            continue;
         }

         int accent = ThemeEngine.getPrimaryAccent();
         float titleW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(toast.title);
         float subW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(toast.subtitle);
         float w = pad + titleW + 6.0F + subW + pad;
         float x = scaledWidth - 8.0F - w + (1.0F - slideIn) * (w + 16.0F);
         float toastY = y - index * pitch;

         float panelOverlay = ZyrixRoundedUtils.getPanelOverlay(alpha);
         try {
            MatrixPeekUtilsRender.renderMatrixPeek(context, x, toastY, w, toastH, PILL_RADIUS * scale, ((int)(0.80F * 255.0F) << 24) | 0x141414 & 0xFFFFFF);
            MatrixPeekUtilsRender.renderMatrixPeek(context, x, toastY + 3.0F, 2.0F, toastH - 6.0F, 1.0F, 0xFF000000 | accent & 0xFFFFFF);
            small.handleForStringFloat(toast.title, x + pad, toastY + (toastH - small.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 1.0F, new java.awt.Color(TEXT, true));
            small.handleForStringFloat(toast.subtitle, x + pad + titleW + 6.0F, toastY + (toastH - small.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 1.0F, new java.awt.Color(toast.positive ? accent : MUTED, true));
         } finally {
            ZyrixRoundedUtils.handlePanelOverlay(panelOverlay);
         }

         y -= pitch;
         index++;
         if (index >= 5) {
            break;
         }
      }
   }

   private void renderArmorHud(DrawContext context, MinecraftClient client, int scaledWidth, int scaledHeight, int accent, float scale) {
      EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
      int slotSize = Math.round(18.0F * scale);
      float gap = 3.0F * scale;
      float totalW = slots.length * (slotSize + gap) - gap;
      float x = scaledWidth / 2.0F - totalW / 2.0F;
      float y = scaledHeight - 55.0F - 2.0F;

      for (int i = 0; i < slots.length; i++) {
         ItemStack stack = client.player.getEquippedStack(slots[i]);
         MatrixPeekUtilsRender.renderMatrixPeek(context, x, y, slotSize, slotSize, 4.0F * scale, 0x6E141414);
         if (!stack.isEmpty()) {
            DrawMatricesUtils.renderMatricesMatrix(context, stack, (int)x + 1, (int)y + 1, slotSize - 2);
            float damage = stack.getMaxDamage() > 0 ? (float)(stack.getMaxDamage() - stack.getDamage()) / (float)stack.getMaxDamage() : 1.0F;
            if (stack.isDamageable()) {
               int barColor = damage > 0.4F ? accent : 0xFFFF3860;
               MatrixPeekUtilsRender.renderMatrixPeek(context, x + 2.0F, y + slotSize - 3.0F, (slotSize - 4.0F) * damage, 1.5F, 0.75F, 0xFF000000 | barColor & 0xFFFFFF);
            }
         }

         x += slotSize + gap;
      }
   }

   private void renderPotionHud(DrawContext context, MatrixStack matrixStack, VertexTextureFont small, MinecraftClient client, int scaledWidth, float scale) {
      List<StatusEffectInstance> effects = new ArrayList<>(client.player.getStatusEffects());
      if (effects.isEmpty()) {
         return;
      }

      effects.sort(Comparator.comparingInt(StatusEffectInstance::getDuration));
      float rowH = 14.0F * scale;
      float pitch = 16.0F * scale;
      float pad = 7.0F * scale;
      float y = 6.0F;
      // Stacks below the module list when both are on, else from the top.
      if (this.moduleList.isEnabled()) {
         y += this.cachedModules.size() * pitch;
      }

      for (StatusEffectInstance effect : effects) {
         String name = effect.getEffectType().value().getName().getString();
         String time = effect.isInfinite() ? "\u221e" : formatDuration(effect.getDuration());
         float nameW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(name);
         float timeW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(time);
         float w = pad + nameW + 6.0F + timeW + pad;
         float x = scaledWidth - 6.0F - w;
         MatrixPeekUtilsRender.renderMatrixPeek(context, x, y, w, rowH, rowH / 2.0F, ((int)(0.72F * 255.0F) << 24) | 0x141414 & 0xFFFFFF);
         small.handleForStringFloat(name, x + pad, y + (rowH - small.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 1.0F, new java.awt.Color(TEXT, true));
         small.handleForStringFloat(time, x + pad + nameW + 6.0F, y + (rowH - small.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 1.0F, new java.awt.Color(MUTED, true));
         y += pitch;
      }
   }

   private void renderHotbarHud(DrawContext context, MinecraftClient client, int scaledWidth, int scaledHeight, int accent, float scale) {
      int slotSize = Math.round(20.0F * scale);
      float gap = 2.0F * scale;
      float totalW = 9 * (slotSize + gap) - gap;
      float x = scaledWidth / 2.0F - totalW / 2.0F;
      float y = scaledHeight - slotSize - 8.0F;
      int selected = client.player.getInventory().getSelectedSlot();

      for (int i = 0; i < 9; i++) {
         boolean isSelected = i == selected;
         MatrixPeekUtilsRender.renderMatrixPeek(
            context, x, y, slotSize, slotSize, 4.0F * scale, isSelected ? 0xD9141414 : 0x6E141414, isSelected ? 0x9A000000 | accent & 0xFFFFFF : 0x2EFFFFFF
         );
         ItemStack stack = client.player.getInventory().getStack(i);
         if (!stack.isEmpty()) {
            DrawMatricesUtils.renderMatricesMatrix(context, stack, (int)x + 2, (int)y + 2, slotSize - 4);
            if (stack.getCount() > 1) {
               VertexTextureFont small = ZyrixClient.fontManager.getSmallFont();
               String count = String.valueOf(stack.getCount());
               float countW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(count);
               MatrixStackUtilsAmount.handlePushScale(
                  count, x + slotSize - countW - 2.0F, y + slotSize - 8.0F, 0.78F, TEXT
               );
            }
         }

         x += slotSize + gap;
      }
   }

   private void renderScoreboardHud(DrawContext context, MatrixStack matrixStack, VertexTextureFont small, MinecraftClient client, int scaledWidth, float scale) {
      if (client.world == null) {
         return;
      }

      Scoreboard scoreboard = client.world.getScoreboard();
      ScoreboardObjective objective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
      if (objective == null) {
         return;
      }

      List<ScoreboardEntry> entries = new ArrayList<>();
      for (ScoreboardEntry entry : scoreboard.getScoreboardEntries(objective)) {
         if (!entry.hidden()) {
            entries.add(entry);
         }
      }

      if (entries.isEmpty()) {
         return;
      }

      entries.sort(Comparator.comparing(ScoreboardEntry::value).reversed());
      float rowH = 13.0F * scale;
      float pitch = 14.0F * scale;
      float pad = 7.0F * scale;
      float titleH = 18.0F * scale;
      String title = objective.getDisplayName().getString();
      float titleW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(title);
      float rowW = 0.0F;

      for (ScoreboardEntry entry : entries) {
         rowW = Math.max(rowW, small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(entry.name().getString()));
      }

      float w = Math.max(titleW, rowW + 24.0F) + pad * 2.0F;
      float x = scaledWidth - 6.0F - w;
      float y = 6.0F;
      if (this.moduleList.isEnabled()) {
         y += this.cachedModules.size() * pitch;
      }

      int accent = ThemeEngine.getPrimaryAccent();
      float totalH = titleH + entries.size() * pitch + 4.0F;
      this.drawGlassPanel(context, matrixStack, x, y, w, totalH, PILL_RADIUS * scale);
      small.handleForStringFloat(title, x + (w - titleW) / 2.0F, y + 3.0F, new java.awt.Color(TEXT, true));
      MatrixPeekUtilsRender.renderMatrixPeek(context, x + pad, y + titleH - 3.0F, w - pad * 2.0F, 1.0F, 0.5F, 0x33FFFFFF);
      float rowY = y + titleH;

      for (int i = 0; i < entries.size() && i < 16; i++) {
         ScoreboardEntry entry = entries.get(i);
         String name = entry.name().getString();
         String value = String.valueOf(entry.value());
         small.handleForStringFloat(name, x + pad, rowY, new java.awt.Color(TEXT, true));
         float valueW = small.getAbcdefghijklmnopqrstuvwxyzZyrixfont(value);
         small.handleForStringFloat(value, x + w - pad - valueW, rowY, new java.awt.Color(accent, true));
         rowY += pitch;
      }
   }

   private static String formatDuration(int ticks) {
      int totalSeconds = ticks / 20;
      int minutes = totalSeconds / 60;
      int seconds = totalSeconds % 60;
      return minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
   }

   private static boolean isModuleEnabled(String moduleName) {
      for (Module module : allModules()) {
         if (module.getName() != null && module.getName().equalsIgnoreCase(moduleName)) {
            return module.isEnabled();
         }
      }

      return false;
   }

   static List<Module> allModules() {
      return ai.auth.ModuleRegistry.getModules();
   }
}
