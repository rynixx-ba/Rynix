package com.zyrix.client.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import ai.auth.ModuleRegistry;
import com.zyrix.client.utils.DirExtractionUtils;

/**
 * Debounced, fully asynchronous config autosave.
 *
 * <p>Every setting change (a toggle, a slider drag, a keybind, a preset switch, a favorite
 * pin) only flips the pending flag and stamps the time - allocation-free and cheap enough
 * to run from inside a slider drag. The actual save is pumped by
 * {@link #saveIfPendingAndDue()} from the client tick: once the user has been idle for
 * {@link #SAVE_DEBOUNCE_MS} (so a burst of slider ticks coalesces into one save) a
 * <b>snapshot</b> of every module is taken as a JSON object tree on the client thread
 * (where all settings are mutated), and <i>everything expensive</i> - pretty-printing,
 * the atomic modules.json write, the gzip + HMAC-SHA256 + Base64 live-state copy - runs
 * on the single daemon worker thread. The render/client thread never touches the disk
 * through this class any more, so a save can no longer freeze a frame ("stutter spike"
 * while using the ClickGUI).
 *
 * <p>Saving never triggers a config reload: the file is only written, no load listener
 * fires, and the ClickGUI state (scroll offsets, open panels, search query) is untouched.
 */
public class ModuleConfigAutosave {
   /** Debounce window after the LAST slider / toggle change before a save is pumped. */
   private static final long SAVE_DEBOUNCE_MS = 500L;
   /** Upper bound flushOnExit waits for an in-flight background write before saving synchronously. */
   private static final long FLUSH_TIMEOUT_MS = 5000L;

   /** Single daemon worker; file writes are serialized here so modules.json is never written twice at once. */
   private static final ExecutorService SAVE_WORKER = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "ZyrixClient-ConfigAutosave");
      thread.setDaemon(true);
      return thread;
   });

   private static volatile boolean savePending = false;
   private static volatile long lastChangeMs = 0L;
   private static volatile long lastSaveTimeMs = 0L;
   private static final AtomicBoolean saveInFlight = new AtomicBoolean(false);
   /**
    * False until the startup load is about to run. Saves before that point are dropped so the
    * defaults of freshly constructed modules can never overwrite the user's modules.json.
    */
   private static boolean saveAllowed = false;

   /** Called by every setting on change (toggles, slider drags, keybinds, favorites...). Cheap: no I/O. */
   public static void updateFlag2() {
      savePending = true;
      lastChangeMs = System.currentTimeMillis();
   }

   /** Requests a save without re-arming the debounce (load callback, explicit "save now" callers). */
   public static void updateFlag() {
      requestSave();
   }

   /** Queues a save; the write itself is fully asynchronous. */
   public static void saveModuleConfig() {
      requestSave();
   }

   private static void requestSave() {
      if (!saveAllowed || DirExtractionUtils.isFlag()) {
         return;
      }

      // lastChangeMs = 0 makes the save immediately eligible on the next tick pump;
      // a change that happens later simply re-arms the debounce on top of it.
      savePending = true;
      lastChangeMs = 0L;
   }

   /**
    * Client-tick pump. Debounces (500ms after the last change), takes the snapshot on the
    * client thread and hands every byte of disk I/O and crypto to the background worker.
    */
   public static void saveIfPendingAndDue() {
      if (!savePending) {
         return;
      }

      long now = System.currentTimeMillis();
      if (now - lastChangeMs < SAVE_DEBOUNCE_MS || now - lastSaveTimeMs < SAVE_DEBOUNCE_MS) {
         return; // still inside the debounce window after the latest change / last save
      }

      if (!saveInFlight.compareAndSet(false, true)) {
         return; // the worker is still writing an earlier snapshot; retried on a later tick
      }

      savePending = false;

      JsonObject snapshot;
      Path dir = getConfigDir();
      try {
         // Snapshot of every module setting, built on the client thread (where settings
         // are mutated). No file I/O, no pretty-printing, no crypto happens here.
         snapshot = ModulesJsonStorage.serializeSnapshot(ModuleRegistry.getModules());
      } catch (Throwable t) {
         saveInFlight.set(false);
         System.err.println("[ZyrixClient] config snapshot failed: " + t);
         return;
      }

      SAVE_WORKER.execute(() -> {
         try {
            // Pretty-printing, the atomic modules.json write and the gzip + HMAC + Base64
            // live-state copy all run OFF the render thread.
            ModulesJsonStorage.writeSnapshotFiles(dir, snapshot, !isDevelopmentEnvironment());
            lastSaveTimeMs = System.currentTimeMillis();
         } catch (Throwable e) {
            System.err.println("[ZyrixClient] config save failed: " + e);
         } finally {
            saveInFlight.set(false);
         }
      });
   }

   /** Writes any change that is still waiting for the autosave delay; call when the client stops. */
   public static void flushOnExit() {
      // 1) Let an in-flight background write of an older snapshot finish first, so the
      //    newest data written below can never be overwritten by a stale write.
      long deadline = System.currentTimeMillis() + FLUSH_TIMEOUT_MS;

      while (saveInFlight.get() && System.currentTimeMillis() < deadline) {
         try {
            Thread.sleep(5L);
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            break;
         }
      }

      // 2) Anything still pending is written synchronously; this is the one allowed
      //    on-thread save because the game is shutting down and there is no next frame.
      if (savePending) {
         savePending = false;

         try {
            ModulesJsonStorage.saveModules(getConfigDir(), ModuleRegistry.getModules());
            lastSaveTimeMs = System.currentTimeMillis();
         } catch (Exception e) {
            System.err.println("[ZyrixClient] config save failed: " + e);
         }
      }
   }

   /**
    * Loads the saved module config. Must run once at startup, after all modules are registered.
    * A copy of the existing modules.json is kept as modules.json.bak first, so a config that
    * fails to parse is never lost to the next autosave.
    */
   public static void loadModuleConfig() {
      Path dir = getConfigDir();
      backupModulesJson(dir);
      saveAllowed = true;
      ModulesJsonStorage.loadModulesForEnvironment(dir, ModuleRegistry.getModules(), ModuleConfigAutosave::updateFlag);
   }

   private static Path getConfigDir() {
      try {
         return FabricLoader.getInstance().getConfigDir().resolve("zyrixclient");
      } catch (Throwable e) {
         return Path.of(System.getProperty("user.dir"), "config", "zyrixclient");
      }
   }

   private static void backupModulesJson(Path dir) {
      try {
         Path file = dir.resolve(ModulesJsonStorage.MODULES_JSON);
         if (Files.isRegularFile(file) && Files.size(file) > 0L) {
            Files.copy(file, dir.resolve(ModulesJsonStorage.MODULES_JSON + ".bak"), StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (Exception e) {
         System.err.println("[ZyrixClient] config backup failed: " + e);
      }
   }

   private static boolean isDevelopmentEnvironment() {
      try {
         return FabricLoader.getInstance().isDevelopmentEnvironment();
      } catch (Throwable e) {
         return false;
      }
   }
}
