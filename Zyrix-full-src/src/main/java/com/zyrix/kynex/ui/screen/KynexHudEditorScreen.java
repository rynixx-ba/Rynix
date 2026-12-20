package com.zyrix.kynex.ui.screen;

import com.zyrix.kynex.hud.KynexHudLayout;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.ui.clickgui.UiSounds;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;

/**
 * Kynex HUD editor: drag any Kynex HUD widget, scroll to scale it, snap to
 * the screen centre / edges, toggle the grid and reset to defaults. Offsets
 * and scales are stored in KynexHudLayout (config/zyrixclient/hud_layout.json).
 */
public final class KynexHudEditorScreen extends Screen {
   private static final float SNAP = 6.0F;
   private final Screen parent;
   private String selected;
   private String dragging;
   private float dragOffX;
   private float dragOffY;
   private boolean grid = true;
   private float resetX;
   private float resetY;
   private float resetW;
   private float resetH;
   private float gridX;
   private float gridY;
   private float gridW;
   private float gridH;
   private boolean hoverPlayed;
   private boolean snapX;
   private boolean snapY;

   public KynexHudEditorScreen(Screen parent) {
      super(net.minecraft.text.Text.literal("Kynex HUD Editor"));
      this.parent = parent;
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   /** {anchorX, anchorY, defX, defY, defW, defH} matching KynexHudRenderer's layout wrappers. */
   private static float[] box(String id, int width, int height, float ui) {
      return switch (id) {
         case "performance" -> new float[]{width - 6.0F * ui, height - 30.0F * ui, width - 156.0F * ui, height - 94.0F * ui, 150.0F * ui, 64.0F * ui};
         case "scoreboard" -> new float[]{width - 8.0F * ui, height * 0.5F, width - 148.0F * ui, height * 0.5F - 60.0F * ui, 140.0F * ui, 120.0F * ui};
         case "keybinds" -> new float[]{0.0F, 22.0F * ui, 0.0F, 22.0F * ui, 110.0F * ui, 80.0F * ui};
         case "potions" -> new float[]{4.0F * ui, height * 0.5F, 4.0F * ui, height * 0.5F - 60.0F * ui, 100.0F * ui, 120.0F * ui};
         case "armor" -> new float[]{width - 4.0F * ui, height - 94.0F * ui, width - 154.0F * ui, height - 114.0F * ui, 150.0F * ui, 20.0F * ui};
         case "target" -> new float[]{width * 0.5F, height * 0.5F, width * 0.5F - 70.0F * ui, height * 0.5F - 90.0F * ui, 140.0F * ui, 40.0F * ui};
         case "overlayBar" -> new float[]{width * 0.5F, height * 0.5F, width * 0.5F - 120.0F * ui, height * 0.5F - 60.0F * ui, 240.0F * ui, 120.0F * ui};
         default -> new float[]{width - 8.0F * ui, height - 94.0F * ui, width - 138.0F * ui, height - 128.0F * ui, 130.0F * ui, 34.0F * ui};
      };
   }

   private float[] bounds(String id, int width, int height, float ui) {
      float[] b = KynexHudLayout.bounds(id);
      if (b != null) {
         return b;
      }

      float[] box = box(id, width, height, ui);
      float sc = KynexHudLayout.scale(id);
      float dx = KynexHudLayout.dx(id);
      float dy = KynexHudLayout.dy(id);
      return new float[]{
         box[0] + (box[2] - box[0]) * sc + dx,
         box[1] + (box[3] - box[1]) * sc + dy,
         box[4] * sc,
         box[5] * sc
      };
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      Theme.update();
      float ui = UiScale.current().factor();
      Draw.rect(context, 0.0F, 0.0F, (float)this.width, (float)this.height, 0.0F, Colors.withAlpha(0xFF05070D, 0.66F));
      // grid (soft but clearly visible)
      if (this.grid) {
         int step = Math.max(8, Math.round(20.0F * ui));
         int line = Colors.withAlpha(Theme.TEXT, 0.17F);
         // NOTE: the rounded-rect shader antialiases its SDF, so a 1px quad fades to zero coverage.
         // Lines are drawn as 3px strips (1 full + 2 half-covered rows) which read as a crisp 1.5px line.
         for (int x = step; x < this.width; x += step) {
            Draw.rect(context, (float)x - 1.0F, 0.0F, 3.0F, (float)this.height, 0.0F, line);
         }

         for (int y = step; y < this.height; y += step) {
            Draw.rect(context, 0.0F, (float)y - 1.0F, (float)this.width, 3.0F, 0.0F, line);
         }

         // faint centre guides while the grid is on
         int guide = Colors.withAlpha(Theme.ACCENT, 0.34F);
         Draw.rect(context, this.width * 0.5F - 1.5F, 0.0F, 3.0F, (float)this.height, 0.0F, guide);
         Draw.rect(context, 0.0F, this.height * 0.5F - 1.5F, (float)this.width, 3.0F, 0.0F, guide);
      }

      // bright snap guides while a widget is locked to the screen centre
      if (this.snapX) {
         Draw.rect(context, this.width * 0.5F - 1.5F, 0.0F, 3.0F, (float)this.height, 0.0F, Colors.withAlpha(Theme.ACCENT, 0.92F));
      }

      if (this.snapY) {
         Draw.rect(context, 0.0F, this.height * 0.5F - 1.5F, (float)this.width, 3.0F, 0.0F, Colors.withAlpha(Theme.ACCENT, 0.92F));
      }

      // top bar
      Draw.rect(context, 0.0F, 0.0F, (float)this.width, 30.0F * ui, 0.0F, Colors.withAlpha(0xFF05070D, 0.97F));
      Text.drawCentered(context, "HUD EDITOR", 16.0F * ui, 15.0F * ui, 9.0F * ui, Theme.TEXT);
      Text.drawCentered(context, "Drag to move  |  Scroll to scale  |  R reset  |  Esc save & close", 110.0F * ui, 15.0F * ui, 6.5F * ui, Theme.MUTED);
      this.gridW = 52.0F * ui;
      this.gridH = 18.0F * ui;
      this.gridX = (float)this.width - 12.0F * ui - this.gridW - 6.0F * ui - 52.0F * ui - 6.0F * ui;
      this.gridY = 6.0F * ui;
      this.resetW = 52.0F * ui;
      this.resetH = 18.0F * ui;
      this.resetX = (float)this.width - 12.0F * ui - this.resetW;
      this.resetY = 6.0F * ui;
      boolean gridOver = this.inside(mouseX, mouseY, this.gridX, this.gridY, this.gridW, this.gridH);
      boolean resetOver = this.inside(mouseX, mouseY, this.resetX, this.resetY, this.resetW, this.resetH);
      drawButton(context, this.gridX, this.gridY, this.gridW, this.gridH, this.grid ? "Grid ON" : "Grid OFF", gridOver, this.grid);
      drawButton(context, this.resetX, this.resetY, this.resetW, this.resetH, "Reset", resetOver, false);

      boolean hoveredAny = false;
      for (int i = KynexHudLayout.IDS.length - 1; i >= 0; i--) {
         String id = KynexHudLayout.IDS[i];
         float[] b = this.bounds(id, this.width, this.height, ui);
         float x = b[0];
         float y = b[1];
         float w = b[2];
         float h = b[3];
         boolean over = this.inside(mouseX, mouseY, x, y, w, h);
         hoveredAny |= over;
         boolean active = id.equals(this.dragging) || id.equals(this.selected);
         float radius = 6.0F * ui;
         // dark frosted fill (never a solid accent block) + thin readable outline
         float fillAlpha = active ? 0.34F : (over ? 0.28F : 0.22F);
         int ring = active ? Colors.withAlpha(Theme.ACCENT, 0.95F)
            : (over ? Colors.withAlpha(Theme.TEXT, 0.62F) : Colors.withAlpha(Theme.TEXT, 0.45F));
         float ringW = 3.0F;
         Draw.rect(context, x, y, w, h, radius, Colors.withAlpha(0xFF070B14, fillAlpha));
         Draw.gradient(context, Math.round(x + 4.0F * ui), Math.round(y + 1.0F), Math.round(w - 8.0F * ui), 2, 0,
            Colors.withAlpha(Theme.TEXT, active ? 0.12F : 0.08F), Colors.withAlpha(Theme.TEXT, 0.0F));
         outline(context, x, y, w, h, radius, ringW, ring);

         String label = KynexHudLayout.label(id) + "  " + Math.round(KynexHudLayout.scale(id) * 100.0F) + "%";
         float labelY = y + Math.min(h * 0.5F, 8.0F * ui);
         Text.drawCentered(context, label, x + 6.0F * ui, labelY, 6.0F * ui, active ? Theme.TEXT : Colors.withAlpha(Theme.TEXT, 0.78F));
      }

      if (hoveredAny && !this.hoverPlayed) {
         this.hoverPlayed = true;
         UiSounds.hover();
      } else if (!hoveredAny) {
         this.hoverPlayed = false;
      }
   }

   /** Thin rounded outline drawn on top of a translucent card (no filled ring bleeding through). */
   private static void outline(DrawContext context, float x, float y, float w, float h, float radius, float t, int color) {
      float r = Math.min(radius, Math.min(w, h) * 0.5F);
      Draw.rect(context, x + r, y, w - 2.0F * r, t, 0.0F, color);
      Draw.rect(context, x + r, y + h - t, w - 2.0F * r, t, 0.0F, color);
      Draw.rect(context, x, y + r, t, h - 2.0F * r, 0.0F, color);
      Draw.rect(context, x + w - t, y + r, t, h - 2.0F * r, 0.0F, color);
      float cr = r - t * 0.5F;
      int steps = 6;
      for (int i = 0; i < steps; i++) {
         double angle = Math.PI * 0.5 * ((double)i + 0.5) / (double)steps;
         float ox = (float)Math.cos(angle) * cr;
         float oy = (float)Math.sin(angle) * cr;
         Draw.rect(context, x + r - ox - t * 0.5F, y + r - oy - t * 0.5F, t, t, t * 0.5F, color);
         Draw.rect(context, x + w - r + ox - t * 0.5F, y + r - oy - t * 0.5F, t, t, t * 0.5F, color);
         Draw.rect(context, x + r - ox - t * 0.5F, y + h - r + oy - t * 0.5F, t, t, t * 0.5F, color);
         Draw.rect(context, x + w - r + ox - t * 0.5F, y + h - r + oy - t * 0.5F, t, t, t * 0.5F, color);
      }
   }

   private boolean inside(double px, double py, float x, float y, float w, float h) {
      return px >= (double)x && px < (double)(x + w) && py >= (double)y && py < (double)(y + h);
   }

   private static void drawButton(DrawContext context, float x, float y, float w, float h, String label, boolean hovered, boolean active) {
      RasterStack.pushLane(context, x, y, w, h, h * 0.5F, hovered ? 0.95F : 0.82F, hovered || active ? 0.7F : 0.2F, true, Theme.ACCENT, false);
      if (active) {
         Draw.rect(context, x, y, w, h, h * 0.5F, Colors.withAlpha(Theme.ACCENT, 0.18F));
      }

      Text.drawCenteredX(context, label, x + w * 0.5F, y + h * 0.5F, Math.clamp(h * 0.38F, 5.5F, 8.0F), hovered ? Theme.TEXT : Theme.MUTED);
   }

   private String boxAt(double px, double py) {
      float ui = UiScale.current().factor();
      for (int i = KynexHudLayout.IDS.length - 1; i >= 0; i--) {
         String id = KynexHudLayout.IDS[i];
         float[] b = this.bounds(id, this.width, this.height, ui);
         if (this.inside(px, py, b[0], b[1], b[2], b[3])) {
            return id;
         }
      }

      return null;
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      if (this.inside(click.x(), click.y(), this.resetX, this.resetY, this.resetW, this.resetH)) {
         KynexHudLayout.resetAll();
         KynexHudLayout.save();
         UiSounds.click();
         return true;
      }

      if (this.inside(click.x(), click.y(), this.gridX, this.gridY, this.gridW, this.gridH)) {
         this.grid = !this.grid;
         UiSounds.click();
         return true;
      }

      this.snapX = false;
      this.snapY = false;
      String hit = this.boxAt(click.x(), click.y());
      this.selected = hit;
      if (hit != null) {
         float[] b = this.bounds(hit, this.width, this.height, UiScale.current().factor());
         this.dragging = hit;
         this.dragOffX = (float)click.x() - b[0];
         this.dragOffY = (float)click.y() - b[1];
         UiSounds.click();
         return true;
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseDragged(Click click, double dx, double dy) {
      if (this.dragging == null) {
         return super.mouseDragged(click, dx, dy);
      }

      String id = this.dragging;
      float ui = UiScale.current().factor();
      float sc = KynexHudLayout.scale(id);
      float[] box = box(id, this.width, this.height, ui);
      float anchorX = box[0];
      float anchorY = box[1];
      float defX = box[2];
      float defY = box[3];
      float defW = box[4];
      float defH = box[5];
      float newX = (float)click.x() - this.dragOffX;
      float newY = (float)click.y() - this.dragOffY;
      float w = defW * sc;
      float h = defH * sc;
      // snap to centre lines and screen edges
      float centreX = newX + w * 0.5F;
      float centreY = newY + h * 0.5F;
      this.snapX = Math.abs(centreX - (float)this.width * 0.5F) < SNAP;
      this.snapY = Math.abs(centreY - (float)this.height * 0.5F) < SNAP;
      if (this.snapX) {
         newX += (float)this.width * 0.5F - centreX;
      }

      if (this.snapY) {
         newY += (float)this.height * 0.5F - centreY;
      }

      if (Math.abs(newX) < SNAP) {
         newX = 0.0F;
      }

      if (Math.abs(newY - 30.0F * ui) < SNAP) {
         newY = 30.0F * ui;
      }

      if (Math.abs(newX + w - (float)this.width) < SNAP) {
         newX = (float)this.width - w;
      }

      if (Math.abs(newY + h - (float)this.height) < SNAP) {
         newY = (float)this.height - h;
      }

      float newDx = newX - (anchorX + (defX - anchorX) * sc);
      float newDy = newY - (anchorY + (defY - anchorY) * sc);
      KynexHudLayout.set(id, newDx, newDy, sc);
      return true;
   }

   @Override
   public boolean mouseReleased(Click click) {
      if (this.dragging != null) {
         this.dragging = null;
         this.snapX = false;
         this.snapY = false;
         KynexHudLayout.save();
         return true;
      }

      return super.mouseReleased(click);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      String hit = this.boxAt(mouseX, mouseY);
      if (hit != null) {
         float sc = KynexHudLayout.scale(hit);
         KynexHudLayout.setScale(hit, sc + (vertical > 0.0 ? 0.05F : -0.05F));
         UiSounds.hover();
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
   }

   @Override
   public boolean keyPressed(KeyInput key) {
      if (key.getKeycode() == 256) {
         this.close();
         return true;
      }

      if (key.getKeycode() == 82) {
         KynexHudLayout.resetAll();
         KynexHudLayout.save();
         UiSounds.click();
         return true;
      }

      return super.keyPressed(key);
   }

   @Override
   public void close() {
      KynexHudLayout.save();
      MinecraftClient client = MinecraftClient.getInstance();
      if (this.parent != null) {
         client.setScreen(this.parent);
      } else {
         super.close();
      }
   }
}
