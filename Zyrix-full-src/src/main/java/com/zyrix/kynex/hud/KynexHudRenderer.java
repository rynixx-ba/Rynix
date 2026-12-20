package com.zyrix.kynex.hud;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.kynex.backend.KynexBackend;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.state.SplineStore;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Formatting;

/**
 * Kynex HudModule + hud elements port, rendered through the ported engine:
 * Watermark (top-left), ModuleList (the stepped glass stack, sorted by
 * rendered width), ArmorHUD, PotionHUD, TargetHUD, Notifications.
 */
public final class KynexHudRenderer {
   private static boolean master = true;
   /** The module list's frosted row backgrounds (off = plain text rows). */
   public static boolean glassRows = true;
   /** Kynex minimal crosshair toggle (KynexCrosshair). */
   private static boolean crosshair = true;
   private static List<Module> sortedModules = new ArrayList<>();
   private static long sortedClock = -1L;
   /** Last frame's module-list bounds (screen px) so the scoreboard can dodge it. */
   private static float moduleListX;
   private static float moduleListY;
   private static float moduleListW;
   private static float moduleListH;
   private static float watermarkAlpha = 1.0F;
   private static long lastRenderNanos;
   private static final com.zyrix.kynex.ui.HaloStore ROW_PULSE = new com.zyrix.kynex.ui.HaloStore(0.0F, 120);

   private KynexHudRenderer() {
   }

   public static void setMaster(boolean value) {
      master = value;
   }

   public static boolean isMasterOn() {
      return master;
   }

   public static void setCrosshair(boolean value) {
      crosshair = value;
   }

   public static boolean isCrosshairOn() {
      return crosshair;
   }

   public static boolean isActive() {
      MinecraftClient client = MinecraftClient.getInstance();
      return master && client.world != null && client.player != null && !client.options.hudHidden;
   }

   public static float moduleListX() {
      return moduleListX;
   }

   public static float moduleListY() {
      return moduleListY;
   }

   public static float moduleListW() {
      return moduleListW;
   }

   public static float moduleListH() {
      return moduleListH;
   }

   /** Called once per HUD frame (the RingBuffer HUD hook). */
   public static void render(DrawContext context, float tickDelta) {
      if (!isActive()) {
         // Clear every flag: the glass blur chain must also stop for toasts /
         // potions / armor that were visible on the previous active frame.
         KynexHudState.setHudElement("watermark", false);
         KynexHudState.setHudElement("moduleList", false);
         KynexHudState.setHudElement("potions", false);
         KynexHudState.setHudElement("armor", false);
         KynexHudState.setHudElement("notifications", false);
         KynexHudState.setHudElement("overlayBar", false);
         return;
      }

      MinecraftClient client = MinecraftClient.getInstance();
      int width = client.getWindow().getScaledWidth();
      int height = client.getWindow().getScaledHeight();
      Theme.update();
      float ui = UiScale.current().factor();
      withLayout(context, "scoreboard", width - 8.0F * ui, height * 0.5F, width - 148.0F * ui, height * 0.5F - 60.0F * ui, 140.0F * ui, 120.0F * ui,
         () -> KynexScoreboard.render(context, client));
      withLayout(context, "performance", width - 6.0F * ui, height - 30.0F * ui, width - 156.0F * ui, height - 94.0F * ui, 150.0F * ui, 64.0F * ui,
         () -> KynexPerformance.render(context, client));
      withLayout(context, "keybinds", 0.0F, 22.0F * ui, 0.0F, 22.0F * ui, 110.0F * ui, 80.0F * ui,
         () -> KynexKeybindList.render(context, client));
      // The watermark sits at top-centre. While the boss bars or the glass Tab
      // list occupy the same spot its alpha drops straight to 0 (no ghost text
      // bleeding through the tab card); when they close it fades back in.
      long nowNano = System.nanoTime();
      float dt = lastRenderNanos == 0L ? 0.016F : Math.min(0.1F, (float)(nowNano - lastRenderNanos) / 1.0E9F);
      lastRenderNanos = nowNano;
      boolean tabListVisible = KynexTabList.isShowing() || client.options.playerListKey.isPressed();
      if (KynexBossBar.hasVisibleBars(client) || tabListVisible) {
         watermarkAlpha = 0.0F;
      } else if (watermarkAlpha < 1.0F) {
         watermarkAlpha = Math.min(1.0F, watermarkAlpha + dt * 6.0F);
      }

      if (watermarkAlpha > 0.01F) {
         drawWatermark(context, client, watermarkAlpha);
      } else {
         KynexHudState.setHudElement("watermark", false);
      }

      KynexBossBar.render(context, client);
      drawModuleList(context, width);
      withLayout(context, "potions", 4.0F * ui, height * 0.5F, 4.0F * ui, height * 0.5F - 60.0F * ui, 100.0F * ui, 120.0F * ui,
         () -> KynexPotionHud.render(context, client, width, height));
      withLayout(context, "armor", width - 4.0F * ui, height - 94.0F * ui, width - 154.0F * ui, height - 114.0F * ui, 150.0F * ui, 20.0F * ui,
         () -> KynexArmorHud.render(context, client, width, height));
      withLayout(context, "target", width * 0.5F, height * 0.5F, width * 0.5F - 70.0F * ui, height * 0.5F - 90.0F * ui, 140.0F * ui, 40.0F * ui,
         () -> KynexTargetHud.render(context, client, tickDelta));
      KynexStatusBars.render(context, client);
      KynexHotbar.render(context, client);
      withLayout(context, "overlayBar", width * 0.5F, height * 0.5F, width * 0.5F - 120.0F * ui, height * 0.5F - 60.0F * ui, 240.0F * ui, 120.0F * ui,
         () -> KynexOverlayBar.render(context, client, tickDelta));
      KynexCrosshair.render(context, client, tickDelta);
      withLayout(context, "notifications", width - 8.0F * ui, height - 94.0F * ui, width - 138.0F * ui, height - 128.0F * ui, 130.0F * ui, 34.0F * ui,
         () -> KynexNotifications.render(context, tickDelta));
   }


   /** Applies the HUD editor offset / scale around the widget anchor and records its screen box. */
   private static void withLayout(DrawContext context, String id, float anchorX, float anchorY, float defX, float defY, float defW, float defH, Runnable body) {
      float dx = KynexHudLayout.dx(id);
      float dy = KynexHudLayout.dy(id);
      float scale = KynexHudLayout.scale(id);
      float bx = anchorX + (defX - anchorX) * scale + dx;
      float by = anchorY + (defY - anchorY) * scale + dy;
      KynexHudLayout.reportBounds(id, bx, by, defW * scale, defH * scale);
      if (dx == 0.0F && dy == 0.0F && scale == 1.0F) {
         body.run();
         return;
      }

      var matrices = context.getMatrices();
      matrices.pushMatrix();
      try {
         matrices.translate(dx, dy);
         matrices.translate(anchorX, anchorY).scale(scale, scale).translate(-anchorX, -anchorY);
         body.run();
      } finally {
         matrices.popMatrix();
      }
   }

   /** Kynex Watermark: the centered frosted pill: dot ZYRIX | bars fps | ping ms | head name, plus an accent underline. */
   private static void drawWatermark(DrawContext context, MinecraftClient client, float alpha) {
      KynexHudState.setHudElement("watermark", true);
      Opacity.with(alpha, () -> drawWatermarkBody(context, client, alpha));
   }

   private static void drawWatermarkBody(DrawContext context, MinecraftClient client, float alpha) {
      float size = 7.0F;
      float brandSize = 8.5F;
      String ping = "...";
      if (client.getNetworkHandler() != null && client.player != null) {
         var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
         ping = entry == null ? "..." : "" + entry.getLatency();
      }

      String[] parts = new String[]{"ZYRIX", client.getCurrentFps() + " fps", ping + " ms", client.getSession().getUsername()};
      float[] sizes = new float[]{brandSize, size, size, size};
      float icon = 8.0F;
      float iconGap = 3.0F;
      float dot = 3.0F;
      float sepGap = 5.0F;
      float lead = 16.0F;
      float trail = 9.0F;
      float totalW = lead + trail + (parts.length - 1) * (sepGap * 2.0F + dot) + 3 * (icon + iconGap);
      for (int i = 0; i < parts.length; i++) {
         totalW += Text.width(parts[i], sizes[i]);
      }

      float height = 20.0F;
      float x = ((float)client.getWindow().getScaledWidth() - totalW) / 2.0F;
      float y = 6.0F;
      RasterStack.pushLane(context, x, y, totalW, height, height / 2.0F, 0.72F * alpha, 0.35F * alpha, true, Theme.ACCENT, false);
      Draw.rect(context, x + 7.0F, y + height / 2.0F - 2.0F, 4.0F, 4.0F, 2.0F, Theme.ACCENT);
      // the thin accent underline below the pill
      float lineW = totalW * 0.45F;
      Draw.rect(context, x + (totalW - lineW) / 2.0F, y + height + 1.5F, lineW, 1.0F, 0.5F, Theme.ACCENT);
      float pen = x + lead;
      float midY = y + height * 0.5F;
      for (int i = 0; i < parts.length; i++) {
         if (i > 0) {
            // a tiny icon per stat: equalizer bars (fps), a ring (ping), a head (user)
            float ix = pen;
            if (i == 1) {
               Draw.rect(context, ix, midY - 1.0F, 2.0F, 4.5F, 1.0F, Theme.ACCENT);
               Draw.rect(context, ix + 3.0F, midY - 3.5F, 2.0F, 7.0F, 1.0F, Theme.ACCENT);
               Draw.rect(context, ix + 6.0F, midY - 2.0F, 2.0F, 5.5F, 1.0F, Theme.ACCENT);
            } else if (i == 2) {
               Draw.bordered(context, ix, midY - 3.0F, 6.0F, 6.0F, 3.0F, 0x00000000, Theme.ACCENT);
            } else {
               Draw.rect(context, ix + 1.5F, midY - 3.5F, 3.0F, 3.0F, 1.5F, Theme.ACCENT);
               Draw.rect(context, ix, midY, 6.0F, 3.0F, 1.5F, Theme.ACCENT);
            }

            pen += icon + iconGap;
         }

         Text.drawCentered(context, parts[i], pen, midY, sizes[i], i == 0 ? Theme.TEXT : Theme.MUTED);
         pen += Text.width(parts[i], sizes[i]);
         if (i < parts.length - 1) {
            Draw.rect(context, pen + sepGap, midY - dot / 2.0F, dot, dot, dot / 2.0F, Theme.MUTED);
            pen += sepGap * 2.0F + dot;
         }
      }
   }

   /**
    * Kynex ModuleList: the stepped glass stack (SplineStore) sorted strictly
    * by the rendered comfortaa-bold width of the spaced module names.
    */
   private static void drawModuleList(DrawContext context, int screenWidth) {
      List<Module> enabled = new ArrayList<>();
      for (Module module : ModuleRegistry.getModules()) {
         if (module.isEnabled() && !module.isHiddenModule() && module.getName() != null) {
            enabled.add(module);
         }
      }

      KynexHudState.setHudElement("moduleList", !enabled.isEmpty());
      moduleListX = moduleListY = moduleListW = moduleListH = 0.0F;
      if (enabled.isEmpty()) {
         return;
      }

      long clock = ai.auth.ModuleRegistry.getModules().stream().filter(Module::isEnabled).count();
      if (sortedClock != clock || System.currentTimeMillis() % 400L == 0L) {
         // sorted by the total name + mode width (widest row on top)
         enabled.sort(Comparator.comparingDouble(m -> -Text.width(fullLabel(m), 8.0F)));
         sortedModules = new ArrayList<>(enabled);
         sortedClock = clock;
      }

      List<Module> modules = sortedModules;
      int n = Math.min(modules.size(), 24);
      float rowH = 13.0F;
      float pad = 5.0F;
      float y = 6.0F;
      float x = (float)screenWidth - 6.0F;

      // the per-row widths (name + mode) - the NEIGHBOUR widths, not rowH,
      // drive the glass stairs so the steps fuse into one seamless stack
      int[] widths = new int[n];
      String[] labels = new String[n];
      String[] modes = new String[n];
      for (int i = 0; i < n; i++) {
         String mode = modeOf(modules.get(i));
         String full = mode == null ? spaced(modules.get(i).getName()) : spaced(modules.get(i).getName()) + " " + mode;
         labels[i] = full;
         modes[i] = mode;
         widths[i] = Math.round(Text.width(full, 8.0F) + pad * 2.0F);
      }

      moduleListX = x - (float)widths[0];
      moduleListY = y;
      moduleListW = (float)widths[0];
      moduleListH = (float)n * rowH;

      for (int i = 0; i < n; i++) {
         Module module = modules.get(i);
         String name = spaced(module.getName());
         String mode = modes[i];
         float width = (float)widths[i];
         // frosted glass row (same lane as the ClickGUI glass; SplineStore does not render on mobile GL)
         // rows overlap by 1px and carry no ring so the stack reads as one fused glass block
         if (glassRows) {
            Draw.rect(context, x - width, y, width, rowH + 1.0F, 3.0F, com.zyrix.kynex.util.Colors.withAlpha(0xFF0B0E15, 0.35F));
            RasterStack.pushLane(context, x - width, y, width, rowH + 1.0F, 3.0F, 0.95F, 0.0F, false, Theme.ACCENT, false);
         }
         // the module name in the ACCENT -> SECONDARY ramp; a module with a
         // selected EnumSetting shows its mode in MUTED right after the name
         int nameColor = com.zyrix.kynex.util.Colors.lerp(Theme.ACCENT, Theme.SECONDARY, n <= 1 ? 0.0F : (float)i / (float)(n - 1));
         float penX = x - pad - Text.width(labels[i], 8.0F);
         Text.drawCentered(context, name, penX, y + rowH * 0.5F, 8.0F, nameColor);
         if (mode != null) {
            Text.drawCentered(context, mode, penX + Text.width(name + " ", 8.0F), y + rowH * 0.5F, 8.0F, Theme.MUTED);
         }

         y += rowH;
      }

      // one continuous ACCENT -> SECONDARY gradient band down the whole
      // stack's right edge (Draw.gradient, 2.5px so it never drops out)
      if (n > 0) {
         Draw.gradient(context, Math.round(x - 3.0F), Math.round(6.0F), 3, Math.round(n * rowH), 0, Theme.ACCENT, Theme.SECONDARY);
      }
   }

   /** The module's display label: the spaced name + the selected mode. */
   private static String fullLabel(Module module) {
      String name = spaced(module.getName());
      String mode = modeOf(module);
      return mode == null ? name : name + " " + mode;
   }

   /** The module's first selected EnumSetting value ("Single"), or null. */
   private static String modeOf(Module module) {
      for (com.zyrix.client.config.ConfigSetting setting : KynexBackend.settings(module)) {
         if (setting instanceof com.zyrix.client.config.EnumSetting enumSetting && !enumSetting.getOptions().isEmpty()) {
            return enumSetting.getOptions().get(Math.clamp(enumSetting.getValue(), 0, enumSetting.getOptions().size() - 1));
         }
      }

      return null;
   }

   /** Kynex-style spaced names ("KillAura" -> "Kill Aura"). */
   private static String spaced(String name) {
      if (name == null || name.indexOf(' ') >= 0) {
         return name;
      } else {
         StringBuilder builder = new StringBuilder();

         for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i > 0 && Character.isUpperCase(c)) {
               char prev = name.charAt(i - 1);
               boolean nextLower = i + 1 < name.length() && Character.isLowerCase(name.charAt(i + 1));
               if (Character.isLowerCase(prev) || Character.isDigit(prev) || (Character.isUpperCase(prev) && nextLower)) {
                  builder.append(' ');
               }
            }

            builder.append(c);
         }

         return builder.toString();
      }
   }
}
