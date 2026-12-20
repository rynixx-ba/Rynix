package com.zyrix.kynex.ui.clickgui;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.gui.ThemePreset;
import com.zyrix.kynex.backend.KynexBackend;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.screen.KynexHudEditorScreen;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.input.KeyInput;

/**
 * The Ctrl+K command palette: fuzzy search over modules, theme presets and
 * ClickGui pages, with per-character match highlighting. Up/Down move (wrap
 * around), Enter activates, Tab opens the module's settings, Esc closes.
 */
final class CommandPalette {
   private static final int VISIBLE_ROWS = 8;

   /** One palette row: a module, a theme preset, a ClickGui page or a tool action. */
   private static final class Entry {
      final String name;
      final String kind;
      final Module module;
      final ThemePreset preset;
      final String page;
      final String action;
      final int score;
      final boolean[] matched;

      Entry(String name, String kind, Module module, ThemePreset preset, String page, String action, int score, boolean[] matched) {
         this.name = name;
         this.kind = kind;
         this.module = module;
         this.preset = preset;
         this.page = page;
         this.action = action;
         this.score = score;
         this.matched = matched;
      }
   }

   private final ClickGui gui;
   private final ModulesPage modules;
   private final HaloStore reveal = new HaloStore(0.0F, 140, HaloStore.MipClock.EASE_OUT_EXPO);
   private boolean open;
   private String query = "";
   private int index;
   private int top;

   CommandPalette(ClickGui gui, ModulesPage modules) {
      this.gui = gui;
      this.modules = modules;
   }

   boolean isOpen() {
      return this.open;
   }

   void open() {
      this.open = true;
      this.query = "";
      this.index = 0;
      this.top = 0;
      this.reveal.to(1.0F);
   }

   void close() {
      this.open = false;
      this.reveal.to(0.0F);
   }

   /**
    * Fuzzy subsequence score: every query character must appear in order.
    * Contiguous runs, word starts and early matches score higher; the matched
    * character positions are flagged for the highlight pass.
    */
   private static int fuzzyScore(String needle, String haystack, boolean[] matched) {
      if (needle.isEmpty()) {
         return 0;
      }

      int h = 0;
      int previous = -2;
      int streak = 0;
      int score = 0;
      for (int n = 0; n < needle.length(); n++) {
         char wanted = Character.toLowerCase(needle.charAt(n));
         if (wanted == ' ') {
            continue;
         }

         int found = -1;
         while (h < haystack.length()) {
            if (Character.toLowerCase(haystack.charAt(h)) == wanted) {
               found = h++;
               break;
            }

            h++;
         }

         if (found < 0) {
            return -1;
         }

         if (matched != null) {
            matched[found] = true;
         }

         score += 10;
         if (found == previous + 1) {
            streak++;
            score += 5 * streak;
         } else {
            streak = 0;
            score -= Math.min(6, found - (previous + 1));
         }

         if (found == 0 || haystack.charAt(found - 1) == ' ' || Character.isUpperCase(haystack.charAt(found))) {
            score += 8;
         }

         previous = found;
      }

      return score;
   }

   private List<Entry> results() {
      List<Entry> result = new ArrayList<>();
      String needle = this.query.trim();
      // modules
      for (Module module : ModuleRegistry.getModules()) {
         if (module.getName() == null || module.isHiddenModule()) {
            continue;
         }

         boolean[] matched = new boolean[module.getName().length()];
         int score = fuzzyScore(needle, module.getName(), matched);
         if (score >= 0) {
            result.add(new Entry(module.getName(), module.getCategory() == null ? "" : module.getCategory(), module, null, null, null, score, matched));
         }
      }

      // theme presets
      for (ThemePreset preset : ThemePreset.KYNEX_GRID) {
         String name = preset.getDisplayName();
         boolean[] matched = new boolean[name.length()];
         int score = fuzzyScore(needle, name, matched);
         if (score >= 0 && (!needle.isEmpty() || name.length() > 0)) {
            result.add(new Entry(name, "Theme", null, preset, null, null, score, matched));
         }
      }

      // ClickGui pages + HUD editor tool
      String[][] pages = {
         {"Settings", "Page", "SETTINGS", null},
         {"Themes", "Page", "THEME", null},
         {"Configs", "Page", "CONFIGS", null},
         {"HUD Editor", "Tool", null, "hudEditor"}
      };
      for (String[] page : pages) {
         boolean[] matched = new boolean[page[0].length()];
         int score = fuzzyScore(needle, page[0], matched);
         if (score >= 0) {
            result.add(new Entry(page[0], page[1], null, null, page[2], page[3], score, matched));
         }
      }

      result.sort((x, y) -> {
         int cmp = Integer.compare(y.score, x.score);
         return cmp != 0 ? cmp : x.name.compareToIgnoreCase(y.name);
      });
      return result;
   }

   private void applyTheme(ThemePreset preset) {
      Theme.setAccent(preset.getPrimary());
      try {
         com.zyrix.client.gui.ThemeEngine.applyPreset(preset);
      } catch (Throwable ignored) {
      }
   }

   boolean mouseScrolled(double vertical) {
      if (!this.open) {
         return false;
      }

      int size = this.results().size();
      if (size > 0) {
         this.index = Math.floorMod(this.index - (int)Math.signum(vertical), size);
      }

      return true;
   }

   /** {x, y, w, h} of the palette box and the row height. */
   private float[] box(ShadeClock layout) {
      float scale = layout.scale();
      float w = Math.min((float)layout.contentWidth() * 0.78F, 330.0F * scale);
      float rowH = 13.0F * scale;
      // header (23) + 8 rows + footer (22, separated from the list)
      float h = 23.0F * scale + VISIBLE_ROWS * rowH + 22.0F * scale;
      float x = (float)layout.contentX() + ((float)layout.contentWidth() - w) / 2.0F;
      float y = (float)layout.y() + (float)layout.height() * 0.2F;
      return new float[]{x, y, w, h, rowH};
   }

   private static void drawHighlighted(DrawContext context, Entry entry, float x, float centerY, float size, int baseColor, int matchColor) {
      String name = Text.fit(entry.name, 9999.0F, size);
      if (entry.matched == null || entry.matched.length == 0) {
         Text.drawCentered(context, name, x, centerY, size, baseColor);
         return;
      }

      List<Text.Span> spans = new ArrayList<>();
      StringBuilder run = new StringBuilder();
      int runColor = -1;
      for (int i = 0; i < name.length(); i++) {
         boolean hit = i < entry.matched.length && entry.matched[i];
         int color = hit ? matchColor : baseColor;
         if (runColor != -1 && color != runColor) {
            spans.add(new Text.Span(run.toString(), runColor));
            run.setLength(0);
         }

         runColor = color;
         run.append(name.charAt(i));
      }

      if (!run.isEmpty()) {
         spans.add(new Text.Span(run.toString(), runColor));
      }

      Text.draw(context, spans, x, Text.centeredBaseline("", size, centerY), size);
   }

   void render(DrawContext context, ShadeClock layout) {
      float shown = this.reveal.current();
      if (shown <= 0.0F) {
         return;
      }

      float scale = layout.scale();
      float[] box = this.box(layout);
      List<Entry> results = this.results();
      this.index = Math.clamp(this.index, 0, Math.max(0, results.size() - 1));
      if (this.index < this.top) {
         this.top = this.index;
      } else if (this.index >= this.top + VISIBLE_ROWS) {
         this.top = this.index - VISIBLE_ROWS + 1;
      }

      this.top = Math.clamp(this.top, 0, Math.max(0, results.size() - VISIBLE_ROWS));
      com.zyrix.kynex.render.Opacity.with(shown, () -> {
         ScreenRect window = new ScreenRect(layout.x(), layout.y(), layout.width(), layout.height());
         Scissor.clip(window, () -> {
            Draw.rect(context, (float)layout.x(), (float)layout.y(), (float)layout.width(), (float)layout.height(), 0.0F, 0x99000000);
            // opaque dark base so the module grid never bleeds through, then a subtle glass sheen
            Draw.rect(context, box[0], box[1], box[2], box[3], 8.0F * scale, Colors.withAlpha(0xFF05070D, 0.97F));
            RasterStack.pushLane(context, box[0], box[1], box[2], box[3], 8.0F * scale, 0.45F, 0.75F, true, Theme.POPUP_BORDER, false);
            Draw.rect(context, box[0] + 1.0F, box[1] + 1.0F, box[2] - 2.0F, box[3] - 2.0F, 7.0F * scale, Colors.withAlpha(0xFF0A0E18, 0.86F));
            float size = 7.5F * scale;
            float pad = 9.0F * scale;
            float headY = box[1] + 10.0F * scale;
            boolean blank = this.query.isEmpty();
            String shownText = blank ? "Search modules, themes, pages..." : this.query + "|";
            Text.drawCentered(context, shownText, box[0] + pad, headY, size, blank ? Theme.MUTED : Theme.TEXT);
            String badge = "Ctrl K";
            float badgeSize = 5.5F * scale;
            float badgeW = Text.width(badge, badgeSize) + 8.0F * scale;
            Draw.bordered(context, box[0] + box[2] - pad - badgeW, headY - 5.0F * scale, badgeW, 10.0F * scale, 3.0F * scale, Colors.withAlpha(Theme.CONTROL, 0.8F), Theme.TOGGLE_OFF_BORDER);
            Text.drawCenteredX(context, badge, box[0] + box[2] - pad - badgeW / 2.0F, headY, badgeSize, Theme.MUTED);
            Draw.rect(context, box[0] + pad, box[1] + 20.0F * scale - 1.0F, box[2] - 2.0F * pad, 1.0F, 0.0F, Colors.withAlpha(Theme.TOGGLE_OFF_BORDER, 0.8F));

            float rowsTop = box[1] + 23.0F * scale;
            float listH = VISIBLE_ROWS * box[4];
            ScreenRect listRect = new ScreenRect(
               Math.round(box[0] + 3.0F * scale),
               Math.round(rowsTop),
               Math.round(box[2] - 6.0F * scale),
               Math.round(listH));
            Scissor.clip(listRect, () -> {
               for (int r = 0; r < VISIBLE_ROWS && this.top + r < results.size(); r++) {
                  Entry entry = results.get(this.top + r);
                  float y = rowsTop + r * box[4];
                  boolean selected = this.top + r == this.index;
                  if (selected) {
                     Draw.rect(context, box[0] + 4.0F * scale, y, box[2] - 8.0F * scale, box[4] - 1.0F * scale, 4.0F * scale, Colors.withAlpha(Theme.ACCENT, 0.2F));
                     Draw.rect(context, box[0] + 5.0F * scale, y + 2.0F * scale, 2.0F * scale, box[4] - 5.0F * scale, 1.0F * scale, Theme.ACCENT);
                  }

                  float midY = y + (box[4] - 1.0F * scale) / 2.0F;
                  float nameX = box[0] + pad + 4.0F * scale;
                  drawHighlighted(context, entry, nameX, midY, 7.0F * scale, selected ? Theme.TEXT : Colors.withAlpha(Theme.TEXT, 0.82F), Theme.ACCENT);
                  boolean isTheme = entry.preset != null;
                  boolean isModule = entry.module != null;
                  boolean on = isModule && entry.module.isEnabled();
                  float pillW = 16.0F * scale;
                  float pillH = 8.0F * scale;
                  float pillX = box[0] + box[2] - pad - pillW;
                  String pill = isModule ? (on ? "ON" : "OFF") : (isTheme ? "SET" : (entry.action != null ? "RUN" : "GO"));
                  boolean pillOn = on || !isModule;
                  Draw.bordered(context, pillX, midY - pillH / 2.0F, pillW, pillH, pillH / 2.0F, pillOn ? Theme.ACCENT : Theme.TOGGLE_OFF, pillOn ? Theme.ACCENT : Theme.TOGGLE_OFF_BORDER);
                  Text.drawCenteredX(context, pill, pillX + pillW / 2.0F, midY, 4.5F * scale, pillOn ? Theme.ON_ACCENT : Theme.MUTED);
                  String category = entry.kind;
                  Text.drawCentered(context, category, pillX - 6.0F * scale - Text.width(category, 5.5F * scale), midY, 5.5F * scale, Theme.MUTED);
               }
            });

            if (results.isEmpty()) {
               Text.drawCenteredX(context, "No results", box[0] + box[2] / 2.0F, rowsTop + 12.0F * scale, 7.0F * scale, Theme.MUTED);
            }

            // footer separator: keeps the hints visually clear of the last row
            Draw.rect(context, box[0] + pad, box[1] + box[3] - 19.0F * scale, box[2] - 2.0F * pad, 1.0F, 0.0F, Colors.withAlpha(Theme.TOGGLE_OFF_BORDER, 0.7F));
            String[][] hints = {{"Up/Down", "move"}, {"Enter", "run"}, {"Tab", "settings"}, {"Esc", "close"}};
            float hintSize = 5.0F * scale;
            float pen = box[0] + pad;
            float hintY = box[1] + box[3] - 10.0F * scale;
            for (String[] hint : hints) {
               float keyW = Text.width(hint[0], hintSize) + 6.0F * scale;
               Draw.bordered(context, pen, hintY - 4.5F * scale, keyW, 9.0F * scale, 3.0F * scale, Colors.withAlpha(Theme.CONTROL, 0.8F), Theme.TOGGLE_OFF_BORDER);
               Text.drawCenteredX(context, hint[0], pen + keyW / 2.0F, hintY, hintSize, Theme.MUTED);
               pen += keyW + 3.0F * scale;
               Text.drawCentered(context, hint[1], pen, hintY, hintSize, Theme.DIM);
               pen += Text.width(hint[1], hintSize) + 8.0F * scale;
            }
         });
      });
   }

   /** Returns true when the key was consumed (the palette eats every key while open). */
   boolean keyPressed(KeyInput key) {
      if (!this.open) {
         return false;
      }

      int code = key.getKeycode();
      List<Entry> results = this.results();
      int size = results.size();
      switch (code) {
         case 256 -> this.close();
         case 265 -> this.index = size == 0 ? 0 : Math.floorMod(this.index - 1, size);
         case 264 -> this.index = size == 0 ? 0 : Math.floorMod(this.index + 1, size);
         case 266 -> this.index = Math.max(0, this.index - VISIBLE_ROWS);
         case 267 -> this.index = Math.min(Math.max(0, size - 1), this.index + VISIBLE_ROWS);
         case 257, 335 -> this.activate(results);
         case 258 -> {
            if (this.index < results.size()) {
               Entry entry = results.get(this.index);
               if (entry.module != null) {
                  this.close();
                  this.gui.openModuleSettings(entry.module);
               } else if (entry.preset != null) {
                  this.applyTheme(entry.preset);
               }
            }
         }
         case 259 -> {
            if (!this.query.isEmpty()) {
               this.query = this.query.substring(0, this.query.length() - 1);
               this.index = 0;
               this.top = 0;
            }
         }
         default -> {
         }
      }

      return true;
   }

   /** Enter / row click: toggles a module, applies a theme, opens a page or runs a tool. */
   private void activate(List<Entry> results) {
      if (this.index >= 0 && this.index < results.size()) {
         Entry entry = results.get(this.index);
         if (entry.module != null) {
            KynexBackend.toggle(entry.module, !entry.module.isEnabled());
         } else if (entry.preset != null) {
            this.applyTheme(entry.preset);
         } else if (entry.page != null) {
            this.close();
            this.gui.openTab(entry.page);
         } else if ("hudEditor".equals(entry.action)) {
            this.close();
            MinecraftClient.getInstance().setScreen(new KynexHudEditorScreen(null));
         }
      }
   }

   boolean charTyped(int codepoint) {
      if (!this.open) {
         return false;
      }

      if (codepoint >= 32 && this.query.length() < 32) {
         this.query += new String(Character.toChars(codepoint));
         this.index = 0;
         this.top = 0;
      }

      return true;
   }

   /** A click outside the box closes it; clicks inside are swallowed. */
   boolean mouseClicked(ShadeClock layout, double px, double py) {
      if (!this.open) {
         return false;
      }

      float[] box = this.box(layout);
      if (!(px >= (double)box[0] && px < (double)(box[0] + box[2]) && py >= (double)box[1] && py < (double)(box[1] + box[3]))) {
         this.close();
         return true;
      }

      // a click on a result row selects and activates it
      float scale = layout.scale();
      float rowsTop = box[1] + 23.0F * scale;
      int r = (int)Math.floor((py - (double)rowsTop) / (double)box[4]);
      List<Entry> results = this.results();
      if (py >= (double)rowsTop && r >= 0 && r < VISIBLE_ROWS && this.top + r < results.size()) {
         this.index = this.top + r;
         this.activate(results);
      }

      return true;
   }
}
