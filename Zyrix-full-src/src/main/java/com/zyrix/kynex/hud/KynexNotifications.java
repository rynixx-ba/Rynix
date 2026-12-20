package com.zyrix.kynex.hud;

import ai.auth.Module;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/**
 * Kynex module.impl.hud.Notifications port: glass toasts bound to module
 * toggle events (bottom-right, slide-in, accent edge). Each toast carries a
 * 2px lifetime bar, an enabled/disabled status dot and a state-coloured left
 * accent; the stack stays anchored above ArmorHUD + Performance.
 */
public final class KynexNotifications {
   private static final long LIFETIME_MS = 3500L;
   private static final int DISABLED_RED = 0xFFF87171;

   private record Toast(String title, String body, boolean on, int accent, long at) {
   }

   private static final List<Toast> TOASTS = new ArrayList<>();
   private static boolean enabled = true;

   private KynexNotifications() {
   }

   public static void setEnabled(boolean value) {
      enabled = value;
   }

   public static boolean showing() {
      return enabled && !TOASTS.isEmpty();
   }

   public static void moduleToggled(Module module, boolean on) {
      if (module == null) {
         return;
      }

      String name = module.getName();
      TOASTS.removeIf(toast -> toast.title().equals(name));
      TOASTS.add(new Toast(name, on ? "Enabled" : "Disabled", on, 0, System.currentTimeMillis()));
      if (TOASTS.size() > 5) {
         TOASTS.removeFirst();
      }
   }

   /**
    * Generic Kynex toast (vanilla toast replacement, tutorial hints, system
    * messages). Dedupes by title and ignores rapid duplicate pushes so a
    * spamming vanilla toast can never flood the stack; accentColor 0 falls
    * back to the enabled/disabled state colours.
    */
   public static void push(String title, String body, int accentColor) {
      if (title == null || title.isBlank()) {
         return;
      }

      long now = System.currentTimeMillis();
      String safeBody = body == null ? "" : body;
      // de-dupe: replace an existing toast with the same title, unless the
      // very same title+body was pushed moments ago (anti-spam).
      for (Toast existing : TOASTS) {
         if (existing.title().equals(title) && existing.body().equals(safeBody) && now - existing.at() < 400L) {
            return;
         }
      }

      TOASTS.removeIf(toast -> toast.title().equals(title));
      TOASTS.add(new Toast(title, safeBody, true, accentColor, now));
      if (TOASTS.size() > 5) {
         TOASTS.removeFirst();
      }
   }

   public static void render(DrawContext context, float tickDelta) {
      MinecraftClient client = MinecraftClient.getInstance();
      boolean showing = enabled && !TOASTS.isEmpty() && client.player != null;
      KynexHudState.setHudElement("notifications", showing);
      if (!showing) {
         return;
      }

      float s = UiScale.current().factor();
      float h = 28.0F * s;
      float gap = 6.0F * s;
      float marginRight = 8.0F * s;
      int width = client.getWindow().getScaledWidth();
      int height = client.getWindow().getScaledHeight();
      long now = System.currentTimeMillis();

      // Anchor the stack just above the Armor + Performance cluster so toasts
      // never overlap the cards or clip off the bottom edge.
      float perfTop = (float)height - 30.0F * s - 64.0F * s;
      float clusterTop = KynexArmorHud.lastTop() >= 0.0F ? Math.min(KynexArmorHud.lastTop(), perfTop) : perfTop;
      // Reserve the first slot immediately, so even the slide-in frame stays
      // clear of the Performance card.
      float y = clusterTop - gap - h;

      List<Toast> live = new ArrayList<>(TOASTS);
      int lastIndex = live.size() - 1;
      for (int i = lastIndex; i >= 0; i--) {
         Toast toast = live.get(i);
         float age = (now - toast.at()) / (float)LIFETIME_MS;
         float anim = Math.clamp(age < 0.1F ? age * 10.0F : age > 0.85F ? (1.0F - age) / 0.15F : 1.0F, 0.0F, 1.0F);
         if (age >= 1.0F) {
            TOASTS.remove(toast);
            continue;
         }
         // Each toast owns a fixed slot for its whole lifetime (newest on top).
         // The slot never follows the fade alpha, so a fading toast cannot
         // slide over its neighbour and stack two texts on one row.
         float slotY = y - (float)(lastIndex - i) * (h + gap);

         float titleSize = 8.0F * s;
         float bodySize = 6.5F * s;
         float titleW = Text.width(toast.title(), titleSize);
         float bodyW = Text.width(toast.body(), bodySize);
         float textW = Math.max(titleW, bodyW);
         float dot = 4.0F * s;
         float dotX = 8.0F * s;
         float textX = dotX + dot + 4.0F * s;
         float padRight = 9.0F * s;
         float w = Math.max(122.0F * s, textX + textW + padRight);
         float x = (float)width - marginRight - w + (1.0F - anim) * 24.0F * s;
         if (slotY < 8.0F * s) {
            break;
         }

         boolean customAccent = toast.accent() != 0;
         int accent = customAccent ? toast.accent() : (toast.on() ? Theme.ACCENT : Colors.lerp(Theme.MUTED, DISABLED_RED, 0.55F));
         int dotColor = customAccent ? toast.accent() : (toast.on() ? Theme.ACCENT : Colors.lerp(Theme.MUTED, DISABLED_RED, 0.65F));
         int bodyColor = customAccent ? Theme.MUTED : (toast.on() ? Theme.MUTED : Colors.lerp(Theme.MUTED, DISABLED_RED, 0.35F));
         float drawY = slotY;
         float drawX = x;
         // One shared alpha drives card, accent, dot, text and progress bar,
         // so the background can never vanish before the text does.
         float alpha = anim;
         Opacity.with(alpha, () -> {
            RasterStack.pushLane(context, drawX, drawY, w, h, 7.0F * s, 0.95F * alpha, 0.35F * alpha, true, accent, false);
            // left state accent
            Draw.rect(context, drawX, drawY, 2.0F * s, h, 1.0F * s, accent);
            // status dot (soft halo + solid core)
            float cy = drawY + h * 0.5F;
            float dotCenterX = drawX + dotX + dot * 0.5F;
            Draw.rect(context, dotCenterX - dot * 0.75F, cy - dot * 0.75F, dot * 1.5F, dot * 1.5F, dot * 0.75F, Colors.withAlpha(dotColor, 0.22F));
            Draw.rect(context, dotCenterX - dot * 0.5F, cy - dot * 0.5F, dot, dot, dot * 0.5F, dotColor);

            // two lines vertically centred as one block inside the card
            float lineGap = 9.0F * s;
            float titleY = drawY + h * 0.5F - lineGap * 0.5F;
            float bodyY = drawY + h * 0.5F + lineGap * 0.5F;
            KynexHudMath.textLeft(context, toast.title(), drawX + textX, titleY, titleSize, Theme.TEXT);
            KynexHudMath.textLeft(context, toast.body(), drawX + textX, bodyY, bodySize, bodyColor);

            // 2px lifetime bar along the bottom edge (smooth wall-clock progress)
            float remaining = Math.clamp(1.0F - age, 0.0F, 1.0F);
            float barX = drawX + 4.0F * s;
            float barW = w - 8.0F * s;
            float barH = Math.max(2.0F * s, 2.0F);
            float barY = drawY + h - barH;
            int barColor = customAccent ? toast.accent() : (toast.on() ? Theme.ACCENT : Colors.lerp(Theme.MUTED, DISABLED_RED, 0.75F));
            Draw.rect(context, barX, barY, barW, barH, barH * 0.5F, Colors.withAlpha(Theme.TEXT, 0.28F));
            if (remaining > 0.001F) {
               Draw.rect(context, barX, barY, Math.max(barH, barW * remaining), barH, barH * 0.5F, barColor);
            }
         });
      }
   }
}
