package com.zyrix.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.fabricmc.loader.api.FabricLoader;
import ai.auth.Module;
import com.zyrix.client.utils.AutoYourUtils;

public final class ModulesJsonStorage {
   public static final String MODULES_JSON = "modules.json";
   private static final String MAC_CONTEXT = "zyrix-live-state-v1";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<String, String> LEGACY_MODULE_NAMES = Map.of("Auto Crystal", "Crystal Aura", "Custom Sky", "ShaderFog");
   private static final String SNAPSHOT_DIR_NAME = "live-state";

   static ModulesJsonStorage.Loaded loadModules(Path path, List<Module> list, Runnable runnable, boolean nothingModulesFlag) {
      Path resolve = path.resolve("modules.json");
      if (!Files.exists(resolve)) {
         return ModulesJsonStorage.Loaded.NOTHING;
      } else {
         byte[] nothingModulesBytes;
         try {
            nothingModulesBytes = Files.readAllBytes(resolve);
         } catch (IOException e) {
            System.err.println("[C" + e.getMessage());
            return ModulesJsonStorage.Loaded.NOTHING;
         }

         JsonObject json = parseJsonObject(nothingModulesBytes);
         if (!nothingModulesFlag) {
            if (json != null) {
               applyModulesJson(json, list);
            }

            return ModulesJsonStorage.Loaded.AS_IS;
         } else {
            byte[] macState = readTrustedSnapshot(path);
            if (macState == null) {
               if (json == null) {
                  return ModulesJsonStorage.Loaded.NOTHING;
               } else {
                  applyModulesJson(json, list);
                  writeSnapshot(path, nothingModulesBytes);
                  return ModulesJsonStorage.Loaded.FIRST_RUN;
               }
            } else if (Arrays.equals(macState, nothingModulesBytes)) {
               if (json != null) {
                  applyModulesJson(json, list);
               }

               return ModulesJsonStorage.Loaded.OWN;
            } else {
               JsonObject parseJsonObject2 = parseJsonObject(macState);
               if (parseJsonObject2 != null) {
                  applyModulesJson(parseJsonObject2, list);
               }

               if (json == null) {
                  runnable.run();
                  return ModulesJsonStorage.Loaded.CHANGED_OUTSIDE;
               } else {
                  ModuleConfigSerializer.Result settingsExtra = ModuleConfigSerializer.getSettingsExtra(
                     ModuleConfigSerializer.buildVersionFromModulesJson(json, list), ConfigImportOptions.createAllSections(), list, runnable
                  );
                  if (settingsExtra.errorMessage != null) {
                     System.err.println("[C" + settingsExtra.errorMessage);
                  } else if (settingsExtra.getSummaryMessage() != null) {
                  }

                  return ModulesJsonStorage.Loaded.CHANGED_OUTSIDE;
               }
            }
         }
      }
   }

   static byte[] readTrustedSnapshot(Path path) {
      try {
         String realPath = getCanonicalPathString(path);
         Path resolve = getResolve(realPath);
         if (!Files.isRegularFile(resolve)) {
            return null;
         } else {
            JsonObject asJsonObject = JsonParser.parseString(Files.readString(resolve, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!realPath.equals(getStringField(asJsonObject, "dir"))) {
               return null;
            } else {
               String stringField = getStringField(asJsonObject, "state");
               String stringField3 = getStringField(asJsonObject, "mac");
               if (stringField != null && stringField3 != null) {
                  byte[] allBytes = gunzip(Base64.getDecoder().decode(stringField));
                  String formatHmacSha = PresetFileStore.computeHmacHex("zyrix-live-state-v1", realPath, allBytes);
                  if (formatHmacSha == null) {
                     return null;
                  } else {
                     return MessageDigest.isEqual(formatHmacSha.getBytes(StandardCharsets.UTF_8), stringField3.getBytes(StandardCharsets.UTF_8)) ? allBytes : null;
                  }
               } else {
                  return null;
               }
            }
         }
      } catch (Exception e) {
         return null;
      }
   }

   private static byte[] gunzip(byte[] bytesBytes)  throws java.io.IOException {
      byte[] allBytes;
      try (GZIPInputStream gzipInputStream = new GZIPInputStream(new ByteArrayInputStream(bytesBytes))) {
         allBytes = gzipInputStream.readAllBytes();
      }

      return allBytes;
   }

   static JsonElement findModuleJson(JsonObject json, Module Module) {
      JsonElement module2 = json.get(Module.getCategory());
      if (module2 != null) {
         return module2;
      } else {
         String crystal_fog_map = LEGACY_MODULE_NAMES.get(Module.getCategory());
         return crystal_fog_map == null ? null : json.get(crystal_fog_map);
      }
   }

   public static ModulesJsonStorage.Loaded loadModulesForEnvironment(Path path, List<Module> list, Runnable runnable) {
      return loadModules(path, list, runnable, !isDevelopmentEnvironment());
   }

   private static byte[] gzip(byte[] byteArrayBytes)  throws java.io.IOException {
      ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();

      try (GZIPOutputStream gzipOutputStream = new GZIPOutputStream(byteArrayOutputStream)) {
         gzipOutputStream.write(byteArrayBytes);
      }

      return byteArrayOutputStream.toByteArray();
   }

   static Path getSnapshotPath(Path path) {
      return getResolve(getCanonicalPathString(path));
   }

   static synchronized void writeModulesJson(Path path, List<Module> list, boolean jsonModulesFlag)  throws java.io.IOException {
      // Snapshot first (on the calling thread, where settings are mutated), then write:
      // every byte of file I/O happens inside writeSnapshotFiles, which the debounced
      // autosave runs on its background worker so a save can never stall a frame.
      writeSnapshotFiles(path, serializeModules(list), jsonModulesFlag);
   }

   /**
    * Snapshot of every module as a JSON object tree; pure in-memory work (no file I/O,
    * no pretty-printing, no crypto) so it is safe to call on the client thread.
    */
   static JsonObject serializeSnapshot(List<Module> list) {
      return serializeModules(list);
   }

   /**
    * Writes an already-built snapshot to disk: pretty-printing, the atomic modules.json
    * write and, when {@code sealed}, the gzip + HMAC + Base64 live-state copy. All of the
    * expensive serialization, compression and crypto lives here so the caller can run
    * this on a background thread.
    */
   static synchronized void writeSnapshotFiles(Path path, JsonObject snapshot, boolean sealed)  throws java.io.IOException {
      Files.createDirectories(path);
      byte[] bytes = GSON.toJson(snapshot).getBytes(StandardCharsets.UTF_8);
      // temp file + move: closing the game mid-save can no longer leave a truncated modules.json
      PresetFileStore.writeFileAtomically(path.resolve("modules.json"), bytes);
      if (sealed) {
         writeSnapshot(path, bytes);
      }
   }

   private static JsonObject serializeModules(List<Module> list) {
      JsonObject jsonObject = new JsonObject();

      for (Module ilIllIiIll2 : list) {
         // One throwing module or setting used to kill the whole save, so modules.json was never written
         // and every toggle and setting was lost on the next launch. Fail per entry instead.
         try {
            JsonObject jsonObject2 = new JsonObject();
            jsonObject2.addProperty("enabled", ilIllIiIll2.isEnabled());
            jsonObject2.addProperty("bindKey", ilIllIiIll2.getBindKey());
            JsonObject jsonObject3 = new JsonObject();

            for (ConfigSetting autoEspBase : ilIllIiIll2.getSettings()) {
               JsonElement maxProperty = JsonNull.INSTANCE;
               try {
                  JsonElement settingJson = autoEspBase.getJsonValue();
                  if (settingJson != null) {
                     maxProperty = settingJson;
                  }
               } catch (Exception e) {
                  System.err.println("[ZyrixClient] config: could not serialize '" + ilIllIiIll2.getCategory() + "/" + autoEspBase.getSettingName() + "': " + e);
               }

               jsonObject3.add(autoEspBase.getSettingName(), maxProperty);
            }

            jsonObject2.add("settings", jsonObject3);
            try {
               JsonElement jsonElement = ilIllIiIll2.saveExtraData();
               if (jsonElement != null) {
                  jsonObject2.add("extra", jsonElement);
               }
            } catch (Exception e) {
               System.err.println("[ZyrixClient] config: could not serialize extra data of '" + ilIllIiIll2.getCategory() + "': " + e);
            }

            jsonObject.add(ilIllIiIll2.getCategory(), jsonObject2);
         } catch (Exception e) {
            System.err.println("[ZyrixClient] config: could not serialize module '" + ilIllIiIll2.getCategory() + "': " + e);
         }
      }

      return jsonObject;
   }

   private static String getStringField(JsonObject json, String primitiveJsonText) {
      return json.has(primitiveJsonText) && json.get(primitiveJsonText).isJsonPrimitive() ? json.get(primitiveJsonText).getAsString() : null;
   }

   private static boolean isDevelopmentEnvironment() {
      try {
         return FabricLoader.getInstance().isDevelopmentEnvironment();
      } catch (Throwable e) {
         return false;
      }
   }

   private static void applySettingSafely(ConfigSetting autoEspBase, JsonElement json) {
      if (!autoEspBase.isExcludedFromSave()) {
         try {
            autoEspBase.applyJsonValue(json);
         } catch (Exception e) {
            System.err.println("[C" + autoEspBase.getSettingName() + ": " + e.getMessage());
         }
      }
   }

   public static void saveModules(Path path, List<Module> list)  throws java.io.IOException {
      writeModulesJson(path, list, !isDevelopmentEnvironment());
   }

   /**
    * Compact clipboard JSON of a single module (name, enabled, bindKey and every
    * setting). Click-time helper for the module card's Copy quick action - not
    * called from any render path.
    */
   public static String exportModuleJson(Module module) {
      JsonObject jsonObject = new JsonObject();
      jsonObject.addProperty("module", module.getCategory());
      jsonObject.addProperty("enabled", module.isEnabled());
      jsonObject.addProperty("bindKey", module.getBindKey());
      JsonObject settings = new JsonObject();

      for (ConfigSetting setting : module.getSettings()) {
         try {
            JsonElement settingValue = setting.getJsonValue();
            if (settingValue != null) {
               settings.add(setting.getSettingName(), settingValue);
            }
         } catch (Exception ignored) {
         }
      }

      jsonObject.add("settings", settings);
      return jsonObject.toString();
   }

   private static JsonObject parseJsonObject(byte[] jsonBytes) {
      try {
         return (JsonObject)GSON.fromJson(new String(jsonBytes, StandardCharsets.UTF_8), JsonObject.class);
      } catch (Exception e) {
         System.err.println("[C" + e.getMessage());
         return null;
      }
   }

   private static Path getResolve(String jsonLiveText) {
      String substring = ConfigPresetFile.sha256Hex(jsonLiveText.getBytes(StandardCharsets.UTF_8)).substring(0, 32);
      return PresetFileStore.getSealKeyDirectory().resolve("live-state").resolve(substring + ".json");
   }

   private static void writeSnapshot(Path path, byte[] propertyMacBytes) {
      try {
         String realPath = getCanonicalPathString(path);
         String formatHmacSha = PresetFileStore.computeHmacHex("zyrix-live-state-v1", realPath, propertyMacBytes);
         if (formatHmacSha == null) {
            return;
         }

         JsonObject jsonObject = new JsonObject();
         jsonObject.addProperty("dir", realPath);
         jsonObject.addProperty("mac", formatHmacSha);
         jsonObject.addProperty("state", Base64.getEncoder().encodeToString(gzip(propertyMacBytes)));
         PresetFileStore.writeFileAtomically(getResolve(realPath), jsonObject.toString().getBytes(StandardCharsets.UTF_8));
      } catch (Exception e) {
         System.err.println("[C" + e.getMessage());
      }
   }

   private static void applyModulesJson(JsonObject json, List<Module> list) {
      for (Module module : list) {
         try {
            applyModuleJson(json, module);
         } catch (Exception e) {
            System.err.println("[ZyrixClient] config: could not apply module '" + module.getCategory() + "': " + e);
         }
      }
   }

   private static void applyModuleJson(JsonObject json, Module module) {
      JsonElement moduleJson = findModuleJson(json, module);
      if (moduleJson == null || !moduleJson.isJsonObject()) {
         return;
      }

      JsonObject moduleObject = moduleJson.getAsJsonObject();
      if (moduleObject.has("bindKey")) {
         try {
            module.setBindKey(moduleObject.get("bindKey").getAsInt());
         } catch (Exception e) {
            System.err.println("[ZyrixClient] config: bad bindKey for '" + module.getCategory() + "': " + e);
         }
      }

      if (moduleObject.has("settings") && moduleObject.get("settings").isJsonObject()) {
         JsonObject settingsObject = moduleObject.getAsJsonObject("settings");

         for (ConfigSetting setting : module.getSettings()) {
            if (settingsObject.has(setting.getSettingName())) {
               applySettingSafely(setting, settingsObject.get(setting.getSettingName()));
            }
         }
      }

      if (moduleObject.has("extra")) {
         try {
            module.loadExtraData(moduleObject.get("extra"));
         } catch (Exception e) {
            System.err.println("[ZyrixClient] config: bad extra data for '" + module.getCategory() + "': " + e);
         }
      }

      try {
         module.onConfigLoaded();
      } catch (Exception e) {
         System.err.println("[ZyrixClient] config: onConfigLoaded failed for '" + module.getCategory() + "': " + e);
      }

      if (moduleObject.has("enabled")) {
         boolean enabled = moduleObject.get("enabled").getAsBoolean();
         if (enabled != module.isEnabled() && canRestoreEnabled(module, enabled)) {
            try {
               module.setEnabled(enabled);
            } catch (Exception e) {
               System.err.println("[ZyrixClient] config: could not restore enabled state of '" + module.getCategory() + "': " + e);

               try {
                  module.setEnabled(false);
               } catch (Exception ignored) {
               }
            }
         }
      }
   }

   /**
    * Bots and the risky PvP modules need their confirmation screen / a live world to be started,
    * so they are never switched on silently while the game is still starting. Their settings and
    * keybinds are still restored.
    */
   private static boolean canRestoreEnabled(Module module, boolean enabled) {
      return !enabled || !AutoYourUtils.isContains(module) && !AutoYourUtils.canUpdatePvp(module);
   }

   private static String getCanonicalPathString(Path path) {
      Path normalize = path.toAbsolutePath().normalize();

      try {
         normalize = normalize.toRealPath();
      } catch (IOException e) {
      }

      return normalize.toString();
   }

   private ModulesJsonStorage() {
   }

   public static enum Loaded {
      NOTHING,
      AS_IS,
      FIRST_RUN,
      OWN,
      CHANGED_OUTSIDE;
   }
}
