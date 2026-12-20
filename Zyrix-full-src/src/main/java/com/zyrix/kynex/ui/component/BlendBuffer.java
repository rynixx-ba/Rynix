package com.zyrix.kynex.ui.component;

import com.zyrix.client.utils.IconsPngType;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.GradientTable;
import com.zyrix.kynex.render.StencilTable;
import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.ui.HaloStore;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;

/** Kynex ui.component.BlendBuffer port: accent pill / icon tile / icon button. */
public final class BlendBuffer extends Control {
   private final PixelState state;
   private final int iconCodepoint;
   private StencilTable icon;
   private IconsPngType pngIcon;
   private IntSupplier iconBackdrop;
   /** The 90deg spin animation for the header gear (settings open / hover). */
   private final HaloStore spin = new HaloStore(0.0F, 220, HaloStore.MipClock.EASE_OUT_EXPO);
   private BooleanSupplier spinning;

   private BlendBuffer(int x, int y, int width, int height, float scale, net.minecraft.text.Text message, PixelState state, int codepoint, Runnable onActivate) {
      super(x, y, width, height, scale, message, onActivate);
      this.state = state;
      this.iconCodepoint = codepoint;
   }

   public static BlendBuffer sweepMip(int x, int y, int width, int height, float scale, net.minecraft.text.Text message, int codepoint, Runnable onActivate) {
      return new BlendBuffer(x, y, width, height, scale, message, PixelState.TILE, codepoint, onActivate);
   }

   public static BlendBuffer icon(int x, int y, int size, float scale, int codepoint, net.minecraft.text.Text message, Runnable onActivate) {
      return new BlendBuffer(x, y, size, size, scale, message, PixelState.ICON, codepoint, onActivate);
   }

   public static BlendBuffer icon(int x, int y, int size, float scale, StencilTable icon, IntSupplier backdrop, net.minecraft.text.Text message, Runnable onActivate) {
      BlendBuffer button = new BlendBuffer(x, y, size, size, scale, message, PixelState.ICON, -1, onActivate);
      button.icon = icon;
      button.iconBackdrop = backdrop;
      return button;
   }

   /** Icon button whose adin gear spins a smooth 90deg while {@code spinning} (or on hover). */
   public static BlendBuffer icon(int x, int y, int size, float scale, StencilTable icon, IntSupplier backdrop, net.minecraft.text.Text message, Runnable onActivate, BooleanSupplier spinning) {
      BlendBuffer button = icon(x, y, size, scale, icon, backdrop, message, onActivate);
      button.spinning = spinning;
      return button;
   }

   /** Icon button drawn from the white PNG icon set, tinted dim -> accent. */
   public static BlendBuffer pngIcon(int x, int y, int size, float scale, IconsPngType icon, IntSupplier backdrop, net.minecraft.text.Text message, Runnable onActivate) {
      BlendBuffer button = new BlendBuffer(x, y, size, size, scale, message, PixelState.ICON, -1, onActivate);
      button.pngIcon = icon;
      button.iconBackdrop = backdrop;
      return button;
   }

   public static int filledWidth(String label, float scale) {
      return (int)Math.ceil((double)(Text.width(label, 7.0F * scale) + 24.0F * scale));
   }

   protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
      switch (this.state.ordinal()) {
         case 0:
            this.rect(context, (float)this.getX(), (float)this.getY(), (float)this.getWidth(), (float)this.getHeight(), this.px(5.0F), Theme.ACCENT);
            float size = this.px(7.0F);
            String label = fit(this.getMessage().getString(), (float)this.getWidth() - this.px(12.0F), size);
            this.text(context, label, (float)this.getX() + ((float)this.getWidth() - Text.width(label, size)) / 2.0F, this.centerY(), size, Theme.ON_ACCENT);
            break;
         case 1:
            this.rect(context, (float)this.getX(), (float)this.getY(), (float)this.getWidth(), (float)this.getHeight(), this.px(5.0F), Theme.ROW);
            float iconSize = this.px(10.0F);
            Draw.icon(context, this.iconCodepoint, (float)this.getX() + ((float)this.getWidth() - iconSize) / 2.0F, (float)this.getY() + ((float)this.getHeight() - iconSize) / 2.0F, iconSize, Theme.DIM);
            break;
         default:
            float inner = (float)this.getWidth() * 0.7F;
            float iconX = (float)this.getX() + ((float)this.getWidth() - inner) / 2.0F;
            float iconY = (float)this.getY() + ((float)this.getHeight() - inner) / 2.0F;
            if (this.pngIcon != null) {
               if (this.iconBackdrop != null) {
                  Draw.rect(context, iconX - inner * 0.15F, iconY - inner * 0.15F, inner * 1.3F, inner * 1.3F, inner * 0.65F, this.iconBackdrop.getAsInt());
               }

               context.drawTexture(
                  RenderPipelines.GUI_TEXTURED,
                  this.pngIcon.getIdentifier(),
                  Math.round(iconX),
                  Math.round(iconY),
                  0.0F,
                  0.0F,
                  Math.round(inner),
                  Math.round(inner),
                  Math.round(inner),
                  Math.round(inner),
                  com.zyrix.kynex.render.Opacity.apply(Colors.lerp(Theme.DIM, Theme.ACCENT, this.isHovered() && this.active ? 1.0F : 0.0F)));
            } else if (this.icon != null) {
               // the 2-color adin gear (grey rim + ACCENT core): spins a
               // smooth 90deg while the settings page is open or on hover
               boolean spinTo = (this.spinning != null && this.spinning.getAsBoolean()) || this.isHovered() && this.active;
               this.spin.to(spinTo ? 1.0F : 0.0F);
               Runnable draw = () -> Draw.icon(context, this.icon, iconX, iconY, inner, Theme.MUTED, Theme.ACCENT, Theme.TEXT, this.iconBackdrop != null ? this.iconBackdrop.getAsInt() : 0);
               if (this.spin.current() > 0.0F) {
                  GradientTable.rotateAbout(context, iconX + inner / 2.0F, iconY + inner / 2.0F, this.spin.current() * (float)(Math.PI * 0.5), draw);
               } else {
                  draw.run();
               }
            } else {
               Draw.icon(context, this.iconCodepoint, iconX, iconY, inner, Theme.DIM);
            }
      }
   }

   private enum PixelState {
      FILLED,
      TILE,
      ICON
   }
}
