package com.zyrix.kynex.hud;

import com.zyrix.kynex.render.Draw;
import com.zyrix.kynex.render.ui.RasterStack;
import com.zyrix.kynex.ui.Theme;
import com.zyrix.kynex.ui.UiScale;
import com.zyrix.kynex.util.Colors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.number.StyledNumberFormat;
import net.minecraft.text.Text;

/**
 * Kynex CustomScoreboard port (dev.koifih.client.module.impl.hud.CustomScoreboard,
 * 3.3.6): the glass sidebar card at the right edge. Defaults match Kynex:
 * Hide Numbers = true, Header Divider = true, Text Shadow = true, Scale = 1.0,
 * Corner Radius = 9; pushed below the module list when they overlap.
 */
public final class KynexScoreboard {
   private static final float ROW = 10.0F;
   private static final boolean HIDE_NUMBERS = true;
   private static final boolean HEADER_DIVIDER = true;
   private static final boolean TEXT_SHADOW = true;
   private static final float SCALE_SETTING = 1.0F;
   private static final float CORNER_RADIUS = 9.0F;
   private static final float SIDE_PADDING = 8.0F;
   private static final float MARGIN_RIGHT = 8.0F;
   private static final int TOP_PADDING = 7;
   private static final int BOTTOM_PADDING = 7;

   private KynexScoreboard() {
   }

   public static void render(DrawContext context, MinecraftClient client) {
      if (client.world == null || client.player == null) {
         return;
      }

      Scoreboard scoreboard = client.world.getScoreboard();
      ScoreboardObjective objective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
      if (objective == null) {
         return;
      }

      TextRenderer font = client.textRenderer;
      Text title = objective.getDisplayName();
      List<ScoreboardEntry> entries = new ArrayList<>(scoreboard.getScoreboardEntries(objective));
      entries.removeIf(ScoreboardEntry::hidden);
      entries.sort(Comparator.comparingInt(ScoreboardEntry::value).reversed());
      if (entries.size() > 15) {
         entries = entries.subList(0, 15);
      }

      boolean showScores = !HIDE_NUMBERS;
      int maxWidth = font.getWidth(title);
      List<String> scoreLabels = new ArrayList<>(entries.size());
      for (ScoreboardEntry entry : entries) {
         String score = showScores ? entry.formatted(objective.getNumberFormatOr(StyledNumberFormat.RED)).getString() : "";
         scoreLabels.add(score);
         int scoreW = score.isEmpty() ? 0 : font.getWidth(score);
         maxWidth = Math.max(maxWidth, font.getWidth(entry.name()) + (scoreW > 0 ? 8 + scoreW : 0));
      }

      float uiScale = UiScale.current().factor() * SCALE_SETTING;
      int panelW = maxWidth + (int)(SIDE_PADDING * 2.0F);
      int headerBlock = TOP_PADDING + 9 + 6;
      int panelH = headerBlock + entries.size() * 10 - (entries.isEmpty() ? 6 : 1) + BOTTOM_PADDING;
      float w = (float)panelW * uiScale;
      float h = (float)panelH * uiScale;
      int guiW = client.getWindow().getScaledWidth();
      int guiH = client.getWindow().getScaledHeight();
      float x = (float)guiW - MARGIN_RIGHT * uiScale - w;
      float y = (float)guiH / 2.0F - h / 2.0F;
      // Kynex pushSpan: slide the card below the module list when they overlap.
      float mx = KynexHudRenderer.moduleListX();
      float my = KynexHudRenderer.moduleListY();
      float mw = KynexHudRenderer.moduleListW();
      float mh = KynexHudRenderer.moduleListH();
      if (mw > 0.0F && x < mx + mw && x + w > mx && y < my + mh && y + h > my) {
         y = my + mh + 4.0F;
      }

      y = Math.clamp(y, 2.0F, Math.max(2.0F, (float)guiH - h - 2.0F));

      RasterStack.pushLane(context, x, y, w, h, CORNER_RADIUS * uiScale, 0.82F, 0.25F, false, Theme.ACCENT, false);
      context.getMatrices().pushMatrix();

      try {
         context.getMatrices().translate(x, y);
         context.getMatrices().scale(uiScale, uiScale);
         int titleX = (panelW - font.getWidth(title)) / 2;
         if (TEXT_SHADOW) {
            context.drawTextWithShadow(font, title, titleX, TOP_PADDING, 0xFFFFFFFF);
         } else {
            context.drawText(font, title, titleX, TOP_PADDING, 0xFFFFFFFF, false);
         }

         int lineY = headerBlock;
         if (HEADER_DIVIDER && !entries.isEmpty()) {
            Draw.rect(context, SIDE_PADDING, (float)lineY - 3.5F, (float)(panelW - SIDE_PADDING * 2.0F), 0.5F, 0.0F, Colors.withAlpha(Theme.TEXT, 0.18F));
         }

         for (int i = 0; i < entries.size(); i++) {
            ScoreboardEntry entry = entries.get(i);
            if (TEXT_SHADOW) {
               context.drawTextWithShadow(font, entry.name(), (int)SIDE_PADDING, lineY, 0xFFFFFFFF);
            } else {
               context.drawText(font, entry.name(), (int)SIDE_PADDING, lineY, 0xFFFFFFFF, false);
            }
            String score = scoreLabels.get(i);
            if (showScores && !score.isEmpty()) {
               int scoreX = panelW - (int)SIDE_PADDING - font.getWidth(score);
               if (TEXT_SHADOW) {
                  context.drawTextWithShadow(font, score, scoreX, lineY, 0xFFFFFFFF);
               } else {
                  context.drawText(font, score, scoreX, lineY, 0xFFFFFFFF, false);
               }
            }

            lineY += (int)ROW;
         }
      } finally {
         context.getMatrices().popMatrix();
      }
   }
}
