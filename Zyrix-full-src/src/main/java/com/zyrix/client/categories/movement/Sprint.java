package com.zyrix.client.categories.movement;

import com.zyrix.client.categories.bots.AutoBuilder;
import ai.auth.Module;
import com.zyrix.client.categories.movement.Scaffold;
import com.zyrix.client.utils.ElytraAutoUtils;
import com.zyrix.client.utils.IconsPngType;

public class Sprint extends Module {
   @Override
   protected void onReset() {
      if (!AutoBuilder.zyrixGapActive) {
         if (!Scaffold.isGodBridgeFlag()) {
            if (mc.player != null && mc.player.forwardSpeed > 0.0F) {
               ElytraAutoUtils.handleRawPressed(mc.options.sprintKey, true);
            }
         }
      }
   }

   public Sprint() {
      super("Sprint", IconsPngType.MOVEMENT);
   }
}
