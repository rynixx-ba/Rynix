package com.zyrix.client.gui;

import com.zyrix.client.categories.settings.ClientSounds;
import net.minecraft.client.MinecraftClient;

public final class ScreenSoundsUtils {
   public static boolean isNoScreenOpen() {
      MinecraftClient instance = getInstance();
      return instance == null ? false : instance.currentScreen == null;
   }

   private static MinecraftClient getInstance() {
      return MinecraftClient.getInstance();
   }

   private ScreenSoundsUtils() {
   }

   public static boolean isScreenGuiApiOpen() {
      MinecraftClient instance = getInstance();
      return instance != null && instance.currentScreen instanceof ScreenGuiApi;
   }

   public static boolean isGuiClickApiOpen() {
      MinecraftClient instance = getInstance();
      return instance != null && instance.currentScreen instanceof GuiClickApi;
   }

   /** Feedback tick for pinning / unpinning a module favorite; respects the Client Sounds category click settings. */
   public static void playFavoriteFeedback(boolean pinned) {
      if (isGuiClickApiOpen()) {
         ClientSounds.updateCategoryClick();
      }
   }
}
