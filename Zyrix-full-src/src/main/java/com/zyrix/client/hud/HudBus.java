package com.zyrix.client.hud;

import ai.auth.Module;
import java.util.ArrayList;
import java.util.List;

/**
 * The HUD notification bus (Kynex Notifications port).
 *
 * Module toggle events land here through {@link #onModuleToggled} (called from
 * Module.setEnabled) and are rendered as glass toasts in the bottom-right
 * corner by the Modern HUD module. Any element can push extra toasts with
 * {@link #push}.
 */
public final class HudBus {
   /** One pending toast. Colors resolve at draw time so toasts track the live theme. */
   public static final class Toast {
      public final String title;
      public final String subtitle;
      public final boolean positive;
      /** Created timestamp (nanos) - drives the slide-in and fade-out animations. */
      public final long createdNanos = System.nanoTime();
      boolean removed;

      Toast(String title, String subtitle, boolean positive) {
         this.title = title;
         this.subtitle = subtitle;
         this.positive = positive;
      }
   }

   private static final List<Toast> TOASTS = new ArrayList<>();
   private static final int MAX_TOASTS = 8;
   /** Bumped by Module.setEnabled so the Kynex ModuleList cache rebuilds lazily. */
   private static int enabledVersion;

   private HudBus() {
   }

   /** Version of the enabled-module set; bumped on every module toggle. */
   public static void bumpEnabledVersion() {
      enabledVersion++;
   }

   /** Current version of the enabled-module set (cache key for the module list). */
   public static int getEnabledVersion() {
      return enabledVersion;
   }

   /** True while at least one toast is queued. */
   public static boolean hasToasts() {
      return !TOASTS.isEmpty();
   }

   /** Module toggle hook: every in-session module enable / disable pushes one toast. */
   public static void onModuleToggled(Module module, boolean enabled) {
      if (module instanceof com.zyrix.client.categories.visuals.ShowHUD) {
         // The HUD module itself never notifies (it would spam on config load).
         return;
      }

      // Startup / config-load toggles happen with no world loaded - queueing
      // them would burst stale toasts the moment the player joins a world.
      if (net.minecraft.client.MinecraftClient.getInstance().world == null) {
         return;
      }

      String name = module.getName();
      if (name != null && !name.isEmpty()) {
         push(name, enabled ? "Enabled" : "Disabled", enabled);
      }
   }

   /** Queues a toast; the oldest toast is dropped once the queue is full. */
   public static void push(String title, String subtitle, boolean positive) {
      synchronized (TOASTS) {
         if (TOASTS.size() >= MAX_TOASTS) {
            TOASTS.remove(0);
         }

         TOASTS.add(new Toast(title, subtitle, positive));
      }
   }

   /** The live toast list (rendered by the Modern HUD Notifications element). */
   public static List<Toast> toasts() {
      return TOASTS;
   }

   /** Drops a finished toast (called by the renderer after the fade-out). */
   public static void remove(Toast toast) {
      synchronized (TOASTS) {
         TOASTS.remove(toast);
      }
   }
}
