package com.zyrix.kynex.ui.clickgui;

/**
 * Kynex ui.clickgui.ShadeClock port: the window layout, sized after the
 * adin-0.1 reference panel (480x330, 104px sidebar, 34px top bar) so the UI
 * never auto-shrinks into unreadable cards on small screens.
 */
public record ShadeClock(float scale, int x, int y, int width, int height, int sidebarWidth, int topBarHeight) {
   public static final int WIDTH = 620;
   public static final int HEIGHT = 360;
   public static final int RADIUS = 12;
   public static final int SIDEBAR_WIDTH = 128;
   public static final int TOP_BAR_HEIGHT = 38;
   public static final int PADDING = 10;
   public static final int SIDEBAR_INSET = 8;
   public static final int GAP = 6;
   public static final int SCREEN_MARGIN = 32;

   public static ShadeClock of(int screenW, int screenH, int offX, int offY, float uiScale) {
      double scale = Math.min((double)uiScale, Math.min((double)Math.max(1, screenW - SCREEN_MARGIN) / (double)WIDTH, (double)Math.max(1, screenH - SCREEN_MARGIN) / (double)HEIGHT));
      int width = Math.max(1, (int)Math.round((double)WIDTH * scale));
      int height = Math.max(1, (int)Math.round((double)HEIGHT * scale));
      int x = Math.clamp((screenW - width) / 2 + offX, 0, Math.max(0, screenW - width));
      int y = Math.clamp((screenH - height) / 2 + offY, 0, Math.max(0, screenH - height));
      int sidebar = Math.max(1, (int)Math.round((double)SIDEBAR_WIDTH * scale));
      int topBar = Math.max(1, (int)Math.round((double)TOP_BAR_HEIGHT * scale));
      return new ShadeClock((float)scale, x, y, width, height, sidebar, topBar);
   }

   public int scaled(float value) {
      return Math.round(value * this.scale);
   }

   public int atLeastOne(float value) {
      return Math.max(1, this.scaled(value));
   }

   public int right() {
      return this.x + this.width;
   }

   public int bottom() {
      return this.y + this.height;
   }

   public int contentX() {
      return this.x + this.sidebarWidth;
   }

   public int contentY() {
      return this.y + this.topBarHeight;
   }

   public int contentWidth() {
      return this.width - this.sidebarWidth;
   }

   public int contentHeight() {
      return this.height - this.topBarHeight;
   }

   public int padding() {
      return this.atLeastOne(10.0F);
   }

   public int sidebarInset() {
      return this.scaled(8.0F);
   }

   public int rowX() {
      return this.contentX() + this.padding();
   }

   public int rowWidth() {
      return this.contentWidth() - 2 * this.padding();
   }

   public boolean inContent(double px, double py) {
      return px >= (double)this.contentX() && px < (double)this.right() && py >= (double)this.contentY() && py < (double)this.bottom();
   }

   public boolean inTopBar(double px, double py) {
      return px >= (double)this.x && px < (double)this.right() && py >= (double)this.y && py < (double)(this.y + this.topBarHeight);
   }
}
