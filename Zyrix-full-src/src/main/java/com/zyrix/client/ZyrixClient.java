package com.zyrix.client;

import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.DiscordRichPresence;
import com.zyrix.client.config.FavoriteModuleStore;
import com.zyrix.client.config.FriendNameStore;
import com.zyrix.client.config.ModuleConfigAutosave;
import com.zyrix.client.config.ClientFonts;
import com.zyrix.client.config.KeybindSetting;
import com.zyrix.client.entity.ClientThreadUtils;
import com.zyrix.client.gui.AcBanner;
import com.zyrix.client.gui.DisabledEnabled;
import com.zyrix.client.gui.MatrixMatricesScreen;
import com.zyrix.client.render.BlockStateHelper;
import com.zyrix.client.render.ZyrixRoundedUtils;
import com.zyrix.client.render.FillDraw;
import com.zyrix.client.render.FrustumUtils;
import com.zyrix.client.render.GhostBuilderUtils;
import com.zyrix.client.render.MatrixEspUtils;
import com.zyrix.client.render.QueueCommand;
import com.zyrix.client.render.VertexBuilderUtils;
import com.zyrix.client.render.VertexTextureFont;
import ai.auth.Module.BindMode;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AfterEntities;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.EndExtraction;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseClick;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.Generic3x3ContainerScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import com.zyrix.client.categories.bots.AutoBuilder;
import com.zyrix.client.categories.donutsmp.GamblingRigger;
import com.zyrix.client.utils.ConnectionTimeUtils;
import com.zyrix.client.utils.EntityDamageUtils;
import com.zyrix.client.utils.InventoryPlayerUtils;
import com.zyrix.client.categories.settings.GUISettings;
import com.zyrix.client.categories.visuals.ShowHUD;
import ai.auth.LicenseRuntime;
import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.utils.AutoYourUtils;
import com.zyrix.client.utils.DirExtractionUtils;
import com.zyrix.client.utils.PageRaltUtils;
import com.zyrix.client.utils.PngIcons;
import com.zyrix.client.utils.ToggleSanitizedUtils;
import com.zyrix.client.utils.Utils170;

public class ZyrixClient implements ClientModInitializer {
   public static ClientFonts fontManager;
   private static final Map<Module, Boolean> keyDown = new HashMap<>();
   private static boolean guiKeyWasPressed = false;
   private static final org.slf4j.Logger KYNEX_LOG = org.slf4j.LoggerFactory.getLogger("Zyrix");
   /** runClient verification hook: -Dkynex.selftest=1 renders the Kynex HUD and opens the ClickGui for ~15s. Inert without the flag. */
   private static final boolean SELFTEST = selftestRequested();

   /** Accepts -Dkynex.selftest=1 or =true (Boolean.getBoolean only understands "true"). */
   private static boolean selftestRequested() {
      String value = System.getProperty("kynex.selftest");
      return value != null && (value.equalsIgnoreCase("true") || value.equals("1"));
   }
   private static int selftestStage = 0;
   private static int selftestTicks = 0;
   private static boolean selftestProbeLogged = false;

   private static void kynexSelftestShot(String name) {
      try {
         net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(
            net.minecraft.client.MinecraftClient.getInstance().getFramebuffer(),
            image -> {
               try {
                  java.io.File out = new java.io.File("kynex-verify", name + ".png");
                  out.getAbsoluteFile().getParentFile().mkdirs();
                  image.writeTo(out.toPath());
                  KYNEX_LOG.info("[Zyrix] selftest: saved " + out.getAbsolutePath());
               } catch (Exception exception) {
                  KYNEX_LOG.info("[Zyrix] selftest: screenshot write failed: " + exception);
               } finally {
                  try {
                     image.close();
                  } catch (Exception ignoredException) {
                  }
               }
            });
      } catch (Throwable throwable) {
         KYNEX_LOG.info("[Zyrix] selftest: screenshot failed: " + throwable);
      }
   }

   private static boolean ownsKeyAsSetting(Module Module, int ownsAsValue) {
      for (ConfigSetting autoEspBase : Module.getSettings()) {
         if (autoEspBase instanceof KeybindSetting keybindBase && keybindBase.isGlobalHotkey() && ToggleSanitizedUtils.canFlag(ownsAsValue, keybindBase.getKeyCode())) {
            return true;
         }
      }

      return false;
   }

   private static boolean isBindPressed(Window window, int bindDownValue) {
      if (bindDownValue < 0) {
         return false;
      } else {
         return PageRaltUtils.canFlag(bindDownValue)
            ? GLFW.glfwGetMouseButton(window.getHandle(), PageRaltUtils.getValue(bindDownValue)) == 1
            : InputUtil.isKeyPressed(window, bindDownValue);
      }
   }

   public static VertexTextureFont fontRenderer() {
      return fontManager.getLargeFont();
   }

   private static void pollContainerBind(Window window, Module Module) {
      int pollContainerLimit = Module.getBindKey();
      if (pollContainerLimit >= 0 && !ownsKeyAsSetting(Module, pollContainerLimit)) {
         boolean bindPressed = isBindPressed(window, pollContainerLimit);
         boolean orDefault = keyDown.getOrDefault(Module, false);
         keyDown.put(Module, bindPressed);
         if (Module.isEnabled() || !AutoYourUtils.isContains(Module) || AutoYourUtils.isContainsPVP_CRYSTAL_SET(Module)) {
            if (Module.getBindMode() == BindMode.HOLD) {
               if (bindPressed && !orDefault) {
                  Module.setEnabled(true);
               } else if (!bindPressed && orDefault) {
                  Module.setEnabled(false);
               }
            } else if (bindPressed && !orDefault) {
               Module.toggle();
            }
         }
      } else {
         keyDown.put(Module, false);
      }
   }

   public void onInitializeClient() {
      KYNEX_LOG.info("[Zyrix] selftest: entrypoint reached, flag=" + SELFTEST);
      System.out.println("[Zyrix] selftest: entrypoint reached, flag=" + SELFTEST);
      // Android launcher (Mojo/Pojav) diagnostics banner - helps users attach
      // the right info when reporting issues from a phone.
      if (com.zyrix.client.utils.AndroidCompat.isAndroid()) {
         com.zyrix.client.utils.AndroidCompat.log(
            "ZyrixClient " + "2.1.6" + " running on Android - headless=" + com.zyrix.client.utils.AndroidCompat.isHeadless()
               + ", awtFonts=" + com.zyrix.client.utils.AndroidCompat.isAwtFontsUsable()
               + ", java=" + System.getProperty("java.version")
               + ", os=" + System.getProperty("os.name")
         );
      }

      LicenseRuntime.initialize();
      try {
         fontManager = new ClientFonts();
      } catch (Throwable t) {
         System.err.println("ZyrixClient: font manager init failed, continuing with fallback fonts: " + t);
      }

      ModuleRegistry.registerAllModules();
      try {
         ModuleConfigAutosave.loadModuleConfig();
      } catch (Throwable t) {
         System.err.println("ZyrixClient: loading the saved config failed, continuing with defaults: " + t);
      }

      try {
         FriendNameStore.loadFriends();
      } catch (Throwable t) {
         System.err.println("ZyrixClient: loading friends failed, continuing with an empty friend list: " + t);
      }

      try {
         FavoriteModuleStore.loadFavorites();
      } catch (Throwable t) {
         System.err.println("ZyrixClient: loading favorites failed, continuing with an empty favorites tab: " + t);
      }

      try {
         DiscordRichPresence.startPresenceUpdates();
      } catch (Throwable t) {
         System.err.println("ZyrixClient: Discord RPC init failed: " + t);
      }

      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
         try {
            ModuleConfigAutosave.flushOnExit();
            FavoriteModuleStore.flushOnExit();
         } finally {
            DiscordRichPresence.shutdownPresence();
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(client, handler) -> BlockStateHelper.updateHashOpen());
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         if (ModuleRegistry.getModule(AutoBuilder.class) instanceof AutoBuilder autoBuilder) {
            autoBuilder.leaveMultiplayerSession();
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         ConnectionTimeUtils.update2();
         EntityDamageUtils.updateTime();
         ClientThreadUtils.updateDequeFlag();
         InventoryPlayerUtils.updateTimeSelected();
      });
      GhostBuilderUtils.update();
      WorldRenderEvents.END_EXTRACTION.register((EndExtraction)context -> FrustumUtils.handleFrustum(context.frustum()));
      WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> {
         if (!DirExtractionUtils.isFlag()) {
            MinecraftClient instance = MinecraftClient.getInstance();
            if (instance.world != null && instance.player != null) {
               float tickProgress = instance.getRenderTickCounter().getTickProgress(false);
               QueueCommand queueCommand = new QueueCommand(context.matrices(), new Matrix4f(), tickProgress);
               queueCommand.commandQueue = context.commandQueue();
               ModuleRegistry.dispatchRender3D(queueCommand);
               VertexBuilderUtils.updateDrawImmediate();
            }
         }
      });
      ScreenEvents.AFTER_INIT.register((AfterInit)(screen, client, scaledWidth, scaledHeight) -> {
         if (client instanceof Generic3x3ContainerScreen generic3x3ContainerScreen) {
            GamblingRigger gamblingRigger = (GamblingRigger)ModuleRegistry.getModule(GamblingRigger.class);
            if (gamblingRigger != null) {
               FillDraw fillDraw = new FillDraw(generic3x3ContainerScreen, gamblingRigger);
               ScreenEvents.afterRender(client).register((AfterRender)(screen2, context2, ctx, initializeClientValue, panel) -> fillDraw.renderGamblingRigger(context2, ctx, initializeClientValue));
               ScreenMouseEvents.allowMouseClick(client).register((AllowMouseClick)(screen3, panel) -> !fillDraw.canGamblingRigger(panel.x(), panel.y(), panel.button()));
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK
         .register(
            (EndTick)client -> {
               if (SELFTEST) {
                  if (!selftestProbeLogged) {
                     selftestProbeLogged = true;
                     System.out.println("[Zyrix] selftest: END_CLIENT_TICK alive, player=" + (client.player != null) + ", world=" + (client.world != null));
                  }

                  if (client.player != null && client.world != null) {
                     selftestTicks++;
                     if (selftestStage == 0) {
                        selftestStage = 1;
                        com.zyrix.kynex.hud.KynexHudRenderer.setMaster(true);
                        KYNEX_LOG.info("[Zyrix] selftest: player in world, Kynex HUD rendering");
                        System.out.println("[Zyrix] selftest: player in world, Kynex HUD rendering");
                     }

                     if (selftestStage == 1 && selftestTicks >= 300) {
                        selftestStage = 2;
                        kynexSelftestShot("kynex-hud");
                        // pin one module so the favorite star + the Favorites
                        // tab have real content in the screenshots
                        com.zyrix.client.config.FavoriteModuleStore.addFavorite("Sprint");
                        KYNEX_LOG.info("[Zyrix] selftest: HUD screenshot taken, Sprint pinned");
                     } else if (selftestStage == 2 && selftestTicks >= 340) {
                        selftestStage = 3;
                        KYNEX_LOG.info("[Zyrix] selftest: opening ClickGui");
                        System.out.println("[Zyrix] selftest: opening ClickGui");
                        client.setScreen(new com.zyrix.kynex.ui.clickgui.ClickGui());
                     } else if (selftestStage == 3 && selftestTicks >= 420) {
                        selftestStage = 4;
                        kynexSelftestShot("kynex-clickgui");
                        KYNEX_LOG.info("[Zyrix] selftest: ClickGui screenshot taken (COMBAT)");
                     } else if (selftestStage == 4 && selftestTicks >= 440) {
                        selftestStage = 5;
                        if (client.currentScreen instanceof com.zyrix.kynex.ui.clickgui.ClickGui gui) {
                           gui.openTab("FAVORITES");
                           KYNEX_LOG.info("[Zyrix] selftest: switched tab to FAVORITES");
                        }
                     } else if (selftestStage == 5 && selftestTicks >= 520) {
                        selftestStage = 6;
                        kynexSelftestShot("kynex-favorites");
                        KYNEX_LOG.info("[Zyrix] selftest: favorites page screenshot taken");
                     } else if (selftestStage == 6 && selftestTicks >= 560) {
                        selftestStage = 7;
                        if (client.currentScreen instanceof com.zyrix.kynex.ui.clickgui.ClickGui gui) {
                           gui.openTab("MOVEMENT");
                           KYNEX_LOG.info("[Zyrix] selftest: switched tab to MOVEMENT");
                        }
                     } else if (selftestStage == 7 && selftestTicks >= 640) {
                        selftestStage = 8;
                        kynexSelftestShot("kynex-movement");
                        KYNEX_LOG.info("[Zyrix] selftest: movement page screenshot taken");
                     } else if (selftestStage == 8 && selftestTicks >= 680) {
                        selftestStage = 9;
                        if (client.currentScreen instanceof com.zyrix.kynex.ui.clickgui.ClickGui gui) {
                           gui.openTab("THEME");
                           KYNEX_LOG.info("[Zyrix] selftest: switched tab to THEME");
                        }
                     } else if (selftestStage == 9 && selftestTicks >= 760) {
                        selftestStage = 10;
                        kynexSelftestShot("kynex-themes");
                        KYNEX_LOG.info("[Zyrix] selftest: themes page screenshot taken");
                     } else if (selftestStage == 10 && selftestTicks >= 800) {
                        selftestStage = 11;
                        if (client.currentScreen instanceof com.zyrix.kynex.ui.clickgui.ClickGui gui) {
                           gui.openTab("SETTINGS");
                           KYNEX_LOG.info("[Zyrix] selftest: switched tab to SETTINGS");
                        }
                     } else if (selftestStage == 11 && selftestTicks >= 880) {
                        selftestStage = 12;
                        kynexSelftestShot("kynex-settings");
                        KYNEX_LOG.info("[Zyrix] selftest: settings page screenshot taken");
                     } else if (selftestStage == 12 && selftestTicks >= 920) {
                        selftestStage = 13;
                        KYNEX_LOG.info("[Zyrix] selftest: closing ClickGui, HUD continues");
                        System.out.println("[Zyrix] selftest: closing ClickGui, HUD continues");
                        client.setScreen(null);
                     }
                  }
               }

               if (!DirExtractionUtils.isFlag()) {
                  ModuleRegistry.onEndClientTick();
                  ModuleConfigAutosave.saveIfPendingAndDue();
                  GUISettings guiSettings = (GUISettings)ModuleRegistry.getModule(GUISettings.class);
                  if (guiSettings != null && client.currentScreen == null && client.player != null) {
                     int initializeClientLimit = guiSettings.getBindKey();
                     if (initializeClientLimit >= 0) {
                        Window window = client.getWindow();
                        boolean bindPressed = isBindPressed(window, initializeClientLimit);
                        if (bindPressed && !guiKeyWasPressed) {
                           if (!InputUtil.isKeyPressed(window, 341) && !InputUtil.isKeyPressed(window, 345)) {
                              boolean initializeClientFlag = false;
                           } else {
                              boolean initializeClientFlag2 = true;
                           }

                           client.setScreen(new com.zyrix.kynex.ui.clickgui.ClickGui());
                        }

                        guiKeyWasPressed = bindPressed;
                     }
                  }

                  if (client.currentScreen == null) {
                     Window window2 = client.getWindow();

                     for (Module getItem : PngIcons.getInstance().getItems()) {
                        if (!(getItem instanceof GUISettings)) {
                           int iIIilIIiiIIi = getItem.getBindKey();
                           if ((iIIilIIiiIIi < 0 || !ownsKeyAsSetting(getItem, iIIilIIiiIIi)) && iIIilIIiiIIi >= 0) {
                              boolean botCrystalValue = isBindPressed(window2, iIIilIIiiIIi);
                              boolean orDefault = keyDown.getOrDefault(getItem, false);
                              keyDown.put(getItem, botCrystalValue);
                              if (botCrystalValue
                                 && !orDefault
                                 && !getItem.isEnabled()
                                 && AutoYourUtils.isContains(getItem)
                                 && !AutoYourUtils.isContainsPVP_CRYSTAL_SET(getItem)) {
                                 client.setScreen(new com.zyrix.kynex.ui.clickgui.ClickGui());
                              } else if (getItem.getBindMode() == BindMode.HOLD) {
                                 if (botCrystalValue && !orDefault) {
                                    getItem.setEnabled(true);
                                 } else if (!botCrystalValue && orDefault) {
                                    getItem.setEnabled(false);
                                 }
                              } else if (botCrystalValue && !orDefault) {
                                 getItem.toggle();
                              }
                           }
                        }
                     }
                  } else {
                     boolean isGenericContainerScreen = client.currentScreen instanceof GenericContainerScreen;

                     for (Module Module : PngIcons.getInstance().getItems()) {
                        if (isGenericContainerScreen && Module.requiresContainerBindPolling()) {
                           pollContainerBind(client.getWindow(), Module);
                        } else {
                           if (Module.getBindMode() == BindMode.HOLD && Module.isEnabled()) {
                              Module.setEnabled(false);
                           }

                           keyDown.put(Module, false);
                        }
                     }

                     guiKeyWasPressed = false;
                  }
               }
            }
         );
      HudRenderCallback.EVENT.register((HudRenderCallback)(tick, ctx) -> {
         if (!DirExtractionUtils.isFlag()) {
            Utils170.update();
            if (MatrixEspUtils.isFlag()) {
               MatrixEspUtils.updateFlagTime();
            }

            MinecraftClient instance2 = MinecraftClient.getInstance();
            fontManager.setMatrixStack(null);
            ZyrixRoundedUtils.update();

            try {
               boolean initializeClientFlag3 = ShowHUD.isFlag();
               if (!initializeClientFlag3) {
                  DisabledEnabled.getInstance().renderScaledWindow(tick);
               }

               // The old HUD must not draw on top of the ported Kynex HUD.
               if (ModuleRegistry.getModule(ShowHUD.class) instanceof ShowHUD showHUD && !com.zyrix.kynex.hud.KynexHudRenderer.isActive()) {
                  showHUD.renderScaledMatrices(tick);
               }

               // The ported Kynex HUD (Watermark / ModuleList / Potions /
               // Armor / Notifications) rendered through the Kynex engine.
               com.zyrix.kynex.hud.KynexHudRenderer.render(tick, ctx.getTickProgress(true));

               if (initializeClientFlag3) {
                  DisabledEnabled.getInstance().renderScaledWindow(tick);
               }

               AcBanner.renderScaledWindow(tick);
            } finally {
               ZyrixRoundedUtils.updateBufferCloseCount();
            }
         }
      });
   }
}
