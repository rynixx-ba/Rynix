package com.zyrix.kynex.backend;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.categories.visuals.ShowHUD;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ColorSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.config.FavoriteModuleStore;
import com.zyrix.client.config.IntegerSetting;
import com.zyrix.client.config.KeybindSetting;
import com.zyrix.client.config.ModuleConfigAutosave;
import com.zyrix.client.config.RangeSetting;
import com.zyrix.kynex.render.StencilTable;
import com.zyrix.client.utils.IconsPngType;
import java.util.ArrayList;
import java.util.List;

/**
 * The bridge between the ported Kynex ClickGUI and the Zyrix backend
 * (ai.auth.Module / ModuleRegistry / ConfigSetting / IconsPngType /
 * ModuleConfigAutosave), mirroring Kynex's Category + module registry API.
 */
public final class KynexBackend {
   /** A sidebar tab (Kynex SplinePacker.CurveScheduler). */
   public record Tab(String id, StencilTable icon, String label, IconsPngType category) {
      /** The sidebar PNG icon (assets/zyrixclient/textures/gui/icons) drawn instead of the assets.bin-locked stencil glyph. */
      public IconsPngType pngIcon() {
         return this.category;
      }
   }

   private static final List<Tab> TABS = buildTabs();

   private KynexBackend() {
   }

   private static List<Tab> buildTabs() {
      List<Tab> tabs = new ArrayList<>();
      tabs.add(new Tab("COMBAT", StencilTable.COMBAT, "Combat", IconsPngType.COMBAT));
      tabs.add(new Tab("MOVEMENT", StencilTable.MOVEMENT, "Movement", IconsPngType.MOVEMENT));
      tabs.add(new Tab("VISUAL", StencilTable.RENDER, "Visuals", IconsPngType.VISUAL));
      tabs.add(new Tab("MISC", StencilTable.MISC, "Misc", IconsPngType.MISC));
      tabs.add(new Tab("DONUTSMP", StencilTable.PLAY, "DonutSMP", IconsPngType.DONUTSMP));
      tabs.add(new Tab("NETWORK", StencilTable.USER, "Network", IconsPngType.NETWORK));
      tabs.add(new Tab("BOTS", StencilTable.MACROS, "Bots", IconsPngType.BOTS));
      tabs.add(new Tab("FAVORITES", StencilTable.FRIENDS, "Favorites", IconsPngType.FAVORITES));
      tabs.add(new Tab("THEME", StencilTable.LIGHT, "Theme", IconsPngType.THEME));
      tabs.add(new Tab("CONFIGS", StencilTable.CONFIGS, "Configs", IconsPngType.CONFIGS));
      return List.copyOf(tabs);
   }

   public static List<Tab> tabs() {
      return TABS;
   }

   /** Kynex Category order: module categories first, then the extras. */
   public static List<Tab> categoryTabs() {
      List<Tab> result = new ArrayList<>();
      boolean dividerPassed = false;

      for (Tab tab : TABS) {
         if (!dividerPassed && (tab.id().equals("FAVORITES") || tab.id().equals("THEME") || tab.id().equals("CONFIGS"))) {
            dividerPassed = true;
         }

         result.add(tab);
      }

      return result;
   }

   /** The index where the sidebar section divider sits (before the extras). */
   public static int dividerIndex() {
      for (int i = 0; i < TABS.size(); i++) {
         if (TABS.get(i).id().equals("FAVORITES")) {
            return i;
         }
      }

      return TABS.size();
   }

   public static Tab tab(String id) {
      for (Tab tab : TABS) {
         if (tab.id().equals(id)) {
            return tab;
         }
      }

      return null;
   }

   public static List<Module> modules(String tabId) {
      if ("FAVORITES".equals(tabId)) {
         // the Favorites tab lists every pinned module across all categories
         List<Module> favorites = new ArrayList<>();

         for (Module module : ModuleRegistry.getModules()) {
            if (FavoriteModuleStore.isFavorite(module) && !(module instanceof ShowHUD && "ShowHUD".equals(module.getName()))) {
               favorites.add(module);
            }
         }

         return favorites;
      }

      Tab tab = tab(tabId);
      if (tab == null || tab.category() == null) {
         return List.of();
      }

      List<Module> result = new ArrayList<>(ModuleRegistry.getModulesByCategory(tab.category()));
      result.removeIf(m -> m instanceof ShowHUD && "ShowHUD".equals(m.getName()));
      return result;
   }

   public static int enabledCount(String tabId) {
      int count = 0;

      for (Module module : modules(tabId)) {
         if (module.isEnabled()) {
            ++count;
         }
      }

      return count;
   }

   public static void toggle(Module module, boolean enabled) {
      if (module != null && module.isEnabled() != enabled) {
         module.setEnabled(enabled);
         save();
      }
   }

   public static List<ConfigSetting> settings(Module module) {
      List<ConfigSetting> result = new ArrayList<>();

      if (module != null) {
         for (ConfigSetting setting : module.getSettings()) {
            if (!setting.isHiddenFromList()) {
               result.add(setting);
            }
         }
      }

      return result;
   }

   /** The kind tag of a setting for the popup controls. */
   public static String kind(ConfigSetting setting) {
      if (setting instanceof BooleanSetting) {
         return "boolean";
      } else if (setting instanceof IntegerSetting) {
         return "integer";
      } else if (setting instanceof DoubleSetting) {
         return "double";
      } else if (setting instanceof EnumSetting) {
         return "enum";
      } else if (setting instanceof ColorSetting) {
         return "color";
      } else if (setting instanceof KeybindSetting) {
         return "keybind";
      } else if (setting instanceof RangeSetting) {
         return "range";
      } else {
         return "other";
      }
   }

   public static void setBind(Module module, int bind) {
      if (module != null) {
         module.setBindKey(bind);
         save();
      }
   }

   public static void save() {
      ModuleConfigAutosave.saveModuleConfig();
   }
}
