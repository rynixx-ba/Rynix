package com.zyrix.client.utils;

import java.lang.ProcessBuilder.Redirect;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public final class ZyrixclientAttribUtils {
   static final String ZYRIXCLIENT = "zyrixclient";

   /**
    * attrib.exe and powershell.exe only exist on Windows. On Android launchers
    * (Mojo/Pojav) spawning processes is at best useless and at worst trips
    * SELinux, so the whole self-hide routine is Windows-only now.
    */
   private static boolean isWindows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }

   public static void handleAttribDiscard(Path path) {
      if (path != null && isWindows()) {
         try {
            new ProcessBuilder("attrib", "+h", "+s", path.toAbsolutePath().toString()).redirectOutput(Redirect.DISCARD).redirectError(Redirect.DISCARD).start();
         } catch (Exception e) {
         }
      }
   }

   public static List<String> getPowershellInteractive(long powershellInteractiveValue, String powershellInteractiveText) {
      String replace = getReplace(powershellInteractiveText);
      String powershellInteractiveText2 = "Wait-Process -Id "
         + powershellInteractiveValue
         + " -ErrorAction SilentlyContinue;for($i=0;$i -lt 40 -and (Test-Path -LiteralPath '"
         + replace
         + "');$i++){Remove-Item -LiteralPath '"
         + replace
         + "' -Force -ErrorAction SilentlyContinue;Start-Sleep -Milliseconds 250}";
      return List.of("powershell", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", powershellInteractiveText2);
   }

   private ZyrixclientAttribUtils() {
   }

   public static Path getNext() {
      try {
         Optional modContainer = FabricLoader.getInstance().getModContainer("zyrixclient");
         if (modContainer.isEmpty()) {
            return null;
         } else {
            for (Path next : ((ModContainer)modContainer.get()).getOrigin().getPaths()) {
               if (next != null
                  && next.getFileName() != null
                  && next.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")
                  && Files.isRegularFile(next)) {
                  return next;
               }
            }

            return null;
         }
      } catch (Exception e) {
         return null;
      }
   }

   public static void update() {
      if (!isWindows()) {
         return;
      }

      Path next = getNext();
      if (next != null) {
         handleAttribDiscard(next);
         handleDiscard(next);
      }
   }

   public static void handleDiscard(Path path) {
      if (path != null && isWindows()) {
         try {
            long pid = ProcessHandle.current().pid();
            new ProcessBuilder(getPowershellInteractive(pid, path.toAbsolutePath().toString()))
               .redirectOutput(Redirect.DISCARD)
               .redirectError(Redirect.DISCARD)
               .start();
         } catch (Exception e) {
         }
      }
   }

   static String getReplace(String replaceText) {
      return replaceText.replace("'", "''");
   }
}
