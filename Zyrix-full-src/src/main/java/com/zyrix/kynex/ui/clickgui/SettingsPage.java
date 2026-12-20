package com.zyrix.kynex.ui.clickgui;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.ui.kynex.StencilCache;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;

/**
 * Kynex ui.clickgui.page.ShadeState port: the settings page - glass quality
 * lane, theme mode and UI scale.
 */
public final class SettingsPage implements Page {
   private ShadeClock layout;
   private final com.zyrix.kynex.ui.component.ColorPicker picker = new com.zyrix.kynex.ui.component.ColorPicker();
   private boolean pickerInit;

   @Override
   public void init(ShadeClock layout) {
      this.layout = layout;
   }

   @Override
   public void draw(DrawContext context, ShadeClock layout, int mouseX, int mouseY, float delta, float contentAlpha) {
      this.init(layout);
      com.zyrix.kynex.render.Opacity.with(contentAlpha, () -> {
         float scale = layout.scale();
         float x = (float)layout.rowX();
         float width = (float)layout.rowWidth();
         float y = layout.contentY() + layout.padding();
         float rowH = 22.0F * scale;

         // glass quality lane
         RasterStack.pushLane(context, x, y, width, rowH, 7.0F * scale, 0.85F, 0.08F, true, Theme.ACCENT, false);
         Text.drawCentered(context, "Glass quality", x + 10.0F, y + rowH * 0.5F, 7.5F * scale, Theme.TEXT);
         for (int lane = 0; lane <= 4; lane++) {
            float chipX = x + width - 10.0F - (5 - lane) * 24.0F * scale;
            boolean on = StencilCache.quality() == lane;
            Draw.rect(context, chipX, y + rowH * 0.5F - 7.0F * scale, 18.0F * scale, 14.0F * scale, 4.0F * scale, on ? Theme.ACCENT : Theme.TOGGLE_OFF);
            Text.drawCenteredX(context, "" + lane, chipX + 9.0F * scale, y + rowH * 0.5F, 6.5F * scale, on ? Theme.ON_ACCENT : Theme.MUTED);
         }

         // theme mode
         float modeY = y + rowH + 6.0F * scale;
         RasterStack.pushLane(context, x, modeY, width, rowH, 7.0F * scale, 0.85F, 0.08F, true, Theme.ACCENT, false);
         Text.drawCentered(context, "Mode", x + 10.0F, modeY + rowH * 0.5F, 7.5F * scale, Theme.TEXT);
         String[] modes = new String[]{"Dark", "Light"};
         for (int i = 0; i < 2; i++) {
            float chipX = x + width - 10.0F - (2 - i) * 52.0F * scale;
            boolean on = (Theme.mode() == Theme.Mode.DARK) == (i == 0);
            Draw.rect(context, chipX, modeY + rowH * 0.5F - 7.0F * scale, 44.0F * scale, 14.0F * scale, 4.0F * scale, on ? Theme.ACCENT : Theme.TOGGLE_OFF);
            Text.drawCenteredX(context, modes[i], chipX + 22.0F * scale, modeY + rowH * 0.5F, 6.5F * scale, on ? Theme.ON_ACCENT : Theme.MUTED);
         }

         // ui scale
         float scaleRowY = modeY + rowH + 6.0F * scale;
         RasterStack.pushLane(context, x, scaleRowY, width, rowH, 7.0F * scale, 0.85F, 0.08F, true, Theme.ACCENT, false);
         Text.drawCentered(context, "UI scale", x + 10.0F, scaleRowY + rowH * 0.5F, 7.5F * scale, Theme.TEXT);
         for (UiScale uiScale : UiScale.ALL) {
            int index = uiScale.ordinal();
            float chipX = x + width - 10.0F - (4 - index) * 46.0F * scale;
            boolean on = UiScale.current() == uiScale;
            Draw.rect(context, chipX, scaleRowY + rowH * 0.5F - 7.0F * scale, 38.0F * scale, 14.0F * scale, 4.0F * scale, on ? Theme.ACCENT : Theme.TOGGLE_OFF);
            Text.drawCenteredX(context, uiScale.displayName() + "%", chipX + 19.0F * scale, scaleRowY + rowH * 0.5F, 6.0F * scale, on ? Theme.ON_ACCENT : Theme.MUTED);
         }

         // HUD editor entry
         float editorY = scaleRowY + rowH + 6.0F * scale;
         RasterStack.pushLane(context, x, editorY, width, rowH, 7.0F * scale, 0.85F, 0.20F, true, Theme.ACCENT, false);
         Text.drawCentered(context, "HUD Editor", x + 10.0F, editorY + rowH * 0.5F, 7.5F * scale, Theme.TEXT);
         float chipX = x + width - 10.0F - 52.0F * scale;
         Draw.rect(context, chipX, editorY + rowH * 0.5F - 7.0F * scale, 44.0F * scale, 14.0F * scale, 4.0F * scale, Theme.ACCENT);
         Text.drawCenteredX(context, "Open", chipX + 22.0F * scale, editorY + rowH * 0.5F, 6.5F * scale, Theme.ON_ACCENT);

         // accent color picker (HSV + hue + alpha + hex + Rainbow/Pulse)
         float pickerY = editorY + rowH + 6.0F * scale;
         float pickerH = 84.0F * scale;
         RasterStack.pushLane(context, x, pickerY, width, pickerH, 7.0F * scale, 0.85F, 0.14F, true, Theme.ACCENT, false);
         if (!this.pickerInit) {
            this.pickerInit = true;
            this.picker.setColor(0xFF000000 | Theme.ACCENT & 0xFFFFFF);
         }

         Text.drawCentered(context, "Accent color", x + 10.0F, pickerY + 8.0F * scale, 7.0F * scale, Theme.MUTED);
         this.picker.render(context, x, pickerY + 12.0F * scale, scale, mouseX, mouseY);
         // live apply so the picker / Rainbow / Pulse update the theme immediately
         Theme.setAccent(this.picker.getRgb());
         ClickGui.rgbFlow = this.picker.isRainbow();
      });
   }

   @Override
   public boolean mouseClicked(Click click, boolean doubled) {
      float scale = this.layout.scale();
      float x = (float)this.layout.rowX();
      float width = (float)this.layout.rowWidth();
      float y = this.layout.contentY() + this.layout.padding();
      float rowH = 22.0F * scale;
      if (click.y() >= (double)y && click.y() < (double)(y + rowH)) {
         for (int lane = 0; lane <= 4; lane++) {
            float chipX = x + width - 10.0F - (5 - lane) * 24.0F * scale;
            if (click.x() >= (double)chipX && click.x() < (double)(chipX + 18.0F * scale)) {
               StencilCache.setQuality(lane);
               return true;
            }
         }
      }

      float modeY = y + rowH + 6.0F * scale;
      if (click.y() >= (double)modeY && click.y() < (double)(modeY + rowH)) {
         for (int i = 0; i < 2; i++) {
            float chipX = x + width - 10.0F - (2 - i) * 52.0F * scale;
            if (click.x() >= (double)chipX && click.x() < (double)(chipX + 44.0F * scale)) {
               Theme.setMode(i == 0 ? Theme.Mode.DARK : Theme.Mode.LIGHT);
               return true;
            }
         }
      }

      float scaleRowY = modeY + rowH + 6.0F * scale;
      if (click.y() >= (double)scaleRowY && click.y() < (double)(scaleRowY + rowH)) {
         for (UiScale uiScale : UiScale.ALL) {
            int index = uiScale.ordinal();
            float chipX = x + width - 10.0F - (4 - index) * 46.0F * scale;
            if (click.x() >= (double)chipX && click.x() < (double)(chipX + 38.0F * scale)) {
               UiScale.set(uiScale);
               return true;
            }
         }
      }

      float editorY = scaleRowY + rowH + 6.0F * scale;
      if (click.y() >= (double)editorY && click.y() < (double)(editorY + rowH)) {
         UiSounds.click();
         net.minecraft.client.MinecraftClient.getInstance().setScreen(new com.zyrix.kynex.ui.screen.KynexHudEditorScreen(null));
         return true;
      }

      float pickerY = editorY + rowH + 6.0F * scale;
      if (click.y() >= (double)pickerY && click.y() < (double)(pickerY + 84.0F * scale)) {
         if (this.picker.mouseClicked(click)) {
            Theme.setAccent(this.picker.getRgb());
            ClickGui.rgbFlow = this.picker.isRainbow();
            return true;
         }
      }

      return false;
   }

   @Override
   public boolean mouseDragged(Click click, double dx, double dy) {
      if (this.picker.mouseDragged(click)) {
         Theme.setAccent(this.picker.getRgb());
         return true;
      }

      return false;
   }

   @Override
   public boolean mouseReleased(Click click) {
      return this.picker.mouseReleased();
   }
}
