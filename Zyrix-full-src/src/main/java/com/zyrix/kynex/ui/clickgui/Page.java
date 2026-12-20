package com.zyrix.kynex.ui.clickgui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;

/** Kynex ui.clickgui.RingLattice port: a content page of the ClickGUI. */
public interface Page {
   void init(ShadeClock layout);

   void draw(DrawContext context, ShadeClock layout, int mouseX, int mouseY, float delta, float contentAlpha);

   default boolean mouseClicked(Click click, boolean doubled) {
      return false;
   }

   default boolean mouseDragged(Click click, double dx, double dy) {
      return false;
   }

   default boolean mouseReleased(Click click) {
      return false;
   }

   default boolean keyPressed(KeyInput key) {
      return false;
   }

   default boolean mouseScrolled(double vertical) {
      return false;
   }
}
