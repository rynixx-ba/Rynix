package com.zyrix.client.gui;

public interface ScreenGuiApi {

   static int getValue(int screenGuiValue, int screenGuiValue2) {
      int screenGuiDivisor = (int)Math.round(Math.min(screenGuiValue / 960.0, screenGuiValue2 / 540.0));

      // Small screens (phones on Mojo/Pojav render around 720p) previously
      // hit the floor of 2, which zoomed the whole Zyrix GUI in and clipped
      // content. Allow scale 1 there; 1080p+ desktops still resolve to 2-4.
      while (screenGuiDivisor > 1 && (screenGuiValue / screenGuiDivisor < 680 || screenGuiValue2 / screenGuiDivisor < 384)) {
         screenGuiDivisor--;
      }

      return Math.max(1, screenGuiDivisor);
   }
}
