package com.zyrix.kynex.ui.component;

import com.zyrix.kynex.render.Text;
import com.zyrix.kynex.render.font.Font;
import com.zyrix.kynex.render.font.Fonts;
import com.zyrix.kynex.ui.Theme;
import java.text.Normalizer;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;

/**
 * Kynex ui.component.QuadCursor port: the search field (cursor, selection,
 * clipboard, wide-glyph fallback, blink 500ms, placeholder).
 */
public final class QuadCursor extends Control {
   private final Supplier<String> get;
   private final Consumer<String> set;
   private int cursor;
   private boolean selecting;
   private String placeholder = "";

   public QuadCursor(int x, int y, int width, int height, float scale, net.minecraft.text.Text message, int maxChars, Supplier<String> get, Consumer<String> set) {
      super(x, y, width, height, scale, message);
      this.get = get;
      this.set = set;
   }

   public void setPlaceholder(String placeholder) {
      this.placeholder = placeholder;
   }

   public boolean capturesInput() {
      return this.active && this.visible && this.isFocused();
   }

   public void highlightAll() {
      this.cursor = this.get.get().length();
      this.selecting = true;
   }

   public void dismiss() {
      this.selecting = false;
   }

   protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
      String value = this.get.get();
      float size = this.px(7.0F);
      float x = (float)this.getX() + this.px(7.0F);
      this.field(context);
      if (value.isEmpty()) {
         this.text(context, fit(this.placeholder, (float)this.getWidth() - this.px(14.0F), size), x, this.centerY(), size, Theme.MUTED);
      } else {
         this.text(context, fit(value, (float)this.getWidth() - this.px(14.0F), size), x, this.centerY(), size, this.selecting ? Theme.ACCENT : Theme.TEXT);
      }

      if (this.isFocused() && System.currentTimeMillis() % 1000L < 500L) {
         String before = value.substring(0, Math.min(this.cursor, value.length()));
         float caretX = Math.min((float)this.getRight() - this.px(5.0F), x + Text.width(before, size));
         this.rect(context, caretX, this.centerY() - this.px(4.0F), Math.max(0.5F, this.scale), this.px(8.0F), 0.0F, Theme.ACCENT);
      }
   }

   public void onClick(net.minecraft.client.gui.Click click, boolean doubled) {
      this.cursor = this.get.get().length();
      this.selecting = false;
   }

   public boolean keyPressed(KeyInput key) {
      if (this.active && this.isFocused()) {
         String value = this.get.get();
         int code = key.getKeycode();
         this.cursor = Math.clamp(this.cursor, 0, value.length());
         if (key.isEnter()) {
            return true;
         } else if (code == 65) {
            this.selecting = true;
         } else if (code == 67 && key.modifiers() == 2) {
            MinecraftClient.getInstance().keyboard.setClipboard(value);
         } else if (code == 86 && key.modifiers() == 2) {
            this.paste(MinecraftClient.getInstance().keyboard.getClipboard());
         } else if (code == 263) {
            this.cursor = Math.max(0, this.cursor - 1);
            this.selecting = false;
         } else if (code == 262) {
            this.cursor = Math.min(value.length(), this.cursor + 1);
            this.selecting = false;
         } else if (code == 268) {
            this.cursor = 0;
         } else if (code == 269) {
            this.cursor = value.length();
         } else if (code == 259 || code == 261) {
            this.delete(code == 259, value);
         } else {
            return super.keyPressed(key);
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean charTyped(net.minecraft.client.input.CharInput input) {
      if (this.active && this.isFocused()) {
         this.append(String.valueOf(Character.toChars(input.codepoint())));
         return true;
      } else {
         return false;
      }
   }

   private void delete(boolean backspace, String value) {
      if (this.selecting) {
         this.set.accept("");
         this.cursor = 0;
         this.selecting = false;
      } else if (backspace && this.cursor > 0) {
         this.set.accept(value.substring(0, this.cursor - 1) + value.substring(this.cursor));
         --this.cursor;
      } else if (!backspace && this.cursor < value.length()) {
         this.set.accept(value.substring(0, this.cursor) + value.substring(this.cursor + 1));
      }
   }

   private void paste(String clipboard) {
      StringBuilder cleaned = new StringBuilder();
      clipboard.codePoints().filter(cp -> cp >= 32 && !Character.isISOControl(cp) && cp != 8232 && cp != 8233).forEach(cleaned::appendCodePoint);
      if (!cleaned.isEmpty()) {
         this.append(cleaned.toString());
      }
   }

   private void append(String addition) {
      String value = this.get.get();
      this.set.accept(value.substring(0, this.cursor) + addition + value.substring(this.cursor));
      this.cursor += addition.length();
      this.selecting = false;
   }
}
