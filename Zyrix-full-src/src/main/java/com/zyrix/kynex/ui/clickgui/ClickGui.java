package com.zyrix.kynex.ui.clickgui;

import ai.auth.Module;
import com.zyrix.kynex.backend.KynexBackend;
import com.zyrix.kynex.hud.KynexHudState;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.GradientTable;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.state.BgBatch;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.ui.component.BlendBuffer;
import com.zyrix.kynex.ui.component.QuadCursor;
import com.zyrix.kynex.ui.kynex.TintQueue;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;

/**
 * Kynex ui.clickgui.ClickGui port: THE ClickGUI (620x360 window, entrance
 * zoom EASE_OUT_EXPO, draggable, top bar with greeting + FPS/ms/time + search,
 * sliding sidebar tabs, content pages, glass pill bar, StencilCache chrome).
 */
public final class ClickGui extends Screen {
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
   private final HaloStore entrance = new HaloStore(0.0F, 220, 240, HaloStore.MipClock.EASE_OUT_EXPO, HaloStore.MipClock.EASE_IN_CUBIC);
   private final HaloStore contentFade = new HaloStore(1.0F, 150, HaloStore.MipClock.EASE_OUT_EXPO);
   private final HaloStore pageSlide = new HaloStore(1.0F, 170, HaloStore.MipClock.EASE_OUT_EXPO);
   private int slideDir = 1;
   private final SplinePacker sidebar;
   private final KynexPills pills;
   private CommandPalette palette;
   /** Low-FX mode: no glass blur lanes, no ambient particles (set from the Theme page pills). */
   public static boolean lowFx;

   /** Window surface material, chosen from the Surface row on the Themes page. */
   public enum SurfaceStyle { SOLID, FROSTED, LIQUID_GLASS, CLEAR, TINTED }

   /** Animated background drawn inside the glass, chosen from the Background row. */
   public enum BgStyle { MINIMAL, GRADIENT, AURORA, EMBER, CYBER_GRID, SAKURA }

   public static SurfaceStyle surfaceStyle = SurfaceStyle.LIQUID_GLASS;
   public static BgStyle bgStyle = BgStyle.EMBER;
   /** Slowly cycles the accent hue. */
   public static boolean rgbFlow = false;
   /** Disables the animated backgrounds. */
   public static boolean reduceMotion = false;
   /** EMBER / SAKURA particles drift over the cards (true) or behind them (false). */
   public static boolean particlesOverCards = true;

   /** Sets the background style and mirrors it to Zyrix's own GuiBackgroundEffect setting. */
   public static void setBgStyle(BgStyle style) {
      bgStyle = style;
      try {
         com.zyrix.client.categories.theme.ThemeCustomizer tc = com.zyrix.client.categories.theme.ThemeCustomizer.singleton;
         if (tc != null) {
            tc.backgroundEffect.handle(switch (style) {
               case MINIMAL -> "Minimal";
               case GRADIENT -> "Gradient";
               case AURORA -> "Aurora";
               case EMBER -> "Ember";
               case CYBER_GRID -> "Cyber Grid";
               case SAKURA -> "Sakura";
            });
            com.zyrix.kynex.backend.KynexBackend.save();
         }
      } catch (Throwable ignored) {
      }

      try {
         com.zyrix.client.gui.GuiBackgroundEffect.setActiveEffect(com.zyrix.client.gui.GuiBackgroundEffect.BackgroundEffect.valueOf(style.name()));
      } catch (Throwable ignored) {
      }
   }

   /** Sets Reduce Motion for both this GUI and Zyrix's ThemeEngine. */
   public static void setReduceMotion(boolean enabled) {
      reduceMotion = enabled;
      try {
         com.zyrix.client.categories.theme.ThemeCustomizer tc = com.zyrix.client.categories.theme.ThemeCustomizer.singleton;
         if (tc != null) {
            tc.reduceMotion.handle(enabled);
            com.zyrix.kynex.backend.KynexBackend.save();
         }
      } catch (Throwable ignored) {
      }

      try {
         com.zyrix.client.gui.ThemeEngine.setReduceMotionEnabled(enabled);
      } catch (Throwable ignored) {
      }
   }

   /** Persists the two Kynex-only background options into ThemeCustomizer (saved with the config). */
   public static void persistBgOptions() {
      persistBgOptions(true);
   }

   public static void persistBgOptions(boolean save) {
      try {
         com.zyrix.client.categories.theme.ThemeCustomizer tc = com.zyrix.client.categories.theme.ThemeCustomizer.singleton;
         if (tc != null) {
            tc.particlesOverCards.handle(particlesOverCards);
            tc.backgroundIntensity.handleMaxAmount((double)bgIntensity);
            if (save) {
               com.zyrix.kynex.backend.KynexBackend.save();
            }
         }
      } catch (Throwable ignored) {
      }
   }

   /** Resets Background Effect, BG FX and Over Cards to their defaults. */
   public static void resetBackground() {
      particlesOverCards = true;
      bgIntensity = 1.0F;
      setBgStyle(BgStyle.EMBER);
      persistBgOptions();
   }

   /** Pulls the shared Zyrix settings (Background Effect, Reduce Motion) when the GUI opens. */
   private static void syncFromZyrix() {
      try {
         com.zyrix.client.gui.GuiBackgroundEffect.BackgroundEffect effect = com.zyrix.client.gui.GuiBackgroundEffect.getActiveEffect();
         if (effect != null) {
            bgStyle = BgStyle.valueOf(effect.name());
         }

         reduceMotion = com.zyrix.client.gui.ThemeEngine.isReduceMotion();
         com.zyrix.client.categories.theme.ThemeCustomizer tc = com.zyrix.client.categories.theme.ThemeCustomizer.singleton;
         if (tc != null) {
            particlesOverCards = tc.particlesOverCards.isEnabled();
            bgIntensity = (float)Math.clamp(tc.backgroundIntensity.getValue(), 0.2, 1.0);
         }
      } catch (Throwable ignored) {
      }
   }
   /** Background FX strength 0.2..1.0: scales alpha and the number of particles. */
   public static float bgIntensity = 1.0F;
   private static float rgbHue;
   private static long rgbLast;
   private final ModulesPage modules;
   private final ThemesPage themes;
   private final ConfigsPage configs;
   private final SettingsPage settings;
   private String currentTab = "COMBAT";
   private String lastTab = "COMBAT";
   private String search = "";
   private QuadCursor searchBox;
   private BlendBuffer themeButton;
   private ShadeClock layout;
   private int windowOffX;
   private int windowOffY;
   private boolean dragging;
   private double dragX;
   private double dragY;
   private boolean closing;
   private long openClock;

   public ClickGui() {
      super(net.minecraft.text.Text.literal("ClickGui"));
      this.sidebar = new SplinePacker(this::selectTab, this::openSettingsPage);
      this.pills = new KynexPills();
      this.modules = new ModulesPage(this);
      this.themes = new ThemesPage();
      this.configs = new ConfigsPage();
      this.settings = new SettingsPage();
   }

   @Override
   protected void init() {
      this.closing = false;
      syncFromZyrix();
      this.layout = ShadeClock.of(this.width, this.height, this.windowOffX, this.windowOffY, UiScale.current().factor());
      this.entrance.snap(0.0F);
      this.entrance.to(1.0F);
      this.contentFade.snap(0.0F);
      this.contentFade.to(1.0F);
      this.pageSlide.snap(1.0F);
      UiSounds.open();
      this.pills.reveal();
      this.modules.init(this.layout);
      this.themes.init(this.layout);
      this.configs.init(this.layout);
      this.settings.init(this.layout);

      for (ChromaGraph tab : this.sidebar.tabs()) {
         this.remove(tab);
      }

      this.sidebar.init(this.layout, () -> this.currentTab, this);
      this.layoutTopBar();
      KynexHudState.setClickGuiOpen(true);
      this.openClock = System.currentTimeMillis();
   }

   /**
    * Places the top-bar cluster, from the right edge inwards: the settings
    * gear (sidebar header button), the quick Theme button, then the search
    * field. The stats strip aligns itself left of the search field in
    * drawTopBar so nothing ever overlaps the greeting.
    */
   private void layoutTopBar() {
      float scale = this.layout.scale();
      int gear = this.layout.atLeastOne(16.0F);
      int button = Math.round(52.0F * scale);
      int buttonH = Math.round(18.0F * scale);
      int searchW = Math.round(120.0F * scale);
      int searchH = Math.round(18.0F * scale);
      int buttonX = this.layout.right() - this.layout.scaled(14.0F) - gear - this.layout.scaled(6.0F) - button;
      int searchX = buttonX - this.layout.scaled(6.0F) - searchW;
      int widgetY = this.layout.y() + this.layout.scaled(11.0F);
      if (this.searchBox == null) {
         this.searchBox = new QuadCursor(
            searchX,
            widgetY - this.layout.scaled(1.0F),
            searchW,
            searchH,
            scale,
            net.minecraft.text.Text.literal("Search"),
            32,
            () -> this.search,
            value -> {
               this.search = value;
               this.modules.setQuery(value);
            });
         this.searchBox.setPlaceholder("Search...  Ctrl K");
         this.searchBox.active = true;
      } else {
         this.searchBox.setPosition(searchX, widgetY - this.layout.scaled(1.0F));
         // keep the size in sync with the current scale too
         this.searchBox.setDimensions(searchW, searchH);
      }

      if (this.themeButton == null) {
         this.themeButton = BlendBuffer.pngIcon(buttonX, widgetY - this.layout.scaled(1.0F), button, scale, com.zyrix.client.utils.IconsPngType.THEME, () -> Theme.ROW, net.minecraft.text.Text.literal("Theme"), this::openThemePage);
         this.themeButton.active = true;
         this.themeButton.setDimensions(button, buttonH);
      } else {
         this.themeButton.setPosition(buttonX, widgetY - this.layout.scaled(1.0F));
         this.themeButton.setDimensions(button, buttonH);
      }
   }

   private void selectTab(KynexBackend.Tab tab) {
      this.selectTabById(tab.id());
   }

   /** Switches the content page; the module list always follows the tab. */
   private void selectTabById(String id) {
      if ("SETTINGS".equals(id) && "SETTINGS".equals(this.currentTab)) {
         // the gear toggles back to the tab shown before the settings page
         id = this.lastTab == null ? "COMBAT" : this.lastTab;
      }

      if (!"SETTINGS".equals(this.currentTab)) {
         this.lastTab = this.currentTab;
      }

      if (!id.equals(this.currentTab)) {
         UiSounds.tab();
         this.slideDir = tabIndex(id) >= tabIndex(this.currentTab) ? 1 : -1;
         this.pageSlide.snap(0.0F);
         this.pageSlide.to(1.0F);
      }

      this.currentTab = id;
      this.modules.setTab(id);
      // A lighter dip keeps rapid tab switching smooth: don't blank the whole
      // content area, and don't restart the fade if one is still running.
      if (this.contentFade.current() > 0.55F) {
         this.contentFade.snap(0.55F);
      }
      this.contentFade.to(1.0F);
   }

   private static int tabIndex(String id) {
      for (int i = 0; i < KynexBackend.tabs().size(); i++) {
         if (KynexBackend.tabs().get(i).id().equals(id)) {
            return i;
         }
      }

      return 0;
   }

   private void openSettingsPage() {
      this.selectTabById("SETTINGS");
   }

   private CommandPalette palette() {
      if (this.palette == null) {
         this.palette = new CommandPalette(this, this.modules);
      }

      return this.palette;
   }

   /** Jumps to the module's category tab and opens its settings panel (palette Tab). */
   void openModuleSettings(Module module) {
      for (KynexBackend.Tab tab : KynexBackend.tabs()) {
         if (tab.category() != null && ai.auth.ModuleRegistry.getModulesByCategory(tab.category()).contains(module)) {
            this.selectTabById(tab.id());
            this.modules.openSettings(module);
            return;
         }
      }
   }

   /**
    * Kynex backdrop: the world behind the GUI blurred through one full-screen glass lane,
    * then a flat #05070D dim (alpha 0x52, ~32%). No accent wash, vignette or halo - the
    * theme colour only appears inside the window.
    */
   private void drawBackdrop(DrawContext context, float reveal) {
      float amount = Math.clamp(reveal, 0.0F, 1.0F);
      if (amount <= 0.0F) {
         return;
      }

      if (lowFx) {
         // Solid surface: no blur lane, a slightly stronger flat dim instead
         Draw.rect(context, 0, 0, this.width, this.height, 0, com.zyrix.kynex.util.Colors.withAlpha(0xFF05070D, 0.50F * amount));
         return;
      }

      RasterStack.pushLane(context, 0.0F, 0.0F, (float)this.width, (float)this.height, 0.0F, 0.9F * amount, 0.0F, false, 0xFF05070D, false);
      Draw.rect(context, 0, 0, this.width, this.height, 0, com.zyrix.kynex.util.Colors.withAlpha(0xFF05070D, 0.32F * amount));
   }

   private static int hsv(float h, float s, float v) {
      h = (h - (float)Math.floor(h)) * 6.0F;
      int i = (int)h;
      float f = h - i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - s * f);
      float t = v * (1.0F - s * (1.0F - f));
      float r;
      float g;
      float b;
      switch (i) {
         case 0 -> { r = v; g = t; b = p; }
         case 1 -> { r = q; g = v; b = p; }
         case 2 -> { r = p; g = v; b = t; }
         case 3 -> { r = p; g = q; b = v; }
         case 4 -> { r = t; g = p; b = v; }
         default -> { r = v; g = p; b = q; }
      }

      return 0xFF000000 | Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   /** RGB Flow: gently walks the accent hue (throttled so each setAccent blend can finish). */
   private static void tickRgbFlow() {
      if (!rgbFlow) {
         return;
      }

      long now = System.currentTimeMillis();
      if (now - rgbLast < 60L) {
         return;
      }

      float dt = rgbLast == 0L ? 0.0F : Math.min(0.25F, (now - rgbLast) / 1000.0F);
      rgbLast = now;
      rgbHue = (rgbHue + dt * 0.04F) % 1.0F;
      Theme.setAccent(hsv(rgbHue, 0.65F, 1.0F));
   }

   /** Background animation loop: every style completes a seamless cycle every 24 seconds. */
   private static final long BG_LOOP_MS = 24000L;

   /**
    * The animated background chosen by {@link #bgStyle}, drawn inside the window
    * through the procedural {@code kynex_bg} shader (one quad, rounded to the
    * window shape): MINIMAL / GRADIENT / AURORA / EMBER / CYBER_GRID / SAKURA.
    * Non-particle styles render once behind the cards; EMBER / SAKURA render
    * over the cards when "Over Cards" is on and behind them otherwise.
    */
   private void drawAmbientParticles(DrawContext context, boolean overlay) {
      if (this.layout == null || lowFx) {
         return;
      }

      BgStyle style = bgStyle;
      boolean particleStyle = style == BgStyle.EMBER || style == BgStyle.SAKURA;
      if (particleStyle ? overlay != particlesOverCards : overlay) {
         return;
      }

      if (reduceMotion && style != BgStyle.GRADIENT && style != BgStyle.MINIMAL) {
         // Reduce Motion: animated backgrounds are disabled entirely (GRADIENT / MINIMAL stay, frozen)
         return;
      }

      int styleId = switch (style) {
         case MINIMAL -> BgBatch.STYLE_MINIMAL;
         case GRADIENT -> BgBatch.STYLE_GRADIENT;
         case AURORA -> BgBatch.STYLE_AURORA;
         case EMBER -> BgBatch.STYLE_EMBER;
         case CYBER_GRID -> BgBatch.STYLE_CYBER_GRID;
         case SAKURA -> BgBatch.STYLE_SAKURA;
      };
      float phase = reduceMotion ? 0.0F : (float)((double)(System.currentTimeMillis() % BG_LOOP_MS) / (double)BG_LOOP_MS);
      BgBatch.submit(
         context,
         (float)this.layout.x(),
         (float)this.layout.y(),
         (float)this.layout.width(),
         (float)this.layout.height(),
         12.0F * this.layout.scale(),
         styleId,
         bgIntensity,
         phase,
         Theme.ACCENT,
         Theme.SECONDARY
      );
   }

   /** The bordered "Theme" pill: the two theme dots + the label (the BlendBuffer is only its hit box). */
   private void drawThemePill(DrawContext context, int mouseX, int mouseY) {
      float scale = this.layout.scale();
      float x = (float)this.themeButton.getX();
      float y = (float)this.themeButton.getY();
      float w = (float)this.themeButton.getWidth();
      float h = (float)this.themeButton.getHeight();
      boolean hovered = (float)mouseX >= x && (float)mouseX < x + w && (float)mouseY >= y && (float)mouseY < y + h;
      boolean open = "THEME".equals(this.currentTab);
      Draw.bordered(context, x, y, w, h, h / 2.0F, com.zyrix.kynex.util.Colors.withAlpha(Theme.CONTROL, 0.85F), hovered || open ? Theme.ACCENT : Theme.POPUP_BORDER);
      float dot = 6.0F * scale;
      float dotY = y + h / 2.0F - dot / 2.0F;
      float dotX = x + 8.0F * scale;
      Draw.rect(context, dotX, dotY, dot, dot, dot / 2.0F, Theme.ACCENT);
      Draw.rect(context, dotX + dot * 0.75F, dotY, dot, dot, dot / 2.0F, Theme.SECONDARY);
      float labelX = dotX + dot * 1.75F + 4.0F * scale;
      Text.drawCentered(context, "Theme", labelX, y + h / 2.0F, 7.0F * scale, hovered || open ? Theme.TEXT : Theme.MUTED);
   }

   private void openThemePage() {
      this.selectTabById("THEME");
   }

   /** Opens a sidebar tab / content page programmatically (HUD keybinds, self-test). */
   public void openTab(String id) {
      this.selectTabById(id);
   }

   public void requestWidgetFocus() {
      this.setFocused(null);
   }

   /** Kynex ClickGui.add: widgets are tracked by the sidebar (rendered manually). */
   public <T extends net.minecraft.client.gui.widget.ClickableWidget> T add(T widget) {
      return widget;
   }

   public void remove(net.minecraft.client.gui.widget.ClickableWidget widget) {
   }

   private Page page() {
      return switch (this.currentTab) {
         case "THEME" -> this.themes;
         case "CONFIGS" -> this.configs;
         case "SETTINGS" -> this.settings;
         default -> this.modules;
      };
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      Theme.update();
      if (this.closing && this.entrance.current() <= 0.0F) {
         this.close();
         return;
      }

      // the UI scale hotkey (Ctrl +/-) changed the scale: re-layout everything
      // compare against the CLAMPED scale ShadeClock actually uses: on small screens it is
      // below the requested factor, which re-initialised every page + the sidebar every frame
      ShadeClock fresh = ShadeClock.of(this.width, this.height, this.windowOffX, this.windowOffY, UiScale.current().factor());
      if (!fresh.equals(this.layout)) {
         // A window resize can keep the same scale while moving / resizing the
         // window, so compare the whole layout (position + size + scale).
         this.layout = fresh;
         this.modules.init(this.layout);
         this.themes.init(this.layout);
         this.configs.init(this.layout);
         this.settings.init(this.layout);
         this.sidebar.init(this.layout, () -> this.currentTab, this);
         this.layoutTopBar();
      }

      tickRgbFlow();
      float reveal = this.entrance.current();
      // backdrop dim
      this.drawBackdrop(context, reveal);
      if (reveal > 0.0F) {
         float cx = (float)this.layout.x() + (float)this.layout.width() * 0.5F;
         float cy = (float)this.layout.y() + (float)this.layout.height() * 0.5F;
         GradientTable.entrance(context, cx, cy, reveal, 0.96F, () -> {
            if (!com.zyrix.kynex.ui.kynex.StencilCache.isDisabled("shadow")) {
               TintQueue.windowChrome(context, this.layout);
            } else {
               TintQueue.surface(
                  context,
                  (float)this.layout.x(),
                  (float)this.layout.y(),
                  (float)this.layout.width(),
                  (float)this.layout.height(),
                  12.0F * this.layout.scale(),
                  0.6F,
                  0.25F,
                  false,
                  Theme.ACCENT
               );
            }

            this.drawAmbientParticles(context, false);
            this.sidebar.render(context, this.layout, this.currentTab);
            this.drawTopBar(context, mouseX, mouseY, delta);
            float contentAlpha = this.contentFade.current();
            float slideOff = (float)this.slideDir * 12.0F * this.layout.scale() * (1.0F - this.pageSlide.current());
            GradientTable.translate(context, slideOff, 6.0F * this.layout.scale() * (1.0F - contentAlpha), () -> com.zyrix.kynex.render.Opacity.with(contentAlpha, () -> this.page().draw(context, this.layout, mouseX, mouseY, delta, contentAlpha)));
            // the surface / glass pills only belong on the Theme page
            if ("THEME".equals(this.currentTab)) {
               this.pills.render(context, this.layout, mouseX, mouseY);
            }

            this.drawAmbientParticles(context, true);
            this.renderWidgets(context, mouseX, mouseY, delta);
            this.palette().render(context, this.layout);
         });
      }
   }

   private void renderWidgets(DrawContext context, int mouseX, int mouseY, float delta) {
      for (ChromaGraph tab : this.sidebar.tabs()) {
         tab.render(context, mouseX, mouseY, delta);
      }

      if (this.themeButton != null) {
         this.drawThemePill(context, mouseX, mouseY);
      }

      if (this.sidebar.settingsButton() != null) {
         this.sidebar.settingsButton().render(context, mouseX, mouseY, delta);
      }

      if (this.searchBox != null) {
         this.searchBox.render(context, mouseX, mouseY, delta);
         // the little frosted "Ctrl K" badge at the field's right edge
         float bs = 5.5F * this.layout.scale();
         String badge = "Ctrl K";
         float bw = Text.width(badge, bs) + 6.0F * this.layout.scale();
         float bh = 9.0F * this.layout.scale();
         float bx = (float)(this.searchBox.getX() + this.searchBox.getWidth()) - 3.0F * this.layout.scale() - bw;
         float by = (float)(this.searchBox.getY() + this.searchBox.getHeight()) - 3.0F * this.layout.scale() - bh;
         Draw.bordered(context, bx, by, bw, bh, 3.0F * this.layout.scale(), com.zyrix.kynex.util.Colors.withAlpha(Theme.CONTROL, 0.55F), Theme.TOGGLE_OFF_BORDER);
         Text.drawCenteredX(context, badge, bx + bw / 2.0F, by + bh / 2.0F, bs, Theme.MUTED);
      }
   }

   /** Kynex tintTexel + traceSpan: greeting, FPS/ms/time strip and search. */
   private void drawTopBar(DrawContext context, int mouseX, int mouseY, float delta) {
      float scale = this.layout.scale();
      MinecraftClient client = MinecraftClient.getInstance();
      float greetX = (float)this.layout.contentX() + 12.0F * scale;
      float greetY = (float)this.layout.y() + 19.0F * scale;

      // the FPS | ms | HH:mm strip, right-aligned to the left of the search box
      String ping = "...";
      if (client.getNetworkHandler() != null && client.player != null) {
         Integer latency = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) == null
            ? null
            : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()).getLatency();
         ping = latency == null ? "..." : "" + latency;
      }

      String[] stats = new String[]{client.getCurrentFps() + " FPS", ping + "ms", LocalTime.now().format(TIME)};
      int[] colors = new int[]{Theme.TEXT, Theme.MUTED, Theme.ACCENT};
      float size = 7.0F * scale;
      float gap = 6.0F * scale;
      float width = gap;

      for (String stat : stats) {
         width += Text.width(stat, size);
      }

      width += (stats.length - 1) * gap + gap;

      int gear = this.layout.atLeastOne(16.0F);
      float button = this.themeButton != null ? (float)this.themeButton.getWidth() : (float)this.layout.atLeastOne(16.0F);
      float searchW = this.searchBox != null ? (float)this.searchBox.getWidth() : 120.0F * scale;
      float x = (float)this.layout.right() - this.layout.scaled(14.0F) - gear - this.layout.scaled(6.0F) - button - this.layout.scaled(6.0F) - searchW - this.layout.scaled(8.0F) - width;
      float y = (float)this.layout.y() + 10.0F * scale;
      float height = 18.0F * scale;

      // greeting first, fitted into whatever space is left before the stats
      Text.drawCentered(context, "Hello, ", greetX, greetY, 8.5F * scale, Theme.MUTED);
      float nameX = greetX + Text.width("Hello, ", 8.5F * scale);
      float nameSpace = Math.max(30.0F * scale, x - nameX - 12.0F * scale);
      Text.drawCentered(context, Text.fit(client.getSession().getUsername(), nameSpace, 8.5F * scale), nameX, greetY, 8.5F * scale, Theme.TEXT);
      // the rounded stats pill with a clear border (CONTROL fill + BORDER ring)
      Draw.bordered(context, x, y, width, height, height / 2.0F, com.zyrix.kynex.util.Colors.withAlpha(Theme.CONTROL, 0.85F), Theme.POPUP_BORDER);
      float penX = x + gap / 2.0F + gap * 0.5F;

      for (int i = 0; i < stats.length; i++) {
         Text.drawCentered(context, stats[i], penX, y + height / 2.0F, size, colors[i]);
         penX += Text.width(stats[i], size);
         if (i < stats.length - 1) {
            float dot = 2.0F * scale;
            Draw.rect(context, penX + gap * 0.5F - dot * 0.5F, y + height / 2.0F - dot * 0.5F, dot, dot, dot * 0.5F, Theme.DIM);
            penX += gap;
         }
      }
   }

   @Override
   public boolean keyPressed(KeyInput key) {
      if (this.palette().keyPressed(key)) {
         return true;
      }

      // 1) a card is listening for a bind: consume EVERYTHING (the user's
      // keybind rule - ESC/Backspace/Delete clear to -1, other keys assign).
      if (this.modules.captureBind(key)) {
         return true;
      }

      int code = key.getKeycode();
      if (code == 256) {
         if (this.searchBox != null && this.searchBox.isFocused() && !this.search.isBlank()) {
            this.search = "";
            this.modules.setQuery("");
            return true;
         }

         // ESC closes the centered settings overlay before the GUI itself
         if (this.modules.hasPopup()) {
            this.modules.dismissPopup();
            return true;
         }

         this.triggerClose();
         return true;
      } else if (code == GLFW.GLFW_KEY_K && (key.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0) {
         // Ctrl+K opens the command palette
         this.palette().open();
         return true;
      } else if (this.getFocused() != null && this.getFocused().keyPressed(key)) {
         // the focused search field consumes typing / navigation keys
         return true;
      } else if (!(this.getFocused() instanceof QuadCursor) && (code == GLFW.GLFW_KEY_RIGHT_SHIFT || code == GLFW.GLFW_KEY_LEFT_SHIFT) && System.currentTimeMillis() - this.openClock > 250L) {
         // Shift only closes the GUI while the search field is not focused
         // (Shift is a typing modifier there)
         this.triggerClose();
         return true;
      } else if (this.page().keyPressed(key)) {
         return true;
      } else {
         return super.keyPressed(key);
      }
   }

   @Override
   public boolean charTyped(CharInput input) {
      if (this.palette().charTyped(input.codepoint())) {
         return true;
      }

      if (this.getFocused() instanceof QuadCursor cursor && cursor.capturesInput()) {
         return cursor.charTyped(input);
      }

      return false;
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      if (this.palette().mouseClicked(this.layout, click.x(), click.y())) {
         return true;
      }

      if (this.modules.captureBindMouse(click.button())) {
         return true;
      }

      if (this.searchBox != null && !this.hitWidget(this.searchBox, click)) {
         // clicking outside the search field leaves it
         this.setFocused(null);
      }

      if ("THEME".equals(this.currentTab) && this.pills.click(this.layout, click.x(), click.y())) {
         return true;
      }

      // NOTE: only the ACTIVE page receives card clicks - ModulesPage must
      // not steal them while ThemesPage / ConfigsPage / SettingsPage is open.
      // page() returns ModulesPage for the module tabs anyway.
      if (this.page().mouseClicked(click, doubled)) {
         return true;
      }

      for (ChromaGraph tab : this.sidebar.tabs()) {
         if (click.x() >= (double)tab.getX() && click.x() < (double)tab.getRight() && click.y() >= (double)tab.getY() && click.y() < (double)tab.getBottom()) {
            tab.onClick(click, doubled);
            return true;
         }
      }

      if (this.themeButton != null && this.hitWidget(this.themeButton, click)) {
         this.themeButton.onClick(click, doubled);
         return true;
      }

      BlendBuffer gearButton = this.sidebar.settingsButton();
      if (gearButton != null && this.hitWidget(gearButton, click)) {
         gearButton.onClick(click, doubled);
         return true;
      }

      if (this.searchBox != null && this.hitWidget(this.searchBox, click)) {
         this.setFocused(this.searchBox);
         this.searchBox.onClick(click, doubled);
         return true;
      }

      if (this.layout.inTopBar(click.x(), click.y())) {
         this.dragging = true;
         this.dragX = click.x() - (double)this.layout.x();
         this.dragY = click.y() - (double)this.layout.y();
         if (this.searchBox != null) {
            this.setFocused(null);
         }

         return true;
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseDragged(Click click, double dx, double dy) {
      if (this.dragging) {
         int maxOffX = Math.max(0, this.width - this.layout.width());
         int maxOffY = Math.max(0, this.height - this.layout.height());
         int baseX = (this.width - this.layout.width()) / 2;
         int baseY = (this.height - this.layout.height()) / 2;
         this.windowOffX = Math.clamp((int)Math.round(click.x() - this.dragX) - baseX, -baseX, Math.max(0, maxOffX) - baseX);
         this.windowOffY = Math.clamp((int)Math.round(click.y() - this.dragY) - baseY, -baseY, Math.max(0, maxOffY) - baseY);
         this.layout = ShadeClock.of(this.width, this.height, this.windowOffX, this.windowOffY, UiScale.current().factor());
         // everything follows the window: pages, sidebar tabs, gear, search
         this.modules.init(this.layout);
         this.themes.init(this.layout);
         this.configs.init(this.layout);
         this.settings.init(this.layout);
         this.sidebar.init(this.layout, () -> this.currentTab, this);
         this.layoutTopBar();
         return true;
      }

      // not dragging the window: the active page may be dragging a slider
      return this.page().mouseDragged(click, dx, dy) || super.mouseDragged(click, dx, dy);
   }

   private boolean hitWidget(net.minecraft.client.gui.widget.ClickableWidget widget, Click click) {
      return click.x() >= (double)widget.getX() && click.x() < (double)widget.getRight() && click.y() >= (double)widget.getY() && click.y() < (double)widget.getBottom();
   }

   @Override
   public boolean mouseReleased(Click click) {
      this.dragging = false;
      // the active page finishes its slider drag (if any)
      return this.page().mouseReleased(click) || super.mouseReleased(click);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (this.palette().mouseScrolled(vertical)) {
         return true;
      }

      return this.page().mouseScrolled(vertical) || super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
   }

   /** The user-facing close: fade out, save, then actually close. */
   public void triggerClose() {
      if (!this.closing) {
         this.closing = true;
         UiSounds.close();
         this.entrance.snap(1.0F);
         this.entrance.to(0.0F);
         KynexBackend.save();
      }
   }

   @Override
   public void close() {
      if (!this.closing) {
         this.triggerClose();
      }

      if (this.entrance.current() <= 0.0F) {
         super.close();
      }
   }

   @Override
   public void removed() {
      KynexHudState.setClickGuiOpen(false);
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   public ModulesPage modulesPage() {
      return this.modules;
   }
}
