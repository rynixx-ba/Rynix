package ai.auth;

import com.zyrix.client.entity.ClientThreadUtils;
import com.zyrix.client.gui.Button;
import com.zyrix.client.gui.TickProgress;
import com.zyrix.client.gui.ZoomHud;
import com.zyrix.client.render.QueueCommand;
import com.zyrix.client.render.VertexBuilderUtils;
import com.zyrix.client.world.MathClampUtils;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.util.math.MatrixStack;
import com.zyrix.client.categories.bots.AutoElytraPilot;
import com.zyrix.client.categories.bots.AutoTpaHere;
import com.zyrix.client.categories.bots.CrystalPvpBot;
import com.zyrix.client.utils.PlayerInputOverride;
import com.zyrix.client.categories.bots.SwordPvpBot;
import com.zyrix.client.categories.combat.AimAssist;
import com.zyrix.client.categories.combat.AnchorMacro;
import com.zyrix.client.categories.combat.AutoAggroPearl;
import com.zyrix.client.categories.combat.AutoCart;
import com.zyrix.client.categories.combat.AutoClicker;
import com.zyrix.client.categories.combat.AutoHitCrystal;
import com.zyrix.client.categories.combat.AutoHotbar;
import com.zyrix.client.categories.combat.AutoInventoryTotem;
import com.zyrix.client.categories.combat.AutoJumpReset;
import com.zyrix.client.categories.combat.AutoShieldBreaker;
import com.zyrix.client.categories.combat.AutoTotem;
import com.zyrix.client.categories.combat.AutoTrap;
import com.zyrix.client.categories.combat.AutoXP;
import com.zyrix.client.categories.combat.Criticals;
import com.zyrix.client.categories.combat.CrystalAura;
import com.zyrix.client.categories.combat.CrystalOptimizer;
import com.zyrix.client.categories.combat.HitBoxes;
import com.zyrix.client.categories.combat.HitSelect;
import com.zyrix.client.categories.combat.HitSwap;
import com.zyrix.client.categories.combat.KeyPearl;
import com.zyrix.client.categories.combat.KillAura;
import com.zyrix.client.categories.combat.MaceBomber;
import com.zyrix.client.categories.combat.ObsidianOptimizer;
import com.zyrix.client.categories.combat.PerfectWindCharge;
import com.zyrix.client.categories.combat.Reach;
import com.zyrix.client.categories.combat.SafeAnchor;
import com.zyrix.client.categories.combat.SilentAim;
import com.zyrix.client.categories.combat.TridentAssist;
import com.zyrix.client.categories.combat.TotemHand;
import com.zyrix.client.categories.combat.TriggerBot;
import com.zyrix.client.categories.combat.WTap;
import com.zyrix.client.categories.combat.Xbowcart;
import com.zyrix.client.categories.bots.AnchorHunter;
import com.zyrix.client.categories.donutsmp.AntiVanish;
import com.zyrix.client.categories.bots.AutoAreaMiner;
import com.zyrix.client.categories.bots.AutoAuctionFlipper;
import com.zyrix.client.categories.bots.AutoBuilder;
import com.zyrix.client.categories.bots.AutoElytraFinder;
import com.zyrix.client.categories.donutsmp.AutoMine;
import com.zyrix.client.categories.donutsmp.AutoSell;
import com.zyrix.client.categories.donutsmp.AutoSellChest;
import com.zyrix.client.categories.donutsmp.Bloodhound;
import com.zyrix.client.categories.donutsmp.BoneDropper;
import com.zyrix.client.categories.donutsmp.ChunkFinder;
import com.zyrix.client.categories.donutsmp.ChunkFinderV2;
import com.zyrix.client.categories.donutsmp.DeepPlayerFinder;
import com.zyrix.client.categories.donutsmp.FakePay;
import com.zyrix.client.categories.donutsmp.FakeStats;
import com.zyrix.client.categories.donutsmp.GamblingRigger;
import com.zyrix.client.categories.donutsmp.NetheriteFinder;
import com.zyrix.client.categories.donutsmp.RegionMap;
import com.zyrix.client.categories.donutsmp.Relog;
import com.zyrix.client.categories.bots.RtpBaseAlert;
import com.zyrix.client.categories.donutsmp.SeedAnalyzer;
import com.zyrix.client.categories.donutsmp.SilentHome;
import com.zyrix.client.categories.bots.SpawnerProtect;
import com.zyrix.client.categories.donutsmp.SpecialItemBuyer;
import com.zyrix.client.categories.donutsmp.StaffList;
import com.zyrix.client.categories.donutsmp.SusChunkFinder;
import com.zyrix.client.categories.donutsmp.SusChunkFinderV2;
import com.zyrix.client.categories.bots.VillagerTradeBot;
import com.zyrix.client.categories.donutsmp.WanderingTraderFinder;
import com.zyrix.client.categories.misc.ACAlert;
import com.zyrix.client.categories.misc.AutoDrain;
import com.zyrix.client.categories.misc.AutoPot;
import com.zyrix.client.categories.misc.AutoPromo;
import com.zyrix.client.categories.misc.AutoTool;
import com.zyrix.client.categories.misc.BoatFly;
import com.zyrix.client.categories.misc.Capes;
import com.zyrix.client.utils.Cooldown;
import com.zyrix.client.categories.misc.ZyrixRadio;
import com.zyrix.client.categories.misc.CreamyKeys;
import com.zyrix.client.categories.misc.CustomCrosshair;
import com.zyrix.client.categories.misc.CustomSkin;
import com.zyrix.client.categories.misc.FOVSlider;
import com.zyrix.client.categories.misc.FakeCoordinates;
import com.zyrix.client.categories.misc.FakePlayer;
import com.zyrix.client.categories.misc.FastPlace;
import com.zyrix.client.categories.misc.Fastbreak;
import com.zyrix.client.categories.misc.InventoryCleaner;
import com.zyrix.client.categories.misc.NameProtect;
import com.zyrix.client.categories.misc.PotionRefill;
import com.zyrix.client.categories.misc.SkinProtect;
import com.zyrix.client.categories.misc.TimeChanger;
import com.zyrix.client.categories.misc.WeatherChanger;
import com.zyrix.client.categories.misc.WeatherNotifier;
import com.zyrix.client.categories.misc.Zoom;
import com.zyrix.client.categories.movement.AutoSpear;
import com.zyrix.client.categories.movement.AutoWalk;
import com.zyrix.client.categories.movement.Flight;
import com.zyrix.client.categories.movement.Freecam;
import com.zyrix.client.categories.movement.KeepSprint;
import com.zyrix.client.categories.movement.PearlCatchAssist;
import com.zyrix.client.categories.movement.Scaffold;
import com.zyrix.client.categories.movement.SpeedHack;
import com.zyrix.client.categories.movement.Sprint;
import com.zyrix.client.utils.AutoVanish;
import com.zyrix.client.categories.network.BackTrack;
import com.zyrix.client.categories.network.Blink;
import com.zyrix.client.utils.ConnectionTimeUtils;
import com.zyrix.client.utils.EntityDamageUtils;
import com.zyrix.client.categories.network.FakeLag;
import com.zyrix.client.utils.InventoryPlayer;
import com.zyrix.client.categories.network.KnockbackDelay;
import com.zyrix.client.categories.settings.ClientSounds;
import com.zyrix.client.categories.configs.Configs;
import com.zyrix.client.categories.socials.Friends;
import com.zyrix.client.categories.settings.GUISettings;
import com.zyrix.client.categories.settings.License;
import com.zyrix.client.categories.settings.MiddleClickFriend;
import com.zyrix.client.categories.settings.Notifications;
import com.zyrix.client.categories.settings.Panic;
import com.zyrix.client.categories.settings.SelfDestruct;
import com.zyrix.client.categories.theme.ThemeCustomizer;
import com.zyrix.client.categories.visuals.AtmosphericParticles;
import com.zyrix.client.categories.visuals.BlockESP;
import com.zyrix.client.categories.visuals.BlockHighlight;
import com.zyrix.client.categories.visuals.BlockOverlay;
import com.zyrix.client.categories.visuals.CustomFlame;
import com.zyrix.client.categories.visuals.CustomSky;
import com.zyrix.client.categories.visuals.CustomWorld;
import com.zyrix.client.categories.visuals.FireFly;
import com.zyrix.client.categories.visuals.Freelook;
import com.zyrix.client.categories.visuals.Fullbright;
import com.zyrix.client.categories.visuals.HandCustomer;
import com.zyrix.client.categories.visuals.HandShader;
import com.zyrix.client.categories.visuals.HeatColor;
import com.zyrix.client.categories.visuals.HoleESP;
import com.zyrix.client.categories.visuals.JumpCircles;
import com.zyrix.client.categories.visuals.LootESP;
import com.zyrix.client.categories.visuals.MobESP;
import com.zyrix.client.categories.visuals.MotionBlur;
import com.zyrix.client.categories.visuals.NameTags;
import com.zyrix.client.categories.visuals.NoExplosions;
import com.zyrix.client.categories.visuals.NoFarmLag;
import com.zyrix.client.categories.visuals.NoFlame;
import com.zyrix.client.categories.visuals.Particles;
import com.zyrix.client.categories.visuals.PearlCatch;
import com.zyrix.client.categories.visuals.PearlPrediction;
import com.zyrix.client.categories.visuals.PlayerESP;
import com.zyrix.client.categories.visuals.RealisticWater;
import com.zyrix.client.categories.visuals.ShowHUD;
import com.zyrix.client.categories.visuals.SpawnerFinder;
import com.zyrix.client.categories.visuals.StorageESP;
import com.zyrix.client.categories.visuals.SwordInspect;
import com.zyrix.client.categories.visuals.TargetESP;
import com.zyrix.client.categories.visuals.Trails;
import com.zyrix.client.categories.visuals.Waypoints;
import ai.auth.Module;
import com.zyrix.client.utils.DeltaAngle;
import com.zyrix.client.utils.DirExtractionUtils;
import com.zyrix.client.utils.ExtUtils;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.InstanceTimeUtils;
import com.zyrix.client.utils.PlayerScaffold;
import com.zyrix.client.utils.ScaffoldTrade;
import com.zyrix.client.utils.SwordBot;

public class ModuleRegistry {
    private static final Map<Class<? extends Module>, Module> modulesByClass;
    private static final List<Module> modules;
    private static final Map<IconsPngType, List<Module>> modulesByCategory;

    static {
        modules = new ArrayList<>();
        modulesByCategory = new EnumMap<>(IconsPngType.class);
        modulesByClass = new IdentityHashMap<>();
    }

    private static void registerModule(Module module) {
        modules.add(module);
        modulesByClass.putIfAbsent(module.getClass(), module);
        modulesByCategory.get(module.getPageType()).add(module);
    }

    public static Module getModule(Class<? extends Module> clazz) {
        return modulesByClass.get(clazz);
    }

    public static List<Module> getModules() {
        return modules;
    }

    public static List<Module> getModulesByCategory(IconsPngType category) {
        return modulesByCategory.getOrDefault(category, new ArrayList<>());
    }

    public static void registerAllModules() {
        IconsPngType[] categories = IconsPngType.values();
        for (int i = 0; i < categories.length; ++i) {
            modulesByCategory.put(categories[i], new ArrayList<>());
        }
        registerModule(new ACAlert());
        registerModule(new AimAssist());
        registerModule(new AnchorHunter());
        registerModule(new AnchorMacro());
        registerModule(new AntiVanish());
        registerModule(new AtmosphericParticles());
        registerModule(new AutoAggroPearl());
        registerModule(new AutoAreaMiner());
        registerModule(new AutoAuctionFlipper());
        registerModule(new AutoBuilder());
        registerModule(new AutoCart());
        registerModule(new AutoClicker());
        registerModule(new AutoDrain());
        registerModule(new AutoElytraFinder());
        registerModule(new AutoElytraPilot());
        registerModule(new AutoHitCrystal());
        registerModule(new AutoHotbar());
        registerModule(new AutoInventoryTotem());
        registerModule(new AutoJumpReset());
        registerModule(new AutoMine());
        registerModule(new AutoPot());
        registerModule(new AutoPromo());
        registerModule(new AutoSell());
        registerModule(new AutoSellChest());
        registerModule(new AutoShieldBreaker());
        registerModule(new AutoSpear());
        registerModule(new AutoTool());
        registerModule(new AutoTotem());
        registerModule(new TotemHand());
        registerModule(new AutoTpaHere());
        registerModule(new AutoTrap());
        registerModule(new AutoWalk());
        registerModule(new AutoXP());
        registerModule(new BackTrack());
        registerModule(new Blink());
        registerModule(new BlockESP());
        registerModule(new BlockHighlight());
        registerModule(new BlockOverlay());
        registerModule(new Bloodhound());
        registerModule(new BoatFly());
        registerModule(new BoneDropper());
        registerModule(new Capes());
        registerModule(new ChunkFinder());
        registerModule(new ChunkFinderV2());
        registerModule(new ClientSounds());
        registerModule(new Configs());
        registerModule(new ZyrixRadio());
        registerModule(new CreamyKeys());
        registerModule(new Criticals());
        registerModule(new CrystalAura());
        registerModule(new CrystalOptimizer());
        registerModule(new CrystalPvpBot());
        registerModule(new CustomCrosshair());
        registerModule(new CustomFlame());
        registerModule(new CustomSkin());
        registerModule(new CustomSky());
        registerModule(new CustomWorld());
        registerModule(new DeepPlayerFinder());
        registerModule(new FakeCoordinates());
        registerModule(new FakeLag());
        registerModule(new FakePay());
        registerModule(new FakePlayer());
        registerModule(new FakeStats());
        registerModule(new Fastbreak());
        registerModule(new FastPlace());
        registerModule(new FireFly());
        registerModule(new Flight());
        registerModule(new FOVSlider());
        registerModule(new Freecam());
        registerModule(new Freelook());
        registerModule(new Friends());
        registerModule(new Fullbright());
        registerModule(new GamblingRigger());
        registerModule(new GUISettings());
        registerModule(new HandCustomer());
        registerModule(new HandShader());
        registerModule(new HeatColor());
        registerModule(new HitBoxes());
        registerModule(new HitSelect());
        registerModule(new HitSwap());
        registerModule(new HoleESP());
        registerModule(new InventoryCleaner());
        registerModule(new JumpCircles());
        registerModule(new KeepSprint());
        registerModule(new KeyPearl());
        registerModule(new KillAura());
        registerModule(new KnockbackDelay());
        registerModule(new License());
        registerModule(new LootESP());
        registerModule(new MaceBomber());
        registerModule(new MiddleClickFriend());
        registerModule(new MobESP());
        registerModule(new MotionBlur());
        registerModule(new NameProtect());
        registerModule(new NameTags());
        registerModule(new NetheriteFinder());
        registerModule(new NoExplosions());
        registerModule(new NoFarmLag());
        registerModule(new NoFlame());
        registerModule(new Notifications());
        registerModule(new ObsidianOptimizer());
        registerModule(new Panic());
        registerModule(new Particles());
        registerModule(new PearlCatch());
        registerModule(new PearlCatchAssist());
        registerModule(new PearlPrediction());
        registerModule(new PerfectWindCharge());
        registerModule(new PlayerESP());
        registerModule(new PotionRefill());
        registerModule(new Reach());
        registerModule(new RealisticWater());
        registerModule(new RegionMap());
        registerModule(new Relog());
        registerModule(new RtpBaseAlert());
        registerModule(new SafeAnchor());
        registerModule(new Scaffold());
        registerModule(new SeedAnalyzer());
        registerModule(new SelfDestruct());
        registerModule(new ShowHUD());
        registerModule(new SilentAim());
        registerModule(new SilentHome());
        registerModule(new SkinProtect());
        registerModule(new SpawnerFinder());
        registerModule(new SpawnerProtect());
        registerModule(new SpecialItemBuyer());
        registerModule(new SpeedHack());
        registerModule(new Sprint());
        registerModule(new StaffList());
        registerModule(new StorageESP());
        registerModule(new SusChunkFinder());
        registerModule(new SusChunkFinderV2());
        registerModule(new SwordInspect());
        registerModule(new SwordPvpBot());
        registerModule(new TargetESP());
        registerModule(new ThemeCustomizer());
        registerModule(new com.zyrix.client.categories.visuals.ArmorShaders());
        registerModule(new com.zyrix.client.categories.visuals.GroundReflections());
        registerModule(new TimeChanger());
        registerModule(new Trails());
        registerModule(new TridentAssist());
        registerModule(new TriggerBot());
        registerModule(new VillagerTradeBot());
        registerModule(new WanderingTraderFinder());
        registerModule(new Waypoints());
        registerModule(new WeatherChanger());
        registerModule(new WeatherNotifier());
        registerModule(new WTap());
        registerModule(new Xbowcart());
        registerModule(new Zoom());
    }

    public static void onGameTick() {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        ExtUtils.updateFlagAction();
        ClientThreadUtils.updateOptionsTime();
        PlayerInputOverride.updateFlagTick();
        EntityDamageUtils.updateTimeInstance();
        ConnectionTimeUtils.update();
        Module autoBuilderModule = getModule(AutoBuilder.class);
        AutoBuilder autoBuilder = autoBuilderModule instanceof AutoBuilder ab ? ab : null;
        if (autoBuilder != null) {
            autoBuilder.updateTeamLeaving();
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onReset();
        }
        if (autoBuilder != null) {
            autoBuilder.updateRestockDestroyed();
            autoBuilder.updateCancelledWorld();
        }
        Module villagerModule = getModule(VillagerTradeBot.class);
        if (villagerModule instanceof VillagerTradeBot villagerTradeBot) {
            villagerTradeBot.updateVillagerTrader();
        }
        InstanceTimeUtils.updateDequeArray();
        MathClampUtils.updateFlagClamp();
    }

    public static void onEndClientTick() {
    }

    public static void dispatchPacketSend(InventoryPlayer packetSendEvent) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onPacketSend(packetSendEvent);
        }
    }

    public static void dispatchPacketReceive(AutoVanish packetReceiveEvent) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onPacketReceive(packetReceiveEvent);
        }
    }

    public static void dispatchRender3D(QueueCommand render3DEvent) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        VertexBuilderUtils.handleCameraMatrix((MatrixStack) render3DEvent.matrices);
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onRender3D(render3DEvent);
        }
        Module autoBuilderModule = getModule(AutoBuilder.class);
        if (autoBuilderModule instanceof AutoBuilder autoBuilder) {
            autoBuilder.handleStateEnum(render3DEvent);
            autoBuilder.handleWriteCamera(render3DEvent);
        }
        Module areaMinerModule = getModule(AutoAreaMiner.class);
        if (areaMinerModule instanceof AutoAreaMiner autoAreaMiner && !autoAreaMiner.isEnabled()) {
            autoAreaMiner.handleProgressTick(render3DEvent);
        }
        Module villagerModule = getModule(VillagerTradeBot.class);
        if (villagerModule instanceof VillagerTradeBot villagerTradeBot) {
            villagerTradeBot.handlePickCamera(render3DEvent);
        }
        VertexBuilderUtils.updateDrawImmediate();
    }

    public static void dispatchRender2D(TickProgress render2DEvent) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onRender2D(render2DEvent);
        }
        Module autoBuilderModule = getModule(AutoBuilder.class);
        if (autoBuilderModule instanceof AutoBuilder autoBuilder) {
            autoBuilder.handleChestPlayer(render2DEvent);
            autoBuilder.handleBaseLeaving(render2DEvent);
        }
        Module villagerModule = getModule(VillagerTradeBot.class);
        if (villagerModule instanceof VillagerTradeBot villagerTradeBot) {
            villagerTradeBot.handlePickRight(render2DEvent);
        }
    }

    public static void dispatchZoomHud(ZoomHud event) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onZoomHud(event);
        }
    }

    public static void dispatchPostItemUse(Cooldown postItemUseEvent) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onPostItemUse(postItemUseEvent);
        }
    }

    public static void dispatchPreItemUse(ScaffoldTrade preItemUseEvent) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onPreItemUse(preItemUseEvent);
        }
        Module villagerModule = getModule(VillagerTradeBot.class);
        if (villagerModule instanceof VillagerTradeBot villagerTradeBot) {
            villagerTradeBot.handleVillagerTrader(preItemUseEvent);
        }
    }

    public static void dispatchButtonClick(Button event) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onButtonClick(event);
        }
        Module autoBuilderModule = getModule(AutoBuilder.class);
        if (autoBuilderModule instanceof AutoBuilder autoBuilder) {
            autoBuilder.handleKeybindScreen(event);
        }
    }

    public static void dispatchSwordBot(SwordBot event) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onSwordBot(event);
        }
        Module autoBuilderModule = getModule(AutoBuilder.class);
        if (autoBuilderModule instanceof AutoBuilder autoBuilder) {
            autoBuilder.handleKeybindScreen(event);
        }
        Module villagerModule = getModule(VillagerTradeBot.class);
        if (villagerModule instanceof VillagerTradeBot villagerTradeBot) {
            villagerTradeBot.handleKeybindScreen(event);
        }
    }

    public static void dispatchCameraAngle(DeltaAngle cameraEvent) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onCameraAngle(cameraEvent);
        }
    }

    public static void dispatchPlayerScaffold(PlayerScaffold event) {
        if (DirExtractionUtils.isFlag()) {
            return;
        }
        for (Module module : modules) {
            if (!module.isEnabled()) continue;
            module.onPlayerScaffold(event);
        }
    }
}
