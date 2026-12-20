package com.zyrix.client.mixins;

import com.zyrix.client.categories.visuals.ShowHUD;
import com.zyrix.kynex.hud.KynexTabList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Kynex TabListMixin port: the vanilla player list is replaced by the glass
 * CustomTabList card while the Kynex HUD is active.
 */
@Mixin({PlayerListHud.class})
public abstract class TabListMixin {
   @Shadow
   private Text header;
   @Shadow
   private Text footer;

   @Shadow
   private List<PlayerListEntry> collectPlayerEntries() {
      throw new AssertionError();
   }

   @Inject(
      at = {@At("HEAD")},
      method = {"render(Lnet/minecraft/client/gui/DrawContext;ILnet/minecraft/scoreboard/Scoreboard;Lnet/minecraft/scoreboard/ScoreboardObjective;)V"},
      cancellable = true
   )
   private void kynex$glassTabList(DrawContext context, int width, Scoreboard scoreboard, ScoreboardObjective objective, CallbackInfo callbackInfo) {
      if (ShowHUD.isCustomTabListActive()) {
         KynexTabList.render(context, width, scoreboard, objective, (PlayerListHud)(Object)this, this.collectPlayerEntries(), this.header, this.footer);
         callbackInfo.cancel();
      }
   }
}
