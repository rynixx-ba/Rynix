package com.zyrix.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.loader.api.FabricLoader;
import ai.auth.Module;
import ai.auth.ModuleRegistry;

/**
 * Persistent list of pinned modules ("Favorites" tab in the ClickGUI).
 * Mirrors the storage pattern of {@link FriendNameStore}: a pretty-printed
 * JSON array in the zyrixclient config directory, kept inside a
 * {@link LinkedHashSet} so the pin order (the priority order shown in the
 * Favorites tab) survives save/load cycles.
 */
public final class FavoriteModuleStore {
   private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("zyrixclient");
   private static final Path FAVORITES_FILE = CONFIG_DIR.resolve("favorites.json");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final LinkedHashSet<String> FAVORITE_MODULES = new LinkedHashSet<>();
   private static int changeVersion = 0;

   /** Single daemon worker for the favorites.json write; pin/unpin clicks never touch the disk on the render thread. */
   private static final ExecutorService SAVE_WORKER = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "ZyrixClient-FavoritesSave");
      thread.setDaemon(true);
      return thread;
   });

   /** Latest coalesced snapshot waiting to be written; a burst of pins keeps only the newest one. */
   private static JsonArray pendingJson;

   private FavoriteModuleStore() {
   }

   public static void loadFavorites() {
      if (Files.exists(FAVORITES_FILE)) {
         try {
            label72: {
               try (BufferedReader bufferedReader = Files.newBufferedReader(FAVORITES_FILE)) {
                  JsonArray json = (JsonArray)GSON.fromJson(bufferedReader, JsonArray.class);
                  if (json != null) {
                     FAVORITE_MODULES.clear();

                     for (JsonElement jsonElement : json) {
                        if (jsonElement != null && jsonElement.isJsonPrimitive()) {
                           String trim = jsonElement.getAsString().trim();
                           if (!trim.isEmpty()) {
                              FAVORITE_MODULES.add(trim);
                           }
                        }
                     }

                     break label72;
                  }
               }

               return;
            }
         } catch (Exception e) {
            System.err.println("[ZyrixClient] favorites.json load failed: " + e);
         }
      }
   }

   public static void saveFavorites() {
      changeVersion++;

      // Snapshot the (tiny) list on the calling thread where it is mutated, then write
      // it on the background worker: a pin/unpin/reorder click never does disk I/O on
      // the render thread and bursts of clicks coalesce into one write.
      synchronized (SAVE_WORKER) {
         JsonArray jsonArray = new JsonArray();

         for (String gsonText : FAVORITE_MODULES) {
            jsonArray.add(gsonText);
         }

         FavoriteModuleStore.pendingJson = jsonArray;
      }

      SAVE_WORKER.execute(FavoriteModuleStore::drainPendingWrites);
   }

   /** Writes every coalesced snapshot; runs only on the background worker. */
   private static void drainPendingWrites() {
      while (true) {
         JsonArray toWrite;
         synchronized (SAVE_WORKER) {
            toWrite = pendingJson;
            pendingJson = null;
         }

         if (toWrite == null) {
            return;
         }

         try {
            Files.createDirectories(CONFIG_DIR);

            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(FAVORITES_FILE)) {
               GSON.toJson(toWrite, bufferedWriter);
            }
         } catch (Exception e) {
            System.err.println("[ZyrixClient] favorites.json save failed: " + e);
         }
      }
   }

   /** Writes anything still pending synchronously; call when the client stops. */
   public static void flushOnExit() {
      JsonArray toWrite;
      synchronized (SAVE_WORKER) {
         toWrite = pendingJson;
         pendingJson = null;
      }

      if (toWrite == null) {
         return;
      }

      try {
         Files.createDirectories(CONFIG_DIR);

         try (BufferedWriter bufferedWriter = Files.newBufferedWriter(FAVORITES_FILE)) {
            GSON.toJson(toWrite, bufferedWriter);
         }
      } catch (Exception e) {
         System.err.println("[ZyrixClient] favorites.json save failed: " + e);
      }
   }

   public static boolean isFavorite(String favoriteText) {
      return containsFavoriteIgnoreCase(favoriteText);
   }

   public static boolean isFavorite(Module module) {
      return module != null && containsFavoriteIgnoreCase(module.getCategory());
   }

   /** @return true when the module is a favorite afterwards, false when not. */
   public static boolean toggleFavorite(String favoriteText) {
      if (containsFavoriteIgnoreCase(favoriteText)) {
         removeFavorite(favoriteText);
         return false;
      } else {
         addFavorite(favoriteText);
         return true;
      }
   }

   public static boolean addFavorite(String favoriteText) {
      if (favoriteText == null) {
         return false;
      } else {
         String trim = favoriteText.trim();
         if (!trim.isEmpty() && !containsFavoriteIgnoreCase(trim)) {
            FAVORITE_MODULES.add(trim);
            saveFavorites();
            return true;
         } else {
            return false;
         }
      }
   }

   public static boolean removeFavorite(String favoriteText) {
      if (favoriteText == null) {
         return false;
      } else {
         String lowerCase = favoriteText.toLowerCase(Locale.ROOT);
         boolean removeIf = FAVORITE_MODULES.removeIf(favoriteText2 -> favoriteText2.toLowerCase(Locale.ROOT).equals(lowerCase));
         if (removeIf) {
            saveFavorites();
         }

         return removeIf;
      }
   }

   public static int getFavoriteCount() {
      return FAVORITE_MODULES.size();
   }

   public static boolean isEmpty() {
      return FAVORITE_MODULES.isEmpty();
   }

   /** Bumped on every mutation (add / remove / reorder) so screens can relayout lazily. */
   public static int getChangeVersion() {
      return changeVersion;
   }

   /** Resolved modules in pinned order; unknown names are skipped. Allocation only happens on layout changes, never per frame. */
   public static List<Module> getFavoriteModules() {
      List<Module> list = ModuleRegistry.getModules();
      List<Module> result = new ArrayList<>(FAVORITE_MODULES.size());

      for (String favoriteText : FAVORITE_MODULES) {
         for (Module module : list) {
            if (module.getCategory().equals(favoriteText)) {
               result.add(module);
               break;
            }
         }
      }

      return result;
   }

   /** Moves a pinned module one slot towards the top of the Favorites tab (higher priority). */
   public static boolean moveFavoriteUp(String favoriteText) {
      if (favoriteText == null) {
         return false;
      } else {
         List<String> order = new ArrayList<>(FAVORITE_MODULES);
         int index = indexOfIgnoreCase(order, favoriteText);
         if (index <= 0) {
            return false;
         } else {
            Collections.swap(order, index, index - 1);
            applyOrder(order);
            return true;
         }
      }
   }

   /** Moves a pinned module one slot towards the bottom of the Favorites tab (lower priority). */
   public static boolean moveFavoriteDown(String favoriteText) {
      if (favoriteText == null) {
         return false;
      } else {
         List<String> order = new ArrayList<>(FAVORITE_MODULES);
         int index = indexOfIgnoreCase(order, favoriteText);
         if (index < 0 || index >= order.size() - 1) {
            return false;
         } else {
            Collections.swap(order, index, index + 1);
            applyOrder(order);
            return true;
         }
      }
   }

   private static void applyOrder(List<String> order) {
      FAVORITE_MODULES.clear();
      FAVORITE_MODULES.addAll(order);
      saveFavorites();
   }

   private static int indexOfIgnoreCase(List<String> list, String favoriteText) {
      String lowerCase = favoriteText.toLowerCase(Locale.ROOT);

      for (int i = 0; i < list.size(); i++) {
         if (list.get(i).toLowerCase(Locale.ROOT).equals(lowerCase)) {
            return i;
         }
      }

      return -1;
   }

   private static boolean containsFavoriteIgnoreCase(String favoriteText) {
      if (favoriteText != null && !favoriteText.isEmpty()) {
         String lowerCase = favoriteText.toLowerCase(Locale.ROOT);

         for (String favoriteModulesItem : FAVORITE_MODULES) {
            if (favoriteModulesItem.toLowerCase(Locale.ROOT).equals(lowerCase)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
