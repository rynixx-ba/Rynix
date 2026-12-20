package com.zyrix.kynex.hud;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.StencilTable;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;

/**
 * Kynex KeybindList port (dev.koifih.client.module.impl.hud.KeybindList): the
 * top-left "Keybinds" panel with one 15px row per bound module - key chip,
 * enabled dot and module name.
 */
public final class KynexKeybindList {
   private KynexKeybindList() {
   }

   public static void render(DrawContext context, MinecraftClient client) {
      List<Module> bound = new ArrayList<>();

      for (Module module : ModuleRegistry.getModules()) {
         if (module.getBindKey() >= 0 && module.getName() != null && !module.isHiddenModule()) {
            bound.add(module);
         }
      }

      if (bound.isEmpty()) {
         return;
      }

      bound.sort(Comparator.comparing(Module::getName));
      float s = UiScale.current().factor();
      float keyCol = 14.0F * s;
      float nameCol = 0.0F;

      for (Module module : bound) {
         keyCol = Math.max(keyCol, Text.width(keyLabel(module.getBindKey()), 7.0F * s) + 8.0F * s);
         nameCol = Math.max(nameCol, Text.width(module.getName(), 8.0F * s));
      }

      int n = bound.size();
      float tabW = 29.0F * s + Text.width("Keybinds", 8.0F * s);
      float panelW = Math.max(34.0F * s + keyCol + nameCol + 14.0F * s, tabW + 2.0F * (4.0F * s));
      float tabH = 17.0F * s;
      float bodyH = (5.0F + 15.0F * (float)n) * s;
      float x = 0.0F;
      float y = 22.0F * s;
      // Kynex draws this panel as a solid sidebar surface (Theme.SIDEBAR), not glass.
      Draw.rect(context, x, y, panelW, tabH + bodyH, 6.0F * s, Theme.SIDEBAR);
      Draw.bordered(context, x, y, panelW, tabH + bodyH, 6.0F * s, 0x00000000, Colors.withAlpha(Theme.TEXT, 0.10F));

      // header: icon + title + accent underline
      Draw.icon(context, StencilTable.KEYBINDS, x + 6.0F * s, y + tabH * 0.5F - 5.5F * s, 11.0F * s, Theme.DIM, Theme.ACCENT, Theme.TEXT);
      KynexHudMath.textLeft(context, "Keybinds", x + 22.0F * s, y + tabH * 0.5F, 8.0F * s, Theme.TEXT);
      float bar = Math.max(1.0F, 1.5F * s);
      Draw.rect(context, x + 6.0F * s, y + tabH - bar, Math.max(0.0F, tabW - 12.0F * s), bar, bar * 0.5F, Theme.ACCENT);

      float rowY = y + tabH + 2.0F * s + 7.5F * s;

      for (Module module : bound) {
         boolean on = module.isEnabled();
         String key = keyLabel(module.getBindKey());
         float keyW = Math.max(14.0F * s, Text.width(key, 7.0F * s) + 8.0F * s);
         float chipX = x + 4.0F * s + (keyCol - keyW) * 0.5F;
         float chipH = 11.0F * s;
         // Disabled rows are visibly muted (faded chip, dimmed name + badge)
         // so the on/off state reads at a glance.
         int chipFill = on ? Theme.ACCENT : Colors.withAlpha(Theme.CONTROL, 0.55F);
         int keyColor = on ? Theme.ON_ACCENT : Colors.withAlpha(Theme.DIM, 0.85F);
         int nameColor = on ? Theme.TEXT : Colors.withAlpha(Theme.DIM, 0.55F);
         Draw.rect(context, chipX, rowY - chipH * 0.5F, keyW, chipH, 3.0F * s, chipFill);
         KynexHudMath.textCenter(context, key, chipX + keyW * 0.5F, rowY, 7.0F * s, keyColor);
         float textX = x + 4.0F * s + keyCol + 6.0F * s;
         if (on) {
            float dot = 3.0F * s;
            Draw.rect(context, textX - 4.5F * s, rowY - dot * 0.5F, dot, dot, dot * 0.5F, Theme.ACCENT);
         }

         KynexHudMath.textLeft(context, module.getName(), textX, rowY, 8.0F * s, nameColor);
         // Kynex draws the HOLD / TOGGLE indicator on the trailing edge.
         float icon = 9.0F * s;
         StencilTable badge = module.getBindMode() == Module.BindMode.HOLD ? StencilTable.HOLD : StencilTable.TOGGLE;
         int badgeDim = on ? Theme.TEXT : Colors.withAlpha(Theme.DIM, 0.5F);
         Draw.icon(context, badge, x + panelW - 14.0F * s, rowY - icon * 0.5F, icon, on ? Theme.DIM : Colors.withAlpha(Theme.DIM, 0.4F), on ? Theme.ACCENT : Colors.withAlpha(Theme.DIM, 0.45F), badgeDim, Theme.SIDEBAR);
         rowY += 15.0F * s;
      }
   }

   private static String keyLabel(int code) {
      if (code >= 400 && code <= 407) {
         return "MB" + (code - 399);
      }

      return code >= 0 && code < 400 ? InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString() : "?" + code;
   }
}
