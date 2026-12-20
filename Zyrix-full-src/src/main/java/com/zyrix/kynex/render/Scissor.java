package com.zyrix.kynex.render;

import net.minecraft.client.gui.ScreenRect;

/** Kynex render.Scissor port: a stack of intersected GUI scissor rects. */
public final class Scissor {
   private static ScreenRect current;

   private Scissor() {
   }

   public static ScreenRect current() {
      return current;
   }

   public static void clip(ScreenRect rect, Runnable body) {
      ScreenRect previous = current;
      ScreenRect intersection = previous == null ? rect : previous.intersection(rect);
      current = intersection == null ? ScreenRect.empty() : intersection;

      try {
         body.run();
      } finally {
         current = previous;
      }
   }
}
