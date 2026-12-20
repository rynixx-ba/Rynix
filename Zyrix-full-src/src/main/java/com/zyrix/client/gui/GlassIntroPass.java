package com.zyrix.client.gui;

import net.minecraft.client.gui.screen.Screen;

/**
 * Kynex MaskPass seam (BloomPoolMixin port): every screen handed to the game
 * is routed through here. Kynex swaps the ClickGui for a one-frame stencil
 * warmup screen; Zyrix's equivalent re-arms the frosted-blur chain each time
 * the ClickGUI opens so a previous GL fallback never sticks.
 */
public final class GlassIntroPass {
   private GlassIntroPass() {
   }

   /** Routes a screen swap: resets the glass intro when the ClickGUI opens. */
   public static Screen wrap(Screen screen) {
      if (screen instanceof MatrixMatricesScreen) {
         MatrixMatricesScreen.resetGlassIntro();
      }

      return screen;
   }
}
