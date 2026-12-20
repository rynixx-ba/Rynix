package com.zyrix.kynex.ui.clickgui;

import com.zyrix.kynex.backend.KynexBackend;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.GradientTable;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.StencilTable;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.component.BlendBuffer;
import com.zyrix.kynex.ui.component.Control;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;

/**
 * Kynex ui.clickgui.SplinePacker port: the sidebar - brand mark, sliding
 * category tabs (glass pill + accent bar + EASE_OUT_EXPO), enabled badges,
 * the user card with online pulse, and the settings gear button.
 */
public final class SplinePacker {
   private final Consumer<KynexBackend.Tab> onSelect;
   private final Runnable onSettings;
   private final List<ChromaGraph> tabs = new ArrayList<>();
   private final HaloStore pillY = new HaloStore(0.0F, 210, HaloStore.MipClock.EASE_OUT_EXPO);
   private final HaloStore pillH = new HaloStore(0.0F, 210, HaloStore.MipClock.EASE_OUT_EXPO);
   private boolean pillInit;
   private BlendBuffer settingsButton;
   private String selectedId;

   public SplinePacker(Consumer<KynexBackend.Tab> onSelect, Runnable onSettings) {
      this.onSelect = onSelect;
      this.onSettings = onSettings;
   }

   public void init(ShadeClock layout, Supplier<String> currentTab, ClickGui screen) {
      this.tabs.clear();
      this.pillInit = false;
      float scale = layout.scale();
      int inset = layout.sidebarInset() - ChromaGraph.iconInset(scale);
      int tabX = layout.x() + inset;
      int tabW = Math.max(1, layout.sidebarWidth() - 2 * inset);
      int tabH = layout.atLeastOne(22.0F);
      int stride = layout.atLeastOne(24.0F);
      int header = layout.atLeastOne(14.0F);
      int y = layout.contentY() + layout.scaled(4.0F) + header;
      boolean dividerPassed = false;
      List<KynexBackend.Tab> backendTabs = KynexBackend.tabs();

      for (int i = 0; i < backendTabs.size(); i++) {
         KynexBackend.Tab tab = backendTabs.get(i);
         if (i == KynexBackend.dividerIndex() && !dividerPassed) {
            dividerPassed = true;
            y += layout.scaled(4.0F) + header;
         }

         ChromaGraph widget = new ChromaGraph(tabX, y, tabW, tabH, scale, tab.id(), tab.icon(), tab.pngIcon(), tab.label(), () -> tab.id().equals(currentTab.get()), () -> this.onSelect.accept(tab));
         widget.active = true;
         this.tabs.add(widget);
         screen.add(widget);
         y += stride;
      }

      // the header gear: the adin-0.1 SETTINGS 3-layer icon (cp 25..27),
      // spinning a smooth 90deg while the settings page is open
      int gear = layout.atLeastOne(16.0F);
      this.settingsButton = BlendBuffer.icon(layout.right() - layout.scaled(14.0F) - gear, layout.y() + layout.scaled(11.0F), gear, scale, StencilTable.SETTINGS, () -> Theme.ROW, net.minecraft.text.Text.literal("Settings"), this.onSettings, () -> "SETTINGS".equals(currentTab.get()));
      this.settingsButton.active = true;
      screen.add(this.settingsButton);
   }

   public void setActive(boolean active) {
      for (ChromaGraph tab : this.tabs) {
         tab.active = active;
      }

      this.settingsButton.active = active;
   }

   public BlendBuffer settingsButton() {
      return this.settingsButton;
   }

   public List<ChromaGraph> tabs() {
      return this.tabs;
   }

   public void render(DrawContext context, ShadeClock layout, String currentTab) {
      this.drawBrand(context, layout);
      this.drawSectionHeaders(context, layout);
      this.drawUserCard(context, layout);
      this.drawSelectionPill(context, layout, currentTab);
   }

   /** Kynex foldTexel: the brand badge + wordmark. */
   private void drawBrand(DrawContext context, ShadeClock layout) {
      float scale = layout.scale();
      float mark = 22.0F * scale;
      float x = (float)layout.x() + 14.0F * scale;
      float y = (float)layout.y() + 8.0F * scale;
      // pointy-top hexagon (centre -> 6 vertices, three rhombus quads) + bold dark "Z"
      float cx = x + mark * 0.5F;
      float cy = y + mark * 0.5F;
      float rad = mark * 0.5F;
      com.zyrix.kynex.render.Point[] v = new com.zyrix.kynex.render.Point[6];
      for (int i = 0; i < 6; i++) {
         double ang = Math.toRadians(-90.0 + 60.0 * i);
         v[i] = new com.zyrix.kynex.render.Point(cx + (float)Math.cos(ang) * rad, cy + (float)Math.sin(ang) * rad, 0.0F);
      }

      com.zyrix.kynex.render.Point c = new com.zyrix.kynex.render.Point(cx, cy, 0.0F);
      org.joml.Matrix3x2f pose = new org.joml.Matrix3x2f(context.getMatrices());
      int[] faces = {
         com.zyrix.kynex.render.Opacity.apply(Colors.lerp(Theme.ACCENT, 0xFFFFFFFF, 0.22F)),
         com.zyrix.kynex.render.Opacity.apply(Theme.ACCENT),
         com.zyrix.kynex.render.Opacity.apply(Colors.lerp(Theme.ACCENT, 0xFF000000, 0.14F))
      };
      for (int i = 0; i < 6; i += 2) {
         com.zyrix.kynex.render.state.Submit.submit(context, new com.zyrix.kynex.render.state.ChromaLedger(
            pose, c, v[i], v[i + 1], v[(i + 2) % 6], faces[i / 2], Scissor.current()));
      }

      float zs = mark * 0.62F;
      float bold = 0.45F * scale;
      Text.drawCenteredX(context, "Z", cx - bold, cy, zs, Theme.ON_ACCENT);
      Text.drawCenteredX(context, "Z", cx + bold, cy, zs, Theme.ON_ACCENT);
      Text.drawCenteredX(context, "Z", cx, cy, zs, Theme.ON_ACCENT);
      float wordX = x + mark + 8.0F * scale;
      float wordY = y + mark * 0.5F;
      Text.drawCentered(context, "ZYRIX", wordX, wordY, 11.5F * scale, Theme.TEXT);
      Text.drawCentered(context, "ZYRIX", wordX + 0.35F * scale, wordY, 11.5F * scale, Theme.TEXT);
   }

   /** Kynex advanceTile: the section header labels above tab groups. */
   private void drawSectionHeaders(DrawContext context, ShadeClock layout) {
      if (!this.tabs.isEmpty()) {
         float scale = layout.scale();
         float x = (float)(layout.x() + layout.sidebarInset()) + 3.0F * scale;
         float size = layout.atLeastOne(14.0F);

         for (ChromaGraph tab : this.tabs) {
            if (KynexBackend.tab(tab.tabId()) != null && KynexBackend.dividerIndex() > 0) {
               int index = indexOf(tab);
               if (index == KynexBackend.dividerIndex()) {
                  Text.drawCentered(context, "EXTRAS", x, (float)tab.getY() - size * 0.5F, 6.0F * scale, Theme.MUTED);
                  break;
               }
            }
         }

         Text.drawCentered(context, "MODULES", x, (float)this.tabs.getFirst().getY() - size * 0.5F, 6.0F * scale, Theme.MUTED);
      }
   }

   private int indexOf(ChromaGraph tab) {
      for (int i = 0; i < this.tabs.size(); i++) {
         if (this.tabs.get(i) == tab) {
            return i;
         }
      }

      return -1;
   }

   /** Kynex bakeTexel: the user card with avatar, pulse dot and username. */
   private void drawUserCard(DrawContext context, ShadeClock layout) {
      float scale = layout.scale();
      float inset = (float)layout.sidebarInset();
      float width = (float)layout.sidebarWidth() - 2.0F * inset;
      float height = 32.0F * scale;
      float x = (float)layout.x() + inset;
      float y = (float)layout.bottom() - inset - height;
      RasterStack.pushLane(context, x, y, width, height, 7.0F * scale, -1.0F, 0.25F, true, Theme.ACCENT, false);
      String name = MinecraftClient.getInstance().getSession().getUsername();
      float avatar = 20.0F * scale;
      float avatarX = x + 6.0F * scale;
      float avatarY = y + (height - avatar) / 2.0F;
      Draw.rect(context, avatarX, avatarY, avatar, avatar, avatar / 2.0F, Theme.ACCENT);
      String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
      float initialSize = 9.0F * scale;
      Text.drawCentered(context, initial, avatarX + (avatar - Text.width(initial, initialSize)) / 2.0F, avatarY + avatar / 2.0F, initialSize, Theme.ON_ACCENT);
      float dot = 5.0F * scale;
      float dotX = avatarX + avatar - dot * 0.8F;
      float dotY = avatarY + avatar - dot * 0.8F;
      float pulse = (float)(System.currentTimeMillis() % 2000L) / 2000.0F;
      float ring = dot * (1.0F + 1.2F * pulse);
      Draw.rect(context, dotX + dot / 2.0F - ring / 2.0F, dotY + dot / 2.0F - ring / 2.0F, ring, ring, ring / 2.0F, Colors.withAlpha(-12723068, 0.32F * (1.0F - pulse)));
      Draw.bordered(context, dotX, dotY, dot, dot, dot / 2.0F, -12723068, Theme.ROW);
      // username on top, the small status line (singleplayer / server) below
      float nameX = avatarX + avatar + 6.0F * scale;
      float nameWidth = x + width - 5.0F * scale - nameX;
      Text.drawCentered(context, Text.fit(name, nameWidth, 7.0F * scale), nameX, y + height * 0.36F, 7.0F * scale, Theme.TEXT);
      net.minecraft.client.network.ServerInfo server = MinecraftClient.getInstance().getCurrentServerEntry();
      String status = MinecraftClient.getInstance().isInSingleplayer() || server == null ? "Singleplayer" : (server.name == null || server.name.isBlank() ? server.address : server.name);
      Text.drawCentered(context, Text.fit(status, nameWidth, 5.5F * scale), nameX, y + height * 0.74F, 5.5F * scale, Theme.MUTED);
   }

   /** Kynex resolveAtlas: the sliding selection pill + accent bar. */
   private void drawSelectionPill(DrawContext context, ShadeClock layout, String currentTab) {
      ChromaGraph selected = null;

      for (ChromaGraph tab : this.tabs) {
         if (tab.tabId().equals(currentTab)) {
            selected = tab;
         }
      }

      if (selected != null) {
         if (!this.pillInit) {
            // Only snap after a layout rebuild (init / resize). Tab switches
            // keep the HaloStore running so the selection pill really slides.
            this.pillY.snap((float)selected.getY());
            this.pillH.snap((float)selected.getWidth());
            this.pillInit = true;
         }

         this.pillY.to((float)selected.getY());
         this.pillH.to((float)selected.getWidth());
         float pillY = this.pillY.current();
         float pillHeight = (float)selected.getHeight() * (1.0F + 0.16F * this.pillY.remaining());
         float top = pillY - (pillHeight - (float)selected.getHeight()) * 0.5F;
         RasterStack.pushLane(context, (float)selected.getX(), top, this.pillH.current(), (float)Math.round(pillHeight), 6.0F * layout.scale(), 0.6F, 0.9F, true, Theme.ACCENT, false);
         float bar = Math.max(1.0F, 2.0F * layout.scale());
         Draw.rect(context, (float)selected.getX(), top + pillHeight * 0.22F, bar, pillHeight * 0.56F, bar / 2.0F, Theme.ACCENT);

         for (ChromaGraph tab : this.tabs) {
            float center = (float)tab.getY() + (float)tab.getHeight() * 0.5F;
            tab.setOnPill(center >= pillY && center < pillY + (float)selected.getHeight());
         }
      }
   }
}
