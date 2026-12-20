package com.zyrix.kynex.ui.component;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.KeyInput;

/**
 * Kynex ui.component.Control port: the widget base - glass rect heuristics
 * (CONTROL / ROW / FIELD paints become glass panels), px scaling, selection
 * activation, no click sounds.
 */
public abstract class Control extends ClickableWidget {
   protected final float scale;
   private final Runnable onActivate;

   protected Control(int x, int y, int width, int height, float scale, net.minecraft.text.Text message) {
      this(x, y, width, height, scale, message, null);
   }

   protected Control(int x, int y, int width, int height, float scale, net.minecraft.text.Text message, Runnable onActivate) {
      super(x, y, width, height, message);
      this.scale = scale;
      this.onActivate = onActivate;
   }

   public boolean capturesInput() {
      return false;
   }

   public void dismiss() {
   }

   protected void activate() {
      if (this.onActivate != null) {
         this.onActivate.run();
      }
   }

   public void onClick(Click click, boolean doubled) {
      this.activate();
   }

   public boolean keyPressed(KeyInput key) {
      if (this.onActivate != null && this.active && this.isFocused() && key.isEnter()) {
         this.activate();
         return true;
      } else {
         return super.keyPressed(key);
      }
   }

   public float px(float value) {
      return value * this.scale;
   }

   protected float centerY() {
      return (float)this.getY() + (float)this.getHeight() * 0.5F;
   }

   /** Kynex Control.rect: the glass-aware fill heuristic. */
   public void rect(DrawContext context, float x, float y, float width, float height, float radius, int color) {
      boolean fullHeight = Math.abs(y - (float)this.getY()) < 0.5F && Math.abs(height - (float)this.getHeight()) < 0.5F;
      boolean fullWidget = fullHeight && Math.abs(x - (float)this.getX()) < 0.5F && Math.abs(width - (float)this.getWidth()) < 0.5F;
      boolean activeControl = fullHeight && color == Theme.CONTROL_ACTIVE && !fullWidget;
      boolean longRow = color == Theme.ROW && Math.abs(x - (float)this.getX()) < 0.5F && Math.abs(width - (float)this.getWidth()) < 0.5F && height > (float)this.getHeight() + 0.5F;
      if (longRow) {
         RasterStack.flushAtlas(context, x, y, width, height, radius, 0.0F, 0.6F, false);
      } else if (!fullWidget && !activeControl) {
         Draw.rect(context, x, y, width, height, radius, color);
      } else {
         boolean surface = color == Theme.CONTROL || color == Theme.ROW || color == Theme.FIELD;
         float border = color == Theme.ACCENT ? 1.0F : (activeControl ? 0.7F : (surface ? (this.isFocused() ? 0.7F : 0.15F) : 0.8F));
         RasterStack.pushLane(context, x, y, width, height, radius, fullWidget ? -1.0F : 0.0F, border, true, Theme.ACCENT, fullWidget && this.active);
         if (color == Theme.ACCENT) {
            Draw.rect(context, x, y, width, height, radius, Colors.withAlpha(Theme.ACCENT, 0.45F));
         }
      }
   }

   public void text(DrawContext context, String string, float x, float y, float size, int color) {
      Text.drawCentered(context, string, x, y, size, color);
   }

   /** Kynex field: a clear bordered frame around the whole field (text + badge). */
   protected void field(DrawContext context) {
      Draw.bordered(context, (float)this.getX(), (float)this.getY(), (float)this.getWidth(), (float)this.getHeight(), this.px(4.0F), com.zyrix.kynex.util.Colors.withAlpha(Theme.CONTROL, 0.85F), this.isFocused() ? Theme.ACCENT : Theme.POPUP_BORDER);
   }

   protected static String fit(String text, float maxWidth, float size) {
      return Text.fit(text, maxWidth, size);
   }

   public void playDownSound(net.minecraft.client.sound.SoundManager soundManager) {
   }

   protected void appendClickableNarrations(NarrationMessageBuilder builder) {
      this.appendDefaultNarrations(builder);
   }
}
