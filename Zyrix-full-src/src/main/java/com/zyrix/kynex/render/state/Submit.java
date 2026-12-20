package com.zyrix.kynex.render.state;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;

/** Kynex render.state.Submit port: queue a GUI element render state. */
public final class Submit {
   private Submit() {
   }

   public static void submit(DrawContext context, SimpleGuiElementRenderState state) {
      context.state.addSimpleElement(state);
   }
}
