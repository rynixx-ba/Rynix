package com.zyrix.kynex.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Per-widget HUD editor layout: drag offset (screen px) and scale factor for
 * each Kynex HUD widget, persisted to config/zyrixclient/hud_layout.json.
 * Loading is defensive: missing keys, wrong types or a corrupt file silently
 * fall back to the defaults (offset 0, scale 1).
 */
public final class KynexHudLayout {
   public static final String[] IDS = {
      "performance", "target", "potions", "armor", "keybinds", "scoreboard", "notifications", "overlayBar"
   };
   private static final String[] LABELS = {
      "Performance", "Target HUD", "Potions", "Armor", "Keybinds", "Scoreboard", "Notifications", "Overlay Bar"
   };
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zyrixclient").resolve("hud_layout.json");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
   private static final Map<String, float[]> BOUNDS = new HashMap<>();
   private static boolean loaded;

   public static final class Entry {
      public float dx;
      public float dy;
      public float scale = 1.0F;

      public Entry() {
      }

      public Entry(float dx, float dy, float scale) {
         this.dx = dx;
         this.dy = dy;
         this.scale = scale;
      }
   }

   private KynexHudLayout() {
   }

   public static String label(String id) {
      for (int i = 0; i < IDS.length; i++) {
         if (IDS[i].equals(id)) {
            return LABELS[i];
         }
      }

      return id;
   }

   public static void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         load();
      }
   }

   public static void load() {
      ENTRIES.clear();
      for (String id : IDS) {
         ENTRIES.put(id, new Entry());
      }

      if (!Files.exists(FILE)) {
         return;
      }

      try (BufferedReader reader = Files.newBufferedReader(FILE)) {
         JsonElement root = GSON.fromJson(reader, JsonElement.class);
         if (root == null || !root.isJsonObject()) {
            return;
         }

         JsonObject object = root.getAsJsonObject();
         for (String id : IDS) {
            JsonElement element = object.get(id);
            if (element == null || !element.isJsonObject()) {
               continue;
            }

            JsonObject node = element.getAsJsonObject();
            Entry entry = ENTRIES.get(id);
            try {
               if (node.has("dx") && node.get("dx").isJsonPrimitive()) {
                  entry.dx = (float)Math.clamp(node.get("dx").getAsFloat(), -4000.0F, 4000.0F);
               }

               if (node.has("dy") && node.get("dy").isJsonPrimitive()) {
                  entry.dy = (float)Math.clamp(node.get("dy").getAsFloat(), -4000.0F, 4000.0F);
               }

               if (node.has("scale") && node.get("scale").isJsonPrimitive()) {
                  entry.scale = (float)Math.clamp(node.get("scale").getAsFloat(), 0.5F, 1.8F);
               }
            } catch (Throwable ignored) {
               entry.dx = 0.0F;
               entry.dy = 0.0F;
               entry.scale = 1.0F;
            }
         }
      } catch (Throwable ignored) {
         // corrupt / unreadable file: keep defaults
         for (String id : IDS) {
            ENTRIES.put(id, new Entry());
         }
      }
   }

   public static void save() {
      ensureLoaded();
      try {
         Path dir = FILE.getParent();
         if (dir != null) {
            Files.createDirectories(dir);
         }

         JsonObject root = new JsonObject();
         for (String id : IDS) {
            Entry entry = ENTRIES.get(id);
            JsonObject node = new JsonObject();
            node.addProperty("dx", entry.dx);
            node.addProperty("dy", entry.dy);
            node.addProperty("scale", entry.scale);
            root.add(id, node);
         }

         try (BufferedWriter writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(root, writer);
         }
      } catch (Throwable ignored) {
      }
   }

   private static Entry entry(String id) {
      ensureLoaded();
      return ENTRIES.computeIfAbsent(id, key -> new Entry());
   }

   public static float dx(String id) {
      return entry(id).dx;
   }

   public static float dy(String id) {
      return entry(id).dy;
   }

   public static float scale(String id) {
      return entry(id).scale;
   }

   public static void set(String id, float dx, float dy, float scale) {
      Entry entry = entry(id);
      entry.dx = dx;
      entry.dy = dy;
      entry.scale = (float)Math.clamp(scale, 0.5F, 1.8F);
   }

   public static void setScale(String id, float scale) {
      entry(id).scale = (float)Math.clamp(scale, 0.5F, 1.8F);
   }

   public static void reset(String id) {
      ENTRIES.put(id, new Entry());
   }

   public static void resetAll() {
      ensureLoaded();
      for (String id : IDS) {
         ENTRIES.put(id, new Entry());
      }
   }

   public static void reportBounds(String id, float x, float y, float w, float h) {
      BOUNDS.put(id, new float[]{x, y, w, h});
   }

   public static float[] bounds(String id) {
      return BOUNDS.get(id);
   }
}
