package com.zyrix.kynex.hud;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.Scissor;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.network.message.ChatVisibility;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/**
 * Kynex CustomChat port (dev.koifih.client.module.impl.hud.CustomChat, 3.3.6):
 * the frosted chat card behind the message stack, 3px text inset, per-line
 * fade, duplicate stacking with a grey count badge, mention highlight and the
 * slide-in animation for freshly added lines.
 */
public final class KynexChat {
   /** Left edge of the glass chat card in screen pixels. */
   public static final float CARD_X = 2.0F;
   /** Inner padding of the card: text sits 12px inside the rounded frame on every side. */
   public static final float PAD_X = 12.0F;
   private static final float PAD_Y = 12.0F;
   private static final boolean SMOOTH_ANIMATION = true;
   private static final boolean STACK_DUPLICATES = true;
   private static final boolean HIGHLIGHT_MENTIONS = true;
   public static final int CORNER_RADIUS = 9;
   private static final int BADGE_COLOR = 0xFF9CA3AF;

   private static float cardTop = Float.NaN;
   private static ChatHudLine lastHead;
   private static long stackStartNanos;
   private static int stackLines;
   private static long lastFrameNanos;

   private KynexChat() {
   }

   private static final class Line {
      OrderedText text;
      int addedTime;
      String key;
      int count;
   }

   /**
    * Renders the whole chat stack and returns true when the vanilla renderer
    * should be cancelled.
    */
   public static boolean render(DrawContext context, TextRenderer font, int ticks, boolean focused, List<ChatHudLine> messages,
                                int scrolledLines, double chatScale, int rawChatWidth, int lineHeight, int visibleLineCount) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (messages == null || messages.isEmpty()) {
         cardTop = Float.NaN;
         return false;
      }

      ChatVisibility visibility = client.options.getChatVisibility().getValue();
      if (visibility == ChatVisibility.HIDDEN && !focused) {
         return false;
      }

      long now = System.nanoTime();
      float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (float)(now - lastFrameNanos) / 1.0E9F);
      lastFrameNanos = now;
      // Vanilla anchors the chat at floor((guiHeight - 40) / scale) in text
      // space and wraps at ceil(chatWidth / scale) - same maths Kynex uses.
      float scale = (float)chatScale;
      int chatHeight = (int)Math.floor((client.getWindow().getScaledHeight() - 40) / scale);
      int chatWidth = (int)Math.ceil((float)rawChatWidth / scale);
      List<Line> flat = flatten(font, messages, chatWidth, ticks, focused);
      if (flat.isEmpty()) {
         cardTop = Float.NaN;
         return false;
      }

      // Only whole lines may be shown: round the usable chat height down to a
      // multiple of lineHeight so the top line is never sliced in half.
      int maxVisibleLines = Math.max(1, chatHeight / lineHeight);
      int maxLines = Math.max(0, Math.min(Math.min(flat.size() - scrolledLines, visibleLineCount), maxVisibleLines));
      if (maxLines <= 0) {
         return false;
      }

      float[] alphas = new float[maxLines];
      int lastVisible = -1;
      float maxAlpha = 0.0F;
      for (int i = 0; i < maxLines; i++) {
         Line line = flat.get(scrolledLines + i);
         float a = focused ? 1.0F : lineAlpha(ticks - line.addedTime);
         alphas[i] = a;
         if (a > 1.0E-5F) {
            lastVisible = i;
            maxAlpha = Math.max(maxAlpha, a);
         }
      }

      if (lastVisible < 0) {
         cardTop = Float.NaN;
         return false;
      }

      ChatHudLine head = messages.get(0);
      if (head != lastHead) {
         lastHead = head;
         stackStartNanos = now;
         stackLines = 0;
         for (Line line : flat) {
            if (line.key != null && line.addedTime == head.creationTick()) {
               stackLines++;
            }
         }
         stackLines = Math.max(1, stackLines);
      }

      Theme.update();
      float cardBottom = chatHeight * scale + PAD_Y;
      float targetTop = (chatHeight - (lastVisible + 1) * lineHeight) * scale - PAD_Y;
      float smoothTop;
      if (!SMOOTH_ANIMATION || Float.isNaN(cardTop) || focused) {
         smoothTop = targetTop;
      } else {
         smoothTop = cardTop + (targetTop - cardTop) * (1.0F - (float)Math.exp(-dt * 14.0F));
      }
      // The animated top may lag while the stack grows; clamp it so the card
      // never dips below the first line and eats its top padding.
      smoothTop = Math.min(smoothTop, targetTop);
      cardTop = smoothTop;
      float cardX = CARD_X;
      float cardW = chatWidth * scale + PAD_X * 2.0F;
      final float finalTop = smoothTop;
      float cardH = Math.max(0.0F, cardBottom - finalTop);
      float bgAlpha = focused ? 0.90F : 0.80F;
      if (cardH > 0.5F) {
         float alpha = maxAlpha;
         Opacity.with(alpha, () -> RasterStack.pushLane(context, cardX, finalTop, cardW, cardH, CORNER_RADIUS, bgAlpha, focused ? 0.45F : 0.30F, false, Theme.ACCENT, false));
      }

      // slide-in of the freshly arrived message lines
      float anim = SMOOTH_ANIMATION ? Math.clamp((float)(now - stackStartNanos) / 1.8E8F, 0.0F, 1.0F) : 1.0F;
      float shift = anim < 1.0F ? (1.0F - easeOutCubic(anim)) * stackLines * lineHeight * scale : 0.0F;

      String playerName = client.player == null ? "" : client.player.getGameProfile().name().toLowerCase(Locale.ROOT);
      if (HIGHLIGHT_MENTIONS && !playerName.isEmpty()) {
         // Mention rows only get a slim 2px vertical accent bar on the left.
         // No per-row background fill: adjacent fills with rounded corners
         // left 1px horizontal seams across the glass card.
         int runStart = -1;
         float runAlpha = 0.0F;
         for (int i = 0; i <= lastVisible + 1; i++) {
            boolean hit = false;
            float alpha = 0.0F;
            if (i <= lastVisible) {
               Line line = flat.get(scrolledLines + i);
               alpha = alphas[i];
               hit = alpha > 1.0E-5F && line.key != null && !line.key.isBlank()
                  && font.getWidth(line.text) > 0 && mentions(line.key, playerName);
            }
            if (hit) {
               if (runStart < 0) {
                  runStart = i;
                  runAlpha = alpha;
               } else {
                  runAlpha = Math.max(runAlpha, alpha);
               }
            } else if (runStart >= 0) {
               int runEnd = i - 1;
               final float barTop = (chatHeight - (runEnd + 1) * lineHeight) * scale;
               final float barBottom = (chatHeight - runStart * lineHeight) * scale;
               final float barX = cardX + 4.0F;
               final int barColor = Math.max(4, Math.round(204.0F * runAlpha)) << 24 | Theme.ACCENT & 0xFFFFFF;
               final int bx1 = Math.round(barX);
               final int by1 = Math.round(barTop);
               final int by2 = Math.round(barBottom);
               final ScreenRect cardClip = new ScreenRect(Math.round(cardX), Math.round(finalTop),
                  Math.max(1, Math.round(cardW)), Math.max(1, Math.round(cardBottom - finalTop)));
               Scissor.clip(cardClip, () -> context.fill(bx1, by1, bx1 + 2, by2, barColor));
               runStart = -1;
               runAlpha = 0.0F;
            }
         }
      }

      float textX = (CARD_X + PAD_X) / Math.max(0.001F, scale);
      context.getMatrices().pushMatrix();
      try {
         context.getMatrices().translate(0.0F, shift);
         context.getMatrices().scale(scale, scale);
         for (int i = 0; i <= lastVisible; i++) {
            float alpha = alphas[i];
            if (alpha <= 1.0E-5F) {
               continue;
            }
            Line line = flat.get(scrolledLines + i);
            int color = Math.max(4, Math.round(255.0F * alpha)) << 24 | 0xFFFFFF;
            int y = (chatHeight - (i + 1) * lineHeight);
            context.drawText(font, line.text, Math.round(textX), y, color, true);
            if (line.count > 1) {
               String badge = " (x" + line.count + ")";
               int bx = Math.round(textX) + font.getWidth(line.text);
               int badgeAlpha = Math.max(4, Math.round(255.0F * alpha * 0.75F));
               context.drawText(font, badge, bx, y, badgeAlpha << 24 | (BADGE_COLOR & 0xFFFFFF), true);
            }
         }
      } finally {
         context.getMatrices().popMatrix();
      }

      return true;
   }

   /**
    * Screen-space width of the glass chat card. Shared with the ChatScreen
    * input lane so the field and the history card line up exactly.
    */
   public static float cardWidth(MinecraftClient client) {
      double scale = client.options.getChatScale().getValue();
      int rawWidth = ChatHud.getWidth(client.options.getChatWidth().getValue());
      int chatWidth = (int)Math.ceil(rawWidth / scale);
      return chatWidth * (float)scale + PAD_X * 2.0F;
   }

   /** Flattens messages into bottom-up visual lines (index 0 = bottom-most). */
   private static List<Line> flatten(TextRenderer font, List<ChatHudLine> messages, int chatWidth, int ticks, boolean focused) {
      List<Line> out = new ArrayList<>();
      String prevKey = null;
      int prevCount = 0;
      List<Line> prevGroup = null;
      for (ChatHudLine message : messages) {
         String key = message.content().getString();
         if (STACK_DUPLICATES && prevGroup != null && !key.isBlank() && key.equals(prevKey)) {
            prevCount++;
            prevGroup.get(0).count = prevCount;
            continue;
         }

         List<OrderedText> wrapped = message.breakLines(font, chatWidth);
         List<Line> group = new ArrayList<>();
         for (int i = wrapped.size() - 1; i >= 0; i--) {
            Line line = new Line();
            line.text = wrapped.get(i);
            line.addedTime = message.creationTick();
            line.key = key;
            line.count = 1;
            group.add(line);
         }
         out.addAll(group);
         prevKey = key;
         prevGroup = group;
         prevCount = 1;
      }
      return out;
   }

   static float lineAlpha(int age) {
      double value = Math.clamp((1.0 - age / 200.0) * 10.0, 0.0, 1.0);
      return (float)(value * value);
   }

   static boolean mentions(String message, String name) {
      if (name.isEmpty()) {
         return false;
      }
      String lower = message.toLowerCase(Locale.ROOT);
      int start = lower.startsWith(name + " ") ? name.length() + 2 : 0;
      for (int at = lower.indexOf(name, start); at >= 0; at = lower.indexOf(name, at + 1)) {
         boolean leftOk = at == 0 || !Character.isLetterOrDigit(lower.charAt(at - 1)) && lower.charAt(at - 1) != '_';
         int end = at + name.length();
         boolean rightOk = end >= lower.length() || !Character.isLetterOrDigit(lower.charAt(end)) && lower.charAt(end) != '_';
         if (leftOk && rightOk) {
            return true;
         }
      }
      return false;
   }

   private static float easeOutCubic(float t) {
      float f = 1.0F - Math.clamp(t, 0.0F, 1.0F);
      return 1.0F - f * f * f;
   }
}
