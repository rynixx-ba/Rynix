package com.zyrix.client.mixins;

import com.zyrix.kynex.hud.KynexHudRenderer;
import com.zyrix.kynex.hud.KynexNotifications;
import com.zyrix.kynex.ui.Theme;
import net.minecraft.client.toast.AdvancementToast;
import net.minecraft.client.toast.RecipeToast;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.client.toast.Toast;
import net.minecraft.client.toast.ToastManager;
import net.minecraft.client.toast.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the white square vanilla toasts with the Kynex glass toast stack
 * while the Kynex HUD is active. Tutorial toasts are collapsed into a single
 * short hint (they repeat endlessly and would cover the Dynamic Island /
 * Performance card); advancement / system / recipe toasts are mirrored into
 * a compact Kynex toast with a neutral accent.
 */
@Mixin(ToastManager.class)
public class MixinToastManager {
   @Unique
   private static boolean zyrixTutorialHintShown;

   @Inject(method = "add", at = @At("HEAD"), cancellable = true)
   private void zyrixReplaceVanillaToast(Toast toast, CallbackInfo callbackInfo) {
      if (!KynexHudRenderer.isActive()) {
         return;
      }

      boolean replaced = toast instanceof TutorialToast || toast instanceof AdvancementToast
         || toast instanceof RecipeToast || toast instanceof SystemToast;
      if (!replaced) {
         return;
      }

      if (toast instanceof TutorialToast) {
         if (!zyrixTutorialHintShown) {
            zyrixTutorialHintShown = true;
            KynexNotifications.push("Tutorial", "Hidden by Kynex HUD", Theme.ACCENT);
         }
      } else if (toast instanceof AdvancementToast) {
         KynexNotifications.push("Advancement", "Made!", Theme.ACCENT);
      } else if (toast instanceof RecipeToast) {
         KynexNotifications.push("Recipe", "Unlocked", Theme.ACCENT);
      } else if (toast instanceof SystemToast) {
         KynexNotifications.push("System", "Notification", Theme.ACCENT);
      }

      callbackInfo.cancel();
   }
}
