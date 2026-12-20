package com.zyrix.kynex.hud;

import net.minecraft.client.MinecraftClient;

/**
 * Adapter the RasterStack glass pipeline gates on: which Kynex HUD elements
 * are active this frame. The ported HUD modules keep these flags fresh.
 */
public final class KynexHudState {
   private static boolean clickGuiOpen;
   private static boolean watermarkOn;
   private static boolean moduleListOn;
   private static boolean armorHudOn;
   private static boolean potionHudOn;
   private static boolean targetHudOn;
   private static boolean notificationsOn;
   private static boolean hotbarOn;
   private static boolean overlayBarOn;

   private KynexHudState() {
   }

   public static void setClickGuiOpen(boolean open) {
      clickGuiOpen = open;
   }

   public static boolean isClickGuiOpen() {
      return clickGuiOpen;
   }

   public static void setHudElement(String element, boolean on) {
      switch (element) {
         case "watermark" -> watermarkOn = on;
         case "moduleList" -> moduleListOn = on;
         case "armor" -> armorHudOn = on;
         case "potions" -> potionHudOn = on;
         case "target" -> targetHudOn = on;
         case "notifications" -> notificationsOn = on;
         case "hotbar" -> hotbarOn = on;
         case "overlayBar" -> overlayBarOn = on;
      }
   }

   /** Kynex resolveTexel: does any HUD glass surface render this frame? */
   public static boolean anyGlassHud() {
      return watermarkOn || moduleListOn || armorHudOn || potionHudOn || targetHudOn || notificationsOn || hotbarOn || overlayBarOn;
   }

   /** True when the Kynex HUD master toggle is on (port of HudModule). */
   public static boolean hudEnabled() {
      MinecraftClient client = MinecraftClient.getInstance();
      return client.world != null && client.player != null && !client.options.hudHidden;
   }
}
