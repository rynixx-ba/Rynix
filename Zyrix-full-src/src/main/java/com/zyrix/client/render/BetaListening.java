package com.zyrix.client.render;

import com.zyrix.client.ZyrixClient;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ColorSetting;
import com.zyrix.client.config.ConfigListSetting;
import com.zyrix.client.config.ConfigBrowserPanel;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.config.FavoriteModuleStore;
import com.zyrix.client.config.IntegerSetting;
import com.zyrix.client.config.KeybindSetting;
import com.zyrix.client.config.ModulesJsonStorage;
import com.zyrix.client.config.RangeSetting;
import com.zyrix.client.config.RadioSetting;
import com.zyrix.client.config.StringBase;
import com.zyrix.client.gui.ButtonBase;
import com.zyrix.client.gui.DisabledEnabled;
import com.zyrix.client.gui.FlagHandle;
import com.zyrix.client.gui.IntegerFlag;
import com.zyrix.client.gui.MatrixPeekUtilsRender;
import com.zyrix.client.gui.MatrixStackUtilsRelease;
import com.zyrix.client.gui.MaxRenderer;
import com.zyrix.client.gui.MinmaxHandle;
import com.zyrix.client.gui.PressOpen;
import com.zyrix.client.gui.RenderBeta;
import com.zyrix.client.gui.RenderPillUtils;
import com.zyrix.client.gui.RendererPress;
import com.zyrix.client.gui.RotateQuaternionfApi;
import com.zyrix.client.gui.ScissorDisable;
import com.zyrix.client.gui.ScreenSoundsUtils;
import com.zyrix.client.gui.ThemeEngine;
import com.zyrix.client.gui.ThemeWhole;
import com.zyrix.client.gui.TwoDidUtils;
import com.zyrix.client.gui.VertexGuiUtils;
import com.zyrix.client.inventory.ItemList;
import com.zyrix.client.inventory.SearchEdit;
import com.zyrix.client.render.MatrixIdentifierUtils.Spring;
import com.zyrix.client.render.MatrixStackUtilsAmount.Swap;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import com.zyrix.client.utils.RadioCom;
import com.zyrix.client.categories.settings.ClientSounds;
import com.zyrix.client.categories.configs.Configs;
import com.zyrix.client.categories.socials.Friends;
import com.zyrix.client.categories.settings.License;
import com.zyrix.client.categories.settings.Panic;
import com.zyrix.client.categories.settings.SelfDestruct;
import com.zyrix.client.categories.theme.ThemeCustomizer;
import ai.auth.Module;
import com.zyrix.client.utils.AutoYourUtils;
import com.zyrix.client.utils.ConstAmountUtils;
import com.zyrix.client.utils.FriendListBase;
import com.zyrix.client.utils.GlfwListeningApi;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.PageRaltUtils;
import com.zyrix.client.utils.PaletteBase;
import com.zyrix.client.utils.PeekBetaUtils;
import com.zyrix.client.utils.PngIcons;
import com.zyrix.client.utils.QuintBounceType;
import com.zyrix.client.utils.QuintScissor;
import com.zyrix.client.utils.SettingsGearMotion;
import com.zyrix.client.utils.ToggleSanitizedUtils;

public class BetaListening implements GlfwListeningApi {
   private double resetProgress;
   private boolean keybindBindActive;
   private double resetAmount;
   private final QuintScissor fadeAnimation;
   private float clampedMaxProgress;
   private double keybindAmount;
   private long nanoTimeKeybind;
   private String keybindBindText;
   private boolean listeningBindFlag;
   private boolean keybindListeningActive;
   private double keybindBindAmount;
   private static final Identifier blatantCautionIdentifier = Identifier.of("zyrixclient", "textures/gui/icons/info.png");
   private boolean listeningActive;
   private double keybindListeningAmount;
   private int rowHeightPx;
   private boolean betaListeningActive;
   private long nanoTimeNano;
   private static final int UNIT_VALUE = 1;
   private static final Identifier anywayEnableIdentifier = Identifier.of("zyrixclient", "textures/gui/icons/warning.png");
   private float blatantCautionAmount;
   private double betaListeningAmount;
   private int betaListeningValue;
   private boolean listeningPending;
   private double bindPillProgress;
   private static final Identifier betaListeningIdentifier = Identifier.of("zyrixclient", "textures/gui/icons/star.png");
   private double listeningSlideOffset;
   private float cachedMaxWidth;
   private boolean anywayEnableActive = false;
   private boolean blatantCautionFlag;
   private final QuintScissor keybindQuintScissor;
   private String listeningText;
   private String betaListeningText;
   private double listeningAmount;
   private int bindKeybindValue;
   private double maxBetaListeningBound;
   private static final String BETA = "BETA";
   private double listeningFadeProgress;
   private int keybindBindValue;
   private int currentTextColor;
   private final QuintScissor keybindBindQuintScissor;
   private boolean anywayEnableFlag = false;
   private Swap timeMax;
   private boolean anywayActive;
   private static final Identifier LOCK_ICON = Identifier.of("zyrixclient", "textures/gui/icons/lock.png");
   private static final Identifier identifier = Identifier.of("zyrixclient", "textures/gui/icons/bind.png");
   private final Module next;
   private boolean wasHovered;
   private final Spring keybindSpring;
   private String blatantCautionText;
   private int blatantCautionValue;
   private String displayText;
   private long timeMillis;
   private long lastTimeMillis;
   private double listeningFlag;
   private String cachedText;
   private static final Identifier CHECK_ICON = Identifier.of("zyrixclient", "textures/gui/icons/check.png");
   private static final int ROW_HEIGHT = 15;
   private final List<String> betaListeningStringList;
   private int lastCautionLevel;
   private final Map<String, Boolean> betaListeningBooleanMap;
   private double bindAmount;
   private int cautionColor;
   private final Map<String, Double> betaListeningDoubleMap;
   private final QuintScissor scaledWindowQuintScissor;
   private static final String AGREE_MODULE = "I agree to use this module.";
   private int targetTextColor;
   private static int texturesIconsValue = Integer.MIN_VALUE;
   private boolean betaBadgeVisible;
   private ListeningGlfw listeningGlfw;
   private final QuintScissor anywayEnableQuintScissor = new QuintScissor(QuintBounceType.CUBIC_OUT, 160, 0.0);
   private boolean keybindActive;
   private final List<BetaListening.SettingComponent> keybindScissorSettingCompone;
   private int listeningKeybindValue;
   private final Spring anywayEnableSpring = new Spring(0.0);
   private static final int GEAR_SIZE = 12;
   private static final int STAR_SIZE = 10;
   private static final int REORDER_SIZE = 7;
   private boolean dockedSettings;
   private final QuintScissor gearHoverAnimation = new QuintScissor(QuintBounceType.SINE_OUT, 180, 0.0);
   private final QuintScissor gearPressAnimation = new QuintScissor(QuintBounceType.CUBIC_OUT, 220, 0.0);
   private boolean gearHovered;
   private int gearLeft;
   private int gearTop;
   private int favoriteStarLeft = -1000;
   private int favoriteStarTop = -1000;
   private int reorderUpLeft = -1000;
   private int reorderUpTop = -1000;
   private int reorderDownLeft = -1000;
   private int reorderDownTop = -1000;
   private static int texturesIconsValue4TexturesI = Integer.MAX_VALUE;

   private void renderListeningText(DrawContext context, int listeningValue, int amountKeybindListeningAmount, int listeningValue3) {
      if (this.listeningText != null) {
         VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
         int listeningValue4 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
         int abcdefghijklmnopqrstuvwxyzBrown = amountKeybindListeningAmount + 22 - listeningValue4 - 3;
         Color color = new Color(138, 138, 150, 255);
         int listeningValue2 = listeningValue;

         for (int i = 0; i < this.listeningText.length(); i++) {
            String valueOf = String.valueOf(this.listeningText.charAt(i));
            fontRenderer.handle(valueOf, listeningValue2, abcdefghijklmnopqrstuvwxyzBrown, color);
            listeningValue2 += (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(valueOf) + 1;
         }

         int matrixPeekValue = listeningValue2 + 7;
         int f2 = abcdefghijklmnopqrstuvwxyzBrown + listeningValue4 / 2;
         if (matrixPeekValue < listeningValue + listeningValue3) {
            MatrixPeekUtilsRender.renderMatrixPeek(context, matrixPeekValue, f2, listeningValue + listeningValue3 - matrixPeekValue, MatrixPeekUtilsRender.getAmount(), new Color(255, 255, 255, 26).getRGB());
         }
      }
   }

   public Module getNext() {
      return this.next;
   }

   private int getRendererFont() {
      return (int)ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzBrown() + 1;
   }

   private void render(DrawContext context, int betaListeningValue, int pillLimit, int betaListeningLimit) {
      this.renderKeybindAmount(context, betaListeningValue, 36, 8, pillLimit, betaListeningLimit);
   }

   private void update() {
      this.updateTimeFlag();
   }

   private void updateKeybindListening() {
      if (this.betaListeningActive) {
         int keybindListeningTotal = this.getAmount() + 20;
         int keybindListeningValue = this.bindKeybindValue + ConstAmountUtils.getValue();
         int valueForInt = ConstAmountUtils.getValueForInt(this.listeningKeybindValue);

         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            settingComponent.handle(keybindListeningValue, keybindListeningTotal, valueForInt);
            keybindListeningTotal += settingComponent.getBetaText();
         }
      } else if (this.listeningActive) {
         int value3 = this.getValue3();
         int keybindListeningTotal2 = this.getAmountKeybindListeningAmount() + (this.listeningText != null ? 22 : 0) + (this.isFlag7() ? 0 : 18 + (this.isFlag8() ? 20 : 4));

         for (BetaListening.SettingComponent settingComponent2 : this.keybindScissorSettingCompone) {
            settingComponent2.handle(this.bindKeybindValue + value3, keybindListeningTotal2, this.listeningKeybindValue - value3 * 2);
            keybindListeningTotal2 += settingComponent2.getBetaText();
         }
      } else {
         int amountKeybindListeningAmount = this.getAmountKeybindListeningAmount();
         int editClusterValue = amountKeybindListeningAmount + 36 + this.getValueInt();
         int bindKeybindValueOffset = this.bindKeybindValue + 8;
         int width = this.listeningKeybindValue - 16;

         for (BetaListening.SettingComponent settingComponent3 : this.keybindScissorSettingCompone) {
            settingComponent3.handle(bindKeybindValueOffset, editClusterValue, width);
            editClusterValue += settingComponent3.getBetaText();
         }
      }
   }

   private void renderAmountReset(DrawContext context, int resetLimit, int mouseY, int resetValue) {
      double matrixIdentifierFactor = MatrixClearUtils.getAmount();
      int resetRenderer = this.getResetRenderer();
      int rendererFont = this.getRendererFont();
      int keybindListening = this.getKeybindListening();
      boolean resetFlag = resetLimit >= keybindListening && resetLimit <= keybindListening + resetRenderer && mouseY >= resetValue && mouseY <= resetValue + rendererFont;
      this.resetAmount = MatrixIdentifierUtils.getAmount(this.resetAmount, resetFlag ? 1.0 : 0.0, resetFlag ? 16.0 : 12.0, matrixIdentifierFactor);
      this.resetProgress = MatrixIdentifierUtils.getAmount(this.resetProgress, 0.0, 15.0, matrixIdentifierFactor);
      if (this.resetAmount < 5.0E-4) {
         this.resetAmount = 0.0;
      }

      if (this.resetProgress < 5.0E-4) {
         this.resetProgress = 0.0;
      }

      double resetAmount2 = this.resetAmount;
      double betaListeningFactor = this.resetProgress;
      int resetValue4 = this.getValue(-15461350, -14474452, resetAmount2);
      int matrixStackValue = this.getValue(resetValue4, -15395557, betaListeningFactor);
      int round6 = (int)Math.round(36.0 * Math.max(resetAmount2, betaListeningFactor * 0.6));
      int resetValue7 = this.getValue(round6 << 24 | 16777215, CardMatrixUtils.getReleaseRight(0.22), resetAmount2 * 0.5);
      int brownValue = resetValue + (int)Math.round(betaListeningFactor);
      MatrixPeekUtilsRender.render(context, keybindListening, brownValue, resetRenderer, rendererFont, 2, matrixStackValue, resetValue7);
      String resetText = "Reset";
      float resetValue9 = ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzZyrixfont(resetText);
      MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
      matrixStack.push();
      matrixStack.scale(0.95F, 0.95F, 1.0F);
      float resetValue10 = keybindListening + (resetRenderer - resetValue9 * 0.95F) / 2.0F;
      float resetValue11 = brownValue - 2;
      int resetValue12 = this.getValue(-7630437, -920587, resetAmount2);
      ZyrixClient.fontRenderer().handleForStringFloat(resetText, resetValue10 / 0.95F, resetValue11 / 0.95F, new Color(resetValue12, true));
      matrixStack.pop();
      // Quick actions next to Reset in the expanded card's bottom strip: Copy (module
      // JSON to clipboard) and Pin (FavoriteModuleStore toggle).
      this.renderQuickActionPill(context, "Copy", keybindListening + resetRenderer + 4, brownValue, rendererFont, resetAmount2, false);
      this.renderQuickActionPill(context, "Pin", keybindListening + resetRenderer + 4 + this.getQuickActionWidth("Copy") + 4, brownValue, rendererFont, resetAmount2, true);
   }

   private int getQuickActionWidth(String actionText) {
      return (int)(ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzZyrixfont(actionText) * 0.95F) + 10;
   }

   /** Renders the Copy / Pin quick-action pills of the expanded card, mirroring the Reset pill style. */
   private void renderQuickActionPill(DrawContext context, String actionText, int x, int y, int height, double amount, boolean pin) {
      int width = this.getQuickActionWidth(actionText);
      if (pin) {
         this.pinLeft = x;
         this.pinTop = y;
         this.pinWidth = width;
         this.pinHeight = height;
      } else {
         this.copyLeft = x;
         this.copyTop = y;
         this.copyWidth = width;
         this.copyHeight = height;
      }

      if (amount < 0.02) {
         return; // strip still fading in
      } else {
         int fill = this.getValue(-15461350, -14474452, amount);
         int border = this.getValue(this.getValue(-15461350, -14474452, amount), -15395557, this.resetProgress);
         MatrixPeekUtilsRender.render(context, x, y, width, height, 2, fill, border);
         float textWidth = ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzZyrixfont(actionText);
         MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
         matrixStack.push();
         matrixStack.scale(0.95F, 0.95F, 1.0F);
         float textX = x + (width - textWidth * 0.95F) / 2.0F;
         float textY = y - 2;
         int textColor = this.getValue(-7630437, -920587, amount);
         ZyrixClient.fontRenderer().handleForStringFloat(actionText, textX / 0.95F, textY / 0.95F, new Color(textColor, true));
         matrixStack.pop();
      }
   }

   private void renderBindKeybind(DrawContext context, int bindKeybindValue) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      float x = 0.95F;
      MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
      matrixStack.push();
      matrixStack.scale(x, x, 1.0F);
      fontRenderer.handleForStringFloat("Menu Bind", (int)((this.bindKeybindValue + 6) / x), (int)(bindKeybindValue / x), new Color(-7630437));
      matrixStack.pop();
      this.renderListeningRenderer(context, this.bindKeybindValue + this.listeningKeybindValue - 6, bindKeybindValue - 3);
   }

   private int[] getAgreeScaled() {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int agreeScaledFactor = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 3;
      short agreeScaledValue = 272;
      int rendererfontSize = this.getRendererFont(this.formatYouWant(), agreeScaledValue, WRAP_SLOT_CONFIRM_TITLE).size();
      int size2 = this.getRendererFont(this.formatTextNext(), agreeScaledValue, WRAP_SLOT_CONFIRM_BODY).size();
      int max2 = Math.max(15, (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown());
      int agreeScaledValue3 = 41 + rendererfontSize * agreeScaledFactor + 6 + size2 * agreeScaledFactor + 10 + max2 + 12 + 22 + 14;
      Window window = MinecraftClient.getInstance().getWindow();
      int agreeScaledValue4 = (window.getScaledWidth() - 300) / 2;
      int agreeScaledValue5 = (window.getScaledHeight() - agreeScaledValue3) / 2;
      int agreeScaledValue6 = agreeScaledValue5 + 14 + 18 + 9 + rendererfontSize * agreeScaledFactor + 6 + size2 * agreeScaledFactor + 10;
      int agreeScaledValue7 = 22 + (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont("I agree to use this module.");
      int agreeScaledValue8 = agreeScaledValue4 + (300 - agreeScaledValue7) / 2;
      int agreeScaledValue9 = agreeScaledValue5 + agreeScaledValue3 - 14 - 22;
      short agreeScaledValue10 = 132;
      int agreeScaledValue11 = agreeScaledValue4 + 14;
      int agreeScaledValue12 = agreeScaledValue11 + agreeScaledValue10 + 8;
      int[] agreeScaled = this.agreeScaledScratch;
      agreeScaled[0] = agreeScaledValue4;
      agreeScaled[1] = agreeScaledValue5;
      agreeScaled[2] = 300;
      agreeScaled[3] = agreeScaledValue3;
      agreeScaled[4] = agreeScaledValue8;
      agreeScaled[5] = agreeScaledValue6;
      agreeScaled[6] = agreeScaledValue7;
      agreeScaled[7] = max2;
      agreeScaled[8] = agreeScaledValue11;
      agreeScaled[9] = agreeScaledValue9;
      agreeScaled[10] = agreeScaledValue10;
      agreeScaled[11] = 22;
      agreeScaled[12] = agreeScaledValue12;
      agreeScaled[13] = agreeScaledValue9;
      agreeScaled[14] = agreeScaledValue10;
      agreeScaled[15] = 22;
      return agreeScaled;
   }

   public int getListeningKeybindValue() {
      return this.listeningKeybindValue;
   }

   private boolean isFlag() {
      return !this.listeningActive && this.next instanceof RotateQuaternionfApi;
   }

   private boolean canKeybindBind(double keybindBindLimit, double mouseY) {
      if (this.betaListeningActive) {
         return false;
      } else {
         int keybindBindValue = this.getAmountKeybindListeningAmount();
         return keybindBindLimit >= this.bindKeybindValue && keybindBindLimit <= this.bindKeybindValue + this.listeningKeybindValue && mouseY >= keybindBindValue && mouseY <= keybindBindValue + 36;
      }
   }

   public int getBindKeybindValue() {
      return this.bindKeybindValue;
   }

   private int getAmount() {
      return this.getAmountKeybindListeningAmount() + 58 - (int)Math.floor(getAmount(this.listeningSlideOffset));
   }

   private void renderScaledWindow(DrawContext context) {
      double scaledWindowValue = Math.max(0.0, Math.min(1.0, this.scaledWindowQuintScissor.getAmount()));
      if (!(scaledWindowValue <= 0.001)) {
         MinecraftClient instance = MinecraftClient.getInstance();
         int scaledWidth = instance.getWindow().getScaledWidth();
         int scaledHeight = instance.getWindow().getScaledHeight();
         int scaledX = (int)instance.mouse.getScaledX(instance.getWindow());
         int scaledY = (int)instance.mouse.getScaledY(instance.getWindow());
         VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
         MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
         VertexGuiUtils.handle(-scaledWidth, -scaledHeight, scaledWidth * 2, scaledHeight * 2, ((int)(178.0 * scaledWindowValue) & 0xFF) << 24);
         int[] scaledRenderer = this.getScaledRenderer();
         int matrixPeekValue = scaledRenderer[0];
         int matrixStackValue = scaledRenderer[1];
         int scaledWindowValue4 = scaledRenderer[2];
         int materialFactor = scaledRenderer[3];
         byte zyrixLicenseLimit = 10;
         int scaledWindowValue7 = CardMatrixUtils.getReleaseRight(1.0) & 16777215;
         float panelOverlay = ZyrixRoundedUtils.getPanelOverlay((float)scaledWindowValue);

         try {
            MatrixPeekUtilsRender.renderMatrixStack(
               context,
               matrixPeekValue - 2,
               matrixStackValue - 2,
               scaledWindowValue4 + 4,
               materialFactor + 4,
               zyrixLicenseLimit + 1,
               new Color(scaledWindowValue7 >> 16 & 0xFF, scaledWindowValue7 >> 8 & 0xFF, scaledWindowValue7 & 0xFF, 90).getRGB(),
               9.0F,
               0.5F
            );
            MatrixPeekUtilsRender.renderForDrawContextFloat(context, matrixPeekValue, matrixStackValue, scaledWindowValue4, materialFactor, zyrixLicenseLimit, -65990120, scaledWindowValue7 | 1610612736);
            int scaledWindowValue8 = matrixPeekValue + scaledWindowValue4 / 2;
            float roundOffset = matrixStackValue + 14;
            byte peekPositionFactor = 18;
            MatrixPeekUtilsIdentifier.handle(
               scaledWindowValue8 - peekPositionFactor / 2.0F, roundOffset, peekPositionFactor, peekPositionFactor, identifier, new Color(CardMatrixUtils.getReleaseRight(1.0), true), matrixStack
            );
            float scaledWindowTotal = roundOffset + (peekPositionFactor + 9);
            int scaledWindowValue11 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 3;
            int rendererFontValue = scaledWindowValue4 - 28;

            for (String scaledWindowText : this.getRendererFont(this.formatKeybind(), rendererFontValue, WRAP_SLOT_TITLE)) {
               fontRenderer.handleForStringFloat(scaledWindowText, matrixPeekValue + (scaledWindowValue4 - fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(scaledWindowText)) / 2.0F, scaledWindowTotal, new Color(-920587));
               scaledWindowTotal += scaledWindowValue11;
            }

            float f13 = scaledWindowTotal + 6.0F;

            for (String getRendererFontItem : this.getRendererFont(this.formatTextBetaListeningValue(), rendererFontValue, WRAP_SLOT_BODY)) {
               fontRenderer.handleForStringFloat(getRendererFontItem, matrixPeekValue + (scaledWindowValue4 - fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(getRendererFontItem)) / 2.0F, f13, new Color(12765135));
               f13 += scaledWindowValue11;
            }

            this.renderRendererFont(context, scaledRenderer[4], scaledRenderer[5], scaledRenderer[6], scaledRenderer[7], "Rebind", CardMatrixUtils.getReleaseRight(1.0), scaledX, scaledY, true);
            this.renderRendererFont(context, scaledRenderer[8], scaledRenderer[9], scaledRenderer[10], scaledRenderer[11], "Unbind", -6642766, scaledX, scaledY, true);
            this.renderRendererFont(context, scaledRenderer[12], scaledRenderer[13], scaledRenderer[14], scaledRenderer[15], "Use Both", -6642766, scaledX, scaledY, true);
         } finally {
            ZyrixRoundedUtils.handlePanelOverlay(panelOverlay);
         }
      }
   }

   private boolean canKeybindBindForDouble(double keybindBindLimit, double betaListeningLimit) {
      int keybindBindValue = this.getAmount();
      return this.canFlag(betaListeningLimit)
         && keybindBindLimit >= this.bindKeybindValue + ConstAmountUtils.getValue()
         && keybindBindLimit <= this.bindKeybindValue + ConstAmountUtils.getValue(this.listeningKeybindValue)
         && betaListeningLimit >= keybindBindValue
         && betaListeningLimit < keybindBindValue + 20;
   }

   public void handleTimeFlag(long nanoTime, boolean flag) {
      this.nanoTimeNano = nanoTime;
      this.betaBadgeVisible = flag;
   }

   public void handleFlag(double betaListeningValue, double heightAmount, int button) {
      if (this.keybindBindActive) {
         if (this.betaListeningActive && this.keybindListeningActive) {
            this.handleMaxAmountForDouble(heightAmount);
         } else {
            if (!this.dockedSettings && this.next instanceof RotateQuaternionfApi rotateQuaternionfApi) {
               rotateQuaternionfApi.handleQuaternionfRotate(betaListeningValue, heightAmount);
            }

            for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
               settingComponent.handleForDoubleInt(betaListeningValue, heightAmount, button);
            }

            if (!this.isFlagTime()) {
               if (this.listeningActive || this.listeningPending) {
                  ;
               }
            }
         }
      }
   }

   public void handleKeybindListening(int bindKeybindValue, int amount, int listeningKeybindValue, int value) {
      if (bindKeybindValue != this.bindKeybindValue || amount != this.keybindListeningAmount || listeningKeybindValue != this.listeningKeybindValue || value != this.rowHeightPx) {
         this.bindKeybindValue = bindKeybindValue;
         this.keybindListeningAmount = amount;
         this.listeningKeybindValue = listeningKeybindValue;
         this.rowHeightPx = value;
         this.listeningFlag = value;
         this.updateKeybindListening();
      }
   }

   private void updateListeningBind() {
      this.updateTimeFlag();
      this.listeningBindFlag = true;
      this.timeMillis = System.currentTimeMillis();
   }

   private String formatText() {
      return formatGlfw(this.next.getBindKey());
   }

   private void handleAnywayEnable(double anywayEnableLimit, double mouseY) {
      int[] agreeScaled = this.getAgreeScaled();
      if (anywayEnableLimit >= agreeScaled[4] && anywayEnableLimit <= agreeScaled[4] + agreeScaled[6] && mouseY >= agreeScaled[5] && mouseY <= agreeScaled[5] + agreeScaled[7]) {
         this.anywayEnableFlag = !this.anywayEnableFlag;
      } else if (anywayEnableLimit >= agreeScaled[12] && anywayEnableLimit <= agreeScaled[12] + agreeScaled[14] && mouseY >= agreeScaled[13] && mouseY <= agreeScaled[13] + agreeScaled[15]) {
         if (this.anywayEnableFlag) {
            this.updateTimeFlagAnywayEnableActive();
         }
      } else if (anywayEnableLimit >= agreeScaled[8] && anywayEnableLimit <= agreeScaled[8] + agreeScaled[10] && mouseY >= agreeScaled[9] && mouseY <= agreeScaled[9] + agreeScaled[11]) {
         this.updateTimeFlag4();
      } else {
         if (anywayEnableLimit < agreeScaled[0] || anywayEnableLimit > agreeScaled[0] + agreeScaled[2] || mouseY < agreeScaled[1] || mouseY > agreeScaled[1] + agreeScaled[3]) {
            this.updateTimeFlag4();
         }
      }
   }

   public double getKeybindListeningAmount() {
      return this.keybindListeningAmount;
   }

   public boolean isFlagTime() {
      if (!this.keybindBindActive || !this.anywayEnableActive && !(this.anywayEnableQuintScissor.getAmount() > 0.01) && !this.anywayActive && !(this.scaledWindowQuintScissor.getAmount() > 0.01)) {
         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            if (settingComponent.isFlag()) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public void setDockedSettings(boolean dockedSettings) {
      this.dockedSettings = dockedSettings;
   }

   public boolean isDockedSettings() {
      return this.dockedSettings;
   }

   public double getFadeProgress() {
      return this.listeningFadeProgress;
   }

   public boolean isBetaBadgeVisible() {
      return this.betaBadgeVisible;
   }

   private double getAmountNext() {
      return this.next.getSettings().isEmpty() ? 26.0 : ConstAmountUtils.getAmount((double)this.getValue());
   }

   private void renderRendererFont(DrawContext context, int rendererFontValue, int brownValue, int materialFactor, int boxHeight, String rendererFontText, int cardMatrixValue, int rendererFontLimit, int scaledY, boolean rendererFontFlag) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      boolean rendererFontFlag2 = cardMatrixValue == -7465964;
      boolean rendererFontFlag3 = rendererFontFlag && rendererFontLimit >= rendererFontValue && rendererFontLimit <= rendererFontValue + materialFactor && scaledY >= brownValue && scaledY <= brownValue + boxHeight;
      int rendererFontValue6;
      int matrixStackValue;
      int rendererFontValue8;
      if (rendererFontFlag2) {
         if (rendererFontFlag) {
            rendererFontValue6 = rendererFontFlag3 ? -5760486 : -7465964;
            matrixStackValue = CardMatrixUtils.getValue(rendererFontValue6, -1, 0.12);
            rendererFontValue8 = -594708;
         } else {
            rendererFontValue6 = -14411236;
            matrixStackValue = 352321535;
            rendererFontValue8 = -8753552;
         }
      } else {
         // Kynex module-card parity: clean dark-slate fill rgba(22,25,36,0.85)
         // with a subtle 1px border rgba(255,255,255,0.06) - never a theme-red
         // wash. Hover keeps the slate base and just lifts the hairline border.
         matrixStackValue = rendererFontFlag3 ? 0x2EFFFFFF : 0x0FFFFFFF;
         rendererFontValue6 = CardMatrixUtils.getValue(0xD9161924, 0xFF20232F, rendererFontFlag3 ? 0.35F : 0.0F);
         rendererFontValue8 = CardMatrixUtils.getValue(cardMatrixValue, -1, rendererFontFlag3 ? 0.35 : 0.0);
      }

      MatrixPeekUtilsRender.render(context, rendererFontValue, brownValue, materialFactor, boxHeight, 5, rendererFontValue6, matrixStackValue);
      fontRenderer.handleForStringFloat(
         rendererFontText,
         rendererFontValue + (materialFactor - fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(rendererFontText)) / 2.0F,
         fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown(brownValue, boxHeight),
         new Color(rendererFontValue8, true)
      );
   }

   public static void updateTexturesIcons() {
      texturesIconsValue = Integer.MIN_VALUE;
      texturesIconsValue4TexturesI = Integer.MAX_VALUE;
   }

   public void updateNext() {
      if (AutoYourUtils.isContains(this.next) && !AutoYourUtils.isContainsPVP_CRYSTAL_SET(this.next)) {
         this.updateAnywayEnable();
      }
   }

   public int getListeningFlag() {
      if (this.betaListeningActive) {
         return this.rowHeightPx;
      } else if (this.listeningActive) {
         int listeningFlag = this.listeningText != null ? 22 : 0;
         if (!this.isFlag7()) {
            listeningFlag += 18 + (this.isFlag8() ? 20 : 4);
         }

         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            listeningFlag += settingComponent.getBetaText();
         }

         return listeningFlag;
      } else if (this.next.getSettings().isEmpty() || this.dockedSettings) {
         return 36;
      } else {
         int listeningTotal = 0;

         for (BetaListening.SettingComponent settingComponent2 : this.keybindScissorSettingCompone) {
            listeningTotal += settingComponent2.getBetaText();
         }

         return 36 + this.getValueInt() + listeningTotal + 6 + 11 + 6;
      }
   }

   private int getValue() {
      int betaListeningTotal = 0;

      for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
         betaListeningTotal += settingComponent.getBetaText();
      }

      return betaListeningTotal;
   }

   private void handle(int value) {
      if (value >= 0) {
         this.betaListeningStringList.clear();

         for (Module getItem : PngIcons.getInstance().getItems()) {
            if (getItem != this.next && getItem.getBindKey() == value) {
               this.betaListeningStringList.add(getItem.getCategory());
            }

            for (ConfigSetting autoEspBase : getItem.getSettings()) {
               if (autoEspBase instanceof KeybindSetting keybindBase && keybindBase.isGlobalHotkey() && ToggleSanitizedUtils.canFlag(value, keybindBase.getKeyCode())) {
                  this.betaListeningStringList.add(getItem.getCategory() + ": " + keybindBase.getSettingName());
               }
            }
         }

         if (!this.betaListeningStringList.isEmpty()) {
            this.betaListeningValue = value;
            this.updateTimeFlagAnywayActive();
         }
      }
   }

   private boolean canListeningRenderer(double listeningRendererLimit, double mouseY) {
      if (!this.isFlag8()) {
         return false;
      } else {
         int listeningRendererValue = this.getAmountKeybindListeningAmount();
         int listeningRendererValue2 = listeningRendererValue + (this.listeningText != null ? 22 : 0) + 18;
         String listeningRendererText = this.listeningBindFlag ? "Listening..." : this.formatText();
         float listeningRendererValue3 = ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzZyrixfont(listeningRendererText) + 10.0F;
         float listeningRendererValue4 = ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzBrown() + 6.0F;
         float listeningRendererValue5 = this.bindKeybindValue + this.listeningKeybindValue - 6 - listeningRendererValue3;
         float listeningRendererValue6 = listeningRendererValue2 - 3;
         return listeningRendererLimit >= listeningRendererValue5 && listeningRendererLimit <= listeningRendererValue5 + listeningRendererValue3 && mouseY >= listeningRendererValue6 && mouseY <= listeningRendererValue6 + listeningRendererValue4;
      }
   }

   public double getMaxBetaListeningBound() {
      return this.maxBetaListeningBound;
   }

   public void handleKeybindListening(int keybindListeningValue, double keybindListeningValue2, int listeningKeybindValue) {
      this.listeningKeybindValue = listeningKeybindValue;
      this.handleKeybindBind(keybindListeningValue, keybindListeningValue2);
   }

   private int getValueInt() {
      return this.isFlag() ? 126 : 0;
   }

   private String formatTextBetaListeningValue() {
      String formatGlfw2 = formatGlfw(this.betaListeningValue);
      int itemsSize = this.betaListeningStringList.size();
      String betaListeningText;
      if (itemsSize == 1) {
         betaListeningText = "\"" + this.betaListeningStringList.get(0) + "\"";
      } else if (itemsSize == 2) {
         betaListeningText = "\"" + this.betaListeningStringList.get(0) + "\" and \"" + this.betaListeningStringList.get(1) + "\"";
      } else {
         betaListeningText = "\"" + this.betaListeningStringList.get(0) + "\" and " + (itemsSize - 1) + " other modules";
      }

      return formatGlfw2 + " is already bound to " + betaListeningText + ".";
   }

   private boolean isNext() {
      return this.next instanceof Configs || this.next instanceof Friends;
   }

   private int getKeybindListening() {
      return this.bindKeybindValue + this.listeningKeybindValue - (this.betaListeningActive ? 12 : 8) - this.getResetRenderer();
   }

   private void renderKeybindBind(DrawContext context, int keybindBindValue, int betaListeningLimit) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int amountKeybindListeningAmount = this.getAmountKeybindListeningAmount();
      byte keybindBindValue4 = 8;
      this.keybindBindAmount = MatrixIdentifierUtils.getAmount(this.keybindBindAmount, 1.0, 12.0, MatrixClearUtils.getAmount());
      if (this.keybindBindAmount > 0.999) {
         this.keybindBindAmount = 1.0;
      }

      this.currentTextColor = CardMatrixUtils.getValue(this.keybindBindValue, this.targetTextColor, this.keybindBindAmount);
      MatrixStackUtilsAmount.getPopPush(
         this.betaListeningText, this.bindKeybindValue + keybindBindValue4, MatrixStackUtilsAmount.getAmount(amountKeybindListeningAmount + 7, 10.0F, 0.8F), 0.8F, 1.0F, -11117467
      );
      String text = this.next.getCategory();
      float amount = ConstAmountUtils.getValue(this.listeningKeybindValue, this.getFontRenderer());
      if (!text.equals(this.cachedText) || amount != this.cachedMaxWidth) {
         this.cachedText = text;
         this.cachedMaxWidth = amount;
         this.keybindBindText = fontRenderer.formatText(text, amount / 1.22F);
      }

      int matrixStackValue = AutoYourUtils.isContainsForIlIllIiIll(this.next) ? CardMatrixUtils.getReleaseRight() : -920587;
      float priceValue = MatrixStackUtilsAmount.getAmount(amountKeybindListeningAmount + 18, 18.0F, 1.22F);
      MatrixStackUtilsAmount.handlePushScale(this.keybindBindText, this.bindKeybindValue + keybindBindValue4, priceValue, 1.22F, matrixStackValue);
      MatrixStackUtilsAmount.handlePushScale(
         this.keybindBindText, this.bindKeybindValue + keybindBindValue4 + MatrixPeekUtilsRender.getAmount(), priceValue, 1.22F, MatrixStackUtilsAmount.getValue(matrixStackValue, 0.55F)
      );
      // Expanded card: no value badge renders here, so the trailing icon
      // cluster keeps its original place directly after the module name.
      this.renderBlatantCaution(context, this.bindKeybindValue + keybindBindValue4, (int)Math.ceil(MatrixStackUtilsAmount.getAmount(this.keybindBindText, 1.22F)), amountKeybindListeningAmount + 27, keybindBindValue, betaListeningLimit, 0);
      this.renderKeybindAmount(context, amountKeybindListeningAmount + 18, 18, 12, keybindBindValue, betaListeningLimit);
      this.timeMax
         .getAmount(
            this.displayText,
            this.bindKeybindValue + keybindBindValue4,
            MatrixStackUtilsAmount.getAmount(amountKeybindListeningAmount + 37, 10.0F, 0.82F),
            0.82F,
            this.currentTextColor,
            this.bindKeybindValue + this.listeningKeybindValue - keybindBindValue4
         );
      RenderMatrixUtilsRelease.renderForDrawContextInt(context, this.bindKeybindValue + keybindBindValue4, amountKeybindListeningAmount + 54, this.listeningKeybindValue - keybindBindValue4 * 2, 1.0);
      int keybindListeningValue = amountKeybindListeningAmount + 58;
      int keybindBindLimit = ConstAmountUtils.getMaxInt(this.rowHeightPx);
      if (keybindBindLimit > 0) {
         double hashRegistryValue = getAmount(this.listeningSlideOffset);
         int floor9 = (int)Math.floor(hashRegistryValue);
         float deltaVar = (float)(hashRegistryValue - floor9);
         int deltaVar2 = keybindListeningValue - floor9;
         int keybindScissorValue = this.canFlag(betaListeningLimit) ? keybindBindValue : this.bindKeybindValue - 4000;
         int mouseY = (int)Math.floor(betaListeningLimit + deltaVar);
         context.enableScissor(this.bindKeybindValue, keybindListeningValue, this.bindKeybindValue + this.listeningKeybindValue, keybindListeningValue + keybindBindLimit);
         MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
         matrixStack.push();
         matrixStack.translate(0.0F, -deltaVar, 0.0F);
         context.getMatrices().pushMatrix();
         context.getMatrices().translate(0.0F, -deltaVar);

         try {
            this.renderKeybindBind(context, deltaVar2);
            this.renderKeybindScissor(
               context, keybindScissorValue, mouseY, this.bindKeybindValue + ConstAmountUtils.getValue(), deltaVar2 + 20, ConstAmountUtils.getValueForInt(this.listeningKeybindValue)
            );
            if (!this.next.getSettings().isEmpty()) {
               this.renderAmountReset(context, keybindScissorValue, mouseY, deltaVar2 + 20 + this.getValue() + 6);
            }
         } finally {
            context.getMatrices().popMatrix();
            matrixStack.pop();
            context.disableScissor();
         }

         this.handleKeybindListening(keybindListeningValue, keybindBindLimit);
      }

      this.renderKeybindAmount(context, keybindBindValue, betaListeningLimit);
   }

   public void setListeningText(String listeningText) {
      this.listeningText = listeningText;
   }

   private int getAmountKeybindListeningAmount() {
      return (int)Math.floor(this.keybindListeningAmount);
   }

   public boolean isListeningPending() {
      return this.listeningPending;
   }

   private int getFontRenderer() {
      int fontRendererValue = (int)ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzBrown();
      int fontRendererValue2 = Math.max(10, Math.min(14, Math.round(fontRendererValue * 0.85F))) & -2;
      int fontRendererValue3 = Math.max(10, Math.round(fontRendererValue2 * 0.88F)) & -2;
      int fontRendererTotal = AutoYourUtils.isContainsKeyForIlIllIiIll(this.next) ? 7 + getBeta(ZyrixClient.fontManager.getSmallFont()) + 7 : 6;
      if (AutoYourUtils.isContainsForIlIllIiIll(this.next)) {
         fontRendererTotal += fontRendererValue2 + 7;
      }

      int fontRenderer = fontRendererTotal + fontRendererValue2;
      if (AutoYourUtils.canPvpCrystal(this.next)) {
         fontRenderer += 7 + fontRendererValue3;
      }

      if (AutoYourUtils.isContainsKey(this.next)) {
         fontRenderer += 7 + fontRendererValue2;
      }

      return fontRenderer;
   }

   public void handleListeningGlfw(int listeningGlfwValue) {
      if (this.listeningGlfw != null) {
         ListeningGlfw listeningGlfw = this.listeningGlfw;
         this.listeningGlfw = null;
         listeningGlfw.handleForInt(listeningGlfwValue);
      } else {
         boolean listeningGlfwFlag = PageRaltUtils.canFlagForInt(listeningGlfwValue);
         this.next.setBindKey(listeningGlfwFlag ? -1 : listeningGlfwValue);
         this.listeningBindFlag = false;
         this.timeMillis = 0L;
         if (!listeningGlfwFlag) {
            this.handle(this.next.getBindKey());
         }
      }
   }

   public boolean canFlagListening(double listeningValue, double mouseY, int button) {
      if (!this.keybindBindActive) {
         return false;
      } else if (this.anywayEnableActive) {
         this.handleAnywayEnable(listeningValue, mouseY);
         return true;
      } else if (this.anywayActive) {
         this.handle(listeningValue, mouseY);
         return true;
      } else {
         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            if (settingComponent.isFlag()) {
               return settingComponent.canBetaListening(listeningValue, mouseY, button);
            }
         }

         if (this.betaListeningActive) {
            return this.canKeybindBind(listeningValue, mouseY, button);
         } else if (this.listeningActive) {
            if (this.canListeningRenderer(listeningValue, mouseY)) {
               this.listeningBindFlag = true;
               this.timeMillis = System.currentTimeMillis();
               return true;
            } else {
               for (BetaListening.SettingComponent settingComponent2 : this.keybindScissorSettingCompone) {
                  if (settingComponent2.canBetaListening(listeningValue, mouseY, button)) {
                     return true;
                  }
               }

               // Outside click while a color picker / dropdown popup is open:
               // close only that popup and consume the click so it never leaks
               // through to the rest of the ClickGUI.
               return this.closeOpenSettingPopups();
            }
         } else {
            if (this.listeningPending && !this.dockedSettings && this.next instanceof RotateQuaternionfApi rotateQuaternionfApi) {
               int[] keybindListening = this.getKeybindListeningBindKeybindValue();
               if (rotateQuaternionfApi.canQuaternionfRotate(listeningValue, mouseY, keybindListening[0], keybindListening[1], keybindListening[2], keybindListening[3], button)) {
                  return true;
               }
            }

            if (this.isFavoriteStarHit(listeningValue, mouseY, 2)) {
               this.toggleFavoriteWithFeedback();
               return true;
            }

            if (PngIcons.getInstance().getIconsPngType() == IconsPngType.FAVORITES && this.bindPillProgress > 0.35D) {
               if (this.isReorderUpHit(listeningValue, mouseY)) {
                  if (FavoriteModuleStore.moveFavoriteUp(this.next.getCategory())) {
                     ScreenSoundsUtils.playFavoriteFeedback(true);
                  }

                  return true;
               }

               if (this.isReorderDownHit(listeningValue, mouseY)) {
                  if (FavoriteModuleStore.moveFavoriteDown(this.next.getCategory())) {
                     ScreenSoundsUtils.playFavoriteFeedback(true);
                  }

                  return true;
               }
            }

            if (button == 2 && this.canKeybindBind(listeningValue, mouseY)) {
               this.toggleFavoriteWithFeedback();
               return true;
            }

            if (!this.listeningPending && this.canKeybindBind(listeningValue, mouseY)) {
               this.listeningAmount = 1.0;
            }

            if (this.canBindKeybind(listeningValue, mouseY)) {
               this.listeningBindFlag = true;
               this.timeMillis = System.currentTimeMillis();
               return true;
            } else if (this.isCopyActionHit(listeningValue, mouseY)) {
               this.copyConfigToClipboard();
               return true;
            } else if (this.isPinActionHit(listeningValue, mouseY)) {
               this.toggleFavoriteWithFeedback();
               return true;
            } else if (this.canFlag(listeningValue, mouseY)) {
               this.resetProgress = 1.0;
               this.next.syncSettingHandlers();
               return true;
            } else if (this.canKeybindListening(listeningValue, mouseY)) {
               this.updateLockedModule();
               return true;
            } else if (this.canKeybindBind(listeningValue, mouseY)) {
               if (!this.next.getSettings().isEmpty()) {
                  if (this.isSettingsGearHit(listeningValue, mouseY, 3)) {
                     this.gearPressAnimation.handleAmountFlag(1.0);
                     this.gearPressAnimation.handleAmountTime(0.0);
                  }

                  this.listeningPending = !this.listeningPending;
                  if (this.listeningPending) {
                     ClientSounds.updateCardOpen();
                  }
               }

               return true;
            } else {
               if (this.listeningPending && !this.dockedSettings) {
                  for (BetaListening.SettingComponent settingComponent3 : this.keybindScissorSettingCompone) {
                     if (settingComponent3.canBetaListening(listeningValue, mouseY, button)) {
                        return true;
                     }
                  }
               }

               // Outside click while a color picker / dropdown popup is open:
               // close only that popup and consume the click so it never leaks
               // through to the rest of the ClickGUI.
               return this.closeOpenSettingPopups();
            }
         }
      }
   }

   private void renderKeybindAmount(DrawContext context, int keybindLimit, int betaListeningLimit) {
      int keybindValue = this.getAmountKeybindListeningAmount() + 62;
      int constFactor = ConstAmountUtils.getMax(this.rowHeightPx);
      double amountNext = this.getAmountNext();
      double maxInt = ConstAmountUtils.getMaxInt(this.rowHeightPx);
      int materialFactor = ConstAmountUtils.getValue(amountNext, maxInt, constFactor);
      if (materialFactor <= 0) {
         this.keybindAmount = 0.0;
      } else {
         float betaListeningFactor = ConstAmountUtils.getAmount(amountNext, maxInt, this.listeningSlideOffset, keybindValue, constFactor);
         int matrixPeekValue = this.bindKeybindValue + ConstAmountUtils.getValueInt(this.listeningKeybindValue);
         boolean keybindFlag = this.keybindListeningActive || keybindLimit >= matrixPeekValue - 2 && keybindLimit <= matrixPeekValue + 2 + 3 && betaListeningLimit >= betaListeningFactor && betaListeningLimit <= betaListeningFactor + materialFactor;
         long nanoTime = System.nanoTime();
         if (keybindFlag
            || this.canFlag(betaListeningLimit) && keybindLimit >= this.bindKeybindValue && keybindLimit <= this.bindKeybindValue + this.listeningKeybindValue
            || Math.abs(this.listeningSlideOffset - this.maxBetaListeningBound) > 0.5) {
            this.nanoTimeKeybind = nanoTime;
         }

         boolean keybindFlag2 = this.nanoTimeKeybind != 0L && nanoTime - this.nanoTimeKeybind < 900000000L;
         this.keybindAmount = MatrixIdentifierUtils.getAmount(this.keybindAmount, keybindFlag2 ? 1.0 : 0.0, keybindFlag2 ? 18.0 : 5.0, MatrixClearUtils.getAmount());
         if (!(this.keybindAmount < 0.01)) {
            float panelOverlay = ZyrixRoundedUtils.getPanelOverlay((float)this.keybindAmount);

            try {
               MatrixPeekUtilsRender.renderMatrixPeek(
                  context, matrixPeekValue, (float)getAmount(betaListeningFactor), 2.0F, materialFactor, 1.0F, keybindFlag ? CardMatrixUtils.getReleaseRight(0.75) : 872415231
               );
            } finally {
               ZyrixRoundedUtils.handlePanelOverlay(panelOverlay);
            }
         }
      }
   }

   public void updateAmountTime() {
      this.blatantCautionText = null;
      this.handle(MatrixClearUtils.getAmount());
      if (this.betaListeningActive) {
         this.updateAmountMax();
      } else if (this.listeningActive) {
         this.listeningFadeProgress = 1.0;
         this.listeningFlag = this.getListeningFlag();
      } else {
         double betaListeningValue = this.listeningPending ? 1.0 : 0.0;
         if (Math.abs(this.fadeAnimation.getTargetAmount() - betaListeningValue) > 0.01) {
            this.fadeAnimation.handleAmountTime(betaListeningValue);
         }

         this.listeningFadeProgress = this.fadeAnimation.getAmount();
         this.listeningFlag = getAmount(36.0 + (this.getListeningFlag() - 36) * this.listeningFadeProgress);
      }
   }

   private int[] getScaledRenderer() {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int scaledRendererFactor = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 3;
      short scaledRendererValue = 292;
      int rendererfontSize = this.getRendererFont(this.formatKeybind(), scaledRendererValue, WRAP_SLOT_TITLE).size();
      int size2 = this.getRendererFont(this.formatTextBetaListeningValue(), scaledRendererValue, WRAP_SLOT_BODY).size();
      int scaledRendererValue2 = 41 + rendererfontSize * scaledRendererFactor + 6 + size2 * scaledRendererFactor + 14 + 22 + 14;
      Window window = MinecraftClient.getInstance().getWindow();
      int scaledRendererValue3 = (window.getScaledWidth() - 320) / 2;
      int scaledRendererValue4 = (window.getScaledHeight() - scaledRendererValue2) / 2;
      int scaledRendererValue5 = scaledRendererValue4 + scaledRendererValue2 - 14 - 22;
      byte scaledRendererValue6 = 92;
      int scaledRendererValue7 = scaledRendererValue3 + 14;
      int scaledRendererValue8 = scaledRendererValue7 + scaledRendererValue6 + 8;
      int scaledRendererValue9 = scaledRendererValue8 + scaledRendererValue6 + 8;
      int[] scaledRenderer = this.scaledRendererScratch;
      scaledRenderer[0] = scaledRendererValue3;
      scaledRenderer[1] = scaledRendererValue4;
      scaledRenderer[2] = 320;
      scaledRenderer[3] = scaledRendererValue2;
      scaledRenderer[4] = scaledRendererValue7;
      scaledRenderer[5] = scaledRendererValue5;
      scaledRenderer[6] = scaledRendererValue6;
      scaledRenderer[7] = 22;
      scaledRenderer[8] = scaledRendererValue8;
      scaledRenderer[9] = scaledRendererValue5;
      scaledRenderer[10] = scaledRendererValue6;
      scaledRenderer[11] = 22;
      scaledRenderer[12] = scaledRendererValue9;
      scaledRenderer[13] = scaledRendererValue5;
      scaledRenderer[14] = scaledRendererValue6;
      scaledRenderer[15] = 22;
      return scaledRenderer;
   }

   private float getListeningBind() {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      boolean listeningBindFlag = this.isFlagNext() && !this.listeningBindFlag;
      float listeningBindValue = fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 6.0F;
      float round = Math.round(listeningBindValue * 0.4F);
      float listeningBindValue3 = round * 1.0F;
      return listeningBindFlag ? listeningBindValue3 + 14.0F : fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(this.listeningBindFlag ? "Listening..." : this.formatText()) + 10.0F;
   }

   private boolean canFlag(double betaListeningLimit, double mouseY) {
      if (!this.listeningPending || this.next.getSettings().isEmpty() || this.dockedSettings) {
         return false;
      } else if (this.betaListeningActive) {
         int betaListeningValue = this.getAmount() + 20 + this.getValue() + 6;
         int keybindListening = this.getKeybindListening();
         return this.canFlag(mouseY) && betaListeningLimit >= keybindListening && betaListeningLimit <= keybindListening + this.getResetRenderer() && mouseY >= betaListeningValue && mouseY <= betaListeningValue + this.getRendererFont();
      } else {
         int amountKeybindListeningAmount = this.getAmountKeybindListeningAmount();
         int betaListeningTotal = 0;

         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            betaListeningTotal += settingComponent.getBetaText();
         }

         int betaListeningValue3 = amountKeybindListeningAmount + 36 + this.getValueInt() + betaListeningTotal + 6;
         int resetRenderer = this.getResetRenderer();
         int rendererFont = this.getRendererFont();
         int keybindListening2 = this.getKeybindListening();
         return betaListeningLimit >= keybindListening2 && betaListeningLimit <= keybindListening2 + resetRenderer && mouseY >= betaListeningValue3 && mouseY <= betaListeningValue3 + rendererFont;
      }
   }

   public void handleMax(float betaListeningBound) {
      this.clampedMaxProgress = Math.max(0.0F, Math.min(1.0F, betaListeningBound));
   }

   public boolean canAnywayFlag(int anywayValue, int scancode, int modifiers) {
      if (!this.keybindBindActive) {
         return false;
      } else if (this.anywayEnableActive) {
         if (anywayValue != 257 && anywayValue != 335) {
            if (anywayValue == 32) {
               this.anywayEnableFlag = !this.anywayEnableFlag;
            } else if (anywayValue == 256 || anywayValue == 259) {
               this.updateTimeFlag4();
            }
         } else if (this.anywayEnableFlag) {
            this.updateTimeFlagAnywayEnableActive();
         }

         return true;
      } else if (!this.anywayActive) {
         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            if (settingComponent.isFlag()) {
               return settingComponent.canFlag(anywayValue, scancode, modifiers);
            }
         }

         if (this.listeningActive) {
            for (BetaListening.SettingComponent settingComponent2 : this.keybindScissorSettingCompone) {
               if (settingComponent2.canFlag(anywayValue, scancode, modifiers)) {
                  return true;
               }
            }

            return false;
         } else if (!this.listeningPending) {
            return false;
         } else {
            for (BetaListening.SettingComponent settingComponent3 : this.keybindScissorSettingCompone) {
               if (settingComponent3.canFlag(anywayValue, scancode, modifiers)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         if (anywayValue == 257 || anywayValue == 335) {
            this.updateListeningBind();
         } else if (anywayValue == 256 || anywayValue == 259) {
            this.update();
         }

         return true;
      }
   }

   private void render(DrawContext context, Identifier id, int betaListeningValue, int betaListeningValue2, int betaListeningFactor, int betaListeningValue3, float betaListeningLimit, float betaListeningFactor2, float betaListeningFactor3, int betaListeningValue4) {
      if (betaListeningLimit > 0.01F) {
         int iconSize = betaListeningFactor / 2 + 2;
         MatrixPeekUtilsRender.renderMatrixStack(
            context, betaListeningValue - iconSize, betaListeningValue2 - iconSize, iconSize * 2, iconSize * 2, iconSize, new Color((int)(betaListeningLimit * 45.0F) << 24 | betaListeningValue4 & 16777215, true).getRGB()
         );
      }

      float configsLikeValue = betaListeningValue - betaListeningFactor2 * betaListeningFactor;
      float glfwLimit = betaListeningValue2 - betaListeningFactor3 * betaListeningFactor;
      MatrixPeekUtilsIdentifier.handle(Math.round(configsLikeValue), Math.round(glfwLimit), betaListeningFactor, betaListeningFactor, id, new Color(betaListeningValue3, true), MatrixPeekUtilsRender.getMatrixStack());
   }

   private static int getBeta(VertexTextureFont vertexTextureFont) {
      float betaTotal = 0.0F;

      for (int i = 0; i < "BETA".length(); i++) {
         betaTotal += vertexTextureFont.getAbcdefghijklmnopqrstuvwxyzZyrixfont(String.valueOf("BETA".charAt(i)));
      }

      return Math.round(betaTotal) + 1 * ("BETA".length() - 1);
   }

   private void handle(double betaListeningValue) {
      for (Entry entry : this.betaListeningBooleanMap.entrySet()) {
         double orDefault = this.betaListeningDoubleMap.getOrDefault(entry.getKey(), 0.0);
         double thumbAmount = ((boolean) (Boolean) (entry.getValue())) ? 1.0 : 0.0;
         double botCrystalValue = MatrixIdentifierUtils.getAmount(orDefault, thumbAmount, 14.0, betaListeningValue);
         if (Math.abs(botCrystalValue - thumbAmount) < 0.001) {
            botCrystalValue = thumbAmount;
         }

         this.betaListeningDoubleMap.put((String)entry.getKey(), botCrystalValue);
      }
   }

   private void renderAnywayEnable(DrawContext context) {
      double anywayEnableValue = Math.max(0.0, Math.min(1.0, this.anywayEnableQuintScissor.getAmount()));
      if (!(anywayEnableValue <= 0.001)) {
         MinecraftClient instance = MinecraftClient.getInstance();
         int scaledWidth = instance.getWindow().getScaledWidth();
         int scaledHeight = instance.getWindow().getScaledHeight();
         int scaledX = (int)instance.mouse.getScaledX(instance.getWindow());
         int scaledY = (int)instance.mouse.getScaledY(instance.getWindow());
         VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
         MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
         VertexGuiUtils.handle(-scaledWidth, -scaledHeight, scaledWidth * 2, scaledHeight * 2, ((int)(178.0 * anywayEnableValue) & 0xFF) << 24);
         int[] agreeScaled = this.getAgreeScaled();
         int matrixPeekValue = agreeScaled[0];
         int matrixStackValue = agreeScaled[1];
         int anywayEnableValue4 = agreeScaled[2];
         int materialFactor = agreeScaled[3];
         byte zyrixLicenseLimit = 10;
         int anywayEnableValue7 = 10492704;
         float panelOverlay = ZyrixRoundedUtils.getPanelOverlay((float)anywayEnableValue);

         try {
            MatrixPeekUtilsRender.renderMatrixStack(
               context,
               matrixPeekValue - 2,
               matrixStackValue - 2,
               anywayEnableValue4 + 4,
               materialFactor + 4,
               zyrixLicenseLimit + 1,
               new Color(anywayEnableValue7 >> 16 & 0xFF, anywayEnableValue7 >> 8 & 0xFF, anywayEnableValue7 & 0xFF, 120).getRGB(),
               9.0F,
               0.6F
            );
            MatrixPeekUtilsRender.renderForDrawContextFloat(context, matrixPeekValue, matrixStackValue, anywayEnableValue4, materialFactor, zyrixLicenseLimit, -65990120, anywayEnableValue7 | -1342177280);
            int anywayEnableValue8 = matrixPeekValue + anywayEnableValue4 / 2;
            float roundOffset = matrixStackValue + 14;
            byte anywayEnableValue10 = 18;
            MatrixPeekUtilsIdentifier.handle(anywayEnableValue8 - anywayEnableValue10 / 2.0F, roundOffset, anywayEnableValue10, anywayEnableValue10, anywayEnableIdentifier, new Color(-6284512), matrixStack);
            float anywayEnableTotal = roundOffset + (anywayEnableValue10 + 9);
            int anywayEnableValue11 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 3;
            int rendererFontValue = anywayEnableValue4 - 28;

            for (String anywayEnableText : this.getRendererFont(this.formatYouWant(), rendererFontValue, WRAP_SLOT_CONFIRM_TITLE)) {
               fontRenderer.handleForStringFloat(anywayEnableText, matrixPeekValue + (anywayEnableValue4 - fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(anywayEnableText)) / 2.0F, anywayEnableTotal, new Color(-920587));
               anywayEnableTotal += anywayEnableValue11;
            }

            float f13 = anywayEnableTotal + 6.0F;

            for (String getRendererFontItem : this.getRendererFont(this.formatTextNext(), rendererFontValue, WRAP_SLOT_CONFIRM_BODY)) {
               fontRenderer.handleForStringFloat(getRendererFontItem, matrixPeekValue + (anywayEnableValue4 - fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(getRendererFontItem)) / 2.0F, f13, new Color(12765135));
               f13 += anywayEnableValue11;
            }

            double anywayEnableValue13 = MatrixClearUtils.getAmount();
            this.anywayEnableSpring.handleAmount(this.anywayEnableFlag ? 1.0 : 0.0, 190.0, 14.0, anywayEnableValue13);
            if (this.anywayEnableSpring.springPosition < -0.25) {
               this.anywayEnableSpring.springPosition = -0.25;
               this.anywayEnableSpring.anywayEnableCount = 0.0;
            }

            double anywayEnableLimit = Math.max(0.0, Math.min(1.0, this.anywayEnableSpring.springPosition));
            int anywayEnableValue14 = agreeScaled[4];
            int brownValue = agreeScaled[5];
            int boxHeight = agreeScaled[7];
            int anywayEnableValue17 = brownValue + (boxHeight - 15) / 2;
            MatrixPeekUtilsRender.render(
               context,
               anywayEnableValue14,
               anywayEnableValue17,
               15,
               15,
               4,
               CardMatrixUtils.getValue(CardMatrixUtils.getValue7(), CardMatrixUtils.getReleaseRight(1.0), anywayEnableLimit),
               CardMatrixUtils.getValue(352321535, CardMatrixUtils.getReleaseRight(1.0), anywayEnableLimit)
            );
            if (anywayEnableLimit > 0.01) {
               float max18 = (float)Math.max(0.0, this.anywayEnableSpring.springPosition);
               float peekPositionFactor = 12.0F * max18;
               MatrixPeekUtilsIdentifier.handle(
                  anywayEnableValue14 + (15.0F - peekPositionFactor) / 2.0F,
                  anywayEnableValue17 + (15.0F - peekPositionFactor) / 2.0F,
                  peekPositionFactor,
                  peekPositionFactor,
                  CHECK_ICON,
                  new Color(255, 255, 255, (int)(255.0 * anywayEnableLimit)),
                  matrixStack
               );
            }

            fontRenderer.handleForStringFloat(
               "I agree to use this module.",
               anywayEnableValue14 + 15 + 7,
               fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown(brownValue, boxHeight),
               new Color(this.anywayEnableFlag ? -920587 : 12765135)
            );
            this.renderRendererFont(context, agreeScaled[8], agreeScaled[9], agreeScaled[10], agreeScaled[11], "Cancel", -6642766, scaledX, scaledY, true);
            this.renderRendererFont(context, agreeScaled[12], agreeScaled[13], agreeScaled[14], agreeScaled[15], "Enable Anyway", -7465964, scaledX, scaledY, this.anywayEnableFlag);
         } finally {
            ZyrixRoundedUtils.handlePanelOverlay(panelOverlay);
         }
      }
   }

   public void updateLockedModule() {
      if (AutoYourUtils.isContainsKey(this.next)) {
         DisabledEnabled.getInstance().handleDisabledEnabled("Module Locked", AutoYourUtils.getOrDefaultForIlIllIiIll(this.next), false);
      } else if (!this.next.isEnabled() && AutoYourUtils.isContains(this.next) && !AutoYourUtils.isContainsPVP_CRYSTAL_SET(this.next)) {
         this.updateAnywayEnable();
      } else {
         this.next.toggle();
      }
   }

   private void renderListeningRenderer(DrawContext context, float listeningRendererValue, float editValue) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      String listeningRendererText = this.listeningBindFlag ? this.formatTime() : this.formatText();
      boolean listeningRendererFlag = this.isFlagNext() && !this.listeningBindFlag;
      float listeningRendererValue3 = fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 6.0F;
      float round = Math.round(listeningRendererValue3 * 0.4F);
      float peekPositionFactor = round * 1.0F;
      float listeningRendererValue6 = listeningRendererFlag ? peekPositionFactor + 14.0F : fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(this.listeningBindFlag ? "Listening..." : listeningRendererText) + 10.0F;
      float peekBetaValue = listeningRendererValue - listeningRendererValue6;
      if (listeningRendererFlag) {
         PeekBetaUtils.handle(peekBetaValue, editValue, (int)listeningRendererValue6, (int)listeningRendererValue3, 3.0F, new Color(-15461350), MatrixPeekUtilsRender.getMatrixStack());
         this.handleIdentifier(peekBetaValue + (listeningRendererValue6 - peekPositionFactor) / 2.0F, editValue + (listeningRendererValue3 - round) / 2.0F, peekPositionFactor, round, 1.0F);
      } else {
         PeekBetaUtils.handle(peekBetaValue, editValue, (int)listeningRendererValue6, (int)listeningRendererValue3, 3.0F, new Color(-15461350), MatrixPeekUtilsRender.getMatrixStack());
         if (this.listeningBindFlag) {
            this.renderTime(context, peekBetaValue + 5.0F, editValue + (listeningRendererValue3 - ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 1.0F);
         } else {
            int listeningRendererValue8 = this.next.getBindKey() >= 0 ? -920587 : -7630437;
            ZyrixClient.fontRenderer()
               .handleForStringFloat(listeningRendererText, peekBetaValue + 5.0F, editValue + (listeningRendererValue3 - ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 1.0F, new Color(listeningRendererValue8));
         }
      }
   }

   private String formatKeybind() {
      return "Keybind already in use";
   }

   private void renderBlatantCaution(DrawContext context, int blatantCautionValue, int blatantCautionValue2, int blatantCautionValue3, int blatantCautionLimit, int betaListeningLimit, int nameBadgeShift) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int blatantCautionValue4 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
      int max5 = Math.max(10, Math.min(14, Math.round(blatantCautionValue4 * 0.85F)));
      int blatantCautionValue6 = max5 & -2;
      int maxRound = Math.max(10, Math.round(blatantCautionValue6 * 0.88F));
      int betaListeningFactor = maxRound & -2;
      boolean pvpCrystal = AutoYourUtils.canPvpCrystal(this.next);
      boolean contains = AutoYourUtils.isContainsForIlIllIiIll(this.next);
      boolean containsKey = AutoYourUtils.isContainsKey(this.next);
      boolean containsKeyForIlIllIiIll = AutoYourUtils.isContainsKeyForIlIllIiIll(this.next);
      VertexTextureFont vertexTexture = ZyrixClient.fontManager.getSmallFont();
      int round = Math.round(vertexTexture.getAbcdefghijklmnopqrstuvwxyzBrown());
      int beta = getBeta(vertexTexture);
      // nameBadgeShift: the value badge pill rendered directly after the module
      // name pushes the whole trailing icon cluster (BETA tag, star / info /
      // blatant / lock icons) right by its own width, so the badge and the icons
      // never overlap each other.
      int betaTotal = blatantCautionValue + blatantCautionValue2 + 7 + nameBadgeShift;
      int brownValue = blatantCautionValue3 - round / 2;
      int blatantCautionValue11 = containsKeyForIlIllIiIll ? betaTotal + beta + 7 : blatantCautionValue + blatantCautionValue2 + 6 + nameBadgeShift;
      int blatantCautionValue12 = contains ? blatantCautionValue11 + blatantCautionValue6 + 7 : blatantCautionValue11;
      int blatantCautionValue13 = blatantCautionValue12 + blatantCautionValue6 + 7;
      int blatantCautionValue14 = pvpCrystal ? blatantCautionValue13 + betaListeningFactor + 7 : blatantCautionValue13;
      int blatantCautionValue15 = blatantCautionValue12 + blatantCautionValue6 / 2;
      int blatantCautionValue16 = blatantCautionValue13 + blatantCautionValue6 / 2;
      int blatantCautionValue17 = blatantCautionValue14 + blatantCautionValue6 / 2;
      boolean blatantCautionFlag = containsKeyForIlIllIiIll && blatantCautionLimit >= betaTotal - 5 && blatantCautionLimit <= betaTotal + beta + 5 && betaListeningLimit >= brownValue - 5 && betaListeningLimit <= brownValue + round + 5;
      int value = this.canFlag(blatantCautionLimit, betaListeningLimit, blatantCautionValue15, blatantCautionValue3)
         ? 1
         : (pvpCrystal && this.canFlag(blatantCautionLimit, betaListeningLimit, blatantCautionValue16, blatantCautionValue3) ? 2 : (containsKey && this.canFlag(blatantCautionLimit, betaListeningLimit, blatantCautionValue17, blatantCautionValue3) ? 3 : (blatantCautionFlag ? 4 : 0)));
      if (value != this.lastCautionLevel) {
         this.lastCautionLevel = value;
         this.lastTimeMillis = System.currentTimeMillis();
      }

      long blatantCautionValue18 = System.currentTimeMillis() - this.lastTimeMillis;
      float blatantCautionValue19 = value == 0 ? 0.0F : (float)Math.min(1.0, blatantCautionValue18 / 120.0);
      if (contains) {
         this.render(
            context,
            betaListeningIdentifier,
            blatantCautionValue11 + blatantCautionValue6 / 2,
            blatantCautionValue3,
            blatantCautionValue6,
            CardMatrixUtils.getReleaseRight(1.0),
            0.0F,
            0.482F,
            0.482F,
            MatrixEspUtils.releaseRightValue & 16777215
         );
      }

      this.render(context, blatantCautionIdentifier, blatantCautionValue15, blatantCautionValue3, blatantCautionValue6, -1, value == 1 ? blatantCautionValue19 : 0.0F, 0.482F, 0.5F, 16777215);
      if (pvpCrystal) {
         this.render(context, anywayEnableIdentifier, blatantCautionValue16, blatantCautionValue3, betaListeningFactor, -1750963, value == 2 ? blatantCautionValue19 : 0.0F, 0.482F, 0.501F, 15026253);
      }

      if (containsKey) {
         this.render(context, LOCK_ICON, blatantCautionValue17, blatantCautionValue3, blatantCautionValue6, -7630437, value == 3 ? blatantCautionValue19 : 0.0F, 0.5F, 0.5F, 16777215);
      }

      if (containsKeyForIlIllIiIll) {
         this.handleBeta(vertexTexture, betaTotal, vertexTexture.getAbcdefghijklmnopqrstuvwxyzBrown(brownValue, round), value == 4 ? 0.82 + 0.18000000000000005 * blatantCautionValue19 : 0.82);
      }

      if (value != 0) {
         float max = (float)Math.max(0.0, Math.min(1.0, (blatantCautionValue18 - 320L) / 140.0));
         if (max > 0.0F) {
            this.blatantCautionText = switch (value) {
               case 1 -> AutoYourUtils.getOrDefault(this.next).isEmpty() ? "No description available." : AutoYourUtils.getOrDefault(this.next);
               case 2 -> "This module is blatant, use with caution.";
               case 3 -> AutoYourUtils.getOrDefaultForIlIllIiIll(this.next);
               default -> AutoYourUtils.getOrDefaultBOT_PVP_MAP(this.next);
            };
            this.blatantCautionFlag = value == 2;
            this.blatantCautionAmount = max;

            this.cautionColor = switch (value) {
               case 1 -> blatantCautionValue15;
               case 2 -> blatantCautionValue16;
               case 3 -> blatantCautionValue17;
               default -> betaTotal + beta / 2;
            };
            this.blatantCautionValue = blatantCautionValue3 - blatantCautionValue6 / 2;
         }
      }
   }

   public void handleMaxAmount(double betaListeningBound) {
      this.maxBetaListeningBound = Math.max(0.0, betaListeningBound);
      this.listeningSlideOffset = this.maxBetaListeningBound;
      this.keybindListeningActive = false;
   }

   private void update3() {
      this.updateTimeFlag();

      for (Module getItem : PngIcons.getInstance().getItems()) {
         if (getItem != this.next && getItem.getBindKey() == this.betaListeningValue) {
            getItem.setBindKey(-1);
         }
      }
   }

   private void renderKeybindAmount(DrawContext context, int keybindValue, int keybindValue2, int keybindValue3, int pillLimit, int betaListeningLimit) {
      boolean keybindFlag = this.next.isEnabled();
      double keybindValue6 = MatrixClearUtils.getAmount();
      double springValue = keybindFlag ? 1.0 : 0.0;
      this.keybindSpring.handleAmount(springValue, 140.0, 22.0, keybindValue6);
      if (this.keybindSpring.springPosition < -0.15) {
         this.keybindSpring.springPosition = -0.15;
         this.keybindSpring.anywayEnableCount = 0.0;
      }

      if (this.keybindSpring.springPosition > 1.15) {
         this.keybindSpring.springPosition = 1.15;
         this.keybindSpring.anywayEnableCount = 0.0;
      }

      double amountForDouble = getAmountForDouble(Math.max(0.0, Math.min(1.0, this.keybindSpring.springPosition)));
      boolean canFlag2 = RenderPillUtils.canFlag(pillLimit, betaListeningLimit, this.bindKeybindValue + this.listeningKeybindValue, keybindValue, keybindValue2, keybindValue3, 7);
      if (canFlag2 && !this.keybindActive) {
         this.keybindActive = true;
         this.keybindQuintScissor.handleAmountTime(1.0);
      }

      if (!canFlag2 && this.keybindActive) {
         this.keybindActive = false;
         this.keybindQuintScissor.handleAmountTime(0.0);
      }

      double keybindValue9 = this.keybindQuintScissor.getAmount();
      boolean containsKey = AutoYourUtils.isContainsKey(this.next);
      RenderPillUtils.render(context, this.bindKeybindValue + this.listeningKeybindValue, keybindValue, keybindValue2, keybindValue3, amountForDouble, containsKey ? 0.0 : keybindValue9, containsKey ? 0.32 : 1.0);
   }

   public void handleTimeFlag(boolean flag) {
      this.listeningActive = flag;
      if (flag) {
         this.listeningPending = true;
         this.fadeAnimation.handleAmountFlag(1.0);
         this.fadeAnimation.handleAmountTime(1.0);
      }

      this.updateKeybindListening();
   }

   private boolean canKeybindListening(double keybindListeningValue, double mouseY) {
      if (this.betaListeningActive) {
         return RenderPillUtils.canFlag(keybindListeningValue, mouseY, this.bindKeybindValue + this.listeningKeybindValue, this.getAmountKeybindListeningAmount() + 18, 18, 12, 5);
      } else {
         int amountKeybindListeningAmount = this.getAmountKeybindListeningAmount();
         return RenderPillUtils.canFlag(keybindListeningValue, mouseY, this.bindKeybindValue + this.listeningKeybindValue, amountKeybindListeningAmount, 36, 8, 5);
      }
   }

   public void renderBlatantCaution(DrawContext context) {
      if (this.keybindBindActive) {
         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            settingComponent.render(context);
         }

         if (this.blatantCautionText != null) {
            this.renderKeybindBind(context, this.blatantCautionText, this.cautionColor, this.blatantCautionValue);
         }

         if (this.anywayEnableActive || this.anywayEnableQuintScissor.getAmount() > 0.001) {
            this.renderAnywayEnable(context);
         }

         if (this.anywayActive || this.scaledWindowQuintScissor.getAmount() > 0.001) {
            this.renderScaledWindow(context);
         }
      }
   }

   private int getValue3() {
      return this.isNext() ? 0 : 6;
   }

   private void renderKeybindBind(DrawContext context, String keybindBindText, int keybindBindValue, int keybindBindValue2) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int keybindBindValue3 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
      short rendererFontValue = 168;
      byte keybindBindValue5 = 8;
      byte keybindBindValue6 = 6;
      byte keybindBindValue7 = 3;
      byte zyrixLicenseLimit = 8;
      boolean blatantCautionFlag = this.blatantCautionFlag;
      int keybindBindBound = blatantCautionFlag ? 11 : 0;
      int keybindBindValue9 = blatantCautionFlag ? 7 : 0;
      var rendererFont = this.getRendererFont(keybindBindText, rendererFontValue, WRAP_SLOT_GROUP_LABEL);
      int keybindBindFactor = keybindBindValue3 + keybindBindValue7;
      int aggroPreemptBound = 0;

      for (String rendererFontItem : rendererFont) {
         aggroPreemptBound = Math.max(aggroPreemptBound, (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(rendererFontItem));
      }

      int rocketsBuyBound = rendererFont.size() * keybindBindFactor - keybindBindValue7;
      int materialFactor = keybindBindBound + keybindBindValue9 + aggroPreemptBound + keybindBindValue5 * 2;
      int keybindBindValue11 = Math.max(keybindBindBound, rocketsBuyBound) + keybindBindValue6 * 2;
      int matrixPeekValue = keybindBindValue - materialFactor / 2;
      if (matrixPeekValue < this.bindKeybindValue + 3) {
         matrixPeekValue = this.bindKeybindValue + 3;
      }

      if (matrixPeekValue + materialFactor > this.bindKeybindValue + this.listeningKeybindValue - 3) {
         matrixPeekValue = this.bindKeybindValue + this.listeningKeybindValue - 3 - materialFactor;
      }

      int matrixStackValue = keybindBindValue2 - keybindBindValue11 - 7;
      if (matrixStackValue < 3) {
         matrixStackValue = keybindBindValue2 + 20 + 7;
      }

      float max2 = Math.max(0.0F, Math.min(1.0F, this.blatantCautionAmount));
      MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
      int keybindBindValue14 = blatantCautionFlag ? -6284512 : -1;
      int keybindBindValue15 = blatantCautionFlag ? 10492704 : 0;
      MatrixPeekUtilsRender.renderMatrixStack(
         context,
         matrixPeekValue - 2,
         matrixStackValue,
         materialFactor + 4,
         keybindBindValue11 + 3,
         zyrixLicenseLimit + 1,
         new Color(keybindBindValue15 >> 16 & 0xFF, keybindBindValue15 >> 8 & 0xFF, keybindBindValue15 & 0xFF, (int)((blatantCautionFlag ? 95 : 140) * max2)).getRGB(),
         blatantCautionFlag ? 7.5F : 6.0F,
         (blatantCautionFlag ? 0.6F : 0.5F) * max2
      );
      MatrixPeekUtilsRender.renderForDrawContextFloat(
         context,
         matrixPeekValue,
         matrixStackValue,
         materialFactor,
         keybindBindValue11,
         zyrixLicenseLimit,
         new Color(17, 18, 24, (int)(252.0F * max2)).getRGB(),
         new Color(keybindBindValue14 >> 16 & 0xFF, keybindBindValue14 >> 8 & 0xFF, keybindBindValue14 & 0xFF, (int)((blatantCautionFlag ? 175 : 22) * max2)).getRGB()
      );
      int keybindBindValue16 = matrixPeekValue + keybindBindValue5;
      if (blatantCautionFlag) {
         int roundOffset = matrixStackValue + (keybindBindValue11 - keybindBindBound) / 2;
         MatrixPeekUtilsIdentifier.handle(matrixPeekValue + keybindBindValue5, roundOffset, keybindBindBound, keybindBindBound, anywayEnableIdentifier, new Color(10492704 | (int)(255.0F * max2) << 24, true), matrixStack);
         keybindBindValue16 = matrixPeekValue + keybindBindValue5 + keybindBindBound + keybindBindValue9;
      }

      int keybindBindValue18 = blatantCautionFlag ? -6284512 : -920587;
      Color color = new Color(keybindBindValue18 >> 16 & 0xFF, keybindBindValue18 >> 8 & 0xFF, keybindBindValue18 & 0xFF, (int)(255.0F * max2));
      int keybindBindTotal = matrixStackValue + (keybindBindValue11 - rocketsBuyBound) / 2 - 2;

      for (String zyrixfontText : rendererFont) {
         int keybindBindValue19 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(zyrixfontText);
         float vertexTextureValue = blatantCautionFlag ? keybindBindValue16 + (aggroPreemptBound - keybindBindValue19) / 2.0F : matrixPeekValue + (materialFactor - keybindBindValue19) / 2.0F;
         fontRenderer.handleForStringFloat(zyrixfontText, vertexTextureValue, keybindBindTotal, color);
         keybindBindTotal += keybindBindFactor;
      }
   }

   public static void handleTexturesIcons(int texturesIconsValue3, int texturesIconsValue4) {
      texturesIconsValue = texturesIconsValue3;
      texturesIconsValue4TexturesI = texturesIconsValue4;
   }

   private boolean isFlagNext() {
      return this.next.getBindKey() < 0;
   }

   private void handleIdentifier(float identifierValue, float roundOffset, float peekPositionFactor, float round, float colorFactor) {
      if (!(peekPositionFactor <= 0.5F) && !(round <= 0.5F) && !(colorFactor <= 0.004F)) {
         MatrixPeekUtilsIdentifier.handle(identifierValue, roundOffset, peekPositionFactor, round, identifier, getColor(-7630437, colorFactor), MatrixPeekUtilsRender.getMatrixStack());
      }
   }

   private static Color getColor(int colorValue, float colorFactor) {
      int colorFactor2 = colorValue >>> 24 & 0xFF;
      if (colorFactor2 == 0) {
         colorFactor2 = 255;
      }

      return new Color(colorValue >> 16 & 0xFF, colorValue >> 8 & 0xFF, colorValue & 0xFF, Math.max(0, Math.min(255, Math.round(colorFactor2 * colorFactor))));
   }

   private int getValue(int betaListeningValue, int betaListeningValue2, double betaListeningFactor) {
      betaListeningFactor = Math.max(0.0, Math.min(1.0, betaListeningFactor));
      int betaListeningValue3 = betaListeningValue >> 24 & 0xFF;
      int betaListeningValue4 = betaListeningValue >> 16 & 0xFF;
      int betaListeningValue5 = betaListeningValue >> 8 & 0xFF;
      int betaListeningValue6 = betaListeningValue & 0xFF;
      int betaListeningValue7 = betaListeningValue2 >> 24 & 0xFF;
      int betaListeningValue8 = betaListeningValue2 >> 16 & 0xFF;
      int betaListeningValue9 = betaListeningValue2 >> 8 & 0xFF;
      int betaListeningValue10 = betaListeningValue2 & 0xFF;
      return (int)(betaListeningValue3 + (betaListeningValue7 - betaListeningValue3) * betaListeningFactor) << 24
         | (int)(betaListeningValue4 + (betaListeningValue8 - betaListeningValue4) * betaListeningFactor) << 16
         | (int)(betaListeningValue5 + (betaListeningValue9 - betaListeningValue5) * betaListeningFactor) << 8
         | (int)(betaListeningValue6 + (betaListeningValue10 - betaListeningValue6) * betaListeningFactor);
   }

   public int getValue4() {
      return this.getAmountKeybindListeningAmount();
   }

   private int getResetRenderer() {
      return (int)(ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzZyrixfont("Reset") * 0.95F) + 10;
   }


   private static String formatBadgeNumber(double value) {
      double rounded = Math.round(value * 10.0) / 10.0;
      return rounded == Math.rint(rounded) ? Integer.toString((int)rounded) : String.valueOf(rounded);
   }

   // Value badge cache: the text is only rebuilt when the underlying setting changes.
   private static final Color VALUE_BADGE_TEXT_COLOR = new Color(-7630437, true);
   private String cardValueBadgeEnumKey;
   private String cardValueBadgeText;
   /** Horizontal space the value badge occupies right after the module name (pill
    * width + gap). The trailing info / blatant / lock icons shift right by it so
    * they never overlap the badge. 0 = no badge rendered this frame. */
   private float cardValueBadgeShift;

   private String getCardValueBadgeText() {
      if (this.dockedSettings) {
         return null;
      } else {
         for (ConfigSetting setting : this.next.getSettings()) {
            if (setting instanceof EnumSetting enumSetting) {
               // Enum options come from a fixed list, so the String identity is a
               // free change check - no text is rebuilt while the option is the same.
               String option = enumSetting.getCurrentOption();
               if (option != this.cardValueBadgeEnumKey) {
                  this.cardValueBadgeEnumKey = option;
                  // Only a readable, non-blank option is a valid badge value.
                  this.cardValueBadgeText = option != null && !option.trim().isEmpty() ? option : null;
               }

               return this.cardValueBadgeText;
            }

            if (setting instanceof RangeSetting rangeSetting) {
               return formatBadgeNumber(rangeSetting.getMin()) + "-" + formatBadgeNumber(rangeSetting.getMax());
            }

            if (setting instanceof DoubleSetting doubleSetting) {
               return formatBadgeNumber(doubleSetting.getValue());
            }

            if (setting instanceof IntegerSetting integerSetting) {
               return Integer.toString(integerSetting.getValue());
            }
         }

         return null;
      }
   }

   /**
    * Exact width of the trailing icon cluster that renders right after the module
    * name (BETA tag, star / info / blatant / lock icons), mirroring the geometry of
    * renderBlatantCaution(). renderValueBadge() reserves this space so the badge
    * pill and the shifted icon cluster never collide with the right-side
    * gear / star / reorder icons of the card.
    */
   private int getTrailingIconClusterWidth() {
      boolean pvpCrystal = AutoYourUtils.canPvpCrystal(this.next);
      boolean contains = AutoYourUtils.isContainsForIlIllIiIll(this.next);
      boolean containsKey = AutoYourUtils.isContainsKey(this.next);
      boolean containsKeyForIlIllIiIll = AutoYourUtils.isContainsKeyForIlIllIiIll(this.next);
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int fontHeight = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
      int iconSize = Math.max(10, Math.min(14, Math.round(fontHeight * 0.85F))) & -2;
      int smallIconSize = Math.max(10, Math.round(iconSize * 0.88F)) & -2;
      int width = containsKeyForIlIllIiIll ? 7 + getBeta(ZyrixClient.fontManager.getSmallFont()) + 7 : 6;
      if (contains) {
         width += iconSize + 7;
      }

      // The info icon renders for every module.
      width += iconSize;
      if (pvpCrystal) {
         width += 7 + smallIconSize;
      }

      if (containsKey) {
         width += 7 + iconSize;
      }

      return width;
   }

   /** Compact value badge rendered next to the module name ("Xbowcart [Silent]"). */
   private void renderValueBadge(DrawContext context, int cardTop) {
      // No valid EnumSetting / RangeSetting / DoubleSetting / IntegerSetting value
      // -> NO badge at all, so empty red pills can never appear next to a name.
      String badgeText = this.getCardValueBadgeText();
      if (badgeText == null || badgeText.trim().isEmpty()) {
         this.cardValueBadgeShift = 0.0F;
         return;
      }

      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      // Mobile launchers (Pojav / Zalith / GL4ES) may not be able to rasterize the
      // AWT glyph atlas: there the custom font draws nothing, so the badge text
      // falls back to the vanilla font and stays readable inside its pill.
      boolean vanillaFont = fontRenderer.isAwtAtlasFailed();
      float nameWidth = fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(this.next.getCategory());
      float badgeX = this.bindKeybindValue + 8.0F + nameWidth + 6.0F;
      // Width measured from the live text so the pill never clips its own text.
      float fontHeight = vanillaFont ? MinecraftClient.getInstance().textRenderer.fontHeight : fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
      float badgeHeight = fontHeight + 4.0F;
      float badgeWidth = (float)Math.ceil(vanillaFont ? MinecraftClient.getInstance().textRenderer.getWidth(badgeText) : fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(badgeText)) + 10.0F;
      // Keep clear of the gear / star / reorder icons on the right side of the
      // card, counting in the trailing icon cluster that shifts right after the
      // badge (info + blatant / lock icons).
      if (badgeX + badgeWidth + (float)this.getTrailingIconClusterWidth() > this.bindKeybindValue + this.listeningKeybindValue - 34.0F - 30.0F) {
         this.cardValueBadgeShift = 0.0F;
         return;
      }

      // Never let the content scissor clip the badge: only draw while the whole
      // pill sits inside the visible card viewport. handleTexturesIcons() bounds
      // carry a 16px render bleed plus the edge fade, so tighten by it.
      float badgeY = cardTop + 2.0F;
      if (badgeY < texturesIconsValue + 17.0F || badgeY + badgeHeight > texturesIconsValue4TexturesI - 20.0F) {
         this.cardValueBadgeShift = 0.0F;
         return;
      }

      // Rounded corner radius clamped to half the pill height.
      float radius = Math.min(4.0F, badgeHeight / 2.0F);
      int accent = ThemeEngine.getPrimaryAccent();
      int fill = CardMatrixUtils.getValue(-15921132, accent, 0.14F);
      int border = CardMatrixUtils.getValue(-14474452, accent, 0.22F);
      MatrixPeekUtilsRender.render(context, (int)badgeX, (int)badgeY, (int)badgeWidth, (int)badgeHeight, radius, fill, border);
      // Text aligned with the module name text next to it (both use the same
      // font and the same quad top, so name and value read on one line).
      float textY = badgeY + (badgeHeight - fontHeight) / 2.0F;
      if (vanillaFont) {
         context.drawText(
            MinecraftClient.getInstance().textRenderer,
            badgeText,
            (int)(badgeX + 5.0F),
            (int)textY,
            VALUE_BADGE_TEXT_COLOR.getRGB(),
            false
         );
      } else {
         fontRenderer.handleForStringFloat(badgeText, badgeX + 5.0F, textY, VALUE_BADGE_TEXT_COLOR);
      }

      // The trailing info / blatant / lock icons continue AFTER the badge pill.
      this.cardValueBadgeShift = badgeWidth + 4.0F;
   }

   // Quick actions in the expanded card's bottom strip: Reset | Copy | Pin.
   // Copy sends the module's JSON config to the clipboard, Pin toggles the
   // FavoriteModuleStore entry; both reuse the existing Reset strip geometry.
   private int copyLeft = -1;
   private int copyTop;
   private int copyWidth;
   private int copyHeight;
   private int pinLeft = -1;
   private int pinTop;
   private int pinWidth;
   private int pinHeight;

   private boolean isQuickActionStripVisible() {
      // The strip only renders while the card is expanded (same guard as the Reset pill).
      return this.listeningPending && !this.next.getSettings().isEmpty() && !this.dockedSettings;
   }

   private boolean isCopyActionHit(double x, double y) {
      return this.isQuickActionStripVisible()
         && this.copyLeft >= 0
         && x >= this.copyLeft
         && x <= this.copyLeft + this.copyWidth
         && y >= this.copyTop
         && y <= this.copyTop + this.copyHeight;
   }

   private boolean isPinActionHit(double x, double y) {
      return this.isQuickActionStripVisible()
         && this.pinLeft >= 0
         && x >= this.pinLeft
         && x <= this.pinLeft + this.pinWidth
         && y >= this.pinTop
         && y <= this.pinTop + this.pinHeight;
   }

   /** Copies this module's config (name, enabled, bind, settings) as compact JSON to the clipboard. */
   private void copyConfigToClipboard() {
      try {
         MinecraftClient.getInstance().keyboard.setClipboard(ModulesJsonStorage.exportModuleJson(this.next));
         DisabledEnabled.getInstance().handleDisabledEnabled("Module", this.next.getCategory() + " config copied to clipboard", true);
      } catch (Exception ignored) {
      }

   }

   public boolean isListeningGlfw() {
      return this.listeningBindFlag || this.listeningGlfw != null;
   }

   private void renderListeningRenderer(DrawContext context, float listeningRendererValue, float f13, float listeningRendererFactor) {
      long listeningRendererValue3 = System.currentTimeMillis() - this.timeMillis;
      double listeningRendererFactor2 = (0.7 + 0.3 * Math.sin(listeningRendererValue3 / 300.0)) * listeningRendererFactor;
      ZyrixClient.fontRenderer().handleForStringFloat("Listening", listeningRendererValue, f13, this.getReleaseRight((int)(255.0 * listeningRendererFactor2)));
      float listeningRendererTotal = listeningRendererValue + ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzZyrixfont("Listening");

      for (int i = 0; i < 3; i++) {
         double max4 = Math.max(0.0, Math.min(1.0, 0.5 + 0.5 * Math.sin((listeningRendererValue3 - i * 200) / 500.0 * Math.PI * 2.0)));
         ZyrixClient.fontRenderer().handleForStringFloat(".", listeningRendererTotal, f13, this.getReleaseRight((int)(255.0 * max4 * listeningRendererFactor2)));
         listeningRendererTotal += ZyrixClient.fontRenderer().getAbcdefghijklmnopqrstuvwxyzZyrixfont(".");
      }
   }

   public boolean canKeybindBind(double keybindBindLimit, double heightAmount, double keybindBindValue) {
      if (!this.keybindBindActive) {
         return false;
      } else {
         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            if (settingComponent.canFlag(keybindBindLimit, heightAmount, keybindBindValue)) {
               return true;
            }
         }

         if (this.betaListeningActive
            && keybindBindLimit >= this.bindKeybindValue
            && keybindBindLimit <= this.bindKeybindValue + this.listeningKeybindValue
            && heightAmount >= this.getAmountKeybindListeningAmount()
            && heightAmount <= this.getAmountKeybindListeningAmount() + this.rowHeightPx) {
            this.maxBetaListeningBound = ConstAmountUtils.getAmountForDouble(this.maxBetaListeningBound - keybindBindValue * 28.0, this.getAmountNext(), ConstAmountUtils.getMaxInt(this.rowHeightPx));
            this.nanoTimeKeybind = System.nanoTime();
            return true;
         } else {
            return false;
         }
      }
   }

   public void handleFlagTime(boolean flag) {
      if (this.listeningActive) {
         this.listeningPending = true;
         this.fadeAnimation.handleAmountFlag(1.0);
         this.fadeAnimation.handleAmountTime(1.0);
      } else {
         this.listeningPending = flag;
      }
   }

   public void updateAmountFlag() {
      if (!this.listeningActive) {
         this.listeningPending = false;
         this.fadeAnimation.handleAmountFlag(0.0);
         this.listeningFadeProgress = 0.0;
         this.listeningFlag = 36.0;
      }
   }

   private void renderTime(DrawContext context, float betaListeningValue, float f13) {
      if (this.timeMillis == 0L) {
         this.timeMillis = System.currentTimeMillis();
      }

      this.renderListeningRenderer(context, betaListeningValue, f13, 1.0F);
   }

   public int getAmountFlag() {
      return this.listeningActive ? this.getListeningFlag() : (int)Math.ceil(this.listeningFlag);
   }

   private BetaListening.SettingComponent getClassForConfigSettingInt(ConfigSetting autoEspBase, int classValue, int classValue2, int classValue3, int classValue4) {
      if (autoEspBase instanceof BooleanSetting booleanBase) {
         return new BetaListening.SettingComponent(new RenderBeta(booleanBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof ButtonBase buttonBase) {
         return new BetaListening.SettingComponent(new RendererPress(buttonBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof IntegerSetting integerHelper) {
         return new BetaListening.SettingComponent(new IntegerFlag(integerHelper, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof DoubleSetting doubleHelper) {
         return new BetaListening.SettingComponent(new FlagHandle(doubleHelper, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof RangeSetting minmax2) {
         return new BetaListening.SettingComponent(new MinmaxHandle(minmax2, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof EnumSetting enumHelper) {
         return new BetaListening.SettingComponent(new ScissorDisable(enumHelper, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof StringBase stringBase) {
         return new BetaListening.SettingComponent(new MaxRenderer(stringBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof ColorSetting colorBase) {
         return new BetaListening.SettingComponent(new ScissorMax(colorBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof ItemList itemList) {
         return new BetaListening.SettingComponent(new SearchEdit(itemList, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof FriendListBase friendListBase) {
         return new BetaListening.SettingComponent(new PlayersClear(friendListBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof ConfigListSetting configListBase) {
         return new BetaListening.SettingComponent(new ConfigBrowserPanel(configListBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof RadioSetting radioBase) {
         return new BetaListening.SettingComponent(new RadioCom(radioBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else if (autoEspBase instanceof PaletteBase paletteBase) {
         return new BetaListening.SettingComponent(new ThemeWhole(paletteBase, classValue, classValue2, classValue3, classValue4), classValue4);
      } else {
         return autoEspBase instanceof KeybindSetting keybindBase ? new BetaListening.SettingComponent(new ListeningGlfw(keybindBase, classValue, classValue2, classValue3, classValue4, this), classValue4) : null;
      }
   }

   public boolean isKeybindBindActive() {
      return this.keybindBindActive;
   }

   private void handle(double betaListeningLimit, double mouseY) {
      int[] scaledRenderer = this.getScaledRenderer();
      if (betaListeningLimit >= scaledRenderer[4] && betaListeningLimit <= scaledRenderer[4] + scaledRenderer[6] && mouseY >= scaledRenderer[5] && mouseY <= scaledRenderer[5] + scaledRenderer[7]) {
         this.updateListeningBind();
      } else if (betaListeningLimit >= scaledRenderer[8] && betaListeningLimit <= scaledRenderer[8] + scaledRenderer[10] && mouseY >= scaledRenderer[9] && mouseY <= scaledRenderer[9] + scaledRenderer[11]) {
         this.update3();
      } else if (betaListeningLimit >= scaledRenderer[12] && betaListeningLimit <= scaledRenderer[12] + scaledRenderer[14] && mouseY >= scaledRenderer[13] && mouseY <= scaledRenderer[13] + scaledRenderer[15]) {
         this.update();
      } else {
         if (betaListeningLimit < scaledRenderer[0] || betaListeningLimit > scaledRenderer[0] + scaledRenderer[2] || mouseY < scaledRenderer[1] || mouseY > scaledRenderer[1] + scaledRenderer[3]) {
            this.update();
         }
      }
   }

   private void renderBindListening(DrawContext context, int bindListeningValue) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int bindKeybindValueOffset = this.bindKeybindValue + 8;
      int round = Math.round(bindListeningValue + fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 1.0F);
      String bindListeningText = "KeyBind: ";
      float bindListeningValue3 = fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(bindListeningText);
      boolean bindListeningFlag = this.isFlagNext();
      this.bindAmount = MatrixIdentifierUtils.getAmount(this.bindAmount, this.listeningBindFlag ? 1.0 : 0.0, 17.0, MatrixClearUtils.getAmount());
      if (this.bindAmount < 5.0E-4) {
         this.bindAmount = 0.0;
      }

      if (this.bindAmount > 0.9995) {
         this.bindAmount = 1.0;
      }

      float bindListeningLimit = (float)getAmountForDouble(this.bindAmount);
      float bindListeningValue4 = fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 1.0F;
      float bindListeningFactor = Math.round(bindListeningValue4 * 0.5F);
      float bindListeningFactor2 = bindListeningFactor * 1.0F;
      float bindListeningValue5 = bindListeningFlag ? bindListeningFactor2 + 8.0F : fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(this.formatText()) + 1.0F;
      float bindListeningValue6 = fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont("Listening...") + 1.0F;
      float bindListeningValue7 = bindListeningValue5 + (bindListeningValue6 - bindListeningValue5) * bindListeningLimit;
      int matrixPeekValue = Math.round(bindKeybindValueOffset + bindListeningValue3);
      int configsLikeValue = round + 3;
      MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
      float materialFactor = !(bindListeningLimit <= 0.001F) && !(bindListeningLimit >= 0.999F) ? bindListeningValue7 : (int)bindListeningValue7;
      MatrixPeekUtilsRender.renderMatrixPeek(context, matrixPeekValue, configsLikeValue, materialFactor, (int)bindListeningValue4, 3.0F, -15461350);
      fontRenderer.handleForStringFloat(bindListeningText, bindKeybindValueOffset, round, new Color(-7630437));
      if (bindListeningLimit > 0.004F) {
         this.renderListeningRenderer(context, bindKeybindValueOffset + bindListeningValue3, round, bindListeningLimit);
      }

      if (!bindListeningFlag && bindListeningLimit < 0.996F) {
         fontRenderer.handleForStringFloat(this.formatText(), bindKeybindValueOffset + bindListeningValue3, round, getColor(-920587, 1.0F - bindListeningLimit));
      }

      if (bindListeningFlag && bindListeningLimit < 0.996F) {
         float bindListeningFactor3 = 1.0F - 0.45F * bindListeningLimit;
         float peekPositionFactor = bindListeningFactor2 * bindListeningFactor3;
         float bindListeningValue12 = bindListeningFactor * bindListeningFactor3;
         this.handleIdentifier(matrixPeekValue + (bindListeningValue5 - peekPositionFactor) / 2.0F, configsLikeValue + ((int)bindListeningValue4 - bindListeningValue12) / 2.0F, peekPositionFactor, bindListeningValue12, 1.0F - bindListeningLimit);
      }
   }

   private int[] getKeybindListeningBindKeybindValue() {
      int keybindListeningValue = this.getAmountKeybindListeningAmount();
      return new int[]{this.bindKeybindValue + 8, keybindListeningValue + 36 + 2, this.listeningKeybindValue - 16, 120};
   }

   public double getAmountFlagListeningActive() {
      return this.listeningActive ? this.getListeningFlag() : this.listeningFlag;
   }

   private void handleKeybindListening(int keybindListeningValue, int keybindBindLimit) {
      if (!CardMatrixUtils.isModernFlag()) {
         float min3 = ConstAmountUtils.getMin(this.listeningSlideOffset);
         float matrixStackLimit = ConstAmountUtils.getMin(ConstAmountUtils.getAmount(this.getAmountNext(), keybindBindLimit) - this.listeningSlideOffset);
         if (!(min3 <= 0.01F) || !(matrixStackLimit <= 0.01F)) {
            int matrixStackValue = TwoDidUtils.getValue(CardMatrixUtils.getValue(CardMatrixUtils.getValue4(), MatrixEspUtils.releaseRightValue, 0.05 * this.clampedMaxProgress));
            float bindKeybindValueOffset = this.bindKeybindValue + 4;
            float keybindListeningValue6 = this.listeningKeybindValue - 8.0F;
            MatrixStackUtilsAmount.handleVertexColor(bindKeybindValueOffset, keybindListeningValue, keybindListeningValue6, 10.0F, matrixStackValue, min3, true);
            MatrixStackUtilsAmount.handleVertexColor(bindKeybindValueOffset, keybindListeningValue + keybindBindLimit - 10, keybindListeningValue6, 10.0F, matrixStackValue, matrixStackLimit, false);
         }
      }
   }

   public String formatSecuritySocial() {
      if (this.next instanceof Friends) {
         return "SOCIAL";
      } else if (this.next instanceof License) {
         return "SECURITY";
      } else {
         return !(this.next instanceof Panic) && !(this.next instanceof SelfDestruct) ? "INTERFACE" : "SYSTEM";
      }
   }

   public int getValue5() {
      return 36;
   }

   public boolean isBetaListeningActive() {
      return this.betaListeningActive;
   }

   private Color getReleaseRight(int releaseRightBound) {
      return new Color(
         MatrixEspUtils.releaseRightValue >> 16 & 0xFF,
         MatrixEspUtils.releaseRightValue >> 8 & 0xFF,
         MatrixEspUtils.releaseRightValue & 0xFF,
         Math.max(0, Math.min(255, releaseRightBound))
      );
   }

   private String formatTextNext() {
      return "\""
         + this.next.getCategory()
         + "\" is a very blatant module. Using it on a server with an anti-cheat can get you banned instantly, or very fast. Use at your own risk.";
   }

   public void updateKeybindScissorSettingCompone() {
      this.updateListeningGlfw();

      for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
         settingComponent.update();
      }
   }

   private void renderRendererFont(DrawContext context, String rendererFontText, int rendererFontValue, int keybindScissorTotal, int width, boolean rendererFontFlag, boolean rendererFontFlag2) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int rendererFontValue4 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
      int f13 = keybindScissorTotal + (15 - rendererFontValue4) / 2;
      Color color = new Color(rendererFontFlag2 ? -920587 : -7630437);
      String vertexTextureText = rendererFontFlag ? "-" : "+";
      fontRenderer.handleForStringFloat(vertexTextureText, rendererFontValue, f13, color);
      int rendererFontValue6 = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(vertexTextureText) + 5;
      fontRenderer.handleForStringFloat(rendererFontText, rendererFontValue + rendererFontValue6, f13, color);
      int matrixPeekValue = rendererFontValue + rendererFontValue6 + (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(rendererFontText) + 8;
      int f2 = keybindScissorTotal + 7;
      if (matrixPeekValue < rendererFontValue + width) {
         MatrixPeekUtilsRender.renderMatrixPeek(
            context, matrixPeekValue, f2, rendererFontValue + width - matrixPeekValue, MatrixPeekUtilsRender.getAmount(), new Color(255, 255, 255, rendererFontFlag2 ? 52 : 30).getRGB()
         );
      }
   }

   public void handleFlagForDoubleInt(double betaListeningValue, double mouseReleasedValue, int button) {
      if (this.keybindBindActive) {
         this.keybindListeningActive = false;
         if (this.next instanceof RotateQuaternionfApi rotateQuaternionfApi) {
            rotateQuaternionfApi.updateQuaternionfRotate();
         }

         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            settingComponent.handle(betaListeningValue, mouseReleasedValue, button);
         }
      }
   }

   public void handleKeybindBind(int bindKeybindValue, double keybindBindValue) {
      this.bindKeybindValue = bindKeybindValue;
      this.keybindListeningAmount = getAmount(keybindBindValue);
      this.updateKeybindListening();
   }

   public boolean canFlag(char ch, int betaListeningValue) {
      if (!this.keybindBindActive) {
         return false;
      } else {
         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            if (settingComponent.isFlag()) {
               return settingComponent.canFlag(ch, betaListeningValue);
            }
         }

         if (this.listeningActive) {
            for (BetaListening.SettingComponent settingComponent2 : this.keybindScissorSettingCompone) {
               if (settingComponent2.canFlag(ch, betaListeningValue)) {
                  return true;
               }
            }

            return false;
         } else if (!this.listeningPending) {
            return false;
         } else {
            for (BetaListening.SettingComponent settingComponent3 : this.keybindScissorSettingCompone) {
               if (settingComponent3.canFlag(ch, betaListeningValue)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private void updateText() {
      PressOpen openDeal = PressOpen.getOpenDeal(this.next);
      if (openDeal != null) {
         this.keybindScissorSettingCompone.clear();
         this.keybindScissorSettingCompone.add(new BetaListening.SettingComponent(openDeal, 44));
      } else {
         this.keybindScissorSettingCompone.clear();
         String betaListeningText = null;

         for (ConfigSetting autoEspBase : this.next.getSettings()) {
            if (!autoEspBase.isHiddenFromList()) {
               String text = autoEspBase.getGroupName();
               if (text != null && !text.equals(betaListeningText)) {
                  this.keybindScissorSettingCompone.add(new BetaListening.SettingComponent(new BetaListening.GroupHeaderComponent(text), 15));
                  this.betaListeningBooleanMap.putIfAbsent(text, false);
                  this.betaListeningDoubleMap.putIfAbsent(text, 0.0);
               }

               betaListeningText = text;
               byte betaListeningValue;
               if (autoEspBase instanceof BooleanSetting) {
                  betaListeningValue = 20;
               } else if (autoEspBase instanceof ButtonBase) {
                  betaListeningValue = 24;
               } else if (autoEspBase instanceof EnumSetting) {
                  betaListeningValue = 24;
               } else if (autoEspBase instanceof StringBase) {
                  betaListeningValue = 44;
               } else if (autoEspBase instanceof ColorSetting) {
                  betaListeningValue = 24;
               } else if (autoEspBase instanceof ItemList) {
                  betaListeningValue = 32;
               } else if (autoEspBase instanceof FriendListBase) {
                  betaListeningValue = 24;
               } else if (autoEspBase instanceof RadioSetting) {
                  betaListeningValue = 24;
               } else if (autoEspBase instanceof KeybindSetting) {
                  betaListeningValue = 24;
               } else {
                  betaListeningValue = 32;
               }

               BetaListening.SettingComponent classForConfigSettingInt = this.getClassForConfigSettingInt(autoEspBase, 0, 0, 0, betaListeningValue);
               if (classForConfigSettingInt != null) {
                  classForConfigSettingInt.betaText = text;
                  this.keybindScissorSettingCompone.add(classForConfigSettingInt);
               }
            }
         }
      }
   }

   // Wrapped-text cache slots, see getRendererFont(String, int, int).
   private static final int WRAP_SLOT_TITLE = 0;
   private static final int WRAP_SLOT_BODY = 1;
   private static final int WRAP_SLOT_CONFIRM_TITLE = 2;
   private static final int WRAP_SLOT_CONFIRM_BODY = 3;
   private static final int WRAP_SLOT_GROUP_LABEL = 4;
   private static final int WRAP_SLOT_COUNT = 5;
   private final String[] wrapCacheText = new String[WRAP_SLOT_COUNT];
   private final int[] wrapCacheWidth = new int[WRAP_SLOT_COUNT];
   private final List<String>[] wrapCacheLines = (List<String>[])new List[WRAP_SLOT_COUNT];
   // Reusable dialog-layout buffers: the keybind-conflict and enable-confirmation
   // dialogs recompute their geometry every frame while they are open, so the result
   // is filled into a scratch array instead of allocating a new int[16] per frame.
   private final int[] scaledRendererScratch = new int[16];
   private final int[] agreeScaledScratch = new int[16];

   /**
    * Cached word wrap for the settings cards: the wrapped module name, the conflict
    * description, the confirmation texts and the settings-group labels only change
    * when the text or the wrap width changes, so the per-frame render of an open card
    * reuses the cached line lists instead of re-splitting the text every frame.
    */
   private List<String> getRendererFont(String rendererFontText, int rendererFontValue, int cacheSlot) {
      if (cacheSlot >= 0 && cacheSlot < WRAP_SLOT_COUNT
         && this.wrapCacheText[cacheSlot] != null
         && this.wrapCacheWidth[cacheSlot] == rendererFontValue
         && this.wrapCacheText[cacheSlot].equals(rendererFontText)) {
         return this.wrapCacheLines[cacheSlot];
      } else {
         List<String> wrapped = this.wrapText(rendererFontText, rendererFontValue);
         if (cacheSlot >= 0 && cacheSlot < WRAP_SLOT_COUNT) {
            this.wrapCacheText[cacheSlot] = rendererFontText;
            this.wrapCacheWidth[cacheSlot] = rendererFontValue;
            this.wrapCacheLines[cacheSlot] = wrapped;
         }

         return wrapped;
      }
   }

   /** The actual wrapping (allocates); runs only on a cache miss. */
   private List<String> wrapText(String rendererFontText, int rendererFontValue) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      var arrayList = new ArrayList();
      StringBuilder stringBuilder = new StringBuilder();

      for (String rendererFontText2 : rendererFontText.split(" ")) {
         String zyrixfontText = stringBuilder.length() == 0 ? rendererFontText2 : stringBuilder + " " + rendererFontText2;
         if (fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(zyrixfontText) > rendererFontValue && stringBuilder.length() > 0) {
            arrayList.add(stringBuilder.toString());
            stringBuilder = new StringBuilder(rendererFontText2);
         } else {
            stringBuilder.setLength(0);
            stringBuilder.append(zyrixfontText);
         }
      }

      if (stringBuilder.length() > 0) {
         arrayList.add(stringBuilder.toString());
      }

      return arrayList;
   }

   private void renderKeybindBind(DrawContext context, int keybindBindValue) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      fontRenderer.handleForStringFloat("Keybind", this.bindKeybindValue + ConstAmountUtils.getValue() + 4, fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown(keybindBindValue, 20), new Color(-3947581));
      this.renderListeningRenderer(
         context,
         this.bindKeybindValue + ConstAmountUtils.getValue(this.listeningKeybindValue),
         keybindBindValue + (20.0F - (fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 6.0F)) / 2.0F
      );
   }

   public boolean isFlagKeybindScissorSettingCompone() {
      for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
         if (settingComponent.isBetaObject()) {
            return true;
         }
      }

      return false;
   }

   private boolean canFlag(int betaListeningValue, int betaListeningLimit, int betaListeningValue3, int betaListeningValue4) {
      byte betaListeningFactor = 10;
      int betaListeningFactor2 = betaListeningValue - betaListeningValue3;
      int betaListeningFactor3 = betaListeningLimit - betaListeningValue4;
      return betaListeningFactor2 * betaListeningFactor2 + betaListeningFactor3 * betaListeningFactor3 <= betaListeningFactor * betaListeningFactor;
   }

   private boolean isFlag7() {
      return this.next instanceof Friends || this.next instanceof License || this.next instanceof SelfDestruct || this.next instanceof Configs;
   }

   private void updateTimeFlag() {
      this.anywayActive = false;
      this.scaledWindowQuintScissor.handleAmountFlag(0.0);
   }

   private boolean isFlag8() {
      return !this.isFlag7() && !(this.next instanceof ThemeCustomizer) && !(this.next instanceof Configs);
   }

   private void updateTimeFlagAnywayEnableActive() {
      this.anywayEnableActive = false;
      this.anywayEnableQuintScissor.handleAmountFlag(0.0);
      AutoYourUtils.handlePvpCrystal(this.next);
      this.next.setEnabled(true);
   }

   private String formatYouWant() {
      return "Are you sure you want to enable this module?";
   }

   @Override
   public void handleListeningGlfw(ListeningGlfw listeningGlfw) {
      this.listeningBindFlag = false;
      this.timeMillis = 0L;
      this.listeningGlfw = listeningGlfw;
   }

   private void updateAmountMax() {
      this.listeningFadeProgress = 1.0;
      this.listeningFlag = this.rowHeightPx;
      double betaListeningValue = ConstAmountUtils.getMaxInt(this.rowHeightPx);
      double amountNext = this.getAmountNext();
      this.maxBetaListeningBound = ConstAmountUtils.getAmountForDouble(this.maxBetaListeningBound, amountNext, betaListeningValue);
      this.listeningSlideOffset = MatrixIdentifierUtils.getAmount(this.listeningSlideOffset, this.maxBetaListeningBound, 18.0, MatrixClearUtils.getAmount());
      if (Math.abs(this.listeningSlideOffset - this.maxBetaListeningBound) < 0.05) {
         this.listeningSlideOffset = this.maxBetaListeningBound;
      }

      this.listeningSlideOffset = ConstAmountUtils.getAmountForDouble(this.listeningSlideOffset, amountNext, betaListeningValue);
      this.updateKeybindListening();
   }

   private String formatTime() {
      if (this.timeMillis == 0L) {
         this.timeMillis = System.currentTimeMillis();
      }

      return "Listening" + ".".repeat((int)((System.currentTimeMillis() - this.timeMillis) / 400L % 4L));
   }

   private void renderKeybindScissor(DrawContext context, int keybindScissorValue, int mouseY, int rendererFontValue, int keybindScissorTotal, int width) {
      int index = 0;

      while (index < this.keybindScissorSettingCompone.size()) {
         BetaListening.SettingComponent settingComponent = this.keybindScissorSettingCompone.get(index);
         if (settingComponent.betaObject instanceof BetaListening.GroupHeaderComponent groupHeaderComponent) {
            double keybindScissorFactor = this.getAmount(groupHeaderComponent.keybindScissorText);
            groupHeaderComponent.handle(rendererFontValue, keybindScissorTotal, width);
            this.renderRendererFont(context, groupHeaderComponent.keybindScissorText, rendererFontValue, keybindScissorTotal, width, this.betaListeningBooleanMap.getOrDefault(groupHeaderComponent.keybindScissorText, false), groupHeaderComponent.canFlag(keybindScissorValue, mouseY));
            keybindScissorTotal += 15;
            int keybindScissorTotal2 = 0;

            int index2;
            for (index2 = index + 1; index2 < this.keybindScissorSettingCompone.size() && groupHeaderComponent.keybindScissorText.equals(this.keybindScissorSettingCompone.get(index2).betaText); index2++) {
               keybindScissorTotal2 += this.keybindScissorSettingCompone.get(index2).componentHeight;
            }

            int keybindScissorLimit = (int)Math.round(keybindScissorTotal2 * keybindScissorFactor);
            if (keybindScissorLimit > 1) {
               context.enableScissor(this.bindKeybindValue, keybindScissorTotal, this.bindKeybindValue + this.listeningKeybindValue, keybindScissorTotal + keybindScissorLimit);
               int my2 = keybindScissorTotal;

               for (int i = index + 1; i < index2; i++) {
                  BetaListening.SettingComponent settingComponent2 = this.keybindScissorSettingCompone.get(i);
                  settingComponent2.handle(rendererFontValue, my2, width);
                  settingComponent2.renderBetaText(context, keybindScissorValue, mouseY);
                  my2 += settingComponent2.componentHeight;
               }

               context.disableScissor();
            }

            keybindScissorTotal += keybindScissorLimit;
            index = index2;
         } else {
            settingComponent.handle(rendererFontValue, keybindScissorTotal, width);
            settingComponent.renderBetaText(context, keybindScissorValue, mouseY);
            keybindScissorTotal += settingComponent.getBetaText();
            index++;
         }
      }
   }

   public void handleTimeFlag(String betaListeningText) {
      this.betaListeningActive = true;
      this.listeningActive = false;
      this.betaListeningText = betaListeningText == null ? "" : betaListeningText;
      this.listeningPending = true;
      this.fadeAnimation.handleAmountFlag(1.0);
      this.fadeAnimation.handleAmountTime(1.0);
      this.listeningFadeProgress = 1.0;
      if (this.timeMax == null) {
         this.timeMax = new Swap();
      }

      this.updateKeybindListening();
   }

   private void renderRendererFont(DrawContext context, int rendererFontValue, int blatantCautionLimit, int betaListeningLimit) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      // Collapsed card: renderValueBadge() has already run this frame and left
      // the badge's occupied width in cardValueBadgeShift, so the trailing
      // icons continue right after the badge pill.
      this.renderBlatantCaution(
         context,
         this.bindKeybindValue + 8,
         (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(this.next.getCategory()),
         rendererFontValue + (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() / 2 + 3,
         blatantCautionLimit,
         betaListeningLimit,
         (int)this.cardValueBadgeShift
      );
   }

   public float getAmountFloat() {
      return (float)(this.keybindListeningAmount - Math.floor(this.keybindListeningAmount));
   }

   public void handleListeningGlfwForInt(int listeningGlfwValue) {
      if (this.listeningGlfw != null) {
         ListeningGlfw listeningGlfw = this.listeningGlfw;
         this.listeningGlfw = null;
         listeningGlfw.handle(listeningGlfwValue);
      } else {
         this.next.setBindKey(PageRaltUtils.getValueForInt(listeningGlfwValue));
         this.listeningBindFlag = false;
         this.timeMillis = 0L;
         this.handle(this.next.getBindKey());
      }
   }

   private static String formatGlfw(int glfwValue) {
      String formatNone = PageRaltUtils.formatNone(glfwValue);
      if (formatNone != null) {
         return formatNone;
      } else {
         String glfwGetKeyName = GLFW.glfwGetKeyName(glfwValue, 0);
         return glfwGetKeyName != null ? glfwGetKeyName.toUpperCase() : PageRaltUtils.formatText(glfwValue);
      }
   }

   private void handleMaxAmountForDouble(double betaListeningValue) {
      int betaListeningValue2 = this.getAmountKeybindListeningAmount() + 62;
      int constFactor = ConstAmountUtils.getMax(this.rowHeightPx);
      double amountNext = this.getAmountNext();
      double maxInt = ConstAmountUtils.getMaxInt(this.rowHeightPx);
      int betaListeningValue6 = ConstAmountUtils.getValue(amountNext, maxInt, constFactor);
      if (betaListeningValue6 <= 0) {
         this.keybindListeningActive = false;
      } else {
         this.maxBetaListeningBound = ConstAmountUtils.getAmount(betaListeningValue - this.betaListeningAmount, betaListeningValue2, constFactor, betaListeningValue6, ConstAmountUtils.getAmount(amountNext, maxInt));
         this.listeningSlideOffset = this.maxBetaListeningBound;
         this.nanoTimeKeybind = System.nanoTime();
      }
   }

   private void updateTimeFlagAnywayActive() {
      this.anywayActive = true;
      this.scaledWindowQuintScissor.handleAmountTime(1.0);
   }

   private void updateAnywayEnable() {
      this.anywayEnableActive = true;
      this.anywayEnableFlag = false;
      this.anywayEnableSpring.springPosition = 0.0;
      this.anywayEnableSpring.anywayEnableCount = 0.0;
      this.anywayEnableQuintScissor.handleAmountTime(1.0);
   }

   private boolean canKeybindListeningForDouble(double keybindListeningLimit, double keybindListeningLimit2) {
      int keybindValue = this.getAmountKeybindListeningAmount() + 62;
      int keybindListeningValue = ConstAmountUtils.getMax(this.rowHeightPx);
      double amountNext = this.getAmountNext();
      double maxInt = ConstAmountUtils.getMaxInt(this.rowHeightPx);
      int keybindListeningLimit4 = ConstAmountUtils.getValue(amountNext, maxInt, keybindListeningValue);
      int keybindListeningValue4 = this.bindKeybindValue + ConstAmountUtils.getValueInt(this.listeningKeybindValue);
      if (keybindListeningLimit4 > 0 && !(keybindListeningLimit < keybindListeningValue4 - 2) && !(keybindListeningLimit > keybindListeningValue4 + 2 + 3) && !(keybindListeningLimit2 < keybindValue) && !(keybindListeningLimit2 > keybindValue + keybindListeningValue)) {
         float keybindListeningValue5 = ConstAmountUtils.getAmount(amountNext, maxInt, this.listeningSlideOffset, keybindValue, keybindListeningValue);
         this.betaListeningAmount = keybindListeningLimit2 >= keybindListeningValue5 && keybindListeningLimit2 <= keybindListeningValue5 + keybindListeningLimit4 ? keybindListeningLimit2 - keybindListeningValue5 : keybindListeningLimit4 / 2.0;
         this.keybindListeningActive = true;
         this.handleMaxAmountForDouble(keybindListeningLimit2);
         return true;
      } else {
         return false;
      }
   }

   public long getNanoTimeNano() {
      return this.nanoTimeNano;
   }

   @Override
   public boolean canGlfwListening(ListeningGlfw listeningGlfw) {
      return this.listeningGlfw == listeningGlfw;
   }

   public static double getAmount(double betaListeningFactor) {
      double betaListeningFactor2 = 1.0 / ZyrixRoundedUtils.getFramebufferHeight();
      return Math.rint(betaListeningFactor * betaListeningFactor2) / betaListeningFactor2;
   }

   public void handleFlagTimeForFlag(boolean flag) {
      this.keybindBindActive = flag;
      if (!flag) {
         if (this.anywayEnableActive) {
            this.anywayEnableActive = false;
            this.anywayEnableQuintScissor.handleAmountFlag(0.0);
         }

         if (this.anywayActive) {
            this.anywayActive = false;
            this.scaledWindowQuintScissor.handleAmountFlag(0.0);
         }
      }
   }

   public BetaListening(int bindKeybindValue, int amount, int listeningKeybindValue, Module next) {
      this.anywayActive = false;
      this.betaListeningValue = -1;
      this.betaListeningStringList = new ArrayList<>();
      this.scaledWindowQuintScissor = new QuintScissor(QuintBounceType.CUBIC_OUT, 160, 0.0);
      this.blatantCautionText = null;
      this.blatantCautionAmount = 1.0F;
      this.blatantCautionFlag = false;
      this.lastCautionLevel = 0;
      this.lastTimeMillis = 0L;
      this.keybindScissorSettingCompone = new ArrayList<>();
      this.listeningFlag = 36.0;
      this.nanoTimeNano = 0L;
      this.betaBadgeVisible = true;
      this.listeningText = null;
      this.keybindBindActive = true;
      this.listeningPending = false;
      this.listeningBindFlag = false;
      this.keybindActive = false;
      this.listeningActive = false;
      this.timeMillis = 0L;
      this.bindPillProgress = 0.0;
      this.listeningAmount = 0.0;
      this.wasHovered = false;
      this.resetAmount = 0.0;
      this.resetProgress = 0.0;
      this.bindAmount = 0.0;
      this.betaListeningBooleanMap = new HashMap<>();
      this.betaListeningDoubleMap = new HashMap<>();
      this.betaListeningActive = false;
      this.keybindListeningActive = false;
      this.betaListeningText = "";
      this.displayText = "";
      this.cachedText = null;
      this.keybindBindText = "";
      this.rowHeightPx = 36;
      this.keybindBindValue = -7630437;
      this.targetTextColor = -7630437;
      this.currentTextColor = -7630437;
      this.keybindBindAmount = 1.0;
      this.maxBetaListeningBound = 0.0;
      this.listeningSlideOffset = 0.0;
      this.betaListeningAmount = 0.0;
      this.keybindAmount = 0.0;
      this.cachedMaxWidth = -1.0F;
      this.nanoTimeKeybind = 0L;
      this.bindKeybindValue = bindKeybindValue;
      this.listeningKeybindValue = listeningKeybindValue;
      this.next = next;
      this.fadeAnimation = new QuintScissor(QuintBounceType.CUBIC_OUT, 250, 0.0);
      this.keybindBindQuintScissor = new QuintScissor(QuintBounceType.SINE_IN_OUT, 260, next.isEnabled() ? 1.0 : 0.0);
      this.keybindQuintScissor = new QuintScissor(QuintBounceType.CUBIC_OUT, 100, 0.0);
      this.keybindListeningAmount = amount;
      this.updateText();
      this.updateKeybindListening();
      this.keybindSpring = new Spring(next.isEnabled() ? 1.0 : 0.0);
   }

   private double getAmount(String betaListeningText) {
      if (betaListeningText == null) {
         return 1.0;
      } else {
         Double double2 = this.betaListeningDoubleMap.get(betaListeningText);
         return double2 == null ? 1.0 : double2;
      }
   }

   private boolean canKeybindBind(double keybindBindLimit, double betaListeningLimit, int keybindBindValue) {
      boolean keybindBind = keybindBindLimit >= this.bindKeybindValue
         && keybindBindLimit <= this.bindKeybindValue + this.listeningKeybindValue
         && betaListeningLimit >= this.getAmountKeybindListeningAmount()
         && betaListeningLimit <= this.getAmountKeybindListeningAmount() + this.rowHeightPx;
      if (keybindBindValue == 0 && this.canKeybindListeningForDouble(keybindBindLimit, betaListeningLimit)) {
         return true;
      } else if (this.canKeybindListening(keybindBindLimit, betaListeningLimit)) {
         this.updateLockedModule();
         return true;
      } else if (!this.canFlag(betaListeningLimit)) {
         return keybindBind;
      } else if (this.canKeybindBindForDouble(keybindBindLimit, betaListeningLimit)) {
         this.listeningBindFlag = true;
         this.timeMillis = System.currentTimeMillis();
         return true;
      } else if (this.canFlag(keybindBindLimit, betaListeningLimit)) {
         this.resetProgress = 1.0;
         this.next.syncSettingHandlers();
         return true;
      } else {
         for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
            if (settingComponent.canBetaListening(keybindBindLimit, betaListeningLimit, keybindBindValue)) {
               return true;
            }
         }

         return keybindBind;
      }
   }

   public void updateListeningGlfw() {
      this.listeningBindFlag = false;
      this.timeMillis = 0L;
      this.listeningGlfw = null;
   }

   /** True while the given point sits inside this card's current on-screen bounds. */
   public boolean isCardBoundsHit(double cardBoundsValue, double cardBoundsValue2) {
      double cardX = this.getBindKeybindValue();
      double cardY = this.getKeybindListeningAmount();
      double cardWidth = this.getListeningKeybindValue();
      double cardHeight = this.getAmountFlagListeningActive();
      return cardBoundsValue >= cardX && cardBoundsValue <= cardX + cardWidth && cardBoundsValue2 >= cardY && cardBoundsValue2 <= cardY + cardHeight;
   }

   /**
    * ESC handling: cancels the topmost active popup this card shows (a
    * listening keybind, an open color picker or a focused dropdown) without
    * ever closing the ClickGUI itself. @return true when a popup was closed.
    */
   public boolean cancelActivePopup() {
      if (this.isListeningGlfw()) {
         this.updateListeningGlfw();
         return true;
      }

      for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
         if (settingComponent.closePopupIfOpen()) {
            return true;
         }
      }

      return false;
   }

   /**
    * Outside-click handling: closes every open color picker / dropdown popup
    * this card shows. @return true when at least one popup was open (the click
    * is consumed), false when nothing was open so the click keeps routing.
    */
   private boolean closeOpenSettingPopups() {
      boolean closedPopup = false;

      for (BetaListening.SettingComponent settingComponent : this.keybindScissorSettingCompone) {
         if (settingComponent.closePopupIfOpen()) {
            closedPopup = true;
         }
      }

      return closedPopup;
   }

   private void updateTimeFlag4() {
      this.anywayEnableActive = false;
      this.anywayEnableQuintScissor.handleAmountFlag(0.0);
   }

   private boolean canBindKeybind(double bindKeybindLimit, double mouseY) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      int bindKeybindValue = this.getAmountKeybindListeningAmount();
      int round = Math.round(bindKeybindValue + 8 - 4 + fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 1.0F);
      float bindKeybindValue3 = fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown() + 1.0F;
      float bindKeybindValue4 = this.isFlagNext() ? Math.round(bindKeybindValue3 * 0.5F) * 1.0F + 8.0F : fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(this.formatText()) + 1.0F;
      int max3 = Math.max(
         this.bindKeybindValue + 8 + (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont("KeyBind: None"),
         Math.round(this.bindKeybindValue + 8 + fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont("KeyBind: ")) + (int)bindKeybindValue4
      );
      return bindKeybindLimit >= this.bindKeybindValue + 8 && bindKeybindLimit <= max3 && mouseY >= round && mouseY <= round + 3 + (int)bindKeybindValue3;
   }

   private static double getAmountForDouble(double betaListeningFactor) {
      betaListeningFactor = Math.max(0.0, Math.min(1.0, betaListeningFactor));
      return betaListeningFactor * betaListeningFactor * (3.0 - 2.0 * betaListeningFactor);
   }

   private void handleBeta(VertexTextureFont vertexTextureFont, float betaTotal, float betaValue, double betaValue2) {
      Color color = getColor(-1535700, (float)betaValue2);

      for (int i = 0; i < "BETA".length(); i++) {
         String valueOf = String.valueOf("BETA".charAt(i));
         vertexTextureFont.handle(valueOf, betaTotal, betaValue, color);
         betaTotal += vertexTextureFont.getAbcdefghijklmnopqrstuvwxyzZyrixfont(valueOf) + 1.0F;
      }
   }

   public void handleTextAmount(String betaListeningText, int value) {
      this.displayText = betaListeningText == null ? "" : betaListeningText;
      if (value != this.targetTextColor) {
         this.keybindBindValue = this.currentTextColor;
         this.targetTextColor = value;
         this.keybindBindAmount = 0.0;
      }
   }

   public void renderKeybindBind(DrawContext context, int keybindBindValue, int betaListeningLimit, float modulesClearValue) {
      if (this.keybindBindActive) {
         this.blatantCautionText = null;
         if (this.betaListeningActive) {
            this.renderKeybindBind(context, keybindBindValue, betaListeningLimit);
         } else if (this.listeningActive) {
            this.listeningPending = true;
            int amountKeybindListeningAmount = this.getAmountKeybindListeningAmount();
            int keybindBindTotal = amountKeybindListeningAmount;
            int value3 = this.getValue3();
            if (this.listeningText != null) {
               this.renderListeningText(context, this.bindKeybindValue + value3, amountKeybindListeningAmount, this.listeningKeybindValue - value3 * 2);
               keybindBindTotal = amountKeybindListeningAmount + 22;
            }

            if (!this.isFlag7()) {
               ZyrixClient.fontRenderer().handleForStringFloat(this.next.getCategory(), this.bindKeybindValue + 6, keybindBindTotal, new Color(-920587));
               keybindBindTotal += 18;
               if (this.isFlag8()) {
                  this.renderBindKeybind(context, keybindBindTotal);
                  keybindBindTotal += 20;
               } else {
                  keybindBindTotal += 4;
               }
            }

            this.renderKeybindScissor(context, keybindBindValue, betaListeningLimit, this.bindKeybindValue + value3, keybindBindTotal, this.listeningKeybindValue - value3 * 2);
         } else {
            double listeningFadeProgress11 = this.listeningFadeProgress;
            int vectorTransformValue = this.getAmountKeybindListeningAmount();
            int listeningFlag = this.getListeningFlag();
            float hashRegistryValue = (float)this.listeningFlag;
            double matrixIdentifierFactor = MatrixClearUtils.getAmount();
            boolean flag = !this.listeningActive && !this.listeningPending && this.canKeybindBind(keybindBindValue, betaListeningLimit);
            if (flag && !this.wasHovered) {
               ClientSounds.updateScrollHover();
            }

            this.wasHovered = flag;
            this.bindPillProgress = MatrixIdentifierUtils.getAmount(this.bindPillProgress, flag ? 1.0 : 0.0, flag ? 16.0 : 11.0, matrixIdentifierFactor);
            this.listeningAmount = MatrixIdentifierUtils.getAmount(this.listeningAmount, 0.0, 10.0, matrixIdentifierFactor);
            if (this.bindPillProgress < 5.0E-4) {
               this.bindPillProgress = 0.0;
            }

            if (this.listeningAmount < 5.0E-4) {
               this.listeningAmount = 0.0;
            }

            double keybindBindValue8 = this.next.isEnabled() ? 1.0 : 0.0;
            if (Math.abs(this.keybindBindQuintScissor.getTargetAmount() - keybindBindValue8) > 0.001) {
               this.keybindBindQuintScissor.handleAmountTime(keybindBindValue8);
            }

            double releaseRightLimit = this.keybindBindQuintScissor.getAmount();
            boolean keybindBindFlag = listeningFadeProgress11 > 0.001 && !this.next.getSettings().isEmpty() && !this.dockedSettings;
            boolean contains = AutoYourUtils.isContainsForIlIllIiIll(this.next);
            if (!(vectorTransformValue + hashRegistryValue < texturesIconsValue) && vectorTransformValue <= texturesIconsValue4TexturesI) {
               if (keybindBindFlag) {
                  RenderMatrixUtilsRelease.renderForDrawContextFloat(
                     context, this.bindKeybindValue, vectorTransformValue, this.listeningKeybindValue, hashRegistryValue, 7.0F, releaseRightLimit, this.bindPillProgress, this.listeningAmount
                  );
               } else {
                  RenderMatrixUtilsRelease.render(context, this.bindKeybindValue, vectorTransformValue, this.listeningKeybindValue, hashRegistryValue, 7.0F, releaseRightLimit, this.bindPillProgress, this.listeningAmount);
               }

               int bindListeningValue = vectorTransformValue + 8 - 4;
               int keybindBindValue11 = contains ? CardMatrixUtils.getReleaseRight() : -920587;
               ZyrixClient.fontRenderer().handleForStringFloat(this.next.getCategory(), this.bindKeybindValue + 8, bindListeningValue, new Color(keybindBindValue11, true));
               this.renderValueBadge(context, vectorTransformValue);
               this.renderBindListening(context, bindListeningValue);
               this.render(context, vectorTransformValue, keybindBindValue, betaListeningLimit);
               this.renderSettingsGear(context, vectorTransformValue, listeningFadeProgress11, keybindBindValue, betaListeningLimit);
               this.renderFavoriteStar(context, vectorTransformValue, listeningFadeProgress11, keybindBindValue, betaListeningLimit);
               this.renderReorderArrows(context, vectorTransformValue, this.bindPillProgress, keybindBindValue, betaListeningLimit);
               this.renderRendererFont(context, bindListeningValue, keybindBindValue, betaListeningLimit);
               if (keybindBindFlag) {
                  RenderMatrixUtilsRelease.renderForDrawContextInt(context, this.bindKeybindValue + 8, vectorTransformValue + 36 - 2, this.listeningKeybindValue - 16, Math.min(1.0, listeningFadeProgress11 * 2.0));
                  int keybindBindValue12 = vectorTransformValue + 36;
                  int keybindBindLimit = (int)Math.floor(hashRegistryValue) - 36;
                  if (keybindBindLimit > 0) {
                     if (this.next instanceof RotateQuaternionfApi rotateQuaternionfApi && listeningFadeProgress11 > 0.9) {
                        int[] keybindListening = this.getKeybindListeningBindKeybindValue();
                        rotateQuaternionfApi.renderQuaternionfRotate(context, keybindListening[0], keybindListening[1], keybindListening[2], keybindListening[3]);
                     }

                     context.enableScissor(this.bindKeybindValue, keybindBindValue12, this.bindKeybindValue + this.listeningKeybindValue, keybindBindValue12 + keybindBindLimit);
                     float y = (float)((1.0 - listeningFadeProgress11) * -5.0);
                     MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
                     matrixStack.push();
                     matrixStack.translate(0.0F, y, 0.0F);
                     context.getMatrices().pushMatrix();
                     context.getMatrices().translate(0.0F, y);

                     try {
                        this.renderKeybindScissor(context, keybindBindValue, betaListeningLimit, this.bindKeybindValue + 8, vectorTransformValue + 36 + this.getValueInt(), this.listeningKeybindValue - 16);
                        this.renderAmountReset(context, keybindBindValue, betaListeningLimit, vectorTransformValue + listeningFlag - 6 - 11);
                     } finally {
                        context.getMatrices().popMatrix();
                        matrixStack.pop();
                        context.disableScissor();
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isSettingsGearHit(double mouseX, double mouseY, int padding) {
      return mouseX >= this.gearLeft - padding
         && mouseX <= this.gearLeft + GEAR_SIZE + padding
         && mouseY >= this.gearTop - padding
         && mouseY <= this.gearTop + GEAR_SIZE + padding;
   }

   private void renderSettingsGear(DrawContext context, int headerTop, double openProgress, double mouseX, double mouseY) {
      if (this.next.getSettings().isEmpty()) {
         return;
      }

      this.gearLeft = this.bindKeybindValue + this.listeningKeybindValue - 30 - 6 - GEAR_SIZE;
      this.gearTop = headerTop + (36 - GEAR_SIZE) / 2;
      boolean hovered = this.isSettingsGearHit(mouseX, mouseY, 3);
      if (hovered != this.gearHovered) {
         this.gearHovered = hovered;
         this.gearHoverAnimation.handleAmountTime(hovered ? 1.0 : 0.0);
      }

      double hover = this.gearHoverAnimation.getAmount();
      double press = this.gearPressAnimation.getAmount();
      float angle = SettingsGearMotion.angleDegrees(openProgress, hover, System.nanoTime());
      float scale = SettingsGearMotion.scale(hover, press);
      int color = CardMatrixUtils.getValue(
         CardMatrixUtils.getValue(-7630437, -920587, hover), MatrixEspUtils.releaseRightValue, 0.85 * SettingsGearMotion.smooth(openProgress)
      );
      float centerX = this.gearLeft + GEAR_SIZE / 2.0F;
      float centerY = this.gearTop + GEAR_SIZE / 2.0F;
      MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
      matrixStack.push();

      try {
         matrixStack.translate(centerX, centerY, 0.0F);
         matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
         matrixStack.scale(scale, scale, 1.0F);
         matrixStack.translate(-centerX, -centerY, 0.0F);
         MatrixStackUtilsRelease.handle(IcoGenUtils.getIdentifier("settings"), this.gearLeft, this.gearTop, (float)GEAR_SIZE, color);
      } finally {
         matrixStack.pop();
      }
   }

   private boolean canFlag(double betaListeningLimit) {
      int betaListeningValue = this.getAmountKeybindListeningAmount() + 58;
      return betaListeningLimit >= betaListeningValue && betaListeningLimit < betaListeningValue + ConstAmountUtils.getMaxInt(this.rowHeightPx);
   }

   private boolean isFavoriteStarHit(double mouseX, double mouseY, int padding) {
      return mouseX >= this.favoriteStarLeft - padding
         && mouseX <= this.favoriteStarLeft + STAR_SIZE + padding
         && mouseY >= this.favoriteStarTop - padding
         && mouseY <= this.favoriteStarTop + STAR_SIZE + padding;
   }

   private boolean isReorderUpHit(double mouseX, double mouseY) {
      return mouseX >= this.reorderUpLeft - 2
         && mouseX <= this.reorderUpLeft + REORDER_SIZE + 2
         && mouseY >= this.reorderUpTop - 2
         && mouseY <= this.reorderUpTop + REORDER_SIZE + 2;
   }

   private boolean isReorderDownHit(double mouseX, double mouseY) {
      return mouseX >= this.reorderDownLeft - 2
         && mouseX <= this.reorderDownLeft + REORDER_SIZE + 2
         && mouseY >= this.reorderDownTop - 2
         && mouseY <= this.reorderDownTop + REORDER_SIZE + 2;
   }

   private void toggleFavoriteWithFeedback() {
      boolean nowFavorite = FavoriteModuleStore.toggleFavorite(this.next.getCategory());
      ScreenSoundsUtils.playFavoriteFeedback(nowFavorite);
   }

   /** Pin/unpin star on the right side of the module header; gold when pinned, dim gray when not. */
   private void renderFavoriteStar(DrawContext context, int headerTop, double openProgress, double mouseX, double mouseY) {
      this.favoriteStarLeft = this.bindKeybindValue + this.listeningKeybindValue - 30 - 6 - GEAR_SIZE - 5 - STAR_SIZE;
      this.favoriteStarTop = headerTop + (36 - STAR_SIZE) / 2;
      boolean hovered = this.isFavoriteStarHit(mouseX, mouseY, 2);
      double fade = SettingsGearMotion.smooth(openProgress);
      if (fade <= 0.01D) {
         return;
      }

      boolean favorite = FavoriteModuleStore.isFavorite(this.next.getCategory());
      if (favorite && hovered) {
         int glowAlpha = Math.round(40.0F * (float)fade);
         MatrixPeekUtilsRender.renderMatrixPeek(
            context,
            this.favoriteStarLeft - 2.0F,
            this.favoriteStarTop - 2.0F,
            STAR_SIZE + 4.0F,
            STAR_SIZE + 4.0F,
            4.0F,
            glowAlpha << 24 | ThemeEngine.getAccent(this.favoriteStarTop) & 0xFFFFFF
         );
      }

      int baseColor = favorite ? 0xFFE7B93C : -7630437;
      int hoveredColor = favorite ? 0xFFF6D26B : -920587;
      int starColor = CardMatrixUtils.getValue(baseColor, hoveredColor, hovered ? 1.0D : 0.0D);
      int alpha = Math.round(230.0F * (float)fade);
      MatrixStackUtilsRelease.handle(IcoGenUtils.getStarIco(), this.favoriteStarLeft, this.favoriteStarTop, (float)STAR_SIZE, alpha << 24 | starColor & 0xFFFFFF);
   }

   /** Subtle up/down reorder arrows, only in the Favorites tab and only while the row is hovered. */
   private void renderReorderArrows(DrawContext context, int headerTop, double hoverProgress, double mouseX, double mouseY) {
      if (PngIcons.getInstance().getIconsPngType() != IconsPngType.FAVORITES) {
         return;
      }

      double show = Math.max(0.0D, Math.min(1.0D, (hoverProgress - 0.35D) / 0.65D));
      if (show <= 0.01D) {
         return;
      }

      this.reorderUpLeft = this.favoriteStarLeft - 6 - REORDER_SIZE;
      this.reorderDownLeft = this.reorderUpLeft - 6 - REORDER_SIZE;
      this.reorderUpTop = headerTop + (36 - REORDER_SIZE) / 2;
      this.reorderDownTop = this.reorderUpTop;
      boolean upHovered = this.isReorderUpHit(mouseX, mouseY);
      boolean downHovered = this.isReorderDownHit(mouseX, mouseY);
      int alpha = Math.round(205.0F * (float)show);
      int upColor = CardMatrixUtils.getValue(
         CardMatrixUtils.getValue(-7630437, -920587, upHovered ? 1.0D : 0.0D), ThemeEngine.getAccent(this.reorderUpTop), 0.55D
      );
      int downColor = CardMatrixUtils.getValue(
         CardMatrixUtils.getValue(-7630437, -920587, downHovered ? 1.0D : 0.0D), ThemeEngine.getAccent(this.reorderDownTop), 0.55D
      );
      upColor = alpha << 24 | upColor & 0xFFFFFF;
      downColor = alpha << 24 | downColor & 0xFFFFFF;
      MatrixStack matrixStack = MatrixPeekUtilsRender.getMatrixStack();
      float upCenterX = this.reorderUpLeft + REORDER_SIZE / 2.0F;
      float upCenterY = this.reorderUpTop + REORDER_SIZE / 2.0F;
      matrixStack.push();

      try {
         matrixStack.translate(upCenterX, upCenterY, 0.0F);
         matrixStack.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0F));
         matrixStack.translate(-upCenterX, -upCenterY, 0.0F);
         MatrixStackUtilsRelease.handle(IcoGenUtils.getChevrondnIco(), this.reorderUpLeft, this.reorderUpTop, (float)REORDER_SIZE, upColor);
      } finally {
         matrixStack.pop();
      }

      MatrixStackUtilsRelease.handle(IcoGenUtils.getChevrondnIco(), this.reorderDownLeft, this.reorderDownTop, (float)REORDER_SIZE, downColor);
   }

   private static class GroupHeaderComponent {
      int headerX;
      int groupHeaderValue;
      static final int HEADER_HEIGHT = 15;
      final String keybindScissorText;
      int headerY;

      boolean canFlag(double groupHeaderLimit, double mouseY) {
         return groupHeaderLimit >= this.headerX && groupHeaderLimit <= this.headerX + this.groupHeaderValue && mouseY >= this.headerY && mouseY <= this.headerY + 15;
      }

      GroupHeaderComponent(String text) {
         this.keybindScissorText = text;
      }

      void handle(int value, int keybindScissorTotal, int width) {
         this.headerX = value;
         this.headerY = keybindScissorTotal;
         this.groupHeaderValue = width;
      }
   }

   private class SettingComponent {
      private String betaText;
      private final int componentHeight;
      private final Object betaObject;

      boolean canFlag(char ch, int settingComponentValue) {
         if (this.betaObject instanceof MaxRenderer maxRenderer) {
            return maxRenderer.canMaxTime(ch, settingComponentValue);
         } else if (this.betaObject instanceof ScissorMax scissorMax) {
            return scissorMax.canFlag(ch, settingComponentValue);
         } else if (this.betaObject instanceof SearchEdit searchEdit) {
            return searchEdit.canAppendFocus(ch, settingComponentValue);
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            return playersClear.canIconsAppend(ch, settingComponentValue);
         } else {
            return this.betaObject instanceof ConfigBrowserPanel configShare ? configShare.onCharTyped(ch, settingComponentValue) : false;
         }
      }

      boolean isFlag() {
         if (this.betaObject instanceof SearchEdit searchEdit) {
            return searchEdit.isClusterOpen();
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            return playersClear.isFlashCopied();
         } else {
            return this.betaObject instanceof ConfigBrowserPanel configShare ? configShare.isOverlayOpen() : false;
         }
      }

      void handle(double settingComponentValue, double mouseReleasedValue, int button) {
         if (this.betaObject instanceof IntegerFlag integerFlag) {
            integerFlag.handleFlag(settingComponentValue, mouseReleasedValue, button);
         } else if (this.betaObject instanceof FlagHandle flagHandle) {
            flagHandle.handleFlag(settingComponentValue, mouseReleasedValue, button);
         } else if (this.betaObject instanceof MinmaxHandle minmaxHandle) {
            minmaxHandle.handleFlag(settingComponentValue, mouseReleasedValue, button);
         } else if (this.betaObject instanceof ScissorMax scissorMax) {
            scissorMax.handleFlagForDoubleInt(settingComponentValue, mouseReleasedValue, button);
         } else if (this.betaObject instanceof SearchEdit searchEdit) {
            searchEdit.handleAmountFlag(settingComponentValue, mouseReleasedValue, button);
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            playersClear.handleThumbHint(settingComponentValue, mouseReleasedValue, button);
         } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
            configShare.onMouseReleased(settingComponentValue, mouseReleasedValue, button);
         }
      }

      boolean canBetaListening(double betaListeningValue, double mouseY, int button) {
         if (this.betaObject instanceof PressOpen pressOpen) {
            return pressOpen.canMatrixStack(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof BetaListening.GroupHeaderComponent groupHeaderComponent) {
            if (groupHeaderComponent.canFlag(betaListeningValue, mouseY)) {
               BetaListening.this.betaListeningBooleanMap.put(groupHeaderComponent.keybindScissorText, !BetaListening.this.betaListeningBooleanMap.getOrDefault(groupHeaderComponent.keybindScissorText, false));
               return true;
            } else {
               return false;
            }
         } else if (this.betaText != null && BetaListening.this.getAmount(this.betaText) < 0.5) {
            return false;
         } else if (this.betaObject instanceof RenderBeta renderBeta) {
            return renderBeta.canFlag(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof RendererPress rendererPress) {
            return rendererPress.canTime(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof IntegerFlag integerFlag) {
            return integerFlag.canFlag(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof FlagHandle flagHandle) {
            return flagHandle.canFlag(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof MinmaxHandle minmaxHandle) {
            return minmaxHandle.canMinmaxFlag(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof ScissorDisable scissorDisable) {
            return scissorDisable.canAmount(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof MaxRenderer maxRenderer) {
            return maxRenderer.canRendererFont(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof ScissorMax scissorMax) {
            return scissorMax.canFlagTime(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof SearchEdit searchEdit) {
            return searchEdit.canOpenCluster(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            return playersClear.canIconsClear(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
            return configShare.onMouseClicked(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof ThemeWhole themeWhole) {
            return themeWhole.canTheme(betaListeningValue, mouseY, button);
         } else if (this.betaObject instanceof RadioCom radioCom) {
            return radioCom.canFlag(betaListeningValue, mouseY, button);
         } else {
            return this.betaObject instanceof ListeningGlfw listeningGlfw ? listeningGlfw.canApi(betaListeningValue, mouseY, button) : false;
         }
      }

      void handleForDoubleInt(double settingComponentValue, double minmaxValue, int button) {
         if (this.betaObject instanceof IntegerFlag integerFlag) {
            integerFlag.handleFlagForDoubleInt(settingComponentValue, minmaxValue, button);
         } else if (this.betaObject instanceof FlagHandle flagHandle) {
            flagHandle.handleFlagForDoubleInt(settingComponentValue, minmaxValue, button);
         } else if (this.betaObject instanceof MinmaxHandle minmaxHandle) {
            minmaxHandle.handleMinmaxFlag(settingComponentValue, minmaxValue, button);
         } else if (this.betaObject instanceof ScissorMax scissorMax) {
            scissorMax.handleFlag(settingComponentValue, minmaxValue, button);
         } else if (this.betaObject instanceof SearchEdit searchEdit) {
            searchEdit.handleAmountThumb(settingComponentValue, minmaxValue, button);
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            playersClear.handleThumbAmount(settingComponentValue, minmaxValue, button);
         } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
            configShare.onMouseDragged(settingComponentValue, minmaxValue, button);
         }
      }

      boolean canFlag(double settingComponentValue, double heightAmount, double keybindBindValue) {
         if (this.betaObject instanceof SearchEdit searchEdit) {
            return searchEdit.canAmountCluster(settingComponentValue, heightAmount, keybindBindValue);
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            return playersClear.canBarAdded(settingComponentValue, heightAmount, keybindBindValue);
         } else {
            return this.betaObject instanceof ConfigBrowserPanel configShare ? configShare.onMouseScrolled(settingComponentValue, heightAmount, keybindBindValue) : false;
         }
      }

      boolean canFlag(int settingComponentValue, int scancode, int modifiers) {
         if (this.betaObject instanceof MaxRenderer maxRenderer) {
            return maxRenderer.canMaxTime(settingComponentValue, scancode, modifiers);
         } else if (this.betaObject instanceof ScissorMax scissorMax) {
            return scissorMax.canFlag(settingComponentValue, scancode, modifiers);
         } else if (this.betaObject instanceof SearchEdit searchEdit) {
            return searchEdit.canAppendFocus(settingComponentValue, scancode, modifiers);
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            return playersClear.canAppendIcons(settingComponentValue, scancode, modifiers);
         } else {
            return this.betaObject instanceof ConfigBrowserPanel configShare ? configShare.onKeyPressed(settingComponentValue, scancode, modifiers) : false;
         }
      }

      void render(DrawContext context) {
         if (this.betaObject instanceof SearchEdit searchEdit) {
            searchEdit.renderSwitchSelected(context);
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            playersClear.renderFlashCopied(context);
         } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
            configShare.renderTooltip(context);
         }
      }

      void update() {
         if (this.betaObject instanceof MaxRenderer maxRenderer) {
            maxRenderer.handleMaxTime(false);
         } else if (this.betaObject instanceof ScissorMax scissorMax) {
            scissorMax.closePopup();
         } else if (this.betaObject instanceof PlayersClear playersClear) {
            playersClear.updateIconsClear();
         } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
            configShare.clearInputFocus();
         }
      }

      /**
       * Closes this component's popup if one is open (color picker, dropdown,
       * focused text input). @return true when a popup was open and got closed.
       */
      boolean closePopupIfOpen() {
         if (this.betaObject instanceof ScissorMax scissorMax && scissorMax.isScissorDisableActive()) {
            scissorMax.closePopup();
            return true;
         } else if (this.betaObject instanceof MaxRenderer maxRenderer && maxRenderer.isFlag()) {
            maxRenderer.handleMaxTime(false);
            return true;
         } else {
            return false;
         }
      }

      int getBetaText() {
         if (this.betaObject instanceof BetaListening.GroupHeaderComponent) {
            return 15;
         } else {
            int betaFactor;
            if (this.betaObject instanceof ScissorMax scissorMax) {
               betaFactor = scissorMax.getTimeFlag();
            } else if (this.betaObject instanceof SearchEdit searchEdit) {
               betaFactor = searchEdit.getValue();
            } else if (this.betaObject instanceof PlayersClear playersClear) {
               betaFactor = playersClear.getTime();
            } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
               betaFactor = configShare.getContentHeight();
            } else if (this.betaObject instanceof ThemeWhole themeWhole) {
               betaFactor = themeWhole.getValueInt();
            } else if (this.betaObject instanceof RadioCom radioCom) {
               betaFactor = radioCom.getPlaylistsStations();
            } else {
               betaFactor = this.componentHeight;
            }

            return this.betaText != null ? (int)Math.round(betaFactor * BetaListening.this.getAmount(this.betaText)) : betaFactor;
         }
      }

      void renderBetaText(DrawContext context, int betaValue, int mouseY) {
         if (this.betaObject instanceof PressOpen pressOpen) {
            pressOpen.renderPressStart(context, betaValue, mouseY);
         } else if (!(this.betaObject instanceof BetaListening.GroupHeaderComponent)) {
            if (this.betaText == null || !(BetaListening.this.getAmount(this.betaText) < 0.02)) {
               if (this.betaObject instanceof RenderBeta renderBeta) {
                  renderBeta.renderTimeRenderer(context, betaValue, mouseY);
               } else if (this.betaObject instanceof RendererPress rendererPress) {
                  rendererPress.renderTimeRenderer(context, betaValue, mouseY);
               } else if (this.betaObject instanceof IntegerFlag integerFlag) {
                  integerFlag.renderRendererFont(context, betaValue, mouseY);
               } else if (this.betaObject instanceof FlagHandle flagHandle) {
                  flagHandle.renderTimeRenderer(context, betaValue, mouseY);
               } else if (this.betaObject instanceof MinmaxHandle minmaxHandle) {
                  minmaxHandle.renderMinmaxTime(context, betaValue, mouseY);
               } else if (this.betaObject instanceof ScissorDisable scissorDisable) {
                  scissorDisable.renderTextTime(context, betaValue, mouseY);
               } else if (this.betaObject instanceof MaxRenderer maxRenderer) {
                  maxRenderer.renderMaxRelease(context, betaValue, mouseY);
               } else if (this.betaObject instanceof ScissorMax scissorMax) {
                  scissorMax.renderScissorDisable(context, betaValue, mouseY);
               } else if (this.betaObject instanceof SearchEdit searchEdit) {
                  searchEdit.renderEditSelected(context, betaValue, mouseY);
               } else if (this.betaObject instanceof PlayersClear playersClear) {
                  playersClear.render(context, betaValue, mouseY);
               } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
                  configShare.renderPanel(context, betaValue, mouseY);
               } else if (this.betaObject instanceof ThemeWhole themeWhole) {
                  themeWhole.renderPaletteWhole(context, betaValue, mouseY);
               } else if (this.betaObject instanceof RadioCom radioCom) {
                  radioCom.renderPlaylistsReload(context, betaValue, mouseY);
               } else if (this.betaObject instanceof ListeningGlfw listeningGlfw) {
                  listeningGlfw.renderListeningRelease(context, betaValue, mouseY);
               }
            }
         }
      }

      void handle(int settingComponentValue, int editClusterValue, int width) {
         int betaText = this.getBetaText();
         if (this.betaObject instanceof PressOpen pressOpen) {
            pressOpen.handleBuilderMatrix(settingComponentValue, editClusterValue, width, betaText);
         } else if (this.betaObject instanceof BetaListening.GroupHeaderComponent groupHeaderComponent) {
            groupHeaderComponent.handle(settingComponentValue, editClusterValue, width);
         } else {
            if (this.betaObject instanceof RenderBeta renderBeta) {
               renderBeta.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof RendererPress rendererPress) {
               rendererPress.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof IntegerFlag integerFlag) {
               integerFlag.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof FlagHandle flagHandle) {
               flagHandle.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof MinmaxHandle minmaxHandle) {
               minmaxHandle.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof ScissorDisable scissorDisable) {
               scissorDisable.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof MaxRenderer maxRenderer) {
               maxRenderer.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof ScissorMax scissorMax) {
               scissorMax.handle(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof SearchEdit searchEdit) {
               searchEdit.handleEditSelected(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof PlayersClear playersClear) {
               playersClear.handleFriendsUser(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof ConfigBrowserPanel configShare) {
               configShare.setLayout(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof ThemeWhole themeWhole) {
               themeWhole.handlePaletteWhole(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof RadioCom radioCom) {
               radioCom.handlePlaylistsReload(settingComponentValue, editClusterValue, width, betaText);
            } else if (this.betaObject instanceof ListeningGlfw listeningGlfw) {
               listeningGlfw.handleListening(settingComponentValue, editClusterValue, width, betaText);
            }
         }
      }

      boolean isBetaObject() {
         return this.betaObject instanceof MaxRenderer maxRenderer && maxRenderer.isFlag();
      }

      SettingComponent(Object object, int value) {
         this.betaObject = object;
         this.componentHeight = value;
      }
   }
}
