package com.zyrix.kynex.ui.clickgui;

import com.zyrix.client.config.ModuleConfigSerializer;
import com.zyrix.client.config.PresetFileStore;
import com.zyrix.kynex.backend.KynexBackend;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;

/**
 * The Configs page: module-config autosave controls plus a local config
 * manager (create snapshot, load, duplicate, delete) backed by
 * PresetFileStore / ModuleConfigSerializer.
 */
public final class ConfigsPage implements Page {
   private static final float ROW_HEIGHT = 24.0F;
   private static final float ROW_GAP = 4.0F;
   private static final int MAX_ROWS = 7;

   private ShadeClock layout;
   private List<PresetFileStore.Entry> entries = new ArrayList<>();
   private String activeName;
   private String status = "";
   private boolean statusPositive = true;
   private long statusUntilMs;

   @Override
   public void init(ShadeClock layout) {
      this.layout = layout;
      if (this.entries.isEmpty()) {
         this.reload();
      }
   }

   private void reload() {
      try {
         this.entries = PresetFileStore.listPresets();
      } catch (Throwable t) {
         this.entries = new ArrayList<>();
      }

      this.activeName = PresetFileStore.readActivePresetName();
   }

   private void status(String text, boolean positive) {
      this.status = text == null ? "" : text;
      this.statusPositive = positive;
      this.statusUntilMs = System.currentTimeMillis() + 4000L;
   }

   private float headerY() {
      return (float)this.layout.contentY() + (float)this.layout.padding();
   }

   private float buttonY() {
      return this.headerY() + 52.0F * this.layout.scale();
   }

   private float listY() {
      return this.headerY() + 78.0F * this.layout.scale();
   }

   private float rowY(int index) {
      return this.listY() + (float)index * (ROW_HEIGHT + ROW_GAP) * this.layout.scale();
   }

   private float[] buttonRect(int index) {
      float scale = this.layout.scale();
      float y = this.buttonY();
      float h = 18.0F * scale;
      float saveW = 74.0F * scale;
      float newW = 58.0F * scale;
      float x = (float)this.layout.rowX();
      return index == 0 ? new float[]{x, y, saveW, h} : new float[]{x + saveW + 6.0F * scale, y, newW, h};
   }

   /** Action chips inside a config row: 0 = Load, 1 = Copy, 2 = Del. */
   private float[] rowActionRect(int index, int action) {
      float scale = this.layout.scale();
      float w = (action == 0 ? 34.0F : 30.0F) * scale;
      float h = 14.0F * scale;
      float right = (float)(this.layout.rowX() + this.layout.rowWidth()) - 6.0F * scale;
      float delX = right - w;
      float copyX = delX - 4.0F * scale - w;
      float loadX = copyX - 4.0F * scale - w;
      float x = action == 0 ? loadX : (action == 1 ? copyX : delX);
      float y = this.rowY(index) + (ROW_HEIGHT * scale - h) / 2.0F;
      return new float[]{x, y, w, h};
   }

   private static boolean hit(double mx, double my, float[] r) {
      return mx >= (double)r[0] && mx < (double)(r[0] + r[2]) && my >= (double)r[1] && my < (double)(r[1] + r[3]);
   }

   @Override
   public void draw(DrawContext context, ShadeClock layout, int mouseX, int mouseY, float delta, float contentAlpha) {
      this.init(layout);
      com.zyrix.kynex.render.Opacity.with(contentAlpha, () -> {
         float scale = layout.scale();
         float y = this.headerY();
         float x = (float)layout.rowX();
         RasterStack.pushLane(context, x, y, (float)layout.rowWidth(), 44.0F * scale, 8.0F * scale, 0.9F, 0.08F, true, Theme.ACCENT, false);
         Text.draw(context, "Module configuration", x + 10.0F * scale, y + 16.0F * scale, 8.0F * scale, Theme.TEXT);
         Text.draw(context, "Every module / setting / bind change saves instantly to config.", x + 10.0F * scale, y + 30.0F * scale, 6.5F * scale, Theme.MUTED);

         // toolbar: Save now + New
         String[] labels = new String[]{"Save now", "+ New"};
         for (int i = 0; i < labels.length; i++) {
            float[] r = this.buttonRect(i);
            boolean hover = (float)mouseX >= r[0] && (float)mouseX < r[0] + r[2] && (float)mouseY >= r[1] && (float)mouseY < r[1] + r[3];
            RasterStack.pushLane(context, r[0], r[1], r[2], r[3], 5.0F * scale, hover ? 0.95F : 0.85F, 0.5F, true, Theme.ACCENT, hover);
            Draw.rect(context, r[0], r[1], r[2], r[3], 5.0F * scale, com.zyrix.kynex.ui.kynex.TintQueue.lerpRamp(Theme.ACCENT, 235));
            Text.drawCenteredX(context, labels[i], r[0] + r[2] / 2.0F, r[1] + r[3] / 2.0F, 7.0F * scale, Theme.ON_ACCENT);
         }

         // config list
         int shown = Math.min(this.entries.size(), MAX_ROWS);
         if (this.entries.isEmpty()) {
            Text.draw(context, "No saved configs yet - press \"+ New\" to snapshot the current setup.", x + 2.0F * scale, this.listY() + 8.0F * scale, 6.5F * scale, Theme.MUTED);
         }

         for (int i = 0; i < shown; i++) {
            PresetFileStore.Entry entry = this.entries.get(i);
            float ry = this.rowY(i);
            float rh = ROW_HEIGHT * scale;
            boolean active = entry.fileName.equals(this.activeName);
            RasterStack.pushLane(context, x, ry, (float)layout.rowWidth(), rh, 6.0F * scale, 0.85F, active ? 0.55F : 0.08F, true, Theme.ACCENT, false);
            String name = entry.jsonVersion != null && entry.jsonVersion.name != null && !entry.jsonVersion.name.isBlank() ? entry.jsonVersion.name : entry.fileName;
            float nameMax = (float)layout.rowWidth() - 150.0F * scale;
            Text.draw(context, Text.fit(name, nameMax, 7.5F * scale), x + 8.0F * scale, ry + rh * 0.5F, 7.5F * scale, Theme.TEXT);
            if (active) {
               String badge = "ACTIVE";
               float bw = Text.width(badge, 5.5F * scale) + 8.0F * scale;
               float bx = x + (float)layout.rowWidth() - 6.0F * scale - (34.0F + 30.0F + 30.0F + 8.0F) * scale - bw - 6.0F * scale;
               Draw.rect(context, bx, ry + rh * 0.5F - 5.0F * scale, bw, 10.0F * scale, 5.0F * scale, Colors.withAlpha(Theme.ACCENT, 0.85F));
               Text.drawCenteredX(context, badge, bx + bw / 2.0F, ry + rh * 0.5F, 5.5F * scale, Theme.ON_ACCENT);
            }

            String[] actions = new String[]{"Load", "Copy", "Del"};
            for (int a = 0; a < actions.length; a++) {
               float[] r = this.rowActionRect(i, a);
               boolean hover = (float)mouseX >= r[0] && (float)mouseX < r[0] + r[2] && (float)mouseY >= r[1] && (float)mouseY < r[1] + r[3];
               boolean danger = a == 2;
               int ring = danger ? Colors.withAlpha(0xFFF87171, hover ? 0.9F : 0.45F) : (hover ? Theme.ACCENT : Theme.TOGGLE_OFF_BORDER);
               Draw.bordered(context, r[0], r[1], r[2], r[3], 4.0F * scale, Colors.withAlpha(Theme.CONTROL, 0.75F), ring);
               Text.drawCenteredX(context, actions[a], r[0] + r[2] / 2.0F, r[1] + r[3] / 2.0F, 6.0F * scale, danger ? 0xFFF87171 : (hover ? Theme.TEXT : Theme.MUTED));
            }
         }

         if (this.entries.size() > MAX_ROWS) {
            Text.draw(context, "+" + (this.entries.size() - MAX_ROWS) + " more configs", x + 2.0F * scale, this.listY() + (MAX_ROWS * (ROW_HEIGHT + ROW_GAP)) * scale, 6.0F * scale, Theme.MUTED);
         }

         // transient inline status (the HUD toasts are not visible while the GUI is open)
         if (System.currentTimeMillis() < this.statusUntilMs && !this.status.isEmpty()) {
            float sy = (float)layout.bottom() - (float)layout.padding() - 8.0F * scale;
            Text.draw(context, this.status, x, sy, 6.5F * scale, this.statusPositive ? Theme.ACCENT : 0xFFF87171);
         }
      });
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      if (this.layout == null) {
         return false;
      }

      for (int i = 0; i < 2; i++) {
         if (hit(click.x(), click.y(), this.buttonRect(i))) {
            if (i == 0) {
               this.saveNow();
            } else {
               this.createSnapshot();
            }

            return true;
         }
      }

      int shown = Math.min(this.entries.size(), MAX_ROWS);
      for (int i = 0; i < shown; i++) {
         for (int a = 0; a < 3; a++) {
            if (hit(click.x(), click.y(), this.rowActionRect(i, a))) {
               PresetFileStore.Entry entry = this.entries.get(i);
               if (a == 0) {
                  this.load(entry);
               } else if (a == 1) {
                  this.duplicate(entry);
               } else {
                  this.delete(entry);
               }

               return true;
            }
         }
      }

      return false;
   }

   private void saveNow() {
      KynexBackend.save();

      try {
         if (this.activeName != null) {
            ModuleConfigSerializer.updateSavedConfig(this.activeName);
         }

         this.status("Saved" + (this.activeName != null ? " \u2014 " + this.activeName : ""), true);
      } catch (Exception e) {
         this.status("Save failed: " + e.getMessage(), false);
      }
   }

   private void createSnapshot() {
      try {
         String name = this.nextName();
         String saved = ModuleConfigSerializer.exportConfigJson(name, "Snapshot of current setup", username());
         if (saved == null || saved.isBlank()) {
            saved = name;
         }

         PresetFileStore.writeActivePresetName(saved);
         this.reload();
         this.status("Created " + saved, true);
      } catch (Exception e) {
         this.status("Create failed: " + e.getMessage(), false);
      }
   }

   private String nextName() {
      int n = 1;
      while (true) {
         String candidate = "Config " + n;
         boolean taken = false;

         for (PresetFileStore.Entry entry : this.entries) {
            if (candidate.equals(entry.fileName) || entry.jsonVersion != null && candidate.equals(entry.jsonVersion.name)) {
               taken = true;
               break;
            }
         }

         if (!taken) {
            return candidate;
         }

         ++n;
      }
   }

   private void load(PresetFileStore.Entry entry) {
      try {
         PresetFileStore.Preset preset = PresetFileStore.loadPreset(entry.fileName);
         if (preset == null) {
            this.status("Config not found: " + entry.fileName, false);
            return;
         }

         ModuleConfigSerializer.Result result = ModuleConfigSerializer.getSettingSetup(preset);
         PresetFileStore.writeActivePresetName(entry.fileName);
         KynexBackend.save();
         this.reload();
         if (result != null && result.applied) {
            this.status("Loaded " + displayName(entry) + " \u2014 " + result.appliedSettingCount + " settings applied", true);
         } else {
            this.status("Loaded " + displayName(entry), true);
         }
      } catch (Exception e) {
         this.status("Load failed: " + e.getMessage(), false);
      }
   }

   private void duplicate(PresetFileStore.Entry entry) {
      try {
         String copy = PresetFileStore.duplicatePreset(entry.fileName);
         this.reload();
         this.status("Duplicated \u2192 " + (copy != null ? copy : "copy"), true);
      } catch (Exception e) {
         this.status("Duplicate failed: " + e.getMessage(), false);
      }
   }

   private void delete(PresetFileStore.Entry entry) {
      try {
         boolean wasActive = entry.fileName.equals(this.activeName);
         PresetFileStore.deletePreset(entry.fileName);
         if (wasActive) {
            PresetFileStore.writeActivePresetName("");
         }

         this.reload();
         this.status("Deleted " + displayName(entry), true);
      } catch (Exception e) {
         this.status("Delete failed: " + e.getMessage(), false);
      }
   }

   private static String displayName(PresetFileStore.Entry entry) {
      return entry.jsonVersion != null && entry.jsonVersion.name != null && !entry.jsonVersion.name.isBlank() ? entry.jsonVersion.name : entry.fileName;
   }

   private static String username() {
      try {
         return MinecraftClient.getInstance().getSession().getUsername();
      } catch (Throwable t) {
         return "You";
      }
   }
}
