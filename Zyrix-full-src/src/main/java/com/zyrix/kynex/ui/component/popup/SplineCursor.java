package com.zyrix.kynex.ui.component.popup;

import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.component.Control;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;

/**
 * Kynex ui.component.popup.SplineCursor port: the popup container control
 * (open / dismiss with EASE_OUT_SETTLE, bottom-limit aware placement).
 */
public abstract class SplineCursor extends Control {
   private boolean opened;
   private final HaloStore reveal;
   private int bottomLimit;

   protected SplineCursor(int x, int y, int width, int height, float scale, net.minecraft.text.Text message) {
      super(x, y, width, height, scale, message);
      this.reveal = new HaloStore(0.0F, 175, 110, HaloStore.MipClock.EASE_OUT_SETTLE, HaloStore.MipClock.EASE_IN_CUBIC);
      this.bottomLimit = Integer.MAX_VALUE;
   }

   public boolean isOpen() {
      return this.opened;
   }

   protected int bottomLimit() {
      return this.bottomLimit;
   }

   public boolean capturesInput() {
      return this.active && this.visible && this.opened;
   }

   public void dismiss() {
      this.opened = false;
      this.reveal.to(0.0F);
      this.releasePopup();
   }

   protected void open() {
      this.opened = true;
      this.reveal.to(1.0F);
      this.onOpen();
   }

   protected float revealed() {
      return this.reveal.current();
   }

   protected void onOpen() {
   }

   protected float popupX() {
      return (float)this.getX();
   }

   protected float popupWidth() {
      return (float)this.getWidth();
   }

   protected abstract float popupHeight();

   protected float popupY() {
      float below = (float)this.getBottom() + this.px(3.0F);
      return below + this.popupHeight() <= (float)this.bottomLimit ? below : (float)this.getY() - this.popupHeight() - this.px(3.0F);
   }

   protected boolean insidePopup(double px, double py) {
      return px >= (double)this.popupX() && px < (double)(this.popupX() + this.popupWidth()) && py >= (double)this.popupY() && py < (double)(this.popupY() + this.popupHeight());
   }

   protected abstract void drawValue(DrawContext context);

   protected abstract void drawPopup(DrawContext context, float x, float y, float width, float height, float revealed, int mouseX, int mouseY);

   protected abstract void clickPopup(double px, double py);

   protected void dragPopup(double px, double py) {
   }

   protected void releasePopup() {
   }

   protected abstract void popupKeyPressed(KeyInput key);

   protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
      this.drawValue(context);
   }

   public void renderPopup(DrawContext context, int mouseX, int mouseY) {
      float revealed = this.reveal.current();
      if (this.opened || !(revealed <= 0.0F)) {
         this.drawPopup(context, this.popupX(), this.popupY(), this.popupWidth(), this.popupHeight(), revealed, mouseX, mouseY);
      }
   }

   public boolean mouseClicked(Click click, boolean doubled) {
      if (this.active && this.visible) {
         if (this.opened) {
            if (this.insidePopup(click.x(), click.y())) {
               this.clickPopup(click.x(), click.y());
               return true;
            } else {
               this.dismiss();
               return this.isMouseOver(click.x(), click.y());
            }
         } else {
            return super.mouseClicked(click, doubled);
         }
      } else {
         return false;
      }
   }

   public void onClick(Click click, boolean doubled) {
      this.open();
   }

   protected void onDrag(Click click, double dx, double dy) {
      if (this.opened) {
         this.dragPopup(click.x(), click.y());
      }
   }

   public void onRelease(Click click) {
      this.releasePopup();
   }

   public boolean keyPressed(KeyInput key) {
      if (this.active && this.isFocused()) {
         if (!this.opened) {
            if (key.isEnter()) {
               this.open();
               return true;
            } else {
               return super.keyPressed(key);
            }
         } else {
            if (key.getKeycode() != 256 && key.getKeycode() != 258) {
               this.popupKeyPressed(key);
            } else {
               this.dismiss();
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public void setBottomLimit(int limit) {
      this.bottomLimit = limit;
   }
}
