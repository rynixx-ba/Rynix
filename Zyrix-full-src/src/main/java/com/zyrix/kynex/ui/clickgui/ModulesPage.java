package com.zyrix.kynex.ui.clickgui;

import ai.auth.Module;
import com.zyrix.kynex.backend.KynexBackend;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.GradientTable;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.StencilTable;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.kynex.TintQueue;
import com.zyrix.kynex.util.Colors;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ColorSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.config.FavoriteModuleStore;
import com.zyrix.client.config.IntegerSetting;
import com.zyrix.client.config.KeybindSetting;
import com.zyrix.client.config.RangeSetting;
import com.zyrix.client.utils.IconsPngType;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.input.KeyInput;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


/**
 * Kynex ui.clickgui.page.HaloClock port: a TWO column module card grid and an
 * inline full-width settings accordion that opens right under the card's row
 * and slides every row below it down (180ms), no modal and no dimming.
 */
public final class ModulesPage implements Page {
   /** The module card metrics (36px card + 6px gap = 42px stride). */
   private static final float CARD_HEIGHT = 36.0F;
   private static final float ROW_STRIDE = 42.0F;
   private static final float SLIDER_WIDTH = 80.0F;
   private static final float CARD_RADIUS = 6.0F;
   private static final float TOGGLE_WIDTH = 24.0F;
   private static final float TOGGLE_HEIGHT = 12.0F;
   private static final float GEAR_SIZE = 16.0F;
   private static final float STAR_SIZE = 10.0F;
   /** The inline settings panel metrics. */
   private static final float PANEL_RADIUS = 6.0F;
   private static final float PANEL_PADDING = 6.0F;
   private static final float PANEL_SIDE = 8.0F;
   private static final float CELL_HEIGHT = 22.0F;
   private static final float CELL_STRIDE = 24.0F;
   private static final int MAX_SETTING_ROWS = 6;
   private static final int PANEL_REVEAL_MILLIS = 180;
   private static final int ROW_STAGGER_MILLIS = 22;

   private static final String[] FILTER_LABELS = {"All", "Enabled", "Pinned"};
   private int countEnabled;
   private int countPinned;
   /** 0 = All, 1 = Enabled, 2 = Pinned. */
   private int filterMode;
   private Module hoverSoundModule;

   private final ClickGui gui;
   private final Map<Module, HaloStore> gearSpin = new HashMap<>();
   private final Map<Module, HaloStore> thumbSlide = new HashMap<>();
   private String tabId = "COMBAT";
   private String query = "";
   private float scroll;
   private long tabSwitchClock = System.currentTimeMillis();
   private int cardHeight;
   private int cardWidth;
   private int rowStride;
   private int gap;
   private ShadeClock layout;
   private Module listeningBind;
   /** A keybind SETTING row in the panel listening for its own new key. */
   private KeybindSetting listeningSetting;
   /** The (i) tooltip drawn after the scissored list pass. */
   private String pendingTooltip;
   private float tooltipX;
   private float tooltipY;
   private float lastMouseX;
   private float lastMouseY;

   // ---- the inline accordion state ----
   /** The module whose settings panel is open (or closing); null when none. */
   private Module expandModule;
   private boolean closing;
   private final HaloStore expand = new HaloStore(0.0F, PANEL_REVEAL_MILLIS, HaloStore.MipClock.EASE_OUT_EXPO);
   private long expandClock;
   private long closeClock;
   /** The panel's own setting-row scroll (in 2-setting rows) when there are more than fit. */
   private int rowScroll;
   /** Non-null while the color editor replaces the setting grid. */
   private ColorSetting colorEditor;
   /** The setting whose slider is dragged ("R"/"G"/"B"/"A" inside the color editor). */
   private String draggingSetting;
   private float dragBarX;
   private float dragBarW;

   public ModulesPage(ClickGui gui) {
      this.gui = gui;
   }

   public void setTab(String tabId) {
      if (!tabId.equals(this.tabId)) {
         this.tabId = tabId;
         this.tabSwitchClock = System.currentTimeMillis();
         this.scroll = 0.0F;
         this.closeNow();
      }
   }

   public void setQuery(String query) {
      if (!query.equals(this.query)) {
         this.query = query;
         this.tabSwitchClock = System.currentTimeMillis();
         this.closeNow();
      }
   }

   /** Closes the panel with the slide-up animation. */
   public void dismissPopup() {
      if (this.expandModule != null && !this.closing) {
         this.closing = true;
         this.closeClock = System.currentTimeMillis();
         this.expand.to(0.0F);
         this.draggingSetting = null;
         this.colorEditor = null;
      }

      this.listeningBind = null;
      this.listeningSetting = null;
   }

   /** Drops the panel immediately (the module list itself changed). */
   private void closeNow() {
      this.expandModule = null;
      this.closing = false;
      this.expand.snap(0.0F);
      this.colorEditor = null;
      this.draggingSetting = null;
      this.listeningBind = null;
      this.listeningSetting = null;
   }

   /** True while the settings panel is open and interactive. */
   public boolean hasPopup() {
      return this.expandModule != null && !this.closing;
   }

   /** Opens (never closes) the settings panel of {@code module}. */
   public void openSettings(Module module) {
      if (this.expandModule != module || this.closing) {
         this.toggleExpand(module);
      }
   }

   private void toggleExpand(Module module) {
      this.listeningBind = null;
      this.listeningSetting = null;
      if (this.expandModule == module && !this.closing) {
         this.dismissPopup();
         return;
      }

      this.expandModule = module;
      this.closing = false;
      this.rowScroll = 0;
      this.colorEditor = null;
      this.draggingSetting = null;
      this.expandClock = System.currentTimeMillis();
      // Animate from whatever height the panel is currently at: a fast
      // close->reopen (or switching modules mid-close) must not jump to 0.
      this.expand.to(1.0F);
      this.gui.requestWidgetFocus();
   }

   @Override
   public void init(ShadeClock layout) {
      this.layout = layout;
      this.gap = layout.atLeastOne(ShadeClock.GAP);
      this.cardWidth = (layout.rowWidth() - this.gap) / 2;
      this.cardHeight = layout.atLeastOne(CARD_HEIGHT);
      this.rowStride = layout.atLeastOne(ROW_STRIDE);
   }

   // ------------------------------------------------------------------
   // geometry shared by drawing AND hit-testing (they must never diverge)
   // ------------------------------------------------------------------

   private float headerCenterY() {
      return (float)this.layout.contentY() + 8.0F * this.layout.scale();
   }

   private String filterLabel(int i) {
      return switch (i) {
         case 1 -> "Enabled " + this.countEnabled;
         case 2 -> "Pinned " + this.countPinned;
         default -> FILTER_LABELS[0];
      };
   }

   /** The tab pill geometry: {x, width} of filter tab {@code i}. */
   private float[] filterTab(int i) {
      float scale = this.layout.scale();
      float size = 6.5F * scale;
      float x = (float)this.layout.rowX();
      for (int k = 0; k < i; k++) {
         x += Text.width(this.filterLabel(k), size) + 12.0F * scale + 4.0F * scale;
      }

      return new float[]{x, Text.width(this.filterLabel(i), size) + 12.0F * scale};
   }

   private void drawFilterTabs(DrawContext context, int mouseX, int mouseY, float alpha) {
      float scale = this.layout.scale();
      float size = 6.5F * scale;
      float h = 11.0F * scale;
      float y = this.headerCenterY() - h / 2.0F;
      com.zyrix.kynex.render.Opacity.with(alpha, () -> {
         for (int i = 0; i < FILTER_LABELS.length; i++) {
            float[] tab = this.filterTab(i);
            boolean active = i == this.filterMode;
            boolean hovered = (float)mouseX >= tab[0] && (float)mouseX < tab[0] + tab[1] && (float)mouseY >= y && (float)mouseY < y + h;
            if (active) {
               Draw.bordered(context, tab[0], y, tab[1], h, h / 2.0F, Colors.withAlpha(Theme.ACCENT, 0.25F), Theme.ACCENT);
            } else {
               Draw.bordered(context, tab[0], y, tab[1], h, h / 2.0F, Colors.withAlpha(Theme.CONTROL, 0.6F), hovered ? Theme.MUTED : Theme.TOGGLE_OFF_BORDER);
            }

            Text.drawCenteredX(context, this.filterLabel(i), tab[0] + tab[1] / 2.0F, y + h / 2.0F, size, active ? Theme.TEXT : Theme.MUTED);
         }
      });
   }

   private float listTop() {
      return (float)(this.layout.contentY() + this.layout.padding() + Math.round(10.0F * this.layout.scale()));
   }

   private int listBottom() {
      return this.layout.bottom() - this.layout.padding();
   }

   /** The slide distance applied to every row below the expanded one. */
   private float shift(List<Module> modules) {
      if (this.expandModule == null || modules.indexOf(this.expandModule) < 0) {
         return 0.0F;
      }

      return this.expand.current() * (this.panelHeight() + (float)(this.rowStride - this.cardHeight));
   }

   private float rowTop(int row, int expandedRow, float shift) {
      float top = this.listTop() + row * (float)this.rowStride - this.scroll;
      return expandedRow >= 0 && row > expandedRow ? top + shift : top;
   }

   private float cardX(int index) {
      return (float)this.layout.rowX() + (index % 2) * (float)(this.cardWidth + this.gap);
   }

   private float panelHeight() {
      float scale = this.layout.scale();
      List<ConfigSetting> settings = KynexBackend.settings(this.expandModule);
      int low = (settings.size() + 1) / 2;
      int shown = Math.min(low, MAX_SETTING_ROWS);
      float pad = PANEL_PADDING * scale;
      float step = CELL_STRIDE * scale;
      float height = 2.0F * pad + (1 + shown) * step - 2.0F * scale;
      for (ConfigSetting setting : settings) {
         if (setting instanceof ColorSetting) {
            height = Math.max(height, 2.0F * pad + 5.0F * step - 2.0F * scale);
            break;
         }
      }

      return height;
   }

   private int visibleLowRows(float panelHeight) {
      float scale = this.layout.scale();
      return Math.max(1, Math.round((panelHeight + 2.0F * scale - 2.0F * PANEL_PADDING * scale) / (CELL_STRIDE * scale)) - 1);
   }

   /** The panel's full rect {x, y, w, h} (un-animated height), or null. */
   private float[] panelRect(List<Module> modules) {
      if (this.expandModule == null) {
         return null;
      }

      int index = modules.indexOf(this.expandModule);
      if (index < 0) {
         return null;
      }

      float y = this.listTop() + (index / 2) * (float)this.rowStride - this.scroll + (float)this.rowStride;
      return new float[]{(float)this.layout.rowX(), y, (float)this.layout.rowWidth(), this.panelHeight()};
   }

   @Override
   public void draw(DrawContext context, ShadeClock layout, int mouseX, int mouseY, float delta, float contentAlpha) {
      this.init(layout);
      this.lastMouseX = (float)mouseX;
      this.lastMouseY = (float)mouseY;
      if (this.closing && this.expand.current() <= 0.0F) {
         this.closeNow();
      }

      List<Module> modules = this.filtered();
      List<Module> allInTab = this.filtered(false);
      if (this.expandModule != null && modules.indexOf(this.expandModule) < 0) {
         this.closeNow();
      }

      float scale = layout.scale();
      // the "<total> modules · <enabled> enabled" strip above the list
      int enabledCount = 0;
      this.countPinned = 0;
      for (Module module : allInTab) {
         if (module.isEnabled()) {
            enabledCount++;
         }

         if (FavoriteModuleStore.isFavorite(module)) {
            this.countPinned++;
         }
      }

      this.countEnabled = enabledCount;

      String header = allInTab.size() + " modules · " + enabledCount + " enabled";
      float headerSize = 6.5F * scale;
      float headerCenterY = this.headerCenterY();
      Text.drawCentered(context, header, (float)layout.right() - (float)layout.padding() - Text.width(header, headerSize), headerCenterY, headerSize, Theme.MUTED);
      this.drawFilterTabs(context, mouseX, mouseY, contentAlpha);

      float contentH = (float)layout.contentHeight() - layout.padding() * 2.0F - 10.0F * scale;
      int rows = (modules.size() + 1) / 2;
      float shift = this.shift(modules);
      float maxScroll = Math.max(0.0F, rows * (float)this.rowStride + shift - contentH);
      this.scroll = Math.clamp(this.scroll, 0.0F, maxScroll);
      // the whole list fades in together (~180ms)
      float appear = Math.clamp((float)(System.currentTimeMillis() - this.tabSwitchClock) / 180.0F, 0.0F, 1.0F);
      int expandedRow = this.expandModule == null ? -1 : modules.indexOf(this.expandModule) / 2;
      float[] panel = this.panelRect(modules);
      // clip from the list top so scrolled cards never draw over the filter tabs / header
      int clipTop = (int)this.listTop();
      ScreenRect clip = new ScreenRect(layout.contentX(), clipTop, layout.contentWidth(), this.listBottom() - clipTop);
      Scissor.clip(clip, () -> {
         for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            float x = this.cardX(i);
            float y = this.rowTop(i / 2, expandedRow, shift);
            // only cards outside the visible area are skipped
            if (y + (float)this.cardHeight < this.listTop() || y > (float)this.listBottom()) {
               continue;
            }

            this.drawCard(context, module, x, y, (float)this.cardWidth, (float)this.cardHeight, appear, contentAlpha, mouseX, mouseY);
         }

         if (panel != null) {
            this.drawPanel(context, panel, contentAlpha);
         }
      });

      // the (i) tooltip floats above the clipped list
      if (this.pendingTooltip != null) {
         float tipSize = 6.0F * scale;
         float tipW = Text.width(this.pendingTooltip, tipSize) + 10.0F * scale;
         float tipH = 11.0F * scale;
         float tipX = Math.min(this.tooltipX, (float)layout.right() - (float)layout.padding() - tipW);
         Draw.bordered(context, tipX, this.tooltipY, tipW, tipH, 3.0F * scale, Theme.OVERLAY, Theme.POPUP_BORDER);
         Text.drawCenteredX(context, this.pendingTooltip, tipX + tipW / 2.0F, this.tooltipY + tipH / 2.0F, tipSize, Theme.TEXT);
         this.pendingTooltip = null;
      }
   }

   private void drawCard(DrawContext context, Module module, float x, float y, float width, float height, float appear, float alpha, int mouseX, int mouseY) {
      com.zyrix.kynex.render.Opacity.with(appear * alpha, () -> {
         float scale = this.layout.scale();
         boolean inList = (float)mouseY >= this.listTop() && (float)mouseY < (float)this.listBottom();
         boolean hovered = inList && (float)mouseX >= x && (float)mouseX < x + width && (float)mouseY >= y && (float)mouseY < y + height;
         boolean on = module.isEnabled();
         if (hovered && this.hoverSoundModule != module) {
            this.hoverSoundModule = module;
            UiSounds.hover();
         } else if (!hovered && this.hoverSoundModule == module) {
            this.hoverSoundModule = null;
         }

         boolean expanded = this.expandModule == module && !this.closing;
         // dark underlay so busy terrain behind the glass never hurts readability
         Draw.rect(context, x, y, width, height, CARD_RADIUS * scale, Colors.withAlpha(0xFF0B0E15, 0.42F));
         int ring = on || expanded ? Theme.ACCENT : (hovered ? Colors.lerp(Theme.TOGGLE_OFF_BORDER, Theme.ACCENT, 0.5F) : Theme.TOGGLE_OFF_BORDER);
         if (ClickGui.lowFx) {
            Draw.bordered(context, x, y, width, height, CARD_RADIUS * scale, Colors.withAlpha(0xFF141824, 0.92F), ring);
         } else {
            // frosted Kynex lane, or the refractive Liquid Glass quad when that surface is active
            TintQueue.surface(context, x, y, width, height, CARD_RADIUS * scale, GlassTuning.opacity, GlassTuning.rim, true, ring);
         }

         if (on) {
            // enabled modules carry a faint accent wash
            Draw.rect(context, x, y, width, height, CARD_RADIUS * scale, Colors.withAlpha(Theme.ACCENT, 0.07F));
         }

         if (hovered) {
            Draw.rect(context, x, y, width, height, CARD_RADIUS * scale, 0x12FFFFFF);
         }

         // the thin accent rail on the card's left edge (60% of its height)
         if (on) {
            Draw.rect(context, x + 4.0F * scale, y + height * 0.2F, 2.0F * scale, height * 0.6F, 1.0F * scale, Theme.ACCENT);
         }

         // right cluster: [star] [gear] [toggle]; its left edge bounds line 1
         float midY = y + height / 2.0F;
         float pillW = TOGGLE_WIDTH * scale;
         float pillH = TOGGLE_HEIGHT * scale;
         float pillX = x + width - 8.0F * scale - pillW;
         float pillY = midY - pillH / 2.0F;
         int gear = Math.round(GEAR_SIZE * scale);
         float gearX = pillX - 5.0F * scale - gear;
         float gearY = midY - gear / 2.0F;
         int star = Math.round(STAR_SIZE * scale);
         float starX = gearX - star - 5.0F * scale;
         float starY = midY - star / 2.0F;

         // line 1 (left): the module name + the round (i) + the mode pill,
         // trimmed so they never run under the right-hand cluster
         float textX = x + 10.0F * scale;
         float line1Y = y + height * 0.32F;
         float avail = starX - 6.0F * scale - textX;
         float nameSize = 8.0F * scale;
         float infoSize = 9.0F * scale;
         String mode = this.cardModeOf(module);
         float modeSize = 5.5F * scale;
         float modeH = 8.0F * scale;
         float modeBudget = mode == null ? 0.0F : Math.min(Text.width(mode, modeSize) + 8.0F * scale, avail * 0.35F);
         if (mode != null && modeBudget < 16.0F * scale) {
            mode = null;
            modeBudget = 0.0F;
         }

         float nameMax = Math.max(18.0F * scale, avail - infoSize - 4.0F * scale - (mode == null ? 0.0F : modeBudget + 4.0F * scale));
         String shownName = Text.fit(module.getName(), nameMax, nameSize);
         int nameColor = on ? Theme.TEXT : Theme.MUTED;
         String q = this.query == null ? "" : this.query.trim().toLowerCase(Locale.ROOT);
         int hit = q.isEmpty() ? -1 : shownName.toLowerCase(Locale.ROOT).indexOf(q);
         if (hit < 0) {
            Text.drawCentered(context, shownName, textX, line1Y, nameSize, nameColor);
         } else {
            String pre = shownName.substring(0, hit);
            String mid = shownName.substring(hit, hit + q.length());
            String post = shownName.substring(hit + q.length());
            float preW = Text.width(pre, nameSize);
            float midW = Text.width(mid, nameSize);
            Text.drawCentered(context, pre, textX, line1Y, nameSize, nameColor);
            Text.drawCentered(context, mid, textX + preW, line1Y, nameSize, Theme.ACCENT);
            Text.drawCentered(context, post, textX + preW + midW, line1Y, nameSize, nameColor);
         }
         float nameW = Text.width(shownName, nameSize);
         float infoX = textX + nameW + 4.0F * scale;
         float infoY = line1Y - infoSize / 2.0F;
         boolean onInfo = inList && (float)mouseX >= infoX && (float)mouseX < infoX + infoSize && (float)mouseY >= infoY && (float)mouseY < infoY + infoSize;
         Draw.bordered(context, infoX, infoY, infoSize, infoSize, infoSize / 2.0F, Colors.withAlpha(Theme.CONTROL, 0.7F), onInfo ? Theme.ACCENT : Theme.MUTED);
         Text.drawCenteredX(context, "i", infoX + infoSize / 2.0F, infoY + infoSize / 2.0F, 6.0F * scale, onInfo ? Theme.ACCENT : Theme.MUTED);
         if (onInfo) {
            int settingsCount = KynexBackend.settings(module).size();
            this.pendingTooltip = (on ? "Enabled" : "Disabled") + " · " + settingsCount + " settings · Bind: " + (module.getBindKey() < 0 ? "None" : keyName(module.getBindKey()));
            this.tooltipX = infoX;
            this.tooltipY = infoY + infoSize + 3.0F * scale;
         }

         if (mode != null) {
            float modeX = infoX + infoSize + 4.0F * scale;
            String shownMode = Text.fit(mode, modeBudget - 8.0F * scale, modeSize);
            float modeW = Text.width(shownMode, modeSize) + 8.0F * scale;
            float modeY = line1Y - modeH / 2.0F;
            Draw.bordered(context, modeX, modeY, modeW, modeH, modeH / 2.0F, Colors.withAlpha(Theme.CONTROL, 0.75F), Theme.TOGGLE_OFF_BORDER);
            Text.drawCenteredX(context, shownMode, modeX + modeW / 2.0F, modeY + modeH / 2.0F, modeSize, Theme.MUTED);
         }

         // line 2 (left): the "Bind: ..." chip
         int bind = module.getBindKey();
         boolean listening = this.listeningBind == module;
         String bindLabel = "Bind: " + (listening ? "..." : (bind < 0 ? "None" : keyName(bind)));
         float bindSize = 6.5F * scale;
         float bindW = Text.width(bindLabel, bindSize) + 8.0F * scale;
         float bindH = 10.0F * scale;
         float bindY = y + height * 0.60F;
         Draw.rect(context, textX, bindY, bindW, bindH, bindH / 2.0F, Colors.withAlpha(listening ? Theme.ACCENT : Theme.CONTROL, 0.55F));
         Text.drawCenteredX(context, bindLabel, textX + bindW / 2.0F, bindY + bindH / 2.0F, bindSize, listening ? Theme.ON_ACCENT : Theme.MUTED);

         // the bordered toggle with an inset round thumb
         Draw.bordered(context, pillX, pillY, pillW, pillH, pillH / 2.0F, on ? Theme.ACCENT : Theme.TOGGLE_OFF, on ? Theme.ACCENT : offRing());
         float thumbInset = 2.0F * scale;
         float thumbSize = pillH - 4.0F * scale;
         HaloStore slide = this.thumbSlide.computeIfAbsent(module, m -> new HaloStore(on ? 1.0F : 0.0F, 160, HaloStore.MipClock.EASE_OUT_EXPO));
         slide.to(on ? 1.0F : 0.0F);
         float thumbX = pillX + thumbInset + (pillW - 2.0F * thumbInset - thumbSize) * slide.current();
         Draw.rect(context, thumbX, pillY + (pillH - thumbSize) / 2.0F, thumbSize, thumbSize, thumbSize / 2.0F, on ? 0xFFFFFFFF : offThumb());

         // the 2-color gear: spins 90deg while its panel is open
         HaloStore spin = this.gearSpin.computeIfAbsent(module, m -> new HaloStore(0.0F, 220, HaloStore.MipClock.EASE_OUT_EXPO));
         spin.to(expanded ? 1.0F : 0.0F);
         GradientTable.rotateAbout(context, gearX + gear / 2.0F, gearY + gear / 2.0F, spin.current() * (float)(Math.PI * 0.5), () ->
            Draw.icon(context, StencilTable.SETTINGS, gearX, gearY, (float)gear, Theme.MUTED, Theme.ACCENT, Theme.TEXT));

         // the favorite star: hidden by default, shown while hovering the
         // card, gold once pinned
         boolean favorite = FavoriteModuleStore.isFavorite(module);
         if (favorite || hovered) {
            boolean onStar = (float)mouseX >= starX && (float)mouseX < starX + (float)star && (float)mouseY >= starY && (float)mouseY < starY + (float)star;
            int starColor = favorite ? 0xFFFBBF24 : (onStar ? Theme.TEXT : Theme.MUTED);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, IconsPngType.FAVORITES.getIdentifier(), Math.round(starX), Math.round(starY), 0.0F, 0.0F, star, star, star, star, com.zyrix.kynex.render.Opacity.apply(starColor));
         }
      });
   }

   // ------------------------------------------------------------------
   // the inline settings panel
   // ------------------------------------------------------------------

   /** Brighter OFF-state ring / thumb so disabled toggles stay visible on dark glass. */
   private static int offRing() {
      return Colors.lerp(Theme.TOGGLE_OFF_BORDER, Theme.MUTED, 0.55F);
   }

   /** A lighter slider track so the unfilled part stays visible on dark glass. */
   private static int trackColor() {
      return Colors.lerp(Theme.TRACK, Theme.MUTED, 0.35F);
   }

   private static int offThumb() {
      return Colors.lerp(Theme.THUMB_OFF, Theme.MUTED, 0.65F);
   }

   private float stagger(int index) {
      if (this.closing) {
         // Stagger the rows out too (top first) instead of dropping them all at once.
         return 1.0F - Math.clamp((float)(System.currentTimeMillis() - this.closeClock - (long)(index * ROW_STAGGER_MILLIS)) / (float)PANEL_REVEAL_MILLIS, 0.0F, 1.0F);
      }

      return Math.clamp((float)(System.currentTimeMillis() - this.expandClock - (long)(index * ROW_STAGGER_MILLIS)) / (float)PANEL_REVEAL_MILLIS, 0.0F, 1.0F);
   }

   private float colW(float panelW, float scale) {
      return (panelW - 24.0F * scale) / 2.0F;
   }

   private void drawPanel(DrawContext context, float[] panel, float contentAlpha) {
      float reveal = this.expand.current();
      if (reveal <= 0.0F) {
         return;
      }

      float scale = this.layout.scale();
      float px = panel[0];
      float py = panel[1];
      float pw = panel[2];
      float visibleH = panel[3] * reveal;
      Module module = this.expandModule;
      com.zyrix.kynex.render.Opacity.with(Math.min(1.0F, reveal * contentAlpha), () -> {
         Draw.rect(context, px, py, pw, visibleH, PANEL_RADIUS * scale, Colors.withAlpha(0xFF0B0E15, 0.52F));
         if (ClickGui.lowFx) {
            Draw.bordered(context, px, py, pw, visibleH, PANEL_RADIUS * scale, Colors.withAlpha(0xFF141824, 0.94F), Theme.POPUP_BORDER);
         } else {
            TintQueue.surface(context, px, py, pw, visibleH, PANEL_RADIUS * scale, GlassTuning.opacity, GlassTuning.rim, true, Theme.POPUP_BORDER);
         }

         ScreenRect clip = new ScreenRect(Math.round(px), Math.round(py), Math.round(pw), Math.round(visibleH));
         Scissor.clip(clip, () -> {
            if (this.colorEditor != null) {
               this.drawColorEditor(context, px, py, pw, scale);
            } else {
               this.drawSettingGrid(context, module, px, py, pw, panel[3], scale);
            }
         });
      });
   }

   private void drawSettingGrid(DrawContext context, Module module, float px, float py, float pw, float fullH, float scale) {
      float pad = PANEL_PADDING * scale;
      float side = PANEL_SIDE * scale;
      float step = CELL_STRIDE * scale;
      float cell = CELL_HEIGHT * scale;
      float top = py + pad;
      float left = px + side;
      float inner = pw - 2.0F * side;
      float colW = this.colW(pw, scale);
      List<ConfigSetting> settings = KynexBackend.settings(module);

      // row 0 (full width): "Keybind" left; [key] [Toggle/Hold] right
      float shown0 = this.stagger(0);
      com.zyrix.kynex.render.Opacity.with(shown0, () -> {
         float midY = top + cell / 2.0F;
         Text.drawCentered(context, "Keybind", left, midY, 7.0F * scale, Theme.TEXT);
         float btnH = 14.0F * scale;
         float modeW = 40.0F * scale;
         float keyW = 46.0F * scale;
         float modeX = left + inner - modeW;
         float keyX = modeX - 4.0F * scale - keyW;
         boolean listening = this.listeningBind == module;
         int bind = module.getBindKey();
         String bindLabel = listening ? "..." : (bind < 0 ? "None" : keyName(bind));
         Draw.bordered(context, keyX, midY - btnH / 2.0F, keyW, btnH, btnH / 2.0F, listening ? Colors.withAlpha(Theme.ACCENT, 0.35F) : Theme.CONTROL, listening ? Theme.ACCENT : Theme.TOGGLE_OFF_BORDER);
         Text.drawCenteredX(context, Text.fit(bindLabel, keyW - 6.0F * scale, 6.5F * scale), keyX + keyW / 2.0F, midY, 6.5F * scale, listening ? Theme.ACCENT : Theme.MUTED);
         boolean hold = module.getBindMode() == Module.BindMode.HOLD;
         boolean switchable = this.holdSetting(module) != null;
         Draw.bordered(context, modeX, midY - btnH / 2.0F, modeW, btnH, btnH / 2.0F, Theme.CONTROL, hold ? Theme.ACCENT : Theme.TOGGLE_OFF_BORDER);
         Text.drawCenteredX(context, hold ? "Hold" : "Toggle", modeX + modeW / 2.0F, midY, 6.0F * scale, hold ? Theme.ACCENT : (switchable ? Theme.TEXT : Theme.DIM));
      });

      int low = (settings.size() + 1) / 2;
      int visible = this.visibleLowRows(fullH);
      for (int r = 0; r < visible; r++) {
         int lowIndex = r + this.rowScroll;
         if (lowIndex >= low) {
            break;
         }

         float shown = this.stagger(r + 1);
         float cellY = top + (1 + r) * step;
         for (int col = 0; col < 2; col++) {
            int index = lowIndex * 2 + col;
            if (index >= settings.size() || shown <= 0.0F) {
               continue;
            }

            ConfigSetting setting = settings.get(index);
            float cellX = left + col * (colW + side);
            com.zyrix.kynex.render.Opacity.with(shown, () -> this.drawSetting(context, setting, cellX, cellY, colW, cell, scale));
         }
      }

      if (low > visible) {
         // a thin scrollbar on the panel's right edge
         float trackX = px + pw - 4.0F * scale;
         float trackTop = top + step;
         float trackH = visible * step - 2.0F * scale;
         Draw.rect(context, trackX, trackTop, 2.0F * scale, trackH, scale, Colors.withAlpha(Theme.TRACK, 0.6F));
         float thumbH = Math.max(8.0F * scale, trackH * visible / (float)low);
         float thumbY = trackTop + (trackH - thumbH) * (this.rowScroll / (float)Math.max(1, low - visible));
         Draw.rect(context, trackX, thumbY, 2.0F * scale, thumbH, scale, Theme.ACCENT);
      }
   }

   private void drawColorEditor(DrawContext context, float px, float py, float pw, float scale) {
      float pad = PANEL_PADDING * scale;
      float side = PANEL_SIDE * scale;
      float step = CELL_STRIDE * scale;
      float cell = CELL_HEIGHT * scale;
      float x = px + side;
      float width = pw - 2.0F * side;
      int color = this.colorEditor.getColor();
      float rowY = py + pad;
      // the preview row doubles as the back button
      float swatch = 9.0F * scale;
      Draw.rect(context, x + width - 4.0F * scale - swatch, rowY + (cell - swatch) / 2.0F, swatch, swatch, 2.0F, color);
      Text.drawCentered(context, Text.fit("< " + this.colorEditor.getSettingName(), width - swatch - 12.0F * scale, 7.0F * scale), x, rowY + cell * 0.5F, 7.0F * scale, Theme.TEXT);
      rowY += step;

      String[] channels = new String[]{"R", "G", "B", "A"};
      int[] values = new int[]{color >>> 16 & 0xFF, color >>> 8 & 0xFF, color & 0xFF, color >>> 24 & 0xFF};
      int[] tints = new int[]{0xFFEF4444, 0xFF22C55E, 0xFF3B82F6, Theme.MUTED};
      for (int c = 0; c < 4; c++) {
         this.drawChannelRow(context, channels[c], values[c], tints[c], x, rowY, width, cell, scale);
         rowY += step;
      }
   }

   private void drawChannelRow(DrawContext context, String label, int value, int tint, float x, float y, float width, float height, float scale) {
      Text.drawCentered(context, label, x, y + height * 0.5F, 6.5F * scale, tint);
      float barW = SLIDER_WIDTH * scale;
      float barH = 4.0F * scale;
      float barX = x + width - 4.0F * scale - barW;
      float barY = y + height / 2.0F - barH / 2.0F;
      Draw.rect(context, barX, barY, barW, barH, barH / 2.0F, trackColor());
      Draw.rect(context, barX, barY, barW * (float)value / 255.0F, barH, barH / 2.0F, tint);
      float thumb = 7.0F * scale;
      Draw.rect(context, barX + barW * ((float)value / 255.0F) - thumb / 2.0F, barY + barH / 2.0F - thumb / 2.0F, thumb, thumb, thumb / 2.0F, 0xFFFFFFFF);
      String text = "" + value;
      Text.drawCentered(context, text, barX - 4.0F * scale - Text.width(text, 6.0F * scale), y + height * 0.5F, 6.0F * scale, Theme.MUTED);
   }

   private void drawSetting(DrawContext context, ConfigSetting setting, float x, float y, float width, float height, float scale) {
      float size = 7.0F * scale;
      String name = setting.getSettingName();
      String kind = KynexBackend.kind(setting);
      float labelBudget = "range".equals(kind) ? width * 0.36F : width * 0.5F;
      Text.drawCentered(context, Text.fit(name, labelBudget, size), x, y + height * 0.5F, size, Theme.TEXT);
      float cx = x + width - 4.0F * scale;
      switch (kind) {
         case "boolean" -> {
            BooleanSetting bool = (BooleanSetting)setting;
            float pillW = 16.0F * scale;
            float pillH = 9.0F * scale;
            float pillX = cx - pillW;
            float pillY = y + (height - pillH) / 2.0F;
            boolean boolOn = bool.isEnabled();
            if (boolOn) {
               Draw.rect(context, pillX, pillY, pillW, pillH, pillH / 2.0F, Theme.ACCENT);
            } else {
               Draw.bordered(context, pillX, pillY, pillW, pillH, pillH / 2.0F, Theme.TOGGLE_OFF, offRing());
            }

            float inset = 1.5F * scale;
            float thumbD = pillH - inset * 2.0F;
            float thumbX = boolOn ? pillX + pillW - inset - thumbD : pillX + inset;
            Draw.rect(context, thumbX, pillY + inset, thumbD, thumbD, thumbD / 2.0F, boolOn ? 0xFFFFFFFF : offThumb());
         }
         case "integer" -> {
            IntegerSetting intSetting = (IntegerSetting)setting;
            float t = (float)(intSetting.getValue() - intSetting.getMinValue()) / (float)Math.max(1, intSetting.getMaxValue() - intSetting.getMinValue());
            this.drawSlider(context, cx, y, height, scale, t, "" + intSetting.getValue());
         }
         case "double" -> {
            DoubleSetting doubleSetting = (DoubleSetting)setting;
            float min = (float)doubleSetting.getMinValue();
            float max = (float)doubleSetting.getMaxValue();
            float t = max <= min ? 0.0F : ((float)doubleSetting.getValue() - min) / (max - min);
            this.drawSlider(context, cx, y, height, scale, t, String.format(Locale.ROOT, "%.1f", doubleSetting.getValue()));
         }
         case "enum" -> {
            EnumSetting enumSetting = (EnumSetting)setting;
            float chipW = 54.0F * scale;
            float chipH = 11.0F * scale;
            float chipX = cx - chipW;
            float chipY = y + (height - chipH) / 2.0F;
            Draw.bordered(context, chipX, chipY, chipW, chipH, chipH / 2.0F, Colors.lerp(Theme.CONTROL, Theme.ACCENT, 0.12F), Colors.withAlpha(Theme.ACCENT, 0.6F));
            List<String> options = enumSetting.getOptions();
            int index = enumSetting.getValue();
            String label = options.isEmpty() ? "-" : options.get(Math.clamp(index, 0, options.size() - 1));
            Text.drawCenteredX(context, Text.fit(label, chipW - 6.0F * scale, 6.5F * scale), chipX + chipW / 2.0F, chipY + chipH / 2.0F, 6.5F * scale, Theme.TEXT);
         }
         case "color" -> {
            ColorSetting color = (ColorSetting)setting;
            float swatch = 9.0F * scale;
            Draw.bordered(context, cx - swatch, y + (height - swatch) / 2.0F, swatch, swatch, 2.0F * scale, color.getColor(), Theme.TOGGLE_OFF_BORDER);
            String edit = "edit";
            Text.drawCentered(context, edit, cx - swatch - 4.0F * scale - Text.width(edit, 6.0F * scale), y + height * 0.5F, 6.0F * scale, Theme.MUTED);
         }
         case "keybind" -> {
            // the SETTING's own bind, never module.getBindKey()
            KeybindSetting keybind = (KeybindSetting)setting;
            boolean listening = this.listeningSetting == keybind;
            int bind = keybind.getKeyCode();
            String bindLabel = listening ? "..." : (bind < 0 ? "None" : keyName(bind));
            float keyW = 46.0F * scale;
            float keyH = 11.0F * scale;
            float keyX = cx - keyW;
            float keyY = y + (height - keyH) / 2.0F;
            Draw.bordered(context, keyX, keyY, keyW, keyH, keyH / 2.0F, listening ? Colors.withAlpha(Theme.ACCENT, 0.35F) : Theme.CONTROL, listening ? Theme.ACCENT : Theme.TOGGLE_OFF_BORDER);
            Text.drawCenteredX(context, Text.fit(bindLabel, keyW - 6.0F * scale, 6.0F * scale), keyX + keyW / 2.0F, keyY + keyH / 2.0F, 6.0F * scale, listening ? Theme.ACCENT : Theme.MUTED);
         }
         case "range" -> this.drawRangeSlider(context, cx, y, height, scale, (RangeSetting)setting);
         default -> Text.drawCentered(context, "...", cx - 10.0F, y + height * 0.5F, 6.0F * scale, Theme.MUTED);
      }
   }

   /** The dual-thumb range slider (min..max): fill between thumbs, compact "10-14" value. */
   private void drawRangeSlider(DrawContext context, float right, float y, float height, float scale, RangeSetting range) {
      float valueSize = 5.5F * scale;
      float barW = SLIDER_WIDTH * scale;
      float barH = 4.0F * scale;
      float barX = right - barW;
      float barY = y + height / 2.0F - barH / 2.0F;
      double span = Math.max(1.0E-6, range.getRangeMax() - range.getRangeMin());
      float t1 = Math.clamp((float)((range.getMin() - range.getRangeMin()) / span), 0.0F, 1.0F);
      float t2 = Math.clamp((float)((range.getMax() - range.getRangeMin()) / span), 0.0F, 1.0F);
      Draw.rect(context, barX, barY, barW, barH, barH / 2.0F, trackColor());
      Draw.rect(context, barX + barW * t1, barY, Math.max(barH, barW * (t2 - t1)), barH, barH / 2.0F, Theme.ACCENT);
      float thumb = 6.0F * scale;
      Draw.rect(context, barX + barW * t1 - thumb / 2.0F, barY + barH / 2.0F - thumb / 2.0F, thumb, thumb, thumb / 2.0F, 0xFFFFFFFF);
      Draw.rect(context, barX + barW * t2 - thumb / 2.0F, barY + barH / 2.0F - thumb / 2.0F, thumb, thumb, thumb / 2.0F, 0xFFFFFFFF);
      String valueText = rangeValue(range.getMin(), range.getStep()) + "-" + rangeValue(range.getMax(), range.getStep());
      Text.drawCentered(context, valueText, barX - 4.0F * scale - Text.width(valueText, valueSize), y + height * 0.5F, valueSize, Theme.MUTED);
   }

   private static String rangeValue(double value, double step) {
      return step >= 1.0 && Math.abs(value - Math.rint(value)) < 1.0E-6 ? Long.toString(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
   }

   /** The shared slider: ACCENT fill, white round thumb, the value to its left. */
   private void drawSlider(DrawContext context, float right, float y, float height, float scale, float t, String valueText) {
      float valueSize = 6.0F * scale;
      float barW = SLIDER_WIDTH * scale;
      float barH = 4.0F * scale;
      float barX = right - barW;
      float barY = y + height / 2.0F - barH / 2.0F;
      float clamped = Math.clamp(t, 0.0F, 1.0F);
      Draw.rect(context, barX, barY, barW, barH, barH / 2.0F, trackColor());
      Draw.rect(context, barX, barY, barW * clamped, barH, barH / 2.0F, Theme.ACCENT);
      float thumb = 7.0F * scale;
      Draw.rect(context, barX + barW * clamped - thumb / 2.0F, barY + barH / 2.0F - thumb / 2.0F, thumb, thumb, thumb / 2.0F, 0xFFFFFFFF);
      Text.drawCentered(context, valueText, barX - 4.0F * scale - Text.width(valueText, valueSize), y + height * 0.5F, valueSize, Theme.MUTED);
   }

   /** The module's own Toggle/Hold enum setting (an option named "On Hold"), or null. */
   private EnumSetting holdSetting(Module module) {
      for (ConfigSetting setting : KynexBackend.settings(module)) {
         if (setting instanceof EnumSetting enumSetting && enumSetting.getOptions().contains("On Hold")) {
            return enumSetting;
         }
      }

      return null;
   }

   // ------------------------------------------------------------------
   // input
   // ------------------------------------------------------------------

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      // the All / Enabled / Pinned filter tabs
      float tabH = 11.0F * this.layout.scale();
      float tabY = this.headerCenterY() - tabH / 2.0F;
      if (click.y() >= (double)tabY && click.y() < (double)(tabY + tabH)) {
         for (int i = 0; i < FILTER_LABELS.length; i++) {
            float[] tab = this.filterTab(i);
            if (click.x() >= (double)tab[0] && click.x() < (double)(tab[0] + tab[1])) {
               if (this.filterMode != i) {
                  this.filterMode = i;
                  this.tabSwitchClock = System.currentTimeMillis();
                  this.scroll = 0.0F;
                  this.closeNow();
               }

               return true;
            }
         }
      }

      // only clicks inside the visible list area count (not the header strip above it)
      if (click.x() < (double)this.layout.contentX() || click.x() >= (double)this.layout.right()
         || click.y() < (double)this.listTop() || click.y() >= (double)this.listBottom()) {
         return false;
      }

      List<Module> modules = this.filtered();
      float scale = this.layout.scale();
      float shift = this.shift(modules);
      int expandedRow = this.expandModule == null ? -1 : modules.indexOf(this.expandModule) / 2;

      // the open panel first
      float[] panel = this.hasPopup() ? this.panelRect(modules) : null;
      if (panel != null && click.x() >= (double)panel[0] && click.x() < (double)(panel[0] + panel[2]) && click.y() >= (double)panel[1] && click.y() < (double)(panel[1] + panel[3] * this.expand.current())) {
         this.panelClick(click.x(), click.y(), panel, scale);
         return true;
      }

      for (int i = 0; i < modules.size(); i++) {
         Module module = modules.get(i);
         float x = this.cardX(i);
         float y = this.rowTop(i / 2, expandedRow, shift);
         float width = (float)this.cardWidth;
         float height = (float)this.cardHeight;
         if (y + height < this.listTop() || y > (float)this.listBottom()) {
            continue;
         }

         if (!(click.x() >= (double)x && click.x() < (double)(x + width) && click.y() >= (double)y && click.y() < (double)(y + height))) {
            continue;
         }

         // the element positions must mirror drawCard exactly
         float midY = y + height / 2.0F;
         float pillW = TOGGLE_WIDTH * scale;
         float pillX = x + width - 8.0F * scale - pillW;
         int gear = Math.round(GEAR_SIZE * scale);
         float gearX = pillX - 5.0F * scale - gear;
         float gearY = midY - gear / 2.0F;
         int star = Math.round(STAR_SIZE * scale);
         float starX = gearX - star - 5.0F * scale;
         float starY = midY - star / 2.0F;
         float textX = x + 10.0F * scale;
         float bindSize = 6.5F * scale;
         int bind = module.getBindKey();
         String bindLabel = "Bind: " + (bind < 0 ? "None" : keyName(bind));
         float bindW = Text.width(bindLabel, bindSize) + 8.0F * scale;
         float bindH = 10.0F * scale;
         float bindY = y + height * 0.60F;

         // 0) the round (i) info icon only shows a tooltip: it must not toggle the module
         float infoSize = 9.0F * scale;
         float line1Y = y + height * 0.32F;
         float infoX = this.infoX(module, x, starX, scale);
         if (click.x() >= (double)infoX && click.x() < (double)(infoX + infoSize) && click.y() >= (double)(line1Y - infoSize / 2.0F) && click.y() < (double)(line1Y + infoSize / 2.0F)) {
            return true;
         }

         // 1) the favorite star: pin / unpin only
         if (click.x() >= (double)starX && click.x() < (double)(starX + (float)star) && click.y() >= (double)starY && click.y() < (double)(starY + (float)star)) {
            FavoriteModuleStore.toggleFavorite(module.getName());
            return true;
         }

         // 2) the "Bind: ..." chip: start / stop listening for a new bind
         if (click.x() >= (double)textX && click.x() < (double)(textX + bindW) && click.y() >= (double)bindY && click.y() < (double)(bindY + bindH)) {
            this.listeningSetting = null;
            this.listeningBind = this.listeningBind == module ? null : module;
            return true;
         }

         // 2b) middle-click anywhere on the card: start / stop listening for a new bind
         // (previously it fell through to step 4 and toggled the module)
         if (click.button() == 2) {
            this.listeningSetting = null;
            this.listeningBind = this.listeningBind == module ? null : module;
            return true;
         }

         // 3) the gear OR a right-click on the card: open / close the panel
         if ((click.x() >= (double)gearX && click.x() < (double)(gearX + (float)gear) && click.y() >= (double)gearY && click.y() < (double)(gearY + (float)gear)) || click.button() == 1) {
            this.toggleExpand(module);
            return true;
         }

         // 4) left click on the toggle or anywhere else on the card: toggle
         this.listeningBind = null;
         module.toggle();
         UiSounds.toggle(module.isEnabled());
         KynexBackend.save();
         return true;
      }

      return false;
   }

   /** x of the (i) icon on a card: mirrors the name / mode-pill budget in drawCard. */
   private float infoX(Module module, float x, float starX, float scale) {
      float textX = x + 10.0F * scale;
      float avail = starX - 6.0F * scale - textX;
      float nameSize = 8.0F * scale;
      float infoSize = 9.0F * scale;
      String mode = this.cardModeOf(module);
      float modeSize = 5.5F * scale;
      float modeBudget = mode == null ? 0.0F : Math.min(Text.width(mode, modeSize) + 8.0F * scale, avail * 0.35F);
      if (mode != null && modeBudget < 16.0F * scale) {
         modeBudget = 0.0F;
         mode = null;
      }

      float nameMax = Math.max(18.0F * scale, avail - infoSize - 4.0F * scale - (mode == null ? 0.0F : modeBudget + 4.0F * scale));
      return textX + Text.width(Text.fit(module.getName(), nameMax, nameSize), nameSize) + 4.0F * scale;
   }

   private void panelClick(double mx, double my, float[] panel, float scale) {
      float pad = PANEL_PADDING * scale;
      float side = PANEL_SIDE * scale;
      float step = CELL_STRIDE * scale;
      float cell = CELL_HEIGHT * scale;
      float px = panel[0];
      float pw = panel[2];
      float left = px + side;
      float inner = pw - 2.0F * side;
      float relY = (float)my - (panel[1] + pad);
      if (relY < 0.0F) {
         return;
      }

      int row = (int)(relY / step);
      if (relY - row * step > cell) {
         return;
      }

      if (this.colorEditor != null) {
         // row 0 = back, rows 1..4 = the R/G/B/A sliders
         if (row == 0) {
            this.colorEditor = null;
         } else if (row <= 4) {
            this.draggingSetting = "RGBA".substring(row - 1, row);
            this.dragBarW = SLIDER_WIDTH * scale;
            this.dragBarX = left + inner - 4.0F * scale - this.dragBarW;
            this.applyChannel(mx);
         }

         return;
      }

      Module module = this.expandModule;
      if (row == 0) {
         float btnH = 14.0F * scale;
         float midY = panel[1] + pad + cell / 2.0F;
         if (Math.abs((float)my - midY) > btnH / 2.0F) {
            return;
         }

         float modeW = 40.0F * scale;
         float keyW = 46.0F * scale;
         float modeX = left + inner - modeW;
         float keyX = modeX - 4.0F * scale - keyW;
         if (mx >= (double)modeX && mx < (double)(modeX + modeW)) {
            EnumSetting hold = this.holdSetting(module);
            if (hold != null) {
               hold.selectNext();
               KynexBackend.save();
            }
         } else if (mx >= (double)keyX && mx < (double)(keyX + keyW)) {
            this.listeningSetting = null;
            this.listeningBind = this.listeningBind == module ? null : module;
         }

         return;
      }

      float colW = this.colW(pw, scale);
      int col;
      if (mx >= (double)left && mx < (double)(left + colW)) {
         col = 0;
      } else if (mx >= (double)(left + colW + side) && mx < (double)(left + colW + side + colW)) {
         col = 1;
      } else {
         return;
      }

      List<ConfigSetting> settings = KynexBackend.settings(module);
      int index = (row - 1 + this.rowScroll) * 2 + col;
      if (row - 1 >= this.visibleLowRows(panel[3]) || index < 0 || index >= settings.size()) {
         return;
      }

      float cellX = left + col * (colW + side);
      ConfigSetting setting = settings.get(index);
      switch (KynexBackend.kind(setting)) {
         case "boolean" -> {
            ((BooleanSetting)setting).toggle();
            UiSounds.click();
         }
         case "integer", "double" -> {
            float barW = SLIDER_WIDTH * scale;
            float barX = cellX + colW - 4.0F * scale - barW;
            if (mx >= (double)(barX - 4.0F * scale) && mx < (double)(barX + barW + 4.0F * scale)) {
               this.draggingSetting = setting.getSettingName();
               this.dragBarX = barX;
               this.dragBarW = barW;
               this.applySlider(setting, mx);
            }
         }
         case "range" -> {
            RangeSetting range = (RangeSetting)setting;
            float barW = SLIDER_WIDTH * scale;
            float barX = cellX + colW - 4.0F * scale - barW;
            if (mx >= (double)(barX - 4.0F * scale) && mx < (double)(barX + barW + 4.0F * scale)) {
               double span = Math.max(1.0E-6, range.getRangeMax() - range.getRangeMin());
               float t1 = Math.clamp((float)((range.getMin() - range.getRangeMin()) / span), 0.0F, 1.0F);
               float t2 = Math.clamp((float)((range.getMax() - range.getRangeMin()) / span), 0.0F, 1.0F);
               boolean minSide = Math.abs(mx - (double)(barX + barW * t1)) <= Math.abs(mx - (double)(barX + barW * t2));
               this.draggingSetting = setting.getSettingName() + (minSide ? "#min" : "#max");
               this.dragBarX = barX;
               this.dragBarW = barW;
               this.applyRangeSlider(range, mx, minSide);
            }
         }
         case "enum" -> ((EnumSetting)setting).selectNext();
         case "color" -> this.colorEditor = (ColorSetting)setting;
         case "keybind" -> {
            // click the bind cell to start / stop listening for the SETTING's own key
            KeybindSetting keybind = (KeybindSetting)setting;
            this.listeningBind = null;
            this.listeningSetting = this.listeningSetting == keybind ? null : keybind;
         }
         default -> {
         }
      }

      KynexBackend.save();
   }

   @Override
   public boolean mouseScrolled(double vertical) {
      List<Module> modules = this.filtered();
      float[] panel = this.hasPopup() ? this.panelRect(modules) : null;
      // the wheel over the open panel scrolls its own setting rows first
      if (panel != null && this.colorEditor == null
         && this.lastMouseX >= panel[0] && this.lastMouseX < panel[0] + panel[2]
         && this.lastMouseY >= panel[1] && this.lastMouseY < panel[1] + panel[3]) {
         int low = (KynexBackend.settings(this.expandModule).size() + 1) / 2;
         int visible = this.visibleLowRows(panel[3]);
         if (low > visible) {
            this.rowScroll = Math.clamp(this.rowScroll - (int)Math.signum(vertical), 0, Math.max(0, low - visible));
            return true;
         }
      }

      this.scroll -= (float)(vertical * 24.0);
      return true;
   }

   @Override
   public boolean mouseDragged(Click click, double dx, double dy) {
      if (this.draggingSetting == null) {
         return false;
      }

      if (this.colorEditor != null) {
         this.applyChannel(click.x());
         return true;
      }

      if (this.expandModule != null) {
         String dragName = this.draggingSetting;
         boolean rangeDrag = dragName.endsWith("#min") || dragName.endsWith("#max");
         boolean rangeMin = dragName.endsWith("#min");
         if (rangeDrag) {
            dragName = dragName.substring(0, dragName.length() - 4);
         }

         for (ConfigSetting setting : KynexBackend.settings(this.expandModule)) {
            if (setting.getSettingName().equals(dragName)) {
               if (setting instanceof RangeSetting range) {
                  this.applyRangeSlider(range, click.x(), rangeMin);
               } else {
                  this.applySlider(setting, click.x());
               }
               break;
            }
         }
      }

      return true;
   }

   @Override
   public boolean mouseReleased(Click click) {
      if (this.draggingSetting != null) {
         this.draggingSetting = null;
         KynexBackend.save();
         return true;
      }

      return false;
   }

   private void applySlider(ConfigSetting setting, double px) {
      float t = Math.clamp((float)((px - (double)this.dragBarX) / (double)this.dragBarW), 0.0F, 1.0F);
      if (setting instanceof IntegerSetting integerSetting) {
         int min = integerSetting.getMinValue();
         int max = integerSetting.getMaxValue();
         int step = Math.max(1, integerSetting.getStepSize());
         double raw = (double)min + (double)t * (double)(max - min);
         double snapped = Math.round((raw - (double)min) / (double)step) * (double)step + (double)min;
         integerSetting.handleMax(Math.round((float)Math.clamp(snapped, (double)min, (double)max)));
      } else if (setting instanceof DoubleSetting doubleSetting) {
         double min = doubleSetting.getMinValue();
         double max = doubleSetting.getMaxValue();
         double step = Math.max(0.001, doubleSetting.getStepSize());
         double raw = min + (double)t * (max - min);
         double snapped = Math.round((raw - min) / step) * step + min;
         doubleSetting.handleMaxAmount(Math.clamp(snapped, min, max));
      }
   }

   private void applyRangeSlider(RangeSetting range, double px, boolean minSide) {
      float t = Math.clamp((float)((px - (double)this.dragBarX) / (double)this.dragBarW), 0.0F, 1.0F);
      double span = range.getRangeMax() - range.getRangeMin();
      double step = Math.max(1.0E-3, range.getStep());
      double raw = range.getRangeMin() + (double)t * span;
      double snapped = Math.round((raw - range.getRangeMin()) / step) * step + range.getRangeMin();
      snapped = Math.clamp(snapped, range.getRangeMin(), range.getRangeMax());
      if (minSide) {
         range.handleMaxAmount2(Math.min(snapped, range.getMax()));
      } else {
         range.handleMaxAmount(Math.max(snapped, range.getMin()));
      }
   }

   /** The color editor channel drag: draggingSetting is "R"/"G"/"B"/"A". */
   private void applyChannel(double px) {
      float t = Math.clamp((float)((px - (double)this.dragBarX) / (double)this.dragBarW), 0.0F, 1.0F);
      int value = Math.round(t * 255.0F);
      int color = this.colorEditor.getColor();
      int alpha = color >>> 24 & 0xFF;
      int red = color >>> 16 & 0xFF;
      int green = color >>> 8 & 0xFF;
      int blue = color & 0xFF;
      switch (this.draggingSetting) {
         case "R" -> red = value;
         case "G" -> green = value;
         case "B" -> blue = value;
         case "A" -> alpha = value;
         default -> {
         }
      }

      this.colorEditor.setColor(alpha << 24 | red << 16 | green << 8 | blue);
   }

   private List<Module> filtered() {
      return this.filtered(true);
   }

   /** The tab + search result; {@code withMode} also applies the All / Enabled / Pinned filter. */
   private List<Module> filtered(boolean withMode) {
      List<Module> result = new ArrayList<>();

      for (Module module : KynexBackend.modules(this.tabId)) {
         if (withMode && this.filterMode == 1 && !module.isEnabled()) {
            continue;
         }

         if (withMode && this.filterMode == 2 && !FavoriteModuleStore.isFavorite(module)) {
            continue;
         }

         if (this.query.isBlank() || module.getName().toLowerCase(Locale.ROOT).contains(this.query.toLowerCase(Locale.ROOT))) {
            result.add(module);
         }
      }

      // pinned modules float to the top of EVERY tab (List.sort is stable)
      result.sort(Comparator.comparing(module -> FavoriteModuleStore.isFavorite(module) ? 0 : 1));
      return result;
   }


   /** The card's mode pill label: the first EnumSetting's value, or null. */
   private String cardModeOf(Module module) {
      for (ConfigSetting setting : KynexBackend.settings(module)) {
         if (setting instanceof EnumSetting enumSetting && !enumSetting.getOptions().isEmpty()) {
            return enumSetting.getOptions().get(Math.clamp(enumSetting.getValue(), 0, enumSetting.getOptions().size() - 1));
         }
      }

      return null;
   }

   private static String keyName(int code) {
      if (code >= 400 && code <= 407) {
         // the 400+ mouse codes are NOT keysyms - render readable labels
         // instead of feeding them into InputUtil.Type.KEYSYM
         return "MB" + (code - 399);
      }

      return code >= 0 && code < 400 ? net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString() : "?" + code;
   }

   /**
    * The Kynex keybind capture: while a card or a keybind SETTING row is
    * listening, EVERY key is consumed here - ESC / Backspace / Delete clear
    * the bind to -1 (None) and save; any other key assigns and saves. This
    * runs BEFORE the GUI close logic so ESC never closes the GUI while
    * listening.
    */
   public boolean captureBind(KeyInput key) {
      if (this.listeningSetting != null) {
         int code = key.getKeycode();
         if (code == 256 || code == 259 || code == 261) {
            this.listeningSetting.setValue2(-1);
         } else {
            this.listeningSetting.setValue2(code);
         }

         KynexBackend.save();
         this.listeningSetting = null;
         return true;
      }

      if (this.listeningBind == null) {
         return false;
      }

      int code = key.getKeycode();
      if (code == 256 || code == 259 || code == 261) {
         KynexBackend.setBind(this.listeningBind, -1);
         this.listeningBind = null;
      } else {
         KynexBackend.setBind(this.listeningBind, code);
         this.listeningBind = null;
      }

      return true;
   }

   public boolean captureBindMouse(int button) {
      if (this.listeningSetting != null) {
         // a keybind SETTING is listening: the same mouse rule - the left
         // button only cancels, buttons 1..7 assign (as 400+ codes)
         if (button == 0) {
            this.listeningSetting = null;
         } else if (button >= 1 && button <= 7) {
            this.listeningSetting.setValue2(button + 400);
            KynexBackend.save();
            this.listeningSetting = null;
         }

         return true;
      }

      if (this.listeningBind == null) {
         return false;
      }

      if (button == 0) {
         // the left button only cancels listening - it must never become a
         // bind, otherwise the very click that opens "..." listening mode
         // would silently assign the left mouse button
         this.listeningBind = null;
      } else if (button >= 1 && button <= 7) {
         KynexBackend.setBind(this.listeningBind, button + 400);
         this.listeningBind = null;
      }

      return true;
   }

   public boolean isListening() {
      return this.listeningBind != null;
   }

   @Override
   public boolean keyPressed(KeyInput key) {
      if (this.hasPopup() && key.getKeycode() == 256) {
         this.dismissPopup();
         return true;
      }

      return false;
   }
}
