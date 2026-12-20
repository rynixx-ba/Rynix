package com.zyrix.kynex.hud;

import com.zyrix.client.config.FriendNameStore;
import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.Opacity;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Kynex CustomTabList port (dev.koifih.client.module.impl.hud.CustomTabList,
 * 3.3.6): the glass player list shown while Tab is held. Centered card with
 * the accent underline, wrapped header/footer, 13px player rows with skin
 * heads, numeric ping (or ping bars), scores, self/friend highlight and a
 * staggered ease-out entrance.
 */
public final class KynexTabList {
   private static final int EMERALD = 0xFF34D399;
   private static final int AMBER = 0xFFF5A623;
   private static final int CRIMSON = 0xFFF87171;
   private static final int UNKNOWN = 0xFF9CA3AF;
   private static final float ROW = 13.0F;
   private static final float ROW_CONTENT = 11.5F;
   private static final float HEAD = 8.0F;
   private static final float PANEL_R = 12.0F;
   private static final float MIN_WIDTH = 150.0F;

   private static final boolean NUMERIC_PING = true;
   private static final boolean SHOW_HEADS = true;
   private static final boolean SHOW_HEADER_FOOTER = true;
   private static final boolean HIGHLIGHT_SELF_FRIENDS = true;
   private static final boolean SMOOTH_ANIMATION = true;
   private static final float SCALE_SETTING = 1.0F;

   private static long openNanos;
   private static long lastFrameNanos;
   private static long lastVisibleNanos;
   private static final Map<UUID, Float> ROW_ALPHA = new HashMap<>();

   private KynexTabList() {
   }

   /**
    * True while the glass tab list is actually being rendered. The window is
    * 600ms (not 150ms) because on low-fps software renderers a frame can take
    * 200ms+, which made the watermark reappear for a frame and get blurred
    * under the translucent tab card (ghost text).
    */
   public static boolean isShowing() {
      return System.nanoTime() - lastVisibleNanos < 600_000_000L;
   }

   /** Called from TabListMixin in place of the vanilla player list render. */
   public static void render(DrawContext context, int screenWidth, Scoreboard scoreboard, ScoreboardObjective objective,
                             PlayerListHud hud, List<PlayerListEntry> players, Text header, Text footer) {
      MinecraftClient client = MinecraftClient.getInstance();
      long now = System.nanoTime();
      lastVisibleNanos = now;
      // 500ms gap = the tab list was closed and reopened (a 150ms threshold
      // breaks the entrance animation on low-fps software renderers).
      if (now - lastFrameNanos > 500_000_000L) {
         openNanos = now;
      }
      lastFrameNanos = now;
      float elapsed = (float)(now - openNanos) / 1.0E9F;
      // Keep a visibility floor so the first animation frames already show the
      // header/rows instead of an empty glass card.
      float panelAnim = SMOOTH_ANIMATION ? Math.max(0.72F, easeOutCubic(elapsed / 0.24F)) : 1.0F;
      Theme.update();
      TextRenderer font = client.textRenderer;
      List<PlayerListEntry> entries = players == null ? List.of() : players;
      int count = entries.size();
      int columns = columns(count);
      int rows = rows(count, columns);
      boolean showHeads = SHOW_HEADS;
      boolean hearts = objective != null && objective.getRenderType() == ScoreboardCriterion.RenderType.HEARTS;
      boolean numericPing = NUMERIC_PING;
      List<Text> names = new ArrayList<>(count);
      List<Text> scores = new ArrayList<>(count);
      int nameW = 0;
      int scoreW = 0;
      float pingColW = numericPing ? 11.0F : 11.0F;
      Map<String, Integer> scoreByOwner = scoreMap(scoreboard, objective);
      for (PlayerListEntry entry : entries) {
         Text name = hud.getPlayerName(entry);
         names.add(name);
         nameW = Math.max(nameW, font.getWidth(name));
         Text score = null;
         if (objective != null && entry.getGameMode() != net.minecraft.world.GameMode.SPECTATOR) {
            Integer value = scoreByOwner.get(entry.getProfile().name());
            if (value != null) {
               score = hearts ? Text.literal(Integer.toString(value)).withColor(0xFF6B6B)
                     : objective.getNumberFormatOr(net.minecraft.scoreboard.number.BlankNumberFormat.INSTANCE).format(value);
            }
         }
         scores.add(score);
         if (score != null) {
            scoreW = Math.max(scoreW, font.getWidth(score));
         }
         if (numericPing) {
            pingColW = Math.max(pingColW, com.zyrix.kynex.render.Text.width(pingLabel(entry.getLatency()), 6.5F) + 5.0F);
         }
      }

      float slotW = 4.0F + (showHeads ? 12.0F : 0.0F) + Math.max(nameW, 40) + (scoreW > 0 ? 8.0F + scoreW : 0.0F) + 10.0F + pingColW + 4.0F;
      float gridW = columns * slotW + (columns - 1) * 6.0F;
      int maxTextW = Math.max(80, Math.round((screenWidth - 40) / SCALE_SETTING));
      List<OrderedText> headerLines = resolveLines(header, font, maxTextW);
      List<OrderedText> footerLines = resolveLines(footer, font, maxTextW);
      float panelW = Math.max(gridW, MIN_WIDTH);
      for (OrderedText line : headerLines) {
         panelW = Math.max(panelW, font.getWidth(line));
      }
      for (OrderedText line : footerLines) {
         panelW = Math.max(panelW, font.getWidth(line));
      }

      float topPad = 7.0F;
      float headerH = headerLines.isEmpty() ? 0.0F : headerLines.size() * 10.0F + 8.0F;
      float midGap = 14.0F;
      float footerH = footerLines.isEmpty() ? 0.0F : footerLines.size() * 10.0F + 7.0F;
      float cardW = panelW + 16.0F;
      float cardH = topPad + headerH + rows * ROW + midGap + footerH + 8.0F;
      int guiHeight = client.getWindow().getScaledHeight();
      float scale = Math.min(SCALE_SETTING, Math.min((screenWidth - 16.0F) / cardW, (guiHeight - 20.0F) / cardH));
      float drawScale = scale * (0.95F + 0.05F * panelAnim);
      float x = (float)screenWidth / 2.0F - cardW * drawScale / 2.0F;
      float y = 10.0F - (1.0F - panelAnim) * 8.0F;
      int textAlpha = Math.max(4, Math.round(255.0F * panelAnim));
      int baseTextColor = textAlpha << 24 | 0xFFFFFF;
      Opacity.with(panelAnim, () -> RasterStack.pushLane(context, x, y, cardW * drawScale, cardH * drawScale, PANEL_R * drawScale, 0.86F, 0.30F, false, Theme.ACCENT, false));
      context.getMatrices().pushMatrix();
      context.getMatrices().translate(x, y);
      context.getMatrices().scale(drawScale, drawScale);
      Opacity.with(panelAnim, () -> {
         Draw.rect(context, cardW / 2.0F - 16.0F, 3.5F, 32.0F, 1.6F, 0.8F, Colors.withAlpha(Theme.ACCENT, 0.9F));
         Draw.rect(context, cardW / 2.0F - 16.0F, 3.5F, 32.0F, 1.6F, 0.8F, Colors.withAlpha(Theme.SECONDARY, 0.35F));
      });
      float cursorY = topPad + 2.0F;
      if (!headerLines.isEmpty()) {
         for (OrderedText line : headerLines) {
            context.drawText(font, line, Math.round((cardW - font.getWidth(line)) / 2.0F), Math.round(cursorY), baseTextColor, false);
            cursorY += 10.0F;
         }
         cursorY += 1.5F;
         divider(context, cardW, cursorY, panelAnim);
         cursorY += 4.5F;
      } else {
         cursorY++;
      }

      float gridX = (cardW - gridW) / 2.0F;
      float gridY = cursorY;
      for (int i = 0; i < count; i++) {
         PlayerListEntry entry = entries.get(i);
         int col = i / rows;
         int row = i % rows;
         float rowAnim = SMOOTH_ANIMATION ? Math.max(0.78F, easeOutCubic((elapsed - 0.03F - row * 0.012F - col * 0.03F) / 0.2F)) : 1.0F;
         float rx = gridX + col * (slotW + 6.0F) + (1.0F - rowAnim) * -4.0F;
         float ry = gridY + row * ROW;
         UUID id = entry.getProfile().id();
         boolean self = client.player != null && id.equals(client.player.getUuid());
         boolean friend = !self && FriendNameStore.isFriend(entry.getProfile().name());
         boolean highlight = HIGHLIGHT_SELF_FRIENDS && (self || friend);
         int alpha = Math.max(4, Math.round(textAlpha * rowAnim));
         int rowTextColor = alpha << 24 | 0xFFFFFF;
         Opacity.with(panelAnim * rowAnim, () -> {
            int accent = self ? Theme.ACCENT : Theme.SECONDARY;
            Draw.rect(context, rx, ry, slotW, ROW_CONTENT, 3.5F, highlight ? Colors.withAlpha(accent, 0.24F) : Colors.withAlpha(0xFFFFFFFF, 0.055F));
            if (highlight) {
               Draw.rect(context, rx + 1.0F, ry + 2.5F, 1.6F, 6.5F, 0.8F, Colors.withAlpha(accent, 0.95F));
            }
         });
         float px = rx + 4.0F;
         int textY = Math.round(ry + 1.75F);
         if (showHeads) {
            SkinTextures skin = entry.getSkinTextures();
            if (skin != null && skin.body() != null) {
               Identifier texture = skin.body().texturePath();
               if (texture != null) {
                  context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, Math.round(px), Math.round(ry + 1.75F), 8.0F, 8.0F, 8, 8, 8, 8, 64, 64, Opacity.apply(rowTextColor));
               }
            }
            px += 12.0F;
         }

         boolean spectator = entry.getGameMode() == net.minecraft.world.GameMode.SPECTATOR;
         context.drawText(font, names.get(i), Math.round(px), textY, spectator ? Math.round(alpha * 0.5F) << 24 | 0xFFFFFF : rowTextColor, false);
         Text score = scores.get(i);
         float rightEdge = rx + slotW - 4.0F;
         if (score != null) {
            context.drawText(font, score, Math.round(rightEdge - pingColW - 8.0F - font.getWidth(score)), textY, rowTextColor, false);
         }
         if (numericPing) {
            int latency = entry.getLatency();
            String label = pingLabel(latency);
            int pingColor = pingColor(latency);
            Opacity.with(panelAnim * rowAnim, () -> {
               float labelW = com.zyrix.kynex.render.Text.width(label, 6.5F);
               float py = ry + 5.75F;
               Draw.rect(context, rightEdge - labelW - 5.0F, py - 1.5F, 3.0F, 3.0F, 1.5F, pingColor);
               KynexHudMath.textLeft(context, label, rightEdge - labelW, py, 6.5F, Colors.withAlpha(pingColor, 0.95F));
            });
         } else {
            pingBars(context, Math.round(rightEdge - 9.0F), Math.round(ry + 3.0F), entry.getLatency(), alpha);
         }
      }

      cursorY = gridY + rows * ROW;
      PlayerListEntry selfEntry = client.player != null && client.getNetworkHandler() != null ? client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) : null;
      float onlineY = cursorY + 1.0F + 5.5F;
      String online = count + (count == 1 ? " player online" : " players online");
      Opacity.with(panelAnim, () -> {
         Draw.rect(context, 10.0F, onlineY - 2.0F, 4.0F, 4.0F, 2.0F, Colors.withAlpha(EMERALD, 0.9F));
         KynexHudMath.textLeft(context, online, 17.0F, onlineY, 6.5F, Colors.withAlpha(Theme.TEXT, 0.78F));
         if (selfEntry != null) {
            String ping = pingLabel(selfEntry.getLatency());
            KynexHudMath.textLeft(context, ping, cardW - 8.0F - 2.0F - com.zyrix.kynex.render.Text.width(ping, 6.5F), onlineY, 6.5F, Colors.withAlpha(pingColor(selfEntry.getLatency()), 0.9F));
         }
      });
      cursorY += midGap;
      if (!footerLines.isEmpty()) {
         divider(context, cardW, cursorY - 1.5F, panelAnim);
         cursorY += 3.5F;
         for (OrderedText line : footerLines) {
            context.drawText(font, line, Math.round((cardW - font.getWidth(line)) / 2.0F), Math.round(cursorY), baseTextColor, false);
            cursorY += 10.0F;
         }
      }

      context.getMatrices().popMatrix();
   }

   private static Map<String, Integer> scoreMap(Scoreboard scoreboard, ScoreboardObjective objective) {
      Map<String, Integer> map = new HashMap<>();
      if (scoreboard == null || objective == null) {
         return map;
      }
      for (ScoreboardEntry entry : scoreboard.getScoreboardEntries(objective)) {
         if (!entry.hidden()) {
            map.put(entry.owner(), entry.value());
         }
      }
      return map;
   }

   private static void divider(DrawContext context, float cardW, float y, float alpha) {
      Opacity.with(alpha, () -> Draw.rect(context, 14.0F, y, cardW - 16.0F - 12.0F, 0.75F, 0.0F, Colors.withAlpha(0xFFFFFFFF, 0.18F)));
   }

   private static List<OrderedText> resolveLines(Text text, TextRenderer font, int maxWidth) {
      if (text == null || !SHOW_HEADER_FOOTER || text.getString().isBlank()) {
         return List.of();
      }
      List<OrderedText> lines = font.wrapLines(text, maxWidth);
      return lines;
   }

   private static void pingBars(DrawContext context, int x, int y, int latency, int alpha) {
      int bars = latency <= 0 ? 0 : (latency < 80 ? 5 : (latency <= 160 ? 4 : 2));
      int color = alpha << 24 | (pingColor(latency) & 0xFFFFFF);
      for (int i = 0; i < 5; i++) {
         float h = 2.0F + i * 1.2F;
         Draw.rect(context, x + i * 2.0F, y + 6.0F - h, 1.4F, h, 0.4F, i < bars ? color : (alpha << 24 | 0x404040));
      }
   }

   private static int columns(int count) {
      return Math.max(1, (count + 20 - 1) / 20);
   }

   private static int rows(int count, int columns) {
      return Math.max(1, (count + columns - 1) / columns);
   }

   private static String pingLabel(int latency) {
      return latency <= 0 ? "--" : Integer.toString(Math.min(latency, 9999));
   }

   private static int pingColor(int latency) {
      if (latency <= 0) {
         return UNKNOWN;
      }
      return latency < 80 ? EMERALD : (latency <= 160 ? AMBER : CRIMSON);
   }

   private static float easeOutCubic(float t) {
      float f = 1.0F - Math.clamp(t, 0.0F, 1.0F);
      return 1.0F - f * f * f;
   }
}
