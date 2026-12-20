package com.zyrix.kynex.ui.component;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;

/**
 * Reusable Kynex color picker: HSV saturation/value square, hue strip, alpha
 * strip, live hex readout and optional Rainbow / Pulse modes. Used by the
 * Settings page accent row and available to any page that edits a colour.
 */
public final class ColorPicker {
   private float hue;
   private float sat = 0.65F;
   private float val = 1.0F;
   private float alpha = 1.0F;
   private boolean rainbow;
   private boolean pulse;
   private int drag = -1;
   private float svX;
   private float svY;
   private float svSize;
   private float hueX;
   private float hueY;
   private float hueW;
   private float hueH;
   private float alphaX;
   private float alphaW;
   private float rainbowX;
   private float rainbowY;
   private float rainbowW;
   private float rainbowH;
   private float pulseX;
   private float pulseY;
   private float pulseW;
   private float pulseH;
   private float scale = 1.0F;

   public ColorPicker() {
   }

   public void setColor(int argb) {
      float r = (float)Colors.red(argb) / 255.0F;
      float g = (float)Colors.green(argb) / 255.0F;
      float b = (float)Colors.blue(argb) / 255.0F;
      this.alpha = (float)Colors.alpha(argb) / 255.0F;
      float max = Math.max(r, Math.max(g, b));
      float min = Math.min(r, Math.min(g, b));
      float delta = max - min;
      this.val = max;
      this.sat = max <= 0.0F ? 0.0F : delta / max;
      if (delta <= 0.0F) {
         this.hue = 0.0F;
      } else if (max == r) {
         this.hue = ((g - b) / delta + (g < b ? 6.0F : 0.0F)) / 6.0F;
      } else if (max == g) {
         this.hue = ((b - r) / delta + 2.0F) / 6.0F;
      } else {
         this.hue = ((r - g) / delta + 4.0F) / 6.0F;
      }
   }

   public int getRgb() {
      return hsv(this.hue, this.sat, effectiveValue());
   }

   public int getArgb() {
      int rgb = this.getRgb();
      return Math.round(this.alpha * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private float effectiveValue() {
      if (!this.pulse) {
         return this.val;
      }

      float wave = 0.82F + 0.18F * (float)Math.sin((double)System.currentTimeMillis() / 420.0);
      return Math.clamp(this.val * wave, 0.0F, 1.0F);
   }

   public boolean isRainbow() {
      return this.rainbow;
   }

   public boolean isPulse() {
      return this.pulse;
   }

   public void setRainbow(boolean value) {
      this.rainbow = value;
   }

   public void setPulse(boolean value) {
      this.pulse = value;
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

      return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   public void render(DrawContext context, float x, float y, float scale, int mouseX, int mouseY) {
      this.scale = scale;
      this.svSize = 56.0F * scale;
      this.svX = x + 10.0F * scale;
      this.svY = y + 8.0F * scale;
      this.hueW = 8.0F * scale;
      this.hueH = this.svSize;
      this.hueX = this.svX + this.svSize + 6.0F * scale;
      this.hueY = this.svY;
      this.alphaW = 8.0F * scale;
      this.alphaX = this.hueX + this.hueW + 4.0F * scale;
      // saturation/value square: one continuous shader quad (no strip seams)
      int hueColor = hsv(this.hue, 1.0F, 1.0F);
      Draw.saturationValue(context, Math.round(this.svX), Math.round(this.svY), Math.max(1, Math.round(this.svSize)), Math.max(1, Math.round(this.svSize)), 0, hueColor);
      float markerX = this.svX + this.sat * this.svSize;
      float markerY = this.svY + (1.0F - this.val) * this.svSize;
      Draw.rect(context, markerX - 3.0F * scale, markerY - 3.0F * scale, 6.0F * scale, 6.0F * scale, 3.0F * scale, 0xFFFFFFFF);
      Draw.rect(context, markerX - 1.5F * scale, markerY - 1.5F * scale, 3.0F * scale, 3.0F * scale, 1.5F * scale, 0xFF000000);
      // hue strip (vertical): continuous shader sweep, no seams
      Draw.hueBarVertical(context, this.hueX, this.hueY, this.hueW, this.hueH, 0.0F);

      Draw.rect(context, this.hueX - 1.0F * scale, this.hueY + this.hue * this.hueH - 1.5F * scale, this.hueW + 2.0F * scale, 3.0F * scale, 1.5F * scale, 0xFFFFFFFF);
      // alpha strip (vertical, current colour over a checker)
      int rgb = this.getRgb();
      Draw.rect(context, this.alphaX, this.svY, this.alphaW, this.svSize, 0.0F, 0xFF3A3F4B);
      Draw.gradient(context, Math.round(this.alphaX), Math.round(this.svY), Math.round(this.alphaW), Math.round(this.svSize), 0, 0xFF000000 | rgb, 0x00000000 | rgb);
      Draw.rect(context, this.alphaX - 1.0F * scale, this.svY + (1.0F - this.alpha) * this.svSize - 1.5F * scale, this.alphaW + 2.0F * scale, 3.0F * scale, 1.5F * scale, 0xFFFFFFFF);
      // swatch + hex
      float infoX = this.alphaX + this.alphaW + 8.0F * scale;
      Draw.bordered(context, infoX, this.svY, 18.0F * scale, 18.0F * scale, 4.0F * scale, this.getArgb(), Colors.withAlpha(Theme.TEXT, 0.35F));
      String hex = String.format("#%06X", rgb & 0xFFFFFF);
      Text.drawCentered(context, hex, infoX + 24.0F * scale, this.svY + 6.0F * scale, 7.0F * scale, Theme.TEXT);
      Text.drawCentered(context, "A " + Math.round(this.alpha * 100.0F) + "%", infoX + 24.0F * scale, this.svY + 16.0F * scale, 6.0F * scale, Theme.MUTED);
      // Rainbow / Pulse toggles
      float chipY = this.svY + this.svSize - 16.0F * scale;
      this.rainbowW = 38.0F * scale;
      this.rainbowH = 13.0F * scale;
      this.rainbowX = infoX;
      this.rainbowY = chipY;
      this.pulseW = 30.0F * scale;
      this.pulseH = 13.0F * scale;
      this.pulseX = infoX + this.rainbowW + 4.0F * scale;
      this.pulseY = chipY;
      Draw.rect(context, this.rainbowX, this.rainbowY, this.rainbowW, this.rainbowH, 4.0F * scale, this.rainbow ? Theme.ACCENT : Theme.TOGGLE_OFF);
      Text.drawCenteredX(context, "Rainbow", this.rainbowX + this.rainbowW * 0.5F, this.rainbowY + this.rainbowH * 0.5F, 5.2F * scale, this.rainbow ? Theme.ON_ACCENT : Theme.MUTED);
      Draw.rect(context, this.pulseX, this.pulseY, this.pulseW, this.pulseH, 4.0F * scale, this.pulse ? Theme.ACCENT : Theme.TOGGLE_OFF);
      Text.drawCenteredX(context, "Pulse", this.pulseX + this.pulseW * 0.5F, this.pulseY + this.pulseH * 0.5F, 5.2F * scale, this.pulse ? Theme.ON_ACCENT : Theme.MUTED);
   }

   public boolean mouseClicked(Click click) {
      if (this.inside(click.x(), click.y(), this.rainbowX, this.rainbowY, this.rainbowW, this.rainbowH)) {
         this.rainbow = !this.rainbow;
         return true;
      }

      if (this.inside(click.x(), click.y(), this.pulseX, this.pulseY, this.pulseW, this.pulseH)) {
         this.pulse = !this.pulse;
         return true;
      }

      if (this.inside(click.x(), click.y(), this.svX, this.svY, this.svSize, this.svSize)) {
         this.drag = 0;
         this.applyDrag(click);
         return true;
      }

      if (this.inside(click.x(), click.y(), this.hueX, this.hueY, this.hueW, this.hueH)) {
         this.drag = 1;
         this.applyDrag(click);
         return true;
      }

      if (this.inside(click.x(), click.y(), this.alphaX, this.svY, this.alphaW, this.svSize)) {
         this.drag = 2;
         this.applyDrag(click);
         return true;
      }

      return false;
   }

   public boolean mouseDragged(Click click) {
      if (this.drag < 0) {
         return false;
      }

      this.applyDrag(click);
      return true;
   }

   public boolean mouseReleased() {
      boolean was = this.drag >= 0;
      this.drag = -1;
      return was;
   }

   private void applyDrag(Click click) {
      switch (this.drag) {
         case 0 -> {
            this.sat = Math.clamp((float)(click.x() - (double)this.svX) / this.svSize, 0.0F, 1.0F);
            this.val = 1.0F - Math.clamp((float)(click.y() - (double)this.svY) / this.svSize, 0.0F, 1.0F);
         }
         case 1 -> this.hue = Math.clamp((float)(click.y() - (double)this.hueY) / this.hueH, 0.0F, 1.0F);
         case 2 -> this.alpha = 1.0F - Math.clamp((float)(click.y() - (double)this.svY) / this.svSize, 0.0F, 1.0F);
         default -> {
         }
      }
   }

   private boolean inside(double px, double py, float x, float y, float w, float h) {
      return px >= (double)x && px < (double)(x + w) && py >= (double)y && py < (double)(y + h);
   }
}
