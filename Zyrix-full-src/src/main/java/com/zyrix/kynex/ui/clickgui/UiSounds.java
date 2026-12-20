package com.zyrix.kynex.ui.clickgui;

import com.zyrix.client.categories.settings.ClientSounds;

/**
 * ClickGui sounds routed through Zyrix's own Client Sounds module (zyrixclient
 * sounds.json: module packs, category click, card open, hover scroll), so the
 * Client Sounds settings (pack, volume, per-sound toggles) apply to this GUI too.
 */
public final class UiSounds {
   private UiSounds() {
   }

   private static void safe(Runnable r) {
      try {
         r.run();
      } catch (Throwable ignored) {
      }
   }

   public static void open() {
      safe(ClientSounds::updateCardOpen);
   }

   public static void close() {
      safe(ClientSounds::updateCategoryClick);
   }

   public static void tab() {
      safe(ClientSounds::updateCategoryClick);
   }

   public static void click() {
      safe(ClientSounds::updateCategoryClick);
   }

   public static void hover() {
      safe(ClientSounds::updateScrollHover);
   }

   public static void toggle(boolean on) {
      safe(() -> ClientSounds.playModuleToggle(on));
   }
}
