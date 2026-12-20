package com.zyrix.kynex.render;

import com.zyrix.kynex.util.Colors;

/** Kynex render.Opacity port: scoped fade multiplier applied to every color. */
public final class Opacity {
   private static float mask = 1.0F;

   private Opacity() {
   }

   public static void with(float opacity, Runnable body) {
      float previous = mask;
      mask = previous * Math.clamp(opacity, 0.0F, 1.0F);

      try {
         body.run();
      } finally {
         mask = previous;
      }
   }

   public static int apply(int color) {
      return mask >= 1.0F ? color : Colors.withAlpha(color, mask);
   }

   public static Style apply(Style style) {
      return mask >= 1.0F ? style : new Style(apply(style.fill()), apply(style.stroke()), style.strokeWidth(), apply(style.outline()), style.outlineWidth(), style.edges());
   }
}
