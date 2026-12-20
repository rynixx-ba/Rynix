package com.zyrix.client.gui;

import com.zyrix.client.ZyrixClient;
import com.zyrix.client.config.FavoriteModuleStore;
import com.zyrix.client.config.SidebarPanel;
import com.zyrix.client.render.BetaListening;
import com.zyrix.client.render.BindPill;
import com.zyrix.client.render.CardMatrixUtils;
import com.zyrix.client.render.ClampMatrixUtils;
import com.zyrix.client.render.ZyrixRoundedUtils;
import com.zyrix.client.render.DynMappableUtils;
import com.zyrix.client.render.HalloweenMatrixUtils;
import com.zyrix.client.render.HelloTime;
import com.zyrix.client.render.KawaseGpu;
import com.zyrix.client.render.MatrixClearUtils;
import com.zyrix.client.render.MatrixEspUtils;
import com.zyrix.client.render.MatrixIdentifierUtils;
import com.zyrix.client.render.RenderMatrixUtilsAmount;
import com.zyrix.client.render.RenderMatrixUtilsRelease;
import com.zyrix.client.render.SnowVertexUtils;
import com.zyrix.client.render.VertexTextureFont;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import com.zyrix.client.categories.theme.ThemeCustomizer;
import ai.auth.Module;
import com.zyrix.client.utils.AutoYourUtils;
import com.zyrix.client.utils.ConstAmountUtils;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.MinecraftBotUtils;
import com.zyrix.client.utils.PngIcons;
import com.zyrix.client.utils.QuintBounceType;
import com.zyrix.client.utils.QuintScissor;



public class MatrixMatricesScreen extends Screen implements ScreenGuiApi, GuiClickApi {
   private double animatedScrollOffset;
   private String lowerCase;
   private final MatrixStack matrixStack;
   private int mouseScrolledCount;
   private double scrollbarFadeProgress;
   private int cachedWidth;
   private static int peakSampleCount;
   private static long peakSampleNanos;
   private int clientZyrixValue;
   private BindPill bindPill;
   private static boolean matrixMatricesActive = false;
   private boolean panelHovered;
   private final QuintScissor matrixMatricesQuintScissor;
   private static int samplerCount;
   private static long matrixMatricesCount;
   private final MatrixZyrix matrixZyrix;
   private long nanoTimeTgtBot;
   private Module next;
   private float matrixMatricesAmount;
   private HelloTime helloTime;
   private SidebarPanel logoProfile;
   private static boolean introTriggered = false;

   /** Kynex BloomPoolMixin seam: re-arm the frosted blur chain on every ClickGUI open. */
   public static void resetGlassIntro() {
      introTriggered = false;
   }

   private int cachedHeight;
   private static int samplerAccumulatedMs;
   private float smoothedScrollPx;
   private ResetLock resetLock;
   private boolean zyrixMatrixActive;
   private static boolean firstRenderDone;
   private boolean mouseClickedActive;
   private PngIcons instance;
   private boolean pendingRelayout;
   private int favoritesVersion;
   private BotTgt botTgt;
   private String matrixMatricesText;
   private final List<BetaListening> lowerCaseBetaListeningList;
   private boolean clientZyrixFlag = false;
   private final Map<IconsPngType, List<BetaListening>> clientZyrixMap = new HashMap<>();
   private static final int DOCK_GAP = 6;
   private static final int DOCK_PADDING = 6;
   private static final int DOCK_WIDTH = 247;
   private static final int DOCK_HEIGHT = 360;
   private final Map<Module, BetaListening> dockedPanelCards = new IdentityHashMap<>();
   private BetaListening dockedPanel;
   private boolean dockedPanelWasPending;
   private double dockedScroll;
   private int dockedScrollTarget;
   private float dockShiftX;
   // Scratch buffers reused by the render / input paths so no per-frame allocations
   // happen inside render(), mouseClicked() or mouseDragged() (getAmountMax results,
   // the combined card list of getAllCards()).
   private final int[] scrollbarBoundsScratch = new int[6];
   private final ArrayList<BetaListening> allCardsScratch = new ArrayList<>();

   // ===== Unified ClickGUI header: one header strip inside the top of the frame
   // (Hello, <player> left, live FPS | Ping | HH:mm center, one Search box right)
   // plus the All | Enabled | Pinned filter pill band above the module list. =====
   /** Height of the dark outer container pill that wraps the three filter pills. */
   private static final int PILL_CONTAINER_HEIGHT = 22;
   /** Height of each filter pill inside the outer container (2px vertical padding). */
   private static final int PILL_INNER_HEIGHT = 18;
   /** Equal left / right padding of the outer container around the three pills. */
   private static final int PILL_CONTAINER_PAD_X = 5;
   /** Vertical spacing between the bottom of the filter bar and the module grid. */
   private static final int PILL_BOTTOM_GAP = 5;
   /** Total vertical space the All | Enabled | Pinned band reserves above the
    * module list: the 22px outer container pill plus a 5px gap to the grid. */
   private static final int PILL_BAR_HEIGHT = PILL_CONTAINER_HEIGHT + PILL_BOTTOM_GAP;
   // Kynex top-bar text: crisp light gray (#CBD5E1), dimmed variant #94A3B8.
   private static final Color TOP_BAR_TEXT = new Color(0xFFCBD5E1, true);
   private static final Color TOP_BAR_DIM = new Color(0xFF94A3B8, true);
   // Filter modes of the pill band: 0 = All, 1 = Enabled, 2 = Pinned.
   private int topBarFilterMode;
   // Live pill counts (All / Enabled / Pinned), refreshed once per frame.
   private int topBarCountAll;
   private int topBarCountEnabled;
   private int topBarCountPinned;
   // Category order used by the per-frame filter loop (plain list.get, no iterator).
   private List<IconsPngType> topBarCategoryList = List.of();
   // Rendered bounds of the interactive filter pills (hit-tested on click).
   private final float[] topBarPillBounds = new float[12];
   // Cached pill strings and measured widths: rebuilt only when the count they
   // show changes, so no per-frame text concatenation or metric allocation happens.
   private final String[] topBarPillTexts = new String[3];
   private final float[] topBarPillWidths = new float[3];
   private final int[] topBarPillCounts = new int[]{-1, -1, -1};
   // Identity set reused by applyTopBarFilter() so the pinned counter counts
   // every UNIQUE module exactly once per frame (cleared, never reallocated).
   private final IdentityHashMap<Module, Boolean> topBarPinnedSeen = new IdentityHashMap<>();

   // ===== Kynex glassmorphism bottom bar: the 7 live glass pills =====
   /** Height of the pill strip reserved at the bottom of the window. */
   private static final int GLASS_BAR_HEIGHT = 24;
   /** Height of a single glass pill. */
   private static final float GLASS_PILL_HEIGHT = 16.0F;
   /** Gap between neighboring glass pills. */
   private static final float GLASS_PILL_GAP = 5.0F;
   /** The 7 Kynex glassmorphism toggle labels, bottom-bar order. */
   private static final String[] GLASS_PILL_LABELS = new String[]{
      "Always", "Acrylic", "Gradient", "Sharp Glass", "Accent", "Border Glow", "Window Shadow"
   };
   /** Text widths of the pill labels (measured once, font never changes). */
   private final float[] glassPillTextWidths = new float[GLASS_PILL_LABELS.length];
   /** Rendered pill bounds {x, y, w, h} per pill, filled by renderGlassPills. */
   private final float[] glassPillBounds = new float[GLASS_PILL_LABELS.length * 4];
   /** Live hover index of the pill strip (-1 = none). */
   private int glassPillHoverIndex = -1;
   /** Render bounds of the top-right accent chip that jumps to the Theme tab. */
   private final float[] accentChipBounds = new float[4];

   private long tgtBotValue;
   private double mouseClickedAmount;
   private float contentOffsetY;
   private static long timeMillis;

   private boolean isZyrixMatrix() {
      return this.zyrixMatrixActive || this.matrixZyrix.isFlag() || RenderMatrixUtilsAmount.isFlag2();
   }

   @Override
   public boolean mouseClicked(Click click, boolean mouseClickedFlag) {
      if (!this.zyrixMatrixActive && !this.matrixZyrix.isFlag() && RenderMatrixUtilsAmount.isFlag()) {
         return true;
      } else if (this.isZyrixMatrix()) {
         return true;
      } else {
         double widthAmount = this.getWidthAmount(click.x());
         double heightAmount = this.getHeightAmount(click.y());
         int button = click.button();
         // The glassmorphism bottom pills and the accent chip own their clicks
         // before any header or module card logic runs.
         if (this.handleGlassPillClick(widthAmount, heightAmount, button)) {
            return true;
         }

         if (this.handleAccentChipClick(widthAmount, heightAmount, button)) {
            return true;
         }

         // All | Enabled | Pinned filter pills own their clicks before any
         // header or module card logic runs.
         if (this.handleFilterPillClick(widthAmount, heightAmount, button)) {
            return true;
         }

         if (!this.isPillLock() && this.helloTime.canIconsClear(widthAmount, heightAmount)) {
            for (BetaListening betaListening : this.getAllCards()) {
               betaListening.updateKeybindScissorSettingCompone();
            }

            if (this.bindPill != null) {
               this.bindPill.updateListenIcons2();
            }

            this.helloTime.canIconsClear(widthAmount, heightAmount, button);
            return true;
         } else {
            for (BetaListening getTgtBotItem : this.getAllCards()) {
               if (getTgtBotItem.isListeningGlfw()) {
                  // In-card clicks keep binding mouse buttons as the key; a click
                  // outside the listening card cancels only that popup (never the GUI).
                  if (button >= 0 && button <= 7 && getTgtBotItem.isCardBoundsHit(widthAmount, heightAmount)) {
                     getTgtBotItem.handleListeningGlfwForInt(button);
                  } else {
                     getTgtBotItem.updateListeningGlfw();
                  }

                  return true;
               }
            }

            if (this.isPillBind() && this.bindPill.isListen()) {
               if (button >= 0 && button <= 7) {
                  this.bindPill.handlePillBind(button);
               } else {
                  this.bindPill.updateListen();
               }

               return true;
            } else if (ClampMatrixUtils.canButtonClamp(button)) {
               return true;
            } else {
               if (this.bindPill != null && (!this.isPillBind() || !this.canClientZyrix(widthAmount, heightAmount))) {
                  this.bindPill.updateListenIcons2();
               }

               int[] clientZyrix = this.getClientZyrix();
               if (clientZyrix != null && button == 0) {
                  int mouseClickedValue = clientZyrix[0];
                  int mouseClickedValue2 = clientZyrix[1];
                  int mouseClickedValue3 = clientZyrix[2];
                  int mouseClickedValue4 = clientZyrix[3];
                  int mouseClickedValue5 = clientZyrix[4];
                  int mouseClickedValue6 = clientZyrix[5];
                  if (widthAmount > mouseClickedValue - 1 && widthAmount <= mouseClickedValue + mouseClickedValue4 + 2 && heightAmount >= mouseClickedValue2 && heightAmount <= mouseClickedValue2 + mouseClickedValue3) {
                     if (heightAmount >= mouseClickedValue5 && heightAmount <= mouseClickedValue5 + mouseClickedValue6) {
                        this.mouseClickedActive = true;
                        this.mouseClickedAmount = heightAmount - mouseClickedValue5;
                     } else {
                        this.mouseClickedAmount = mouseClickedValue6 / 2.0;
                        this.handleMax(heightAmount - this.mouseClickedAmount, mouseClickedValue2, mouseClickedValue3, mouseClickedValue6);
                        this.animatedScrollOffset = this.mouseScrolledCount;
                        this.mouseClickedActive = true;
                     }

                     return true;
                  }
               }

               BetaListening next = this.getNext();
               if (next != null) {
                  next.canFlagListening(widthAmount, heightAmount, button);
                  return true;
               } else if (this.canDockedPanel(widthAmount, heightAmount)) {
                  this.dockedPanel.canFlagListening(widthAmount, heightAmount, button);
                  return true;
               } else if (this.logoProfile.canConsumeClick(widthAmount, heightAmount, button)) {
                  return true;
               } else if (this.helloTime.canIconsClear(widthAmount, heightAmount, button)) {
                  return true;
               } else if (!this.canClientZyrix(widthAmount, heightAmount)) {
                  return false;
               } else if (this.isLockTheme()) {
                  return this.resetLock.canAmount(widthAmount, heightAmount + this.contentOffsetY, button);
               } else if (this.isPillBind()) {
                  return this.bindPill.canIconsClear(widthAmount, heightAmount + this.contentOffsetY, button);
               } else if (this.isTgtBots()) {
                  return this.botTgt.canMatrixScissor(widthAmount, heightAmount, button);
               } else {
                  long nanoTime = System.nanoTime();

                  for (BetaListening betaListening3 : this.getTgtBot()) {
                     if ((betaListening3.getNanoTimeNano() == 0L || !betaListening3.isBetaBadgeVisible() || !((nanoTime - betaListening3.getNanoTimeNano()) / 1000000.0 < 75.0))
                        && betaListening3.canFlagListening(widthAmount, heightAmount, button)) {
                        if (betaListening3.isListeningPending()) {
                           this.handleClientZyrix(betaListening3);
                        }

                        this.instance.handle(betaListening3.getNext().getCategory(), betaListening3.isListeningPending());
                        this.updateMax();
                        return true;
                     }
                  }

                  return false;
               }
            }
         }
      }
   }

   @Override
   public boolean keyPressed(KeyInput keyInput) {
      if (!this.zyrixMatrixActive && !this.matrixZyrix.isFlag()) {
         int pressedValue = RenderMatrixUtilsAmount.getValue(keyInput.key());
         if (pressedValue == 1) {
            return true;
         }
      }

      if (this.isZyrixMatrix()) {
         return true;
      } else {
         int iconsClearValue = keyInput.key();
         int scancode = keyInput.scancode();
         int modifiers = keyInput.modifiers();
         boolean clearModulesFlag = this.helloTime.getClearIcons().isClearModulesFlag();
         // Popup input consumption: while any keybind is listening or a color
         // picker / dropdown popup is open, ESC closes only that popup —
         // never the whole ClickGUI.
         if ((iconsClearValue == 256 || iconsClearValue == 259) && this.handlePopupEscape()) {
            return true;
         }

         // Unified header search: Ctrl+K / Ctrl+F focuses the single Search box of
         // the header, and while it is focused EVERY key event is consumed so
         // typing W / A / S / D / E never moves the player or opens the inventory.
         // ESC clears the search text first (ClearIcons), the next ESC drops the
         // focus and only the one after that closes the ClickGUI.
         if ((iconsClearValue == 75 || iconsClearValue == 70) && (modifiers & 2) != 0) {
            this.helloTime.getClearIcons().focusSearch();
            return true;
         }

         if (clearModulesFlag) {
            // Consume every remaining key press while the search box is focused.
            this.helloTime.canIconsClear(iconsClearValue, scancode, modifiers);
            return true;
         } else {
            BetaListening next = this.getNext();
            if (next != null) {
               next.canAnywayFlag(iconsClearValue, scancode, modifiers);
               return true;
            } else if (this.helloTime.canIconsClear(iconsClearValue, scancode, modifiers)) {
               if (this.bindPill != null) {
                  this.bindPill.updateListenIcons2();
               }

               return true;
            } else if (!clearModulesFlag && this.isPillBind() && this.bindPill.isListen()) {
               this.bindPill.handlePillBindForInt(iconsClearValue);
               return true;
            } else if (this.isPillBind() && this.bindPill.canIconsClear(iconsClearValue, scancode, modifiers)) {
               return true;
            } else {
               for (BetaListening betaListening : this.getAllCards()) {
                  if (!clearModulesFlag && betaListening.isListeningGlfw()) {
                     betaListening.handleListeningGlfw(iconsClearValue);
                     return true;
                  }

                  if (betaListening.canAnywayFlag(iconsClearValue, scancode, modifiers)) {
                     return true;
                  }
               }

               if (this.isTgtBots() && !clearModulesFlag && this.botTgt.canMaxScissor(iconsClearValue, modifiers)) {
                  return true;
               } else if (iconsClearValue == 256) {
                  this.close();
                  return true;
               } else {
                  return false;
               }
            }
         }
      }
   }

   private void renderClientZyrix(DrawContext context, int clientZyrixValue, int randomValue, float peekFactor) {
      int peekValue = clientZyrixValue + this.clientZyrixValue + 12;
      int peekBound = 620 - this.clientZyrixValue - 18;
      int matrixStackValue = randomValue + 6;
      short materialFactor = 348;
      TwoDidUtils.renderMinPeek(context, 0, peekValue, matrixStackValue, peekBound, materialFactor, 7.0F, peekFactor);
   }

   private static float getAmount(float matrixMatricesLimit) {
      return matrixMatricesLimit < 0.0F ? 0.0F : (matrixMatricesLimit > 1.0F ? 1.0F : matrixMatricesLimit);
   }

   @Override
   public void removed() {
      super.removed();
      if (this.botTgt != null) {
         this.botTgt.updateRenderMatrix();
      }

      RenderMatrixUtilsAmount.updateRenderMatrix();
      if (!this.zyrixMatrixActive) {
         ClampMatrixUtils.updateFramePanels();
      }
   }

   private boolean isLockTheme() {
      return !this.isLowerCase() && this.resetLock != null && this.instance.getIconsPngType() == IconsPngType.THEME;
   }

   public void updateFlag() {
      this.pendingRelayout = true;
   }

   @Override
   public void renderBackground(DrawContext context, int backgroundValue, int backgroundValue2, float backgroundValue3) {
   }

   private void updateMax() {
      this.handleClientZyrix(BetaListening.getAmount(this.animatedScrollOffset));
   }

   private static float getAmountForFloat(float matrixMatricesValue) {
      matrixMatricesValue = getAmount(matrixMatricesValue);
      float matrixMatricesFactor = 1.0F - matrixMatricesValue;
      return 1.0F - matrixMatricesFactor * matrixMatricesFactor * matrixMatricesFactor;
   }

   private double getHeightAmount(double heightValue) {
      return super.height / 2.0 + (heightValue - super.height / 2.0) / this.matrixMatricesAmount;
   }

   private int getValue() {
      // 316 = the module list viewport; the All | Enabled | Pinned pill band eats
      // PILL_BAR_HEIGHT and the glassmorphism bottom bar eats GLASS_BAR_HEIGHT
      // of it so the scroll range shrinks consistently.
      return 316 - PILL_BAR_HEIGHT - GLASS_BAR_HEIGHT;
   }

   private boolean isTgtBots() {
      return !this.isLowerCase() && this.botTgt != null && this.instance.getIconsPngType() == IconsPngType.BOTS;
   }

   private void updateTgtBot() {
      long nanoTime = System.nanoTime();
      this.nanoTimeTgtBot = nanoTime;
      this.tgtBotValue = nanoTime;
      if (this.isTgtBots()) {
         this.botTgt.updateTimeMax();
      } else {
         boolean tgtBotFlag = this.isFlag();
         int tgtBotCounter = 0;

         for (BetaListening betaListening : this.getTgtBot()) {
            if (betaListening.isKeybindBindActive()) {
               double tgtBotValue = tgtBotFlag ? 0.0 : Math.min(tgtBotCounter, 16) * 26.0;
               tgtBotCounter++;
               betaListening.handleTimeFlag(nanoTime + (long)(tgtBotValue * 1000000.0), true);
            }
         }
      }
   }

   private void updateResolutionChanged() {
      super.close();
      Module.mc.onResolutionChanged();
   }

   /**
    * Scrollbar geometry of the current content list, filled into a reusable scratch
    * buffer: {trackX, trackY, trackHeight, thumbWidth, thumbY, thumbHeight}, or null
    * when the list is shorter than the viewport. Called from render() and from mouse
    * click / drag handlers, so it must not allocate per call.
    */
   private int[] getAmountMax(int matrixMatricesValue, int matrixMatricesValue2, int constValue, int matrixMatricesValue4) {
      int matrixMatricesDivisor = this.getMax();
      if (matrixMatricesDivisor <= 0) {
         return null;
      } else {
         int pillLock = this.getPillLock();
         byte matrixMatricesValue5 = 3;
         int matrixMatricesValue6 = matrixMatricesValue + constValue + 1;
         int matrixMatricesValue7 = matrixMatricesValue2 + 6;
         int matrixMatricesFactor = matrixMatricesValue4 - 12;
         int max8 = Math.max(24, (int)((double)matrixMatricesValue4 / pillLock * matrixMatricesFactor));
         double max2 = Math.max(0.0, Math.min(1.0, this.animatedScrollOffset / matrixMatricesDivisor));
         this.smoothedScrollPx = (float)(matrixMatricesValue7 + max2 * (matrixMatricesFactor - max8));
         int[] amountMax = this.scrollbarBoundsScratch;
         int round = Math.round(this.smoothedScrollPx);
         amountMax[0] = matrixMatricesValue6;
         amountMax[1] = matrixMatricesValue7;
         amountMax[2] = matrixMatricesFactor;
         amountMax[3] = matrixMatricesValue5;
         amountMax[4] = round;
         amountMax[5] = max8;
         return amountMax;
      }
   }

   @Override
   public boolean charTyped(CharInput charInput) {
      RenderMatrixUtilsAmount.update();
      if (this.isZyrixMatrix()) {
         return true;
      } else if (this.helloTime.getClearIcons().isClearModulesFlag()) {
         // While the unified header search is focused, every typed character
         // goes into it - nothing ever reaches the game or the module cards.
         this.helloTime.canIconsClear((char)charInput.codepoint(), charInput.modifiers());
         return true;
      } else {
         char codepoint = (char)charInput.codepoint();
         int modifiers = charInput.modifiers();
         if (this.helloTime.getClearIcons().isClearModulesFlag() && this.helloTime.canIconsClear(codepoint, modifiers)) {
            return true;
         } else {
            BetaListening next = this.getNext();
            if (next != null) {
               next.canFlag(codepoint, modifiers);
               return true;
            } else if (this.helloTime.canIconsClear(codepoint, modifiers)) {
               return true;
            } else if (this.isPillBind() && this.bindPill.canIconsClear(codepoint, modifiers)) {
               return true;
            } else {
               for (BetaListening betaListening : this.getAllCards()) {
                  if (betaListening.canFlag(codepoint, modifiers)) {
                     return true;
                  }
               }

               return false;
            }
         }
      }
   }

   private static boolean canSocialsTheme(IconsPngType iconsPngType) {
      return iconsPngType == IconsPngType.SETTING || iconsPngType == IconsPngType.CONFIGS || iconsPngType == IconsPngType.THEME || iconsPngType == IconsPngType.SOCIALS;
   }

   @Override
   public void close() {
      if (!this.zyrixMatrixActive) {
         this.zyrixMatrixActive = true;
         PngIcons.getInstance().clearOpenStates();
         matrixMatricesActive = true;
         this.mouseClickedActive = false;
         this.matrixMatricesQuintScissor.setValue(ClampMatrixUtils.isFramePanelsFramePanelsActive() ? 380 : 240);
         this.matrixMatricesQuintScissor.handleAmountTime(0.0);
      }
   }

   private void renderAmountMax(DrawContext context, int matrixMatricesValue, int matrixMatricesValue2, int constValue, int matrixMatricesValue4, int matrixMatricesLimit, int heightValue) {
      int[] amountMax = this.getAmountMax(matrixMatricesValue, matrixMatricesValue2, constValue, matrixMatricesValue4);
      if (amountMax == null) {
         this.scrollbarFadeProgress = 0.0;
      } else {
         int matrixMatricesValue5 = amountMax[0];
         int matrixMatricesValue6 = amountMax[1];
         int matrixMatricesValue7 = amountMax[2];
         int matrixMatricesValue8 = amountMax[3];
         int matrixMatricesValue9 = amountMax[4];
         int materialFactor = amountMax[5];
         boolean matrixMatricesFlag = matrixMatricesLimit >= matrixMatricesValue + constValue - 2 && matrixMatricesLimit <= matrixMatricesValue + constValue + 6 && heightValue >= matrixMatricesValue2 && heightValue <= matrixMatricesValue2 + matrixMatricesValue4;
         boolean matrixMatricesFlag2 = this.mouseClickedActive || matrixMatricesLimit > matrixMatricesValue5 - 1 && matrixMatricesLimit <= matrixMatricesValue5 + matrixMatricesValue8 + 2 && heightValue >= matrixMatricesValue9 && heightValue <= matrixMatricesValue9 + materialFactor;
         long nanoTime = System.nanoTime();
         if (this.mouseClickedActive || matrixMatricesFlag || Math.abs(this.animatedScrollOffset - this.mouseScrolledCount) > 0.5) {
            this.tgtBotValue = nanoTime;
         }

         boolean matrixMatricesFlag3 = nanoTime - this.tgtBotValue < 900000000L;
         this.scrollbarFadeProgress = MatrixIdentifierUtils.getAmount(this.scrollbarFadeProgress, matrixMatricesFlag3 ? 1.0 : 0.0, matrixMatricesFlag3 ? 18.0 : 5.0, MatrixClearUtils.getAmount());
         if (!(this.scrollbarFadeProgress < 0.01)) {
            int matrixStackValue = matrixMatricesFlag2 ? CardMatrixUtils.getReleaseRight(0.75) : 872415231;
            float configsLikeValue = (float)BetaListening.getAmount(this.smoothedScrollPx);
            float panelOverlay = ZyrixRoundedUtils.getPanelOverlay((float)this.scrollbarFadeProgress);

            try {
               MatrixPeekUtilsRender.renderMatrixPeek(context, matrixMatricesValue5 + 1, configsLikeValue, matrixMatricesValue8 - 1, materialFactor, (matrixMatricesValue8 - 1) / 2.0F, matrixStackValue);
            } finally {
               ZyrixRoundedUtils.handlePanelOverlay(panelOverlay);
            }
         }
      }
   }

   private int getMax() {
      return Math.max(0, this.getPillLock() - this.getValue());
   }

   private int[] getClientZyrix() {
      int clientZyrixValue = (super.height - 360) / 2;
      int clientZyrixValue2 = (super.width - 620) / 2;
      int matrixMatricesValue = clientZyrixValue2 + this.clientZyrixValue + 12;
      int clientZyrixValue4 = clientZyrixValue + 6 + 28 + 4 + PILL_BAR_HEIGHT;
      int constValue = 620 - this.clientZyrixValue - 18;
      int clientZyrixValue6 = this.getValue();
      return this.getAmountMax(matrixMatricesValue, clientZyrixValue4, constValue, clientZyrixValue6);
   }

   @Override
   public boolean mouseReleased(Click click) {
      RenderMatrixUtilsAmount.update();
      if (ClampMatrixUtils.canPanelsButton(click.button())) {
         return true;
      } else if (this.isZyrixMatrix()) {
         return true;
      } else if (this.mouseClickedActive) {
         this.mouseClickedActive = false;
         return true;
      } else {
         double widthAmount = this.getWidthAmount(click.x());
         double heightAmount = this.getHeightAmount(click.y());
         int button = click.button();
         if (this.isTgtBots()) {
            this.botTgt.handleRenderMatrixForDoubleInt(widthAmount, heightAmount, button);
            return true;
         } else if (this.isLockTheme()) {
            this.resetLock.handleScissorMusic(widthAmount, heightAmount + this.contentOffsetY, button);
            return true;
         } else if (this.isPillBind()) {
            this.bindPill.handleForDoubleInt(widthAmount, heightAmount + this.contentOffsetY, button);
            return true;
         } else {
            double mouseReleasedValue = heightAmount;

            for (BetaListening betaListening : this.getAllCards()) {
               betaListening.handleFlagForDoubleInt(widthAmount, mouseReleasedValue, button);
            }

            return this.isPillLock();
         }
      }
   }

   private boolean isFlag() {
      return !this.isLowerCase() && canSocialsTheme(this.instance.getIconsPngType());
   }

   private int getPillLock() {
      if (this.isLockTheme()) {
         return 0 + this.resetLock.getValue();
      } else if (this.isPillBind()) {
         return 0 + this.bindPill.getTabsPanelWidth();
      } else if (this.isTgtBots()) {
         return this.getValue();
      } else {
         var tgtBot = this.getTgtBot();
         if (tgtBot.isEmpty()) {
            return 0;
         } else {
            boolean pillLockFlag = this.isFlag();
            double pillLockTotal = 0.0;
            double apiPutBound = 0.0;
            int pillLockCounter = 0;

            for (BetaListening betaListening : tgtBot) {
               if (betaListening.isKeybindBindActive()) {
                  double amountFlagOffset = betaListening.getAmountFlagListeningActive() + 4.0;
                  if (pillLockFlag) {
                     pillLockTotal += amountFlagOffset;
                  } else if (pillLockCounter % 2 == 0) {
                     pillLockTotal += amountFlagOffset;
                  } else {
                     apiPutBound += amountFlagOffset;
                  }

                  pillLockCounter++;
               }
            }

            return 0 + (int)Math.ceil(Math.max(0.0, (pillLockFlag ? pillLockTotal : Math.max(pillLockTotal, apiPutBound)) - 4.0));
         }
      }
   }

   @Override
   public boolean shouldPause() {
      return false;
   }

   private void handleLowerCase(String lowerCaseText) {
      String lowerCase = lowerCaseText.toLowerCase().trim();
      boolean lowerCaseFlag = !this.lowerCase.isEmpty();
      this.lowerCase = lowerCase;
      var arrayList = new ArrayList<>(this.lowerCaseBetaListeningList);
      this.lowerCaseBetaListeningList.clear();
      if (lowerCase.isEmpty()) {
         IconsPngType iconsPngType = this.instance.getIconsPngType();
         this.clientZyrixMap.forEach((list, cat) -> cat.forEach(betaListening -> betaListening.handleFlagTimeForFlag(list == iconsPngType)));
         this.mouseScrolledCount = 0;
         this.animatedScrollOffset = 0.0;
         if (lowerCaseFlag) {
            this.updateTgtBot();
         }
      } else {
         var arrayList2 = new ArrayList<Object[]>();

         for (Entry entry : this.clientZyrixMap.entrySet()) {
            if (canSocialsTheme((IconsPngType)entry.getKey())) {
               for (BetaListening betaListening2 : (Iterable<com.zyrix.client.render.BetaListening>) ((List)entry.getValue())) {
                  betaListening2.handleFlagTimeForFlag(false);
               }
            } else {
               String lowerCase2 = ((IconsPngType)entry.getKey()).name().toLowerCase();

               for (BetaListening betaListening3 : (Iterable<com.zyrix.client.render.BetaListening>) ((List)entry.getValue())) {
                  String lowerCase3 = betaListening3.getNext().getCategory().toLowerCase();
                  String orDefault = AutoYourUtils.getOrDefault(betaListening3.getNext());
                  double lowerCaseLimit = 0.0;
                  if (lowerCase3.startsWith(lowerCase)) {
                     lowerCaseLimit = 3.0;
                  } else if (lowerCase3.contains(lowerCase)) {
                     lowerCaseLimit = 2.0;
                  } else if (orDefault != null && orDefault.toLowerCase().contains(lowerCase)) {
                     lowerCaseLimit = 1.0;
                  } else if (lowerCase2.contains(lowerCase)) {
                     lowerCaseLimit = 0.5;
                  }

                  betaListening3.handleFlagTimeForFlag(lowerCaseLimit > 0.0);
                  if (lowerCaseLimit > 0.0) {
                     arrayList2.add(new Object[]{betaListening3, lowerCaseLimit});
                  }
               }
            }
         }

         arrayList2.sort((objs, objs2) -> {
            int var2x = Double.compare((Double)objs2[1], (Double)objs[1]);
            return var2x != 0 ? var2x : ((BetaListening)objs[0]).getNext().getCategory().compareToIgnoreCase(((BetaListening)objs2[0]).getNext().getCategory());
         });

         for (Object[] objs3 : (Iterable<java.lang.Object[]>) (arrayList2)) {
            this.lowerCaseBetaListeningList.add((BetaListening)objs3[0]);
         }

         this.mouseScrolledCount = 0;
         this.animatedScrollOffset = 0.0;
         long nanoTime = System.nanoTime();
         int lowerCaseCounter = 0;

         for (int i = 0; i < this.lowerCaseBetaListeningList.size(); i++) {
            BetaListening surroundKitType = this.lowerCaseBetaListeningList.get(i);
            int indexOf = arrayList.indexOf(surroundKitType);
            if (indexOf < 0) {
               surroundKitType.handleTimeFlag(nanoTime + (long)(Math.min(lowerCaseCounter++, 16) * 26.0 * 0.6 * 1000000.0), true);
            } else if (indexOf != i) {
               surroundKitType.handleTimeFlag(nanoTime, false);
            }
         }

         if (lowerCaseCounter > 0) {
            this.nanoTimeTgtBot = nanoTime;
         }
      }
   }

   private void renderMatricesTranslate(DrawContext context, float y) {
      this.matrixStack.push();
      this.matrixStack.translate(0.0F, y, 0.0F);
      context.getMatrices().pushMatrix();
      context.getMatrices().translate(0.0F, y);
   }

   private boolean canClientZyrix(double clientZyrixLimit, double heightAmount) {
      int clientZyrixValue = (super.width - 620) / 2;
      int clientZyrixValue2 = (super.height - 360) / 2;
      int clientZyrixValue3 = clientZyrixValue + this.clientZyrixValue + 12;
      int clientZyrixValue4 = clientZyrixValue2 + 6 + 28 + 4 + PILL_BAR_HEIGHT;
      int clientZyrixValue5 = 620 - this.clientZyrixValue - 18;
      short clientZyrixValue6 = 316;
      int clientZyrixValue7 = this.getValue();
      return clientZyrixLimit >= clientZyrixValue3 && clientZyrixLimit <= clientZyrixValue3 + clientZyrixValue5 && heightAmount >= clientZyrixValue4 && heightAmount <= clientZyrixValue4 + clientZyrixValue7;
   }

   private GpuTextureView getAttachmentFramebuffer() {
      ThemeCustomizer glassTheme = ThemeCustomizer.singleton;
      // "Always" pill = glass master switch: off means no FBO passes at all.
      if (glassTheme == null || !glassTheme.glassAlways.isEnabled()) {
         return null;
      } else {
         Framebuffer framebuffer = Module.mc.getFramebuffer();
         if (framebuffer != null && framebuffer.getColorAttachment() != null) {
            int framebufferWidth = Module.mc.getWindow().getFramebufferWidth();
            int framebufferHeight = Module.mc.getWindow().getFramebufferHeight();
            if (framebufferWidth <= 0 || framebufferHeight <= 0) {
               return null;
            } else {
               // Kynex strength model: Acrylic = the heavy multi-pass frosted
               // blur (3x-scaled, 3 down/up passes), Sharp Glass = the light
               // readable preset, plain frosted = the user's (preset) radius.
               float radius = ThemeEngine.getBlurRadius();
               float strength = glassTheme.glassSharp.isEnabled()
                  ? radius * 0.6F
                  : (glassTheme.glassAcrylic.isEnabled() ? radius * 3.0F : radius * 1.5F);
               // ONE shared chain run per frame (Kynex GuiGlassCaptureMixin):
               // the fullscreen backdrop, the window glass and every HUD glass
               // panel reuse the same blurred view.
               return KawaseGpu.getSharedBlur(
                  framebuffer.getColorAttachment(), framebuffer.getColorAttachmentView(), framebufferWidth, framebufferHeight, strength
               );
            }
         } else {
            return null;
         }
      }
   }

   /** Rebuilds only the virtual Favorites tab after a pin/unpin or reorder; existing cards are reused so their state survives. */
   private void rebuildFavoritesCards() {
      List<BetaListening> previous = this.clientZyrixMap.get(IconsPngType.FAVORITES);
      List<Module> modules = FavoriteModuleStore.getFavoriteModules();
      int cardWidth = (620 - this.clientZyrixValue - 18 - 4) / 2;
      boolean favoritesTab = this.instance.getIconsPngType() == IconsPngType.FAVORITES;
      List<BetaListening> rebuilt = new ArrayList<>(modules.size());

      for (Module module : modules) {
         BetaListening card = null;
         if (previous != null) {
            for (BetaListening candidate : previous) {
               if (candidate.getNext() == module) {
                  card = candidate;
                  break;
               }
            }
         }

         if (card == null) {
            card = new BetaListening(0, 0, cardWidth, module);
            card.setDockedSettings(true);
            card.handleFlagTimeForFlag(favoritesTab);
         }

         rebuilt.add(card);
      }

      this.clientZyrixMap.put(IconsPngType.FAVORITES, rebuilt);
   }

   @Override
   protected void init() {
      if (!this.clientZyrixFlag) {
         this.clientZyrixFlag = true;
         Module.mc.onResolutionChanged();
      } else {
         // Guard inverted: a re-init with an UNCHANGED window is now always a cheap
         // relayout that keeps every module card, the scroll offset, the open panels
         // and the search query. Previously every init() that was not explicitly
         // marked pendingRelayout - the onResolutionChanged() scale-sync round-trip,
         // popup overlay hand-offs, a resize() with identical dimensions - fell into
         // the full rebuild below, recreating every card: open panels collapsed, the
         // content height shrank so the scroll offset clamped to zero and the header
         // (search) was rebuilt, which players saw as the menu suddenly "reloading"
         // mid-use. Only a real width/height change or the very first build still
         // rebuilds, and that path (rebuildPanels) reuses the existing cards.
         this.pendingRelayout = false;
         super.init();
         matrixMatricesActive = this.zyrixMatrixActive;
         if (this.logoProfile == null || super.width != this.cachedWidth || super.height != this.cachedHeight) {
            this.rebuildPanels();
         }
      }
   }

   /**
    * Full structural relayout after the window size actually changed (or the first
    * build). Rebuilds the sidebar, the header and the side panels. Cards of modules
    * that already had a card are REUSED (matched by module reference) so their
    * expanded / collapsed state survives the relayout; only genuinely new modules
    * get a fresh card. A previously active search query is restored afterwards.
    */
   private void rebuildPanels() {
            MatrixClearUtils.updateAmountTime();
            // dockedPanelCards is intentionally kept: the side-dock cards stay valid
            // across the relayout and are keyed by module, so they can be reused as-is.
            this.dockedPanel = null;
            this.dockedPanelWasPending = false;
            this.dockedScroll = 0.0;
            this.dockedScrollTarget = 0;
            this.dockShiftX = 0.0F;
            this.instance = PngIcons.getInstance();
            var miscDonutsmp = this.instance.getMiscDonutsmp();
            int matrixMatricesValue = (super.width - 620) / 2;
            int matrixMatricesValue2 = (super.height - 360) / 2;
            this.logoProfile = new SidebarPanel(matrixMatricesValue + 6, matrixMatricesValue2 + 6, 128, 348, miscDonutsmp, this::handlePillTgt);
            this.clientZyrixValue = this.logoProfile.getCurrentWidth();
            this.helloTime = new HelloTime(matrixMatricesValue + this.clientZyrixValue + 12, matrixMatricesValue2 + 6, 620 - this.clientZyrixValue - 18);
            boolean matrixMatricesFlag = false;

            for (IconsPngType iconsPngType : miscDonutsmp) {
               List<Module> list;
               if (iconsPngType == IconsPngType.FAVORITES) {
                  list = FavoriteModuleStore.getFavoriteModules();
               } else if (iconsPngType == IconsPngType.BOTS) {
                  list = MinecraftBotUtils.getItems(this.instance.getItems(iconsPngType));
               } else {
                  list = this.instance.getItems(iconsPngType);
               }

               List<BetaListening> previousCards = this.clientZyrixMap.get(iconsPngType);
               var arrayList = new ArrayList();
               int matrixMatricesValue3 = matrixMatricesValue + this.clientZyrixValue + 12;
               int matrixMatricesValue4 = matrixMatricesValue2 + 6 + 28 + 4 + PILL_BAR_HEIGHT + 0;
               int matrixMatricesValue5 = 620 - this.clientZyrixValue - 18 - 0;
               boolean socialsTheme = canSocialsTheme(iconsPngType);
               int matrixMatricesValue6 = socialsTheme ? matrixMatricesValue5 : (matrixMatricesValue5 - 4) / 2;
               int matrixMatricesTotal = matrixMatricesValue4;
               int matrixMatricesTotal2 = matrixMatricesValue4;
               String matrixMatricesText = null;

               for (int i = 0; i < list.size(); i++) {
                  Module Module = list.get(i);
                  int matrixMatricesValue7;
                  int matrixMatricesTotal8;
                  if (socialsTheme) {
                     matrixMatricesValue7 = matrixMatricesValue3;
                     matrixMatricesTotal8 = matrixMatricesTotal;
                  } else {
                     boolean matrixMatricesFlag2 = i % 2 == 0;
                     matrixMatricesValue7 = matrixMatricesFlag2 ? matrixMatricesValue3 : matrixMatricesValue3 + matrixMatricesValue6 + 4;
                     matrixMatricesTotal8 = matrixMatricesFlag2 ? matrixMatricesTotal : matrixMatricesTotal2;
                  }

                  // Reuse the existing card of this module so its open panels, hover
                  // and animation state survive the relayout; only new modules get a card.
                  BetaListening betaListening = null;
                  if (previousCards != null) {
                     for (BetaListening candidate : previousCards) {
                        if (candidate.getNext() == Module) {
                           betaListening = candidate;
                           break;
                        }
                     }
                  }

                  if (betaListening == null) {
                     betaListening = new BetaListening(matrixMatricesValue7, matrixMatricesTotal8, matrixMatricesValue6, Module);
                     betaListening.setDockedSettings(!socialsTheme);
                  }
                  if (socialsTheme) {
                     betaListening.handleTimeFlag(true);
                     if (iconsPngType == IconsPngType.SETTING) {
                        String formatSecuritySocial = betaListening.formatSecuritySocial();
                        if (!formatSecuritySocial.equals(matrixMatricesText)) {
                           betaListening.setListeningText(formatSecuritySocial);
                           matrixMatricesText = formatSecuritySocial;
                        }
                     }
                  }

                  betaListening.handleFlagTimeForFlag(iconsPngType == this.instance.getIconsPngType());
                  boolean matrixMatricesFlag3 = this.instance.isOrDefault(Module.getCategory()) && !matrixMatricesFlag;
                  if (this.instance.isOrDefault(Module.getCategory()) && !matrixMatricesFlag3) {
                     this.instance.handle(Module.getCategory(), false);
                  }

                  if (matrixMatricesFlag3) {
                     matrixMatricesFlag = true;
                  }

                  betaListening.handleFlagTime(matrixMatricesFlag3);
                  arrayList.add(betaListening);
                  if (socialsTheme) {
                     matrixMatricesTotal += betaListening.getListeningFlag() + 4;
                  } else {
                     boolean matrixMatricesFlag4 = i % 2 == 0;
                     if (matrixMatricesFlag4) {
                        matrixMatricesTotal += betaListening.getListeningFlag() + 4;
                     } else {
                        matrixMatricesTotal2 += betaListening.getListeningFlag() + 4;
                     }
                  }
               }

               this.clientZyrixMap.put(iconsPngType, arrayList);
            }

            this.resetLock = ThemeCustomizer.singleton != null ? new ResetLock(ThemeCustomizer.singleton) : null;
            this.bindPill = new BindPill();
            if (this.botTgt != null) {
               this.botTgt.updateRenderMatrix();
            }

            this.botTgt = new BotTgt(MinecraftBotUtils.getItems(this.instance.getItems(IconsPngType.BOTS)));
            this.updateTgtBot();
            this.topBarCategoryList = miscDonutsmp;
            this.cachedWidth = super.width;
            this.cachedHeight = super.height;
            if (!this.lowerCase.isEmpty() && !this.matrixMatricesText.isEmpty()) {
               // A search query was active: restore it into the fresh header. Clearing
               // the cached raw query forces the render loop to re-apply the filter to
               // the rebuilt card lists on the next frame.
               this.helloTime.getClearIcons().handleSubstringClear(this.matrixMatricesText);
               this.matrixMatricesText = "";
            }

            if (this.next != null) {
               IconsPngType iliIiiliiiii = this.next.getPageType();
               if (this.instance.getIconsPngType() != iliIiiliiiii) {
                  this.handlePillTgt(iliIiiliiiii);
               }

               if (iliIiiliiiii == IconsPngType.BOTS) {
                  this.botTgt.handle(this.next);
               }

               for (BetaListening getTgtBotItem : this.getTgtBot()) {
                  if (getTgtBotItem.getNext() == this.next) {
                     getTgtBotItem.handleFlagTimeForFlag(true);
                     getTgtBotItem.updateNext();
                     break;
                  }
               }

               this.next = null;
            }
   }

   private static float getAmount(float matrixMatricesValue, float matrixMatricesFactor) {
      float matrixMatricesFactor2 = getAmount(matrixMatricesValue) - 1.0F;
      return 1.0F + (matrixMatricesFactor + 1.0F) * matrixMatricesFactor2 * matrixMatricesFactor2 * matrixMatricesFactor2 + matrixMatricesFactor * matrixMatricesFactor2 * matrixMatricesFactor2;
   }

   private void handleClientZyrix(double clientZyrixValue) {
      int clientZyrixValue2 = (super.height - 360) / 2;
      int clientZyrixValue3 = (super.width - 620) / 2;
      int clientZyrixValue4 = clientZyrixValue3 + this.clientZyrixValue + 12;
      int clientZyrixValue5 = clientZyrixValue2 + 6 + 28 + 4 + PILL_BAR_HEIGHT + 0;
      int constValue = 620 - this.clientZyrixValue - 18 - 0;
      if (this.isTgtBots()) {
         this.botTgt.handleUtilityInspector(clientZyrixValue4, clientZyrixValue5, constValue, this.getValue());
      } else {
         boolean clientZyrixFlag = this.isFlag();
         int listeningKeybindValue = clientZyrixFlag ? constValue : (constValue - 4) / 2;
         var tgtBot = this.getTgtBot();
         double clientZyrixTotal = clientZyrixValue5 - clientZyrixValue;
         double clientZyrixTotal2 = clientZyrixValue5 - clientZyrixValue;
         int clientZyrixCounter = 0;

         for (BetaListening betaListening : tgtBot) {
            if (betaListening.isKeybindBindActive()) {
               int keybindListeningValue;
               double clientZyrixTotal9;
               if (clientZyrixFlag) {
                  keybindListeningValue = clientZyrixValue4;
                  clientZyrixTotal9 = clientZyrixTotal;
               } else {
                  boolean clientZyrixFlag2 = clientZyrixCounter % 2 == 0;
                  keybindListeningValue = clientZyrixFlag2 ? clientZyrixValue4 : clientZyrixValue4 + listeningKeybindValue + 4;
                  clientZyrixTotal9 = clientZyrixFlag2 ? clientZyrixTotal : clientZyrixTotal2;
               }

               betaListening.handleKeybindListening(keybindListeningValue, clientZyrixTotal9, listeningKeybindValue);
               if (clientZyrixFlag) {
                  clientZyrixTotal += betaListening.getAmountFlagListeningActive() + 4.0;
               } else {
                  boolean clientZyrixFlag3 = clientZyrixCounter % 2 == 0;
                  if (clientZyrixFlag3) {
                     clientZyrixTotal += betaListening.getAmountFlagListeningActive() + 4.0;
                  } else {
                     clientZyrixTotal2 += betaListening.getAmountFlagListeningActive() + 4.0;
                  }
               }

               clientZyrixCounter++;
            }
         }
      }
   }

   private void updateHelloClient() {
      IconsPngType iconsPngType = this.instance.getIconsPngType();
      int helloClientLimit = -1;
      int helloClientCounter = 0;
      if (!canSocialsTheme(iconsPngType)) {
         var clientzyrixmap = this.clientZyrixMap.get(iconsPngType);
         helloClientLimit = clientzyrixmap == null ? 0 : clientzyrixmap.size();

         for (int i = 0; i < helloClientLimit; i++) {
            if (((BetaListening)clientzyrixmap.get(i)).getNext().isEnabled()) {
               helloClientCounter++;
            }
         }
      }

      this.helloTime.handleResultsModule(iconsPngType, helloClientLimit, helloClientCounter, this.isLowerCase(), this.lowerCaseBetaListeningList.size());
   }

   private boolean isPillLock() {
      if (this.isLockTheme()) {
         return this.resetLock.isFlag();
      } else if (this.isPillBind()) {
         return this.bindPill.isFlag();
      } else {
         for (BetaListening betaListening : this.getAllCards()) {
            if (betaListening.isFlagTime()) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean isMatrixMatricesActive() {
      return matrixMatricesActive;
   }

   @Override
   public void render(DrawContext context, int matrixMatricesValue, int heightValue, float modulesClearValue) {
      ZyrixRoundedUtils.update();

      try {
         this.renderMatrixMatrices(context, matrixMatricesValue, heightValue, modulesClearValue);
      } finally {
         ZyrixRoundedUtils.updateBufferCloseCount();
      }
   }

   private boolean isPillBind() {
      return !this.isLowerCase() && this.bindPill != null && this.instance.getIconsPngType() == IconsPngType.SETTING;
   }

   @Override
   public boolean mouseScrolled(double mouseScrolledValue, double heightValue, double mouseScrolledValue3, double panelsClampValue) {
      RenderMatrixUtilsAmount.update();
      if (this.isZyrixMatrix()) {
         return true;
      } else if (ClampMatrixUtils.canPanelsClamp(panelsClampValue)) {
         return true;
      } else {
         mouseScrolledValue = this.getWidthAmount(mouseScrolledValue);
         double heightAmount = this.getHeightAmount(heightValue);
         if (this.isLockTheme() || this.isPillBind()) {
            this.mouseScrolledCount -= (int)(panelsClampValue * 28.0);
            this.mouseScrolledCount = Math.max(0, Math.min(this.mouseScrolledCount, this.getMax()));
            return true;
         } else if (this.isTgtBots()) {
            this.botTgt.handleScissorInspector(mouseScrolledValue, heightAmount, panelsClampValue);
            return true;
         } else if (!this.isPillLock()) {
            for (BetaListening betaListening : this.getAllCards()) {
               if (betaListening.canKeybindBind(mouseScrolledValue, heightAmount, panelsClampValue)) {
                  return true;
               }
            }

            if (this.scrollDockedPanel(mouseScrolledValue, heightAmount, panelsClampValue)) {
               return true;
            }

            this.mouseScrolledCount -= (int)(panelsClampValue * 28.0);
            this.mouseScrolledCount = Math.max(0, Math.min(this.mouseScrolledCount, this.getMax()));
            return true;
         } else {
            for (BetaListening getTgtBotItem : this.getAllCards()) {
               getTgtBotItem.canKeybindBind(mouseScrolledValue, heightAmount, panelsClampValue);
            }

            return true;
         }
      }
   }

   private void handlePillTgt(IconsPngType iconsPngType) {
      if (this.isLowerCase()) {
         this.helloTime.getClearIcons().handleSubstringClear("");
         this.matrixMatricesText = "";
         this.handleLowerCase("");
      }

      if (iconsPngType != this.instance.getIconsPngType()) {
         if (this.bindPill != null) {
            this.bindPill.updateListenIcons2();
         }

         if (this.botTgt != null) {
            this.botTgt.updateMatrixUtility();
         }

         this.instance.setIconsPngType(iconsPngType);
         this.mouseScrolledCount = 0;
         this.animatedScrollOffset = 0.0;
         this.clientZyrixMap.forEach((iconsPngType2, cat) -> cat.forEach(cxx -> {
            if (cxx.isListeningPending()) {
               cxx.handleFlagTime(false);
               cxx.updateAmountFlag();
               this.instance.handle(cxx.getNext().getCategory(), false);
            }

            cxx.handleFlagTimeForFlag(iconsPngType2 == iconsPngType);
         }));
         this.updateTgtBot();
      }
   }

   private boolean isPillBindHelloTime() {
      if (!this.helloTime.getClearIcons().isClearModulesFlag() && !this.isPillLock()) {
         if (!this.isLowerCase()) {
            IconsPngType iconsPngType = this.instance.getIconsPngType();
            if (iconsPngType == IconsPngType.CONFIGS || iconsPngType == IconsPngType.SOCIALS) {
               return false;
            }
         }

         for (BetaListening betaListening : this.getAllCards()) {
            if (betaListening.isListeningGlfw() || betaListening.isFlagKeybindScissorSettingCompone()) {
               return false;
            }
         }

         if (this.bindPill == null || !this.bindPill.isListen() && !this.bindPill.isIconsClear()) {
            long handle = Module.mc.getWindow().getHandle();

            for (int i = 0; i < 3; i++) {
               if (GLFW.glfwGetMouseButton(handle, i) == 1) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private List<BetaListening> getTgtBot() {
      if (this.isLowerCase()) {
         return this.lowerCaseBetaListeningList;
      } else if (this.isTgtBots()) {
         return this.botTgt.getItems();
      } else {
         var clientzyrixmap = this.clientZyrixMap.get(this.instance.getIconsPngType());
         return clientzyrixmap != null ? clientzyrixmap : List.of();
      }
   }

   private void handleClientZyrix(BetaListening betaListening) {
      this.clientZyrixMap.values().forEach(keepx -> keepx.forEach(keepxx -> {
         if (keepxx != betaListening && keepxx.isListeningPending()) {
            keepxx.handleFlagTime(false);
            this.instance.handle(keepxx.getNext().getCategory(), false);
         }
      }));
   }

   private void renderMatrixMatrices(DrawContext context, int matrixMatricesValue, int heightValue, float modulesClearValue) {
      long nanoTime = System.nanoTime();
      int samplerZyrixCount = DynMappableUtils.samplerZyrixCount;
      MatrixClearUtils.updateTimeAmount();
      MatrixEspUtils.updateFlagTime();
      ThemeEngine.updateFrame();
      if (this.instance != null && this.favoritesVersion != FavoriteModuleStore.getChangeVersion()) {
         this.favoritesVersion = FavoriteModuleStore.getChangeVersion();
         this.rebuildFavoritesCards();
      }

      if (!firstRenderDone) {
         firstRenderDone = true;
      }

      ZyrixClient.fontManager.setMatrixStack(this.matrixStack);
      MatrixPeekUtilsRender.handleMatrixStack(this.matrixStack);
      ZyrixRoundedUtils.panelOverlayAmount = 1.0F;
      if (!this.zyrixMatrixActive && Math.abs(this.matrixMatricesQuintScissor.getTargetAmount() - 1.0) > 0.01) {
         this.matrixMatricesQuintScissor.handleAmountTime(1.0);
      }

      float matrixMatricesValue4 = (float)this.matrixMatricesQuintScissor.getAmount();
      boolean matrixMatricesFlag = ClampMatrixUtils.isFlag2();
      if (matrixMatricesFlag) {
         ClampMatrixUtils.renderContextDraw(context);
      }

      if (!this.zyrixMatrixActive || !(matrixMatricesValue4 < 0.006F)) {
         int scissorMatrixValue = (super.width - 620) / 2;
         int randomValue = (super.height - 360) / 2;
         if (this.matrixZyrix.isFlag()) {
            this.panelHovered = true;
            if (matrixMatricesFlag) {
               ClampMatrixUtils.handleClampAmount(scissorMatrixValue, randomValue, 620.0F, 360.0F, 12.0F, 1.0F, 1.0F, true);
            }

            this.matrixZyrix.renderScissorMatrix(context, scissorMatrixValue, randomValue, 620, 360, 12);
         } else {
            if (this.panelHovered) {
               this.panelHovered = false;
               this.updateTgtBot();
               RenderMatrixUtilsAmount.update2();
            }

            this.handleClientZyrix(scissorMatrixValue, randomValue);
            float matrixMatricesValue7;
            float panelOverlayLimit;
            float matrixMatricesLimit;
            float amount;
            if (this.zyrixMatrixActive) {
               float matrixMatricesValue9 = matrixMatricesFlag ? (float)Math.cbrt(matrixMatricesValue4) : 0.0F;
               float matrixMatricesValue10 = matrixMatricesFlag ? getAmount((matrixMatricesValue9 - 0.22F) / 0.78F) : getAmount((matrixMatricesValue4 - 0.3F) / 0.7F);
               matrixMatricesValue7 = getAmount(matrixMatricesValue10 * 1.9F);
               panelOverlayLimit = getAmountForFloat(getAmount((matrixMatricesValue10 - 0.12F) / 0.88F));
               matrixMatricesLimit = getAmountForFloat(matrixMatricesFlag ? getAmount(matrixMatricesValue9 / 0.75F) : getAmount(matrixMatricesValue4 / 0.3F));
               amount = 0.96F + 0.04F * matrixMatricesValue10;
            } else {
               float amountForFloat = getAmountForFloat(matrixMatricesValue4);
               matrixMatricesLimit = amountForFloat;
               matrixMatricesValue7 = getAmount(amountForFloat * 1.9F);
               panelOverlayLimit = getAmountForFloat(getAmount((amountForFloat - 0.12F) / 0.88F));
               amount = 0.96F + 0.04F * amountForFloat;
            }

            // Small phone screens (Mojo/Pojav): zoom the fixed 620x360 layout
            // back in around the screen centre so it spans ~70% of the width
            // with crisp medium-sized text. Desktop (>= ~1.1 factor) unchanged.
            amount *= com.zyrix.client.utils.AndroidCompat.getGuiZoomFactor(super.width);
            this.matrixMatricesAmount = amount;
            this.dockShiftX = (float)MatrixIdentifierUtils.getAmount(this.dockShiftX, this.getDockShiftTarget(), 14.0, MatrixClearUtils.getAmount());
            matrixMatricesValue = (int)Math.round(this.getWidthAmount(matrixMatricesValue));
            heightValue = (int)Math.round(this.getHeightAmount(heightValue));
            if (matrixMatricesFlag) {
               ClampMatrixUtils.handleClampAmount(scissorMatrixValue - this.dockShiftX, randomValue, 620.0F, 360.0F, 12.0F, amount, matrixMatricesValue7, false);
            }

            // Kynex parity: the 3D Santa-house holiday corner scene is
            // retired - only the frosted glass + SDF border decorate the GUI.
            RenderMatrixUtilsAmount.update2();
            GpuTextureView gpuTextureView = null;
            boolean matrixMatricesFlag2 = CardMatrixUtils.isModernFlag() && ThemeCustomizer.booleanValue;
            if (!matrixMatricesFlag && !introTriggered && matrixMatricesFlag2 && matrixMatricesLimit > 0.02F) {
               try {
                  gpuTextureView = this.getAttachmentFramebuffer();
               } catch (Throwable e) {
                  introTriggered = true;
               }
            }

            int matrixMatricesFactor = CardMatrixUtils.isModernFlag() ? 82 : 145;
            // Kynex backdrop: the blurred game view is stretched across the whole
            // screen before the dark overlay, so the GUI reads as one frosted
            // surface instead of a sharp world with a single blurred window. Same
            // kawase snapshot the window pass reuses.
            if (gpuTextureView != null && !matrixMatricesFlag && matrixMatricesLimit > 0.001F) {
               try {
                  ZyrixRoundedUtils.handleTextureColor(
                     this.matrixStack.peek().getPositionMatrix(),
                     0.0F,
                     0.0F,
                     super.width,
                     super.height,
                     0.0F,
                     1.0F,
                     1.0F,
                     0.0F,
                     gpuTextureView,
                     0.0F,
                     matrixMatricesLimit
                  );
               } catch (Throwable e) {
                  introTriggered = true;
               }
            }

            if (matrixMatricesFlag) {
               ClampMatrixUtils.handleClampAmount(matrixMatricesLimit, matrixMatricesFactor);
               ClampMatrixUtils.handleFlag(matrixMatricesFlag2 && matrixMatricesLimit > 0.02F);
            } else if (matrixMatricesLimit > 0.001F) {
               // Kynex dim overlay: 0x5205070D (32% near-black), not pure black.
               MatrixPeekUtilsRender.renderMatrixStack(
                  context, 0, 0, super.width, super.height, 0, (int)(matrixMatricesLimit * (float)matrixMatricesFactor) << 24 | 0x05070D
               );
            }

            float widthScaled = super.width / 2.0F;
            float heightScaled = super.height / 2.0F;
            this.matrixStack.push();
            this.matrixStack.translate(widthScaled, heightScaled, 0.0F);
            this.matrixStack.scale(amount, amount, 1.0F);
            this.matrixStack.translate(-widthScaled, -heightScaled, 0.0F);
            this.matrixStack.translate(-this.dockShiftX, 0.0F, 0.0F);
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(widthScaled, heightScaled);
            context.getMatrices().scale(amount, amount);
            context.getMatrices().translate(-widthScaled, -heightScaled);
            context.getMatrices().translate(-this.dockShiftX, 0.0F);
            int botTgtValue = scissorMatrixValue + this.clientZyrixValue + 12;
            int matrixMatricesValue13 = randomValue + 6 + 28 + 4 + PILL_BAR_HEIGHT;
            int constValue = 620 - this.clientZyrixValue - 18;
            int matrixMatricesValue15 = this.getValue();

            try {
               float panelOverlay = ZyrixRoundedUtils.getPanelOverlay(matrixMatricesValue7);
               ThemeCustomizer glassTheme = ThemeCustomizer.singleton;
               float glassFade = matrixMatricesValue7;

               try {
                  // Window Shadow pill: soft layered drop shadow under the window
                  // (Kynex window-shadow look) - drawn first so everything else
                  // composites on top of it.
                  if (glassTheme != null && glassTheme.glassWindowShadow.isEnabled() && glassFade > 0.01F) {
                     for (int i = 4; i >= 1; i--) {
                        float spread = i * 2.5F;
                        MatrixPeekUtilsRender.renderMatrixPeek(
                           context,
                           scissorMatrixValue - spread,
                           randomValue - spread + i,
                           620.0F + spread * 2.0F,
                           360.0F + spread * 2.0F,
                           12.0F + spread,
                           (int)(0.11F * (float)(5 - i) / 4.0F * 255.0F * glassFade) << 24
                        );
                     }
                  }

                  if (gpuTextureView != null) {
                     try {
                        // Sharp Glass pill: the window samples the lightly
                        // blurred pass-0 "down" view instead of the full blur,
                        // so the world behind the window stays readable.
                        GpuTextureView windowBlurView = gpuTextureView;
                        if (glassTheme != null && glassTheme.glassSharp.isEnabled()) {
                           GpuTextureView downView = KawaseGpu.getSharedDown();
                           if (downView != null) {
                              windowBlurView = downView;
                           }
                        }

                        float width = super.width;
                        float height = super.height;
                        float matrixMatricesValue16 = scissorMatrixValue / width;
                        float matrixMatricesValue17 = (scissorMatrixValue + 620) / width;
                        float matrixMatricesValue18 = 1.0F - randomValue / height;
                        float matrixMatricesValue19 = 1.0F - (randomValue + 360) / height;
                        ZyrixRoundedUtils.handleTextureColor(
                           this.matrixStack.peek().getPositionMatrix(), scissorMatrixValue, randomValue, scissorMatrixValue + 620, randomValue + 360, matrixMatricesValue16, matrixMatricesValue18, matrixMatricesValue17, matrixMatricesValue19, windowBlurView, 12.0F, 1.0F
                        );
                     } catch (Throwable e2) {
                        introTriggered = true;
                     }
                  }

                  MatrixPeekUtilsRender.render(context, scissorMatrixValue, randomValue, 620, 360, 12, ThemeEngine.getWindowFill(CardMatrixUtils.isModernFlag()), 352321535);

                  // Accent pill: subtle accent tint over the glass fill.
                  if (glassTheme != null && glassTheme.glassAccent.isEnabled() && glassFade > 0.01F) {
                     int accentTint = ThemeEngine.getPrimaryAccent();
                     MatrixPeekUtilsRender.renderMatrixPeek(
                        context,
                        scissorMatrixValue,
                        randomValue,
                        620.0F,
                        360.0F,
                        12.0F,
                        ((int)(0.10F * 255.0F * glassFade) << 24) | accentTint & 0xFFFFFF
                     );
                  }

                  // Gradient pill: accent gradient wash across the top bar
                  // (Kynex top-bar gradient, alpha ~22/255).
                  if (glassTheme != null && glassTheme.glassGradient.isEnabled() && glassFade > 0.01F) {
                     int gradientAccent = ThemeEngine.getPrimaryAccent();
                     com.zyrix.client.inventory.DrawMatricesUtils.renderGradientFill(
                        context,
                        (int)scissorMatrixValue,
                        randomValue,
                        (int)(scissorMatrixValue + 620.0F),
                        (int)(randomValue + 38.0F),
                        ((int)(0.086F * 255.0F * glassFade) << 24) | gradientAccent & 0xFFFFFF,
                        0
                     );
                  }

                  // Border Glow pill: fading accent rings + a crisp 1px inner
                  // border (Kynex active border glow).
                  if (glassTheme != null && glassTheme.glassBorderGlow.isEnabled() && glassFade > 0.01F) {
                     int glowColor = ThemeEngine.getBorderGlowColor();

                     for (int i = 3; i >= 1; i--) {
                        float spread = i * 1.6F;
                        MatrixPeekUtilsRender.renderMatrixPeek(
                           context,
                           scissorMatrixValue - spread,
                           randomValue - spread,
                           620.0F + spread * 2.0F,
                           360.0F + spread * 2.0F,
                           12.0F + spread,
                           ((int)(glassFade * (float)(glowColor >>> 24 & 0xFF) * (float)(4 - i) / 12.0F) << 24) | glowColor & 0xFFFFFF
                        );
                     }

                     MatrixPeekUtilsRender.renderForDrawContextFloat(
                        context,
                        scissorMatrixValue - 1.0F,
                        randomValue - 1.0F,
                        622.0F,
                        362.0F,
                        13.0F,
                        0,
                        ((int)(glassFade * 0.45F * 255.0F) << 24) | ThemeEngine.getPrimaryAccent() & 0xFFFFFF
                     );
                  }
                  if (CardMatrixUtils.isModernFlag()) {
                     // Surface material layer (Solid / Frosted / Liquid Glass / Clear / Tinted):
                     // specular rim, sharp borders and tints, drawn after the window fill and
                     // before the background effect / module cards. Strictly clipped and
                     // allocation-free; updates the ThemeEngine smoothly in place.
                     SurfaceStyle.renderSurfaceOverlay(
                        context,
                        ThemeEngine.getSurfaceStyle(),
                        scissorMatrixValue + 6.0F,
                        randomValue + 6.0F,
                        608.0F,
                        348.0F,
                        ThemeEngine.getGlassOpacity(),
                        ThemeEngine.getSpecularRim(),
                        matrixMatricesValue7
                     );
                  }
                  if (!CardMatrixUtils.isModernFlag()) {
                     RenderMatrixUtilsRelease.render(context, scissorMatrixValue + 6, randomValue + 6, this.clientZyrixValue, 348, 7, CardMatrixUtils.getValue8());
                     float matrixReleaseValue = scissorMatrixValue + 6 + this.clientZyrixValue;
                     float matrixMatricesValue21 = 608 - this.clientZyrixValue;
                     RenderMatrixUtilsRelease.render(context, matrixReleaseValue, (float)(randomValue + 6), matrixMatricesValue21, 348.0F, 7.0F, CardMatrixUtils.getReleaseRightInt());
                  }
               } finally {
                  ZyrixRoundedUtils.handlePanelOverlay(panelOverlay);
               }

               // Independent background effect pass: right after the background / blur
               // composite and strictly before the sidebar and module cards. Clipped to the
               // GUI window bounds (MatrixScissor / ScissorMax idiom) and fully disabled
               // while Reduce Motion is on. Kynex wallpaper rule: the animated in-window
               // backdrop only plays while the frosted blur chain is OFF (Kynex glass
               // style 0 = animated wallpaper); with glass active the blur itself is the
               // backdrop, never both at once.
               if (!ThemeEngine.isBlurEnabled()) {
                  GuiBackgroundEffect.renderBackgroundEffect(context, scissorMatrixValue + 6.0F, randomValue + 6.0F, 608.0F, 348.0F, matrixMatricesValue7);
               }
               this.renderClientZyrix(context, scissorMatrixValue, randomValue, matrixMatricesValue7);

               float panelOverlay2 = ZyrixRoundedUtils.getPanelOverlay(panelOverlayLimit);

               try {
                  this.logoProfile.renderPanel(context, matrixMatricesValue, heightValue, modulesClearValue);
                  String text = this.helloTime.formatIconsClear();
                  if (!text.equals(this.matrixMatricesText)) {
                     this.handleLowerCase(text);
                     this.matrixMatricesText = text;
                  }

                  this.updateHelloClient();
                  this.helloTime.renderAmountTime(context, matrixMatricesValue, heightValue, modulesClearValue);

                  for (BetaListening betaListening : this.getTgtBot()) {
                     if (betaListening.isKeybindBindActive()) {
                        betaListening.updateAmountTime();
                     }
                  }

                  this.syncDockedPanel();
                  this.mouseScrolledCount = Math.max(0, Math.min(this.mouseScrolledCount, this.getMax()));
                  this.animatedScrollOffset = MatrixIdentifierUtils.getAmount(this.animatedScrollOffset, this.mouseScrolledCount, 18.0, MatrixClearUtils.getAmount());
                  if (Math.abs(this.animatedScrollOffset - this.mouseScrolledCount) < 0.05) {
                     this.animatedScrollOffset = this.mouseScrolledCount;
                  }

                  this.animatedScrollOffset = Math.max(0.0, Math.min(this.animatedScrollOffset, (double)this.getMax()));
                  double hashRegistryValue = BetaListening.getAmount(this.animatedScrollOffset);
                  int floor23 = (int)Math.floor(hashRegistryValue);
                  this.contentOffsetY = (float)(hashRegistryValue - floor23);
                  // Filter pills (All | Enabled | Pinned): re-derive card visibility once per
                  // frame from the Module instance itself (never from a list index), so open
                  // panels survive any filter switch, category switch or relayout.
                  this.applyTopBarFilter();
                  this.handleClientZyrix(hashRegistryValue);
                  boolean matrixMatricesFlag3 = this.isLockTheme() || this.isPillBind();
                  int matrixMatricesValue24 = matrixMatricesFlag3 ? 0 : (int)Math.ceil(Math.max(0.0, 3.0 - hashRegistryValue));
                  int matrixMatricesValue25 = matrixMatricesFlag3 ? 0 : (int)Math.ceil(Math.max(0.0, 3.0 - (this.getMax() - hashRegistryValue)));

                  // All | Enabled | Pinned filter pills: rendered OUTSIDE the content
                  // scissor, in the fixed band between the unified header and the
                  // module grid, so they never scroll away and are never clipped
                  // (the content scissor starts at the top of the module grid).
                  this.renderTopBarFilterPills(context, botTgtValue, matrixMatricesValue13, matrixMatricesValue7);

                  // The 7 Kynex glassmorphism pills along the bottom bar of the
                  // window, in the GLASS_BAR_HEIGHT band freed below the grid.
                  this.renderGlassPills(context, matrixMatricesValue, heightValue, matrixMatricesValue7);
                  // The accent chip (theme shortcut) next to the search box.
                  this.renderAccentChip(context, matrixMatricesValue, heightValue, matrixMatricesValue7);

                  context.enableScissor(botTgtValue - 3, matrixMatricesValue13 - matrixMatricesValue24, botTgtValue + constValue + 3, matrixMatricesValue13 + matrixMatricesValue15 + matrixMatricesValue25);
                  double millis = (System.nanoTime() - this.nanoTimeTgtBot) / 1000000.0;

                  try {
                     if (!this.isPillLock()) {
                        int matrixStackLimit = this.canClientZyrix(matrixMatricesValue, heightValue) ? matrixMatricesValue : botTgtValue - 2000;
                        if (!this.isLockTheme() && !this.isPillBind()) {
                           if (this.isTgtBots()) {
                              this.botTgt.renderMaxTime(context, botTgtValue, matrixMatricesValue13, constValue, matrixMatricesValue15, matrixStackLimit, heightValue, modulesClearValue);
                           } else {
                              boolean matrixMatricesFlag4 = this.isFlag();
                              long nanoTime2 = System.nanoTime();

                              for (BetaListening getTgtBotItem : this.getTgtBot()) {
                                 if (getTgtBotItem.isKeybindBindActive()) {
                                    float matrixMatricesFactor2 = 1.0F;
                                    float x = 1.0F;
                                    float matrixMatricesLimit2 = 0.0F;
                                    boolean matrixMatricesFlag5 = true;
                                    if (getTgtBotItem.getNanoTimeNano() != 0L) {
                                       double millis2 = (nanoTime2 - getTgtBotItem.getNanoTimeNano()) / 1000000.0;
                                       if (millis2 < 260.0) {
                                          boolean betaBadgeVisible = getTgtBotItem.isBetaBadgeVisible();
                                          float max3 = (float)Math.max(0.0, millis2 / 260.0);
                                          float matrixMatricesValue27 = millis2 <= 0.0 ? 0.0F : getAmountForFloat(getAmount((float)(millis2 / 150.0)));
                                          matrixMatricesFactor2 = betaBadgeVisible ? matrixMatricesValue27 : 0.55F + 0.45F * matrixMatricesValue27;
                                          if (!matrixMatricesFlag4) {
                                             float matrixMatricesValue28 = betaBadgeVisible ? 0.9F : 0.965F;
                                             x = matrixMatricesValue28 + (1.0F - matrixMatricesValue28) * getAmount(max3, betaBadgeVisible ? 1.9F : 1.1F);
                                             if (betaBadgeVisible) {
                                                matrixMatricesLimit2 = (1.0F - matrixMatricesValue27) * 0.5F * getAmount((float)(millis / 70.0));
                                             }
                                          }

                                          matrixMatricesFlag5 = max3 > 0.6F;
                                       }
                                    }

                                    if (!(matrixMatricesFactor2 <= 0.002F) || !(matrixMatricesLimit2 <= 0.004F)) {
                                       double keybindListeningAmount = getTgtBotItem.getKeybindListeningAmount();
                                       double amountFlag = getTgtBotItem.getAmountFlagListeningActive();
                                       float min30 = (float)Math.min(keybindListeningAmount + amountFlag - (matrixMatricesValue13 - matrixMatricesValue24), matrixMatricesValue13 + matrixMatricesValue15 + matrixMatricesValue25 - keybindListeningAmount);
                                       if (!(min30 <= 0.0F)) {
                                          float matrixMatricesFactor3 = getAmount(min30 / 14.0F);
                                          float amountFloat = getTgtBotItem.getAmountFloat();
                                          this.renderMatricesTranslate(context, amountFloat);
                                          if (Math.abs(x - 1.0F) > 5.0E-4F) {
                                             float x2 = getTgtBotItem.getBindKeybindValue() + getTgtBotItem.getListeningKeybindValue() / 2.0F;
                                             float y = (float)(Math.floor(keybindListeningAmount) + Math.min(amountFlag, (double)getTgtBotItem.getValue5()) / 2.0);
                                             this.matrixStack.translate(x2, y, 0.0F);
                                             this.matrixStack.scale(x, x, 1.0F);
                                             this.matrixStack.translate(-x2, -y, 0.0F);
                                             context.getMatrices().translate(x2, y);
                                             context.getMatrices().scale(x, x);
                                             context.getMatrices().translate(-x2, -y);
                                          }

                                          if (matrixMatricesLimit2 > 0.004F) {
                                             float panelOverlay3 = ZyrixRoundedUtils.getPanelOverlay(matrixMatricesLimit2 * matrixMatricesFactor3);

                                             try {
                                                RenderMatrixUtilsRelease.render(
                                                   context,
                                                   getTgtBotItem.getBindKeybindValue(),
                                                   (float)Math.floor(keybindListeningAmount),
                                                   getTgtBotItem.getListeningKeybindValue(),
                                                   (float)amountFlag,
                                                   7.0F,
                                                   0.0,
                                                   0.0,
                                                   0.0
                                                );
                                             } finally {
                                                ZyrixRoundedUtils.handlePanelOverlay(panelOverlay3);
                                             }
                                          }

                                          float panelOverlay4 = ZyrixRoundedUtils.getPanelOverlay(matrixMatricesFactor2 * matrixMatricesFactor3);
                                          BetaListening.handleTexturesIcons(
                                             (int)Math.floor(matrixMatricesValue13 - matrixMatricesValue24 - amountFloat) - 16, (int)Math.ceil(matrixMatricesValue13 + matrixMatricesValue15 + matrixMatricesValue25 - amountFloat) + 16
                                          );

                                          try {
                                             if (matrixMatricesFactor2 > 0.002F) {
                                                getTgtBotItem.renderKeybindBind(context, matrixMatricesFlag5 ? matrixStackLimit : botTgtValue - 2000, (int)Math.floor(heightValue - amountFloat), modulesClearValue);
                                             }
                                          } finally {
                                             BetaListening.updateTexturesIcons();
                                             ZyrixRoundedUtils.handlePanelOverlay(panelOverlay4);
                                             this.renderPopMatrix(context);
                                          }
                                       }
                                    }
                                 }
                              }
                           }

                           // Favorites tab with nothing pinned: clean centered empty-state message.
                           if (this.instance.getIconsPngType() == IconsPngType.FAVORITES && !this.isLowerCase() && FavoriteModuleStore.isEmpty()) {
                              this.renderFavoritesEmptyState(context, botTgtValue, matrixMatricesValue13, constValue, matrixMatricesValue15);
                           }
                        } else {
                           float amountForFloat4 = getAmountForFloat(getAmount((float)(millis / 140.0)));
                           if (amountForFloat4 > 0.002F) {
                              float contentOffsetY5 = -this.contentOffsetY;
                              int sideWalkAmount = constValue - 0;
                              this.renderMatricesTranslate(context, contentOffsetY5);
                              float panelOverlay5 = ZyrixRoundedUtils.getPanelOverlay(amountForFloat4);

                              try {
                                 int ctxOffset = matrixMatricesValue13 + 0 - floor23;
                                 int mouseY = (int)Math.floor(heightValue - contentOffsetY5);
                                 if (this.isLockTheme()) {
                                    this.resetLock.renderTabsReset(context, botTgtValue, ctxOffset, sideWalkAmount, matrixStackLimit, mouseY);
                                 } else {
                                    this.bindPill.renderSettingsTabs(context, botTgtValue, ctxOffset, sideWalkAmount, matrixStackLimit, mouseY);
                                 }
                              } finally {
                                 ZyrixRoundedUtils.handlePanelOverlay(panelOverlay5);
                                 this.renderPopMatrix(context);
                              }
                           }
                        }
                     }
                  } finally {
                     context.disableScissor();
                  }

                  this.renderAmountMax(context, botTgtValue, matrixMatricesValue13, constValue, matrixMatricesValue15, matrixMatricesValue, heightValue);
                  this.renderDockedPanel(context, matrixMatricesValue, heightValue, modulesClearValue);
                  // Kynex parity: the seasonal fairy-light / snow / Halloween window
                  // decorations are stripped - the clean SDF rounded border (Border
                  // Glow pill) is the only window decoration. updateFlag() keeps the
                  // particle cache cleared so no leftover flakes linger.
                  SnowVertexUtils.updateFlag();

                  if (this.isLockTheme()) {
                     this.resetLock.renderRevealsDecember(context);
                  } else if (this.isPillBind()) {
                     this.bindPill.render(context);
                  } else {
                     if (this.isTgtBots()) {
                        this.botTgt.renderMatrixScissor(context);
                     }

                     for (BetaListening betaListening3 : this.getAllCards()) {
                        betaListening3.renderBlatantCaution(context);
                     }
                  }

                  this.logoProfile.renderCollapsedTooltip(context, this.isPillLock(), this.isTgtBots() ? botTgtValue + ConstAmountUtils.getAmount() : botTgtValue);
               } finally {
                  ZyrixRoundedUtils.handlePanelOverlay(panelOverlay2);
               }
            } finally {
               context.getMatrices().popMatrix();
               this.matrixStack.pop();
            }


            if (matrixMatricesFlag) {
               ClampMatrixUtils.renderPanelsAmount(context);
            }

            super.render(context, matrixMatricesValue, heightValue, modulesClearValue);
            if (matrixMatricesFlag) {
               ClampMatrixUtils.updateFlag();
            } else {
               DisabledEnabled.getInstance().renderScaledWindow(context);
            }

            ZyrixRoundedUtils.updateSamplerView();
            handleTimeSampler(nanoTime, samplerZyrixCount);
         }
      } else if (!ClampMatrixUtils.isFramePanels4()) {
         this.updateResolutionChanged();
      }
   }

   private void renderPopMatrix(DrawContext context) {
      context.getMatrices().popMatrix();
      this.matrixStack.pop();
   }

   private static void handleTimeSampler(long samplerValue, int samplerZyrixCount) {
      long time2 = System.nanoTime() - samplerValue;
      int value4 = DynMappableUtils.samplerZyrixCount - samplerZyrixCount;
      samplerCount++;
      matrixMatricesCount += time2;
      samplerAccumulatedMs += value4;
      if (time2 > peakSampleNanos) {
         peakSampleNanos = time2;
      }

      if (value4 > peakSampleCount) {
         peakSampleCount = value4;
      }

      long currentTimeMillis = System.currentTimeMillis();
      if (timeMillis == 0L) {
         timeMillis = currentTimeMillis;
      }

      if (currentTimeMillis - timeMillis >= 5000L) {
         samplerCount = 0;
         matrixMatricesCount = 0L;
         samplerAccumulatedMs = 0;
         peakSampleNanos = 0L;
         peakSampleCount = 0;
         timeMillis = currentTimeMillis;
      }
   }

   /**
    * The visible cards plus the docked panel card, filled into a reusable scratch
    * list so the per-frame render loop and every input handler stay allocation-free.
    * Callers only iterate the result immediately and never store it.
    */
   private List<BetaListening> getAllCards() {
      List<BetaListening> cards = this.getTgtBot();
      BetaListening panel = this.dockedPanel;
      if (panel == null) {
         return cards;
      }

      List<BetaListening> all = this.allCardsScratch;
      all.clear();
      all.addAll(cards);
      all.add(panel);
      return all;
   }

   private int getDockedPanelX() {
      int x = (super.width - 620) / 2 + 620 + DOCK_GAP;
      int limit = (int)Math.floor(this.getWidthAmount(super.width - 4.0) - this.dockShiftX + this.getDockShiftFit());
      if (x + DOCK_WIDTH > limit) {
         x = Math.max(4, limit - DOCK_WIDTH);
      }

      return x;
   }

   private float getDockShiftTarget() {
      BetaListening panel = this.dockedPanel;
      return panel != null && panel.isListeningPending() ? this.getDockShiftFit() : 0.0F;
   }

   private float getDockShiftFit() {
      double centerX = super.width / 2.0;
      double amount = this.matrixMatricesAmount;
      double visibleRight = centerX + (super.width - 4.0 - centerX) / amount;
      double visibleLeft = centerX + (4.0 - centerX) / amount;
      double menuLeft = (super.width - 620) / 2.0;
      double needed = menuLeft + 620 + DOCK_GAP + DOCK_WIDTH - visibleRight;
      double maxShift = menuLeft - visibleLeft;
      return (float)Math.max(0.0, Math.min(needed, Math.max(0.0, maxShift)));
   }

   private int getDockedPanelY() {
      return (super.height - 360) / 2;
   }

   private int getDockedScrollMax() {
      BetaListening panel = this.dockedPanel;
      return panel == null ? 0 : Math.max(0, panel.getListeningFlag() - (DOCK_HEIGHT - DOCK_PADDING * 2));
   }

   private boolean canDockedPanel(double x, double y) {
      BetaListening panel = this.dockedPanel;
      if (panel == null || !panel.isListeningPending()) {
         return false;
      }

      int panelX = this.getDockedPanelX();
      int panelY = this.getDockedPanelY();
      return x >= panelX && x <= panelX + DOCK_WIDTH && y >= panelY && y <= panelY + DOCK_HEIGHT;
   }

   private boolean scrollDockedPanel(double x, double y, double amount) {
      if (!this.canDockedPanel(x, y)) {
         return false;
      }

      this.dockedScrollTarget -= (int)(amount * 28.0);
      this.dockedScrollTarget = Math.max(0, Math.min(this.dockedScrollTarget, this.getDockedScrollMax()));
      return true;
   }

   private void syncDockedPanel() {
      BetaListening open = null;
      if (!this.isTgtBots() && !this.isFlag() && !this.isLockTheme() && !this.isPillBind()) {
         for (BetaListening card : this.getTgtBot()) {
            if (card.isDockedSettings() && card.isKeybindBindActive() && card.isListeningPending()) {
               open = card;
               break;
            }
         }
      }

      BetaListening panel = this.dockedPanel;
      if (open != null) {
         Module module = open.getNext();
         if (panel == null || panel.getNext() != module) {
            if (panel != null) {
               panel.handleFlagTime(false);
               panel.updateAmountFlag();
            }

            panel = this.dockedPanelCards.computeIfAbsent(module, key -> new BetaListening(0, 0, DOCK_WIDTH - DOCK_PADDING * 2, key));
            panel.updateAmountFlag();
            panel.handleFlagTime(true);
            this.dockedPanel = panel;
            this.dockedPanelWasPending = true;
            this.dockedScroll = 0.0;
            this.dockedScrollTarget = 0;
         } else if (!panel.isListeningPending()) {
            if (this.dockedPanelWasPending) {
               open.handleFlagTime(false);
               this.instance.handle(module.getCategory(), false);
               this.dockedPanelWasPending = false;
            } else {
               panel.handleFlagTime(true);
               this.dockedPanelWasPending = true;
            }
         }
      } else if (panel != null) {
         if (panel.isListeningPending()) {
            panel.handleFlagTime(false);
         }

         this.dockedPanelWasPending = false;
         if (!panel.isListeningPending() && panel.getFadeProgress() <= 0.001) {
            this.dockedPanel = null;
         }
      }

      if (this.dockedPanel != null) {
         this.dockedPanel.updateAmountTime();
      }
   }

   private void renderDockedPanel(DrawContext context, int mouseX, int mouseY, float modulesClearValue) {
      BetaListening panel = this.dockedPanel;
      if (panel == null) {
         return;
      }

      double fade = panel.getFadeProgress();
      if (fade <= 0.001 && !panel.isListeningPending()) {
         return;
      }

      int maxScroll = this.getDockedScrollMax();
      this.dockedScrollTarget = Math.max(0, Math.min(this.dockedScrollTarget, maxScroll));
      this.dockedScroll = MatrixIdentifierUtils.getAmount(this.dockedScroll, this.dockedScrollTarget, 18.0, MatrixClearUtils.getAmount());
      if (Math.abs(this.dockedScroll - this.dockedScrollTarget) < 0.05) {
         this.dockedScroll = this.dockedScrollTarget;
      }

      this.dockedScroll = Math.max(0.0, Math.min(this.dockedScroll, (double)maxScroll));
      float eased = getAmountForFloat(getAmount((float)fade));
      int panelX = this.getDockedPanelX() + Math.round((1.0F - eased) * -14.0F);
      int panelY = this.getDockedPanelY();
      int cardWidth = DOCK_WIDTH - DOCK_PADDING * 2;
      double cardTop = panelY + DOCK_PADDING - Math.floor(this.dockedScroll);
      panel.handleKeybindListening(panelX + DOCK_PADDING, cardTop, cardWidth);
      float overlay = ZyrixRoundedUtils.getPanelOverlay(getAmountForFloat(getAmount((float)fade * 1.8F)));

      try {
         int baseFill = CardMatrixUtils.getValue();
         int panelFill = (baseFill >>> 24) < 215 ? 215 << 24 | baseFill & 0xFFFFFF : baseFill;
         MatrixPeekUtilsRender.render(context, panelX, panelY, DOCK_WIDTH, DOCK_HEIGHT, 12, panelFill, 352321535);
         context.enableScissor(panelX + DOCK_PADDING, panelY + DOCK_PADDING, panelX + DOCK_WIDTH - DOCK_PADDING, panelY + DOCK_HEIGHT - DOCK_PADDING);

         try {
            boolean inside = mouseX >= panelX && mouseX <= panelX + DOCK_WIDTH && mouseY >= panelY && mouseY <= panelY + DOCK_HEIGHT;
            panel.renderKeybindBind(context, inside ? mouseX : panelX - 2000, mouseY, modulesClearValue);
         } finally {
            context.disableScissor();
         }
      } finally {
         ZyrixRoundedUtils.handlePanelOverlay(overlay);
      }
   }

   /**
    * ESC while an active popup is open (a listening keybind, a color picker, a
    * dropdown) closes only that popup. @return true when a popup was closed so
    * the ESC press is fully consumed and the ClickGUI stays open.
    */
   private boolean handlePopupEscape() {
      for (BetaListening betaListening : this.getAllCards()) {
         if (betaListening.cancelActivePopup()) {
            return true;
         }
      }

      return false;
   }

   /** Clean centered empty-state message while the Favorites tab has no pinned modules. */
   private void renderFavoritesEmptyState(DrawContext context, int contentX, int contentY, int contentWidth, int contentHeight) {
      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      String emptyTitle = "No favorites yet";
      String emptyHint = "Click the star on a module or middle-click it to pin it here";
      float titleWidth = fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(emptyTitle);
      float hintWidth = fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(emptyHint);
      int fontHeight = (int)fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown();
      float titleX = contentX + (contentWidth - titleWidth) / 2.0F;
      float hintX = contentX + (contentWidth - hintWidth) / 2.0F;
      float centerY = contentY + (contentHeight - fontHeight * 2 - 4) / 2.0F;
      fontRenderer.handleForStringFloat(emptyTitle, titleX, centerY, new Color(-920587, true));
      fontRenderer.handleForStringFloat(emptyHint, hintX, centerY + fontHeight + 4, new Color(-7630437, true));
   }

   private BetaListening getNext() {
      for (BetaListening next : this.getAllCards()) {
         if (next.isFlagTime()) {
            return next;
         }
      }

      return null;
   }

   private boolean isLowerCase() {
      return !this.lowerCase.isEmpty();
   }

   private double getWidthAmount(double widthValue) {
      return super.width / 2.0 + (widthValue - super.width / 2.0) / this.matrixMatricesAmount + this.dockShiftX;
   }

   public MatrixMatricesScreen(Module next) {
      this();
      this.next = next;
   }

   private void handleMax(double matrixMatricesValue, int matrixMatricesValue2, int matrixMatricesValue3, int matrixMatricesValue4) {
      int matrixMatricesFactor = this.getMax();
      if (matrixMatricesFactor <= 0) {
         this.mouseScrolledCount = 0;
      } else {
         double max2 = Math.max(0.0, Math.min(1.0, (matrixMatricesValue - matrixMatricesValue2) / (matrixMatricesValue3 - matrixMatricesValue4)));
         this.mouseScrolledCount = (int)Math.round(max2 * matrixMatricesFactor);
      }
   }

   public MatrixMatricesScreen() {
      super(Text.literal("ZyrixClient"));
      this.clientZyrixValue = 128;
      this.mouseScrolledCount = 0;
      this.animatedScrollOffset = 0.0;
      this.mouseClickedActive = false;
      this.mouseClickedAmount = 0.0;
      this.matrixMatricesText = "";
      this.nanoTimeTgtBot = System.nanoTime();
      this.contentOffsetY = 0.0F;
      this.smoothedScrollPx = 0.0F;
      this.scrollbarFadeProgress = 0.0;
      this.tgtBotValue = System.nanoTime();
      this.matrixZyrix = new MatrixZyrix();
      this.matrixStack = new MatrixStack();
      this.matrixMatricesQuintScissor = new QuintScissor(QuintBounceType.CUBIC_OUT, 220, 0.0);
      this.zyrixMatrixActive = false;
      this.panelHovered = false;
      this.matrixMatricesAmount = 1.0F;
      this.next = null;
      this.pendingRelayout = false;
      this.cachedWidth = -1;
      this.cachedHeight = -1;
      this.lowerCase = "";
      this.lowerCaseBetaListeningList = new ArrayList<>();
      TwoDidUtils.updateTimeFlag();
      HalloweenMatrixUtils.updateHalloweenAmount();
      SnowVertexUtils.updateFlag();
      RenderMatrixUtilsAmount.updateAmountTime();
   }

   @Override
   public boolean mouseDragged(Click click, double mouseDraggedValue, double mouseDraggedValue2) {
      RenderMatrixUtilsAmount.update();
      if (this.isZyrixMatrix()) {
         return true;
      } else if (ClampMatrixUtils.canPanelsClamp(click.button(), mouseDraggedValue, mouseDraggedValue2)) {
         return true;
      } else {
         double widthAmount = this.getWidthAmount(click.x());
         double heightAmount = this.getHeightAmount(click.y());
         int button = click.button();
         if (this.mouseClickedActive) {
            int[] clientZyrix = this.getClientZyrix();
            if (clientZyrix != null) {
               this.handleMax(heightAmount - this.mouseClickedAmount, clientZyrix[1], clientZyrix[2], clientZyrix[5]);
               this.animatedScrollOffset = this.mouseScrolledCount;
            }

            return true;
         } else if (this.isTgtBots()) {
            this.botTgt.handleRenderMatrix(widthAmount, heightAmount, button);
            return true;
         } else if (this.isLockTheme()) {
            this.resetLock.handleScissorMusicForDoubleInt(widthAmount, heightAmount + this.contentOffsetY, button);
            return true;
         } else if (this.isPillBind()) {
            this.bindPill.handle(widthAmount, heightAmount + this.contentOffsetY, button);
            return true;
         } else {
            double heightAmount3 = heightAmount;

            for (BetaListening betaListening : this.getAllCards()) {
               betaListening.handleFlag(widthAmount, heightAmount3, button);
            }

            return this.isPillLock();
         }
      }
   }

   private void handleClientZyrix(int clientZyrixValue, int randomValue) {
      this.logoProfile.updateCollapseAnimation();
      int currentWidth = this.logoProfile.getCurrentWidth();
      if (currentWidth != this.clientZyrixValue) {
         this.clientZyrixValue = currentWidth;
         this.helloTime.handleAmountIcons(clientZyrixValue + this.clientZyrixValue + 12, 620 - this.clientZyrixValue - 18);
      }
   }

   private boolean passesTopBarFilter(Module module) {
      if (this.topBarFilterMode == 1) {
         return module.isEnabled();
      } else {
         return this.topBarFilterMode != 2 || FavoriteModuleStore.isFavorite(module);
      }
   }

   /**
    * Counts one visible module into the three live pill counters. The pinned
    * counter is deduplicated by Module identity (a favorite has a card in its
    * home category AND in the virtual Favorites tab, so the same module must
    * never be counted twice) so it matches the sidebar Favorites badge.
    */
   private void countTopBarModule(Module module) {
      this.topBarCountAll++;
      if (module.isEnabled()) {
         this.topBarCountEnabled++;
      }

      if (this.topBarPinnedSeen.put(module, Boolean.TRUE) == null && FavoriteModuleStore.isFavorite(module)) {
         this.topBarCountPinned++;
      }
   }

   /**
    * Per-frame card visibility: current category, the All | Enabled | Pinned filter
    * pill and the header search - everything derived from the Module instance
    * itself (never from a list index), so open panels survive any relayout.
    *
    * <p>The pill counters are derived from the modules the player actually sees:
    * with no search text they count ONLY the currently selected category (Combat
    * shows Combat counts, never all 153 global modules); while a global search
    * query is active the header search owns the content area, so the pills
    * instead count the live search results across all categories.
    */
   private void applyTopBarFilter() {
      if (this.instance == null) {
         return;
      }

      if (this.isLowerCase()) {
         // Global search is active: its results own the content area, so never
         // touch card visibility here - only refresh the live pill counters
         // from the (unique-module deduplicated) result list.
         this.topBarCountAll = 0;
         this.topBarCountEnabled = 0;
         this.topBarCountPinned = 0;
         this.topBarPinnedSeen.clear();
         List<BetaListening> results = this.lowerCaseBetaListeningList;

         for (int i = 0; i < results.size(); i++) {
            this.countTopBarModule(results.get(i).getNext());
         }

         return;
      }

      IconsPngType currentType = this.instance.getIconsPngType();
      this.topBarCountAll = 0;
      this.topBarCountEnabled = 0;
      this.topBarCountPinned = 0;
      this.topBarPinnedSeen.clear();
      List<IconsPngType> categories = this.topBarCategoryList;

      for (int c = 0; c < categories.size(); c++) {
         IconsPngType type = categories.get(c);
         List<BetaListening> cards = this.clientZyrixMap.get(type);
         if (cards == null) {
            continue;
         }

         boolean typeMatches = type == currentType;

         for (int i = 0; i < cards.size(); i++) {
            BetaListening card = cards.get(i);
            Module module = card.getNext();
            boolean visible = typeMatches && this.passesTopBarFilter(module);
            card.handleFlagTimeForFlag(visible);
            // Category-accurate counts: only the CURRENTLY SELECTED category's
            // visible modules feed the All / Enabled / Pinned pill numbers.
            if (typeMatches) {
               this.countTopBarModule(module);
            }
         }
      }
   }


   /** Click handling of the All | Enabled | Pinned pill band above the module list. */
   private boolean handleFilterPillClick(double mouseX, double mouseY, int button) {
      if (this.instance == null || button != 0 || this.topBarPillWidths[2] <= 0.0F) {
         return false;
      } else {
         int windowX = (super.width - 620) / 2;
         int windowY = (super.height - 360) / 2;
         int contentX = windowX + this.clientZyrixValue + 12;
         int gridTop = windowY + 6 + 28 + 4 + PILL_BAR_HEIGHT;
         // The click band covers EXACTLY the rendered outer container pill: same
         // top, height and symmetric width as drawn by renderTopBarFilterPills.
         float containerY = gridTop - PILL_BOTTOM_GAP - PILL_CONTAINER_HEIGHT;
         float containerWidth = this.topBarPillWidths[0] + this.topBarPillWidths[1] + this.topBarPillWidths[2] + 12.0F + PILL_CONTAINER_PAD_X * 2.0F;
         if (mouseY >= containerY && mouseY <= containerY + (float)PILL_CONTAINER_HEIGHT && mouseX >= contentX && mouseX <= contentX + containerWidth) {
            for (int i = 0; i < 3; i++) {
               float[] pill = this.topBarPillBounds;
               if (pill[i * 4 + 2] > 0.0F
                  && mouseX >= pill[i * 4] && mouseX <= pill[i * 4] + pill[i * 4 + 2]
                  && mouseY >= pill[i * 4 + 1] && mouseY <= pill[i * 4 + 1] + pill[i * 4 + 3]) {
                  this.topBarFilterMode = i;
                  break;
               }
            }

            return true;
         } else {
            return false;
         }
      }
   }

   /** Renders the All | Enabled | Pinned filter pills with live counts right above the module list. */
   private void renderTopBarFilterPills(DrawContext context, int contentX, int contentY, float entranceAlpha) {
      if (entranceAlpha <= 0.003F || this.isLockTheme() || this.isPillBind() || this.isTgtBots()) {
         // The pills filter the module grid: the theme / settings tabs and the
         // bots view have no module cards, so the band stays out of them.
         return;
      }

      VertexTextureFont fontRenderer = ZyrixClient.fontRenderer();
      // Band geometry: the dark outer container pill ends PILL_BOTTOM_GAP above
      // the module grid, so the module cards always sit cleanly below the bar.
      float containerY = contentY - PILL_BOTTOM_GAP - PILL_CONTAINER_HEIGHT;
      float pillY = containerY + 2.0F;
      float pillHeight = (float)PILL_INNER_HEIGHT;
      // Vertical text centering exactly like every other centered pill button of
      // the ClickGUI (getAbcdefghijklmnopqrstuvwxyzBrown idiom): the -2px baseline
      // offset keeps the label AND its live count from sinking to the bottom edge.
      float textY = pillY + (pillHeight - fontRenderer.getAbcdefghijklmnopqrstuvwxyzBrown()) / 2.0F - 2.0F;
      int accent = ThemeEngine.getPrimaryAccent();

      // Pill texts AND their measured widths are cached and rebuilt only when the
      // live count they show changes - never per frame (zero per-frame allocation).
      float pillsWidth = 0.0F;
      for (int i = 0; i < 3; i++) {
         int count = i == 0 ? this.topBarCountAll : i == 1 ? this.topBarCountEnabled : this.topBarCountPinned;
         String pillText = this.topBarPillTexts[i];
         if (pillText == null || count != this.topBarPillCounts[i]) {
            // The pill background AND the active accent highlight are measured from
            // the FULL rendered string - the label plus its live count ("All 24").
            this.topBarPillCounts[i] = count;
            pillText = (i == 0 ? "All " : i == 1 ? "Enabled " : "Pinned ") + count;
            this.topBarPillTexts[i] = pillText;
            this.topBarPillWidths[i] = fontRenderer.getAbcdefghijklmnopqrstuvwxyzZyrixfont(pillText) + 12.0F;
         }

         pillsWidth += this.topBarPillWidths[i];
      }

      // Two 6px gaps between the three pills.
      pillsWidth += 12.0F;

      // Outer dark background pill: wraps the EXACT total width of the three pills
      // symmetrically, with equal 5px padding on the left and right (so no extra
      // empty dark space is left over on the right side of the bar).
      float containerWidth = pillsWidth + PILL_CONTAINER_PAD_X * 2.0F;
      int containerFill = CardMatrixUtils.getValue(-15921132, accent, 0.26F);
      int containerBorder = CardMatrixUtils.getValue(-14474452, accent, 0.3F);
      MatrixPeekUtilsRender.render(context, contentX, (int)containerY, (int)containerWidth, PILL_CONTAINER_HEIGHT, 8, containerFill, containerBorder);

      float x = contentX + (float)PILL_CONTAINER_PAD_X;
      for (int i = 0; i < 3; i++) {
         String pillText = this.topBarPillTexts[i];
         float width = this.topBarPillWidths[i];
         boolean selected = this.topBarFilterMode == i;
         int fill = selected
            ? CardMatrixUtils.getValue(-15921132, accent, 0.3F)
            : CardMatrixUtils.getValue(-15921132, accent, 0.07F);
         int border = selected ? CardMatrixUtils.getValue(-14474452, accent, 0.6F) : CardMatrixUtils.getValue(-14474452, accent, 0.12F);
         MatrixPeekUtilsRender.render(context, (int)x, (int)pillY, (int)width, (int)pillHeight, 6, fill, border);
         fontRenderer.handleForStringFloat(pillText, x + 6.0F, textY, selected ? TOP_BAR_TEXT : TOP_BAR_DIM);
         this.topBarPillBounds[i * 4] = x;
         this.topBarPillBounds[i * 4 + 1] = pillY;
         this.topBarPillBounds[i * 4 + 2] = width;
         this.topBarPillBounds[i * 4 + 3] = pillHeight;
         x += width + 6.0F;
      }
   }

   /** The Theme Customizer boolean each glass pill drives, in bottom-bar order. */
   private com.zyrix.client.config.BooleanSetting glassPillSetting(int index) {
      ThemeCustomizer theme = ThemeCustomizer.singleton;
      if (theme == null) {
         return null;
      } else {
         switch (index) {
            case 0:
               return theme.glassAlways;
            case 1:
               return theme.glassAcrylic;
            case 2:
               return theme.glassGradient;
            case 3:
               return theme.glassSharp;
            case 4:
               return theme.glassAccent;
            case 5:
               return theme.glassBorderGlow;
            default:
               return theme.glassWindowShadow;
         }
      }
   }

   /**
    * Renders the 7 Kynex glassmorphism pills along the bottom bar of the window.
    * Every pill reflects (and toggles) its Theme Customizer boolean live: the
    * blur FBO strength, the shadow / glow overlays, the accent tint and the
    * gradient wash all re-read them each frame.
    */
   private void renderGlassPills(DrawContext context, int mouseX, int mouseY, float entranceAlpha) {
      if (entranceAlpha <= 0.003F || this.isTgtBots()) {
         return;
      }

      int pillCount = GLASS_PILL_LABELS.length;
      float contentX = (float)((super.width - 620) / 2 + this.clientZyrixValue + 12);
      float contentW = 620.0F - this.clientZyrixValue - 18.0F;
      // The pill strip lives in the GLASS_BAR_HEIGHT band freed at the bottom of
      // the content viewport.
      float barY = (float)((super.height - 360) / 2 + 6 + 28 + 4 + 316 - GLASS_BAR_HEIGHT);
      float pillY = barY + (GLASS_BAR_HEIGHT - GLASS_PILL_HEIGHT) / 2.0F;

      // Measure once (font never changes); shrink the side padding if the full
      // 7 pill labels ever overflow the content width.
      float totalText = 0.0F;
      for (int i = 0; i < pillCount; i++) {
         if (this.glassPillTextWidths[i] <= 0.0F) {
            this.glassPillTextWidths[i] = com.zyrix.client.render.MatrixStackUtilsAmount.getAmount(GLASS_PILL_LABELS[i], 0.78F);
         }

         totalText += this.glassPillTextWidths[i];
      }

      float pad = (contentW - totalText - GLASS_PILL_GAP * (pillCount - 1)) / (float)pillCount;
      if (pad > 10.0F) {
         pad = 10.0F;
      }

      if (pad < 5.0F) {
         pad = 5.0F;
      }

      int accent = ThemeEngine.getPrimaryAccent();
      this.glassPillHoverIndex = -1;
      float x = contentX;

      for (int i = 0; i < pillCount; i++) {
         com.zyrix.client.config.BooleanSetting setting = this.glassPillSetting(i);
         boolean enabled = setting != null && setting.isEnabled();
         float width = this.glassPillTextWidths[i] + pad * 2.0F;
         boolean hovered = (float)mouseX >= x && (float)mouseX <= x + width && (float)mouseY >= pillY && (float)mouseY <= pillY + GLASS_PILL_HEIGHT;
         if (hovered) {
            this.glassPillHoverIndex = i;
         }

         // Kynex pill parity: inactive = dark-slate fill rgba(26,29,42,0.92)
         // with a subtle white hairline border and muted #94A3B8 text; active =
         // a SOLID Theme Accent fill with pure white #FFFFFF text.
         int fill = enabled
            ? 0xFF000000 | accent & 0xFFFFFF
            : 0xEB1A1D2A;
         int border = enabled
            ? CardMatrixUtils.getValue(0xFF000000 | accent & 0xFFFFFF, -1, 0.45)
            : (hovered ? 0x2EFFFFFF : 0x0FFFFFFF);
         MatrixPeekUtilsRender.render(context, (int)x, (int)pillY, (int)width, (int)GLASS_PILL_HEIGHT, 8, fill, border);
         // 0.78-scale small text centered exactly like the sidebar badge pill
         // (baseline = pillTop + half height - 6.4584, x centered - 1.092).
         float textX = com.zyrix.client.render.MatrixStackUtilsAmount.getAmount(x + (width - this.glassPillTextWidths[i]) / 2.0F - 1.092F);
         float textY = com.zyrix.client.render.MatrixStackUtilsAmount.getAmount(pillY + GLASS_PILL_HEIGHT / 2.0F - 6.4584F);
         com.zyrix.client.render.MatrixStackUtilsAmount.handlePushScale(
            GLASS_PILL_LABELS[i], textX, textY, 0.78F, (enabled ? 0xFFFFFFFF : (hovered ? TOP_BAR_TEXT.getRGB() : TOP_BAR_DIM.getRGB()))
         );
         this.glassPillBounds[i * 4] = x;
         this.glassPillBounds[i * 4 + 1] = pillY;
         this.glassPillBounds[i * 4 + 2] = width;
         this.glassPillBounds[i * 4 + 3] = GLASS_PILL_HEIGHT;
         x += width + GLASS_PILL_GAP;
      }
   }

   /** Click handling of the glassmorphism bottom bar: toggles the pill's Theme Customizer boolean. */
   private boolean handleGlassPillClick(double mouseX, double mouseY, int button) {
      if (button != 0 || this.glassPillBounds[2] <= 0.0F) {
         return false;
      } else {
         for (int i = 0; i < GLASS_PILL_LABELS.length; i++) {
            float x = this.glassPillBounds[i * 4];
            float y = this.glassPillBounds[i * 4 + 1];
            float w = this.glassPillBounds[i * 4 + 2];
            float h = this.glassPillBounds[i * 4 + 3];
            if (w > 0.0F && mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h) {
               com.zyrix.client.config.BooleanSetting setting = this.glassPillSetting(i);
               if (setting != null) {
                  setting.toggle();
                  com.zyrix.client.render.MatrixEspUtils.updateFlagTime();
                  com.zyrix.client.categories.settings.ClientSounds.updateCategoryClick();
               }

               return true;
            }
         }

         return false;
      }
   }

   /**
    * The top-right accent chip (three accent dots): opens the Theme tab, the
    * Kynex theme-panel shortcut. Drawn left of the header search box.
    */
   private void renderAccentChip(DrawContext context, int mouseX, int mouseY, float entranceAlpha) {
      if (entranceAlpha <= 0.003F) {
         return;
      }

      float headerX = (float)((super.width - 620) / 2 + this.clientZyrixValue + 12);
      float headerW = 620.0F - this.clientZyrixValue - 18.0F;
      float headerY = (float)((super.height - 360) / 2 + 6);
      float searchX = headerX + headerW - 150.0F - 8.0F;
      float chipX = searchX - 26.0F;
      float chipY = headerY + 7.0F;
      float chipW = 22.0F;
      float chipH = 14.0F;
      boolean hovered = (float)mouseX >= chipX - 1.0F && (float)mouseX <= chipX + chipW + 1.0F && (float)mouseY >= chipY - 1.0F && (float)mouseY <= chipY + chipH + 1.0F;
      int accent = ThemeEngine.getPrimaryAccent();
      // Glass pill with a hover-lit border, like Kynex's accent chip.
      MatrixPeekUtilsRender.render(
         context,
         (int)chipX,
         (int)chipY,
         (int)chipW,
         (int)chipH,
         7,
         CardMatrixUtils.getValue(-15921132, accent, hovered ? 0.30F : 0.16F),
         CardMatrixUtils.getValue(-14474452, accent, hovered ? 0.60F : 0.25F)
      );
      // Three 3px dots: primary accent, secondary accent, dimmed primary.
      int secondary = ThemeEngine.getSecondaryAccent();
      for (int i = 0; i < 3; i++) {
         float dotX = chipX + 4.0F + i * 5.0F;
         float dotY = chipY + chipH / 2.0F - 1.5F;
         int dotColor = i == 0 ? accent : (i == 1 ? secondary : CardMatrixUtils.getValue(accent, -1, 0.45F));
         MatrixPeekUtilsRender.renderMatrixPeek(context, dotX, dotY, 3.0F, 3.0F, 1.5F, 0xFF000000 | dotColor & 0xFFFFFF);
      }

      this.accentChipBounds[0] = chipX;
      this.accentChipBounds[1] = chipY;
      this.accentChipBounds[2] = chipW;
      this.accentChipBounds[3] = chipH;
   }

   /** Click handling of the accent chip: jumps straight to the Theme tab. */   private boolean handleAccentChipClick(double mouseX, double mouseY, int button) {
      if (button != 0 || this.accentChipBounds[2] <= 0.0F) {
         return false;
      } else {
         float x = this.accentChipBounds[0];
         float y = this.accentChipBounds[1];
         float w = this.accentChipBounds[2];
         float h = this.accentChipBounds[3];
         if (mouseX >= x - 1.0 && mouseX <= x + w + 1.0 && mouseY >= y - 1.0 && mouseY <= y + h + 1.0) {
            if (this.instance != null && this.instance.getIconsPngType() != IconsPngType.THEME) {
               this.handlePillTgt(IconsPngType.THEME);
               com.zyrix.client.categories.settings.ClientSounds.updateCategoryClick();
            }

            return true;
         } else {
            return false;
         }
      }
   }

}
