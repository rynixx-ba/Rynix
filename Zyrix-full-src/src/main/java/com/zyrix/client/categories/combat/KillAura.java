package com.zyrix.client.categories.combat;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.categories.movement.Freecam;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.DoubleSetting;
import com.zyrix.client.config.EnumSetting;
import com.zyrix.client.config.FriendNameStore;
import com.zyrix.client.config.IntegerSetting;
import com.zyrix.client.config.RangeSetting;
import com.zyrix.client.entity.EntityPlayerUtilsLiving;
import com.zyrix.client.entity.EntityPlayerUtilsLiving.Options;
import com.zyrix.client.mixins.AccessorKeyBinding;
import com.zyrix.client.render.CodeCategoryUtils;
import com.zyrix.client.utils.ElytraAutoUtils;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.KnockbackMath;
import com.zyrix.client.utils.SwordBot;
import com.zyrix.client.utils.WTapCycle;
import com.zyrix.client.utils.WeaponStackChecks;
import com.zyrix.client.world.ClampMath;
import com.zyrix.client.world.MathClampUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/**
 * KillAura - full rewrite.
 *
 * <h2>Rotation pipeline</h2>
 * <ol>
 *   <li>Resolve the aim point on the target (hitbox centre or nearest point).</li>
 *   <li>Measure the yaw/pitch error against the managed rotation.</li>
 *   <li>Pick a per-tick step from the configured limits, shaped by the rotation mode.</li>
 *   <li>Post-process it with the resolver (GCD / momentum) and the humanizer.</li>
 *   <li>Commit it either silently (packet only) or to the visible camera.</li>
 * </ol>
 *
 * <h2>Timing pipeline</h2>
 * <p>1.8 mode fires on a randomized CPS interval, optionally snapped to the server
 * tick length measured from the client tick loop. 1.9 mode waits for the vanilla
 * attack cooldown with a configurable extra delay.</p>
 */
public class KillAura extends Module {
   /** Filter preset resolved from the Targets option. */
   private static final Options MOBS_ONLY = Options.INSTANCE.getInvisiblesAnimals(false);
   /** Rotation registration priority inside {@link MathClampUtils}. */
   private static final int ROTATION_PRIORITY = 60;
   /** Below this yaw error the fine pitch step takes over. */
   private static final float AIMED_YAW_THRESHOLD = 4.0F;
   /** Pitch error that unlocks the pitch acceleration multiplier. */
   private static final float PITCH_ACCEL_THRESHOLD = 15.0F;
   /** Ticks of boosted rotation after a landed hit. */
   private static final int HIT_BOOST_TICKS = 2;
   /** Multiplier applied while the hit boost is running. */
   private static final float HIT_BOOST_MULTIPLIER = 1.12F;
   /** Angle below which the aim snaps the last fraction of a degree instead of easing into it. */
   private static final float AIM_SNAP_EPSILON = 0.6F;
   /** Smallest step the easing may produce, so the crosshair never stalls short of the target. */
   private static final float AIM_MIN_STEP = 0.4F;
   /** Minimum share of the remaining error closed per tick, so a 180 degree turn stays fast. */
   private static final float AIM_MIN_SHARE = 0.35F;
   /** Ticks the managed rotation survives without a target before it re-seeds from the camera. */
   private static final int ROTATION_KEEP_TICKS = 20;
   /** Hard floor between two swings so a cooldown-less server cannot be clicked every tick. */
   private static final long MIN_CLICK_INTERVAL_MS = 45L;
   /** Ticks the sprint-stop has to be on the wire before the hit, or the server scores it as a sprint hit. */
   private static final int SPRINT_RESET_TICKS = 1;
   /** ~150 ms: long enough for a normal jump, short enough that a web cannot freeze the aura. */
   private static final int MAX_CRIT_WAIT_TICKS = 3;
   /** A moving hitbox can leave the ray for a tick; keep swinging through that gap. */
   private static final int AIM_GRACE_TICKS = 3;

   // ================================================================ targeting

   private final EnumSetting targetsSetting = new EnumSetting(
      "Targets", "Who KillAura attacks. Friends and teammates are excluded.",
      "Players", "Players", "Players + Mobs", "Mobs"
   );
   private final EnumSetting targetMode = new EnumSetting(
      "Target Mode", "How targets are prioritized when several are in range.",
      "Distance", "Distance", "Yaw", "Armor", "Threat", "Health"
   );
   private final EnumSetting aimPoint = new EnumSetting(
      "Aim Point", "Where on the hitbox the aim locks. Head/Neck is what makes the lock look tight.",
      "Head", "Head", "Neck", "Body", "Feet", "Closest"
   );
   private final DoubleSetting fov = new DoubleSetting(
      "FOV", "Cone used to ACQUIRE a target. 360 = any direction, including behind you, which is how Kynex plays. "
         + "Once a target is locked it is kept regardless of where you look.", 360.0, 10.0, 360.0, 5.0
   );
   private final DoubleSetting extraReach = new DoubleSetting(
      "Extra Reach", "Extra blocks past the vanilla 3.0 reach. Keep at 0.0 on servers with reach checks.",
      0.0, 0.0, 1.5, 0.1
   );
   private final DoubleSetting elytraRange = new DoubleSetting(
      "Elytra Range", "Extra attack range while gliding.", 0.0, 0.0, 3.0, 0.1
   );
   private final DoubleSetting elytraAimRange = new DoubleSetting(
      "Elytra Aim Range", "Acquire and aim distance while gliding.", 32.0, 3.0, 64.0, 1.0
   );
   private final BooleanSetting ignoreWalls = new BooleanSetting(
      "Ignore Walls", "Acquire targets even without line of sight.", true
   );
   private final BooleanSetting protectFriends = new BooleanSetting(
      "Protect Friends", "Never attack players on your friend list.", true
   );
   private final BooleanSetting weaponsOnly = new BooleanSetting(
      "Weapons Only", "Only operate while holding a melee weapon.", false
   );
   private final BooleanSetting lockTarget = new BooleanSetting(
      "Lock Target", "Keep the current target until it dies or leaves range instead of re-picking every tick.", true
   );
   private final BooleanSetting breakCarts = new BooleanSetting(
      "Break Carts", "Target and break nearby TNT minecarts before players.", false
   );

   // ================================================================ rotation

   private final EnumSetting rotationMode = new EnumSetting(
      "Rotation Mode",
      "Instant: snap every tick. Track: proportional approach. Smooth: constant slow step.",
      "Track", "Track", "Instant", "Smooth"
   );
   private final BooleanSetting turnCamera = new BooleanSetting(
      "Turn Camera", "Rotate your visible camera instead of using packet-only rotation.", false
   );
   private final DoubleSetting minYawStep = new DoubleSetting(
      "Min Yaw Step", "Constant yaw step used by Smooth mode, in degrees per tick.", 180.0, 1.0, 180.0, 1.0
   );
   private final DoubleSetting maxYawStep = new DoubleSetting(
      "Max Yaw Step", "Upper bound on the yaw step per tick, in degrees.", 55.0, 1.0, 180.0, 1.0
   );
   private final DoubleSetting maxPitchStep = new DoubleSetting(
      "Max Pitch Step", "Upper bound on the pitch step per tick, in degrees.", 24.0, 1.0, 90.0, 1.0
   );
   private final DoubleSetting aimedPitchStep = new DoubleSetting(
      "Aimed Pitch Step", "Pitch step once the yaw is already on target, for fine vertical correction.",
      10.0, 1.0, 90.0, 1.0
   );
   private final DoubleSetting smoothing = new DoubleSetting(
      "Smoothing",
      "Share of the remaining error the aim gives up per tick. 0 = snap straight onto the target, "
         + "which reads as the head shaking. 0.4-0.6 tracks smoothly without lagging behind.",
      0.45, 0.0, 0.9, 0.05
   );
   private final DoubleSetting pitchAccelerate = new DoubleSetting(
      "Pitch Accelerate", "Multiplier on the pitch step while the pitch error is large.", 1.0, 0.1, 5.0, 0.1
   );
   private final EnumSetting accelerateOnHit = new EnumSetting(
      "Accelerate On Hit", "Which axis gets the temporary speed boost right after a landed hit.",
      "Off", "Off", "Both", "Yaw", "Pitch"
   );
   private final BooleanSetting humanize = new BooleanSetting(
      "Humanize", "Quantize every step to the mouse sensitivity (GCD) so a real mouse could produce it.", true
   );
   private final EnumSetting resolver = new EnumSetting(
      "Resolver",
      "Post-process the step. Strict: always quantize to GCD. Smooth: average with the previous step.",
      "Off", "Off", "Strict", "Smooth"
   );
   private final EnumSetting moveFix = new EnumSetting(
      "Move Fix", "Re-base WASD onto the silent rotation so movement does not fight the server aim.",
      "Strict", "Strict", "Off"
   );
   private final BooleanSetting revealPose = new BooleanSetting(
      "Reveal Pose", "In third person, turn your rendered head and body toward the target.", true
   );

   // ================================================================ timing

   private final EnumSetting timing = new EnumSetting(
      "Timing",
      "1.9: one swing per vanilla attack cooldown, damage-scaled. 1.8: fixed clicks per second.",
      "1.9", "1.9", "1.8"
   );
   private final DoubleSetting charge = new DoubleSetting(
      "Charge", "1.9 only. Minimum attack charge before swinging. 1.0 = only at full charge. "
         + "Vanilla awards a crit above 0.9, so 0.92 is the fastest setting that still crits.",
      0.92, 0.5, 1.0, 0.01
   );
   private final RangeSetting cpsRange = new RangeSetting(
      "Attacks per Second", "1.8 only. Randomized clicks per second.", 8.0, 13.0, 1.0, 20.0, 0.5
   );
   private final RangeSetting extraDelayTicks = new RangeSetting(
      "Extra Delay", "1.9 only. Extra ticks to wait past the charge. Negative swings earlier.",
      0.0, 0.0, -20.0, 20.0, 0.1
   );
   private final BooleanSetting tpsSync = new BooleanSetting(
      "TPS Sync", "Snap the click interval to the measured server tick length.", true
   );
   private final BooleanSetting randomHitDelay = new BooleanSetting(
      "Random Hit Delay", "Jitter the click interval by +-15% so the cadence is not perfectly uniform.", true
   );
   private final EnumSetting critsMode = new EnumSetting(
      "Crits",
      "Off: swing whenever charged. Wait: while airborne hold the swing until you start falling. "
         + "Jump: hop automatically and time the swing to the descent. "
         + "Both crit modes drop your sprint at the hit, because a sprint hit never crits.",
      "Wait", "Off", "Wait", "Jump"
   );
   private final BooleanSetting combo = new BooleanSetting(
      "Combo (W-Tap)",
      "On the ground, let go of W for a tick after every landed hit so the next one goes out as a "
         + "fresh sprint hit with full knockback. This is what keeps an opponent locked in a combo.",
      true
   );
   private final IntegerSetting comboRelease = new IntegerSetting(
      "Combo Release", "Milliseconds to wait after the hit before letting go of W.", 0, 0, 200, 10
   );
   private final RangeSetting comboHold = new RangeSetting(
      "Combo Hold", "Milliseconds W stays let go. 0-50 = one tick, the fastest reset.",
      50.0, 90.0, 0.0, 300.0, 10.0
   );

   // ================================================================ shield

   private final BooleanSetting releaseShield = new BooleanSetting(
      "Release Shield Before Attack", "Stop blocking right before swinging so your own shield does not eat the hit.", true
   );
   private final BooleanSetting shieldBreaker = new BooleanSetting(
      "Shield Breaker", "Switch to an axe in your hotbar while the target is blocking.", false
   );
   private final BooleanSetting pauseShield = new BooleanSetting(
      "Pause Shield", "Pause the aura while you are blocking with a shield.", false
   );
   private final BooleanSetting shieldCheck = new BooleanSetting(
      "Shield Check", "Skip blocking players unless an axe, ShieldBreaker, HitSwap or MaceBomber is ready.", false
   );

   // ================================================================ misc

   private final BooleanSetting pauseWhileEating = new BooleanSetting(
      "Pause While Eating", "Pause while eating, drinking or using an item.", true
   );
   private final BooleanSetting rayTrace = new BooleanSetting(
      "Ray Trace", "Also require a real ray against the hitbox. A short grace window is kept so strafing does not drop the swing.", false
   );
   private final DoubleSetting hitTolerance = new DoubleSetting(
      "Hit Tolerance", "Angle in degrees the aim may be off while still allowing a swing. Too small makes the aura skip hits when either player is moving.",
      7.0, 1.0, 20.0, 0.5
   );
   private final BooleanSetting switchTargets = new BooleanSetting(
      "Switch", "Rotate to the next target instead of sticking to one.", false
   );
   private final BooleanSetting requireMouseDown = new BooleanSetting(
      "Require Mouse Down", "Only operate while left click is physically held.", false
   );
   private final BooleanSetting disableOnDeath = new BooleanSetting(
      "Disable On Death", "Turn the module off when you die.", false
   );

   // ================================================================ runtime

   private LivingEntity target;
   /** Current KillAura target for the Kynex TargetHUD (null while idle). */
   public LivingEntity getCurrentTarget() {
      return this.target;
   }

   private float managedYaw;
   private float managedPitch;
   private boolean rotationInitialised;
   private boolean onTarget;
   private long nextAttackAtMs;
   private long lastAttackMs;
   private int switchIndex;
   private int hitBoostTicks;
   private int lostTargetTicks;
   private float prevYawStep;
   private float prevPitchStep;
   private long lastTickNs;
   private float tickMsAverage = 50.0F;
   private float currentTps = 20.0F;
   /** Ticks the crit driver keeps the jump key pressed after requesting a hop. */
   private int jumpHoldTicks;
   /** Ticks left before the swing is allowed after a sprint reset. */
   private int sprintResetTicks;
   /** Ticks the sprint key stays forced up so tickMovement cannot re-arm sprint mid-crit. */
   private int sprintSuppressTicks;
   /** Ticks a crit has been waited on; past the limit the aura swings anyway. */
   private int critWaitTicks;
   /** Ticks the raycast result stays valid after the ray slips off a moving hitbox. */
   private int aimGraceTicks;
   /** W-tap state machine reused from the standalone W Tap module. */
   private final WTapCycle comboCycle = new WTapCycle();
   private long comboClock;
   /** Hotbar slot the shield breaker swapped away from, restored a moment later. -1 = idle. */
   private int shieldRestoreSlot = -1;
   private long shieldRestoreAtMs;

   // Reveal pose state read by MixinLivingEntityRenderer.
   private static volatile boolean revealActive;
   private static volatile float lockedYaw;
   private static volatile float lockedPitch;

   public KillAura() {
      // The first argument is the display label used by the click GUI
      // (BetaListening renders Module#getCategory as the row title), not the tab.
      // The tab comes from the IconsPngType below.
      super("KillAura", IconsPngType.COMBAT);
      this.addSettings(
         new ConfigSetting[]{
            this.targetsSetting,
            this.targetMode,
            this.aimPoint,
            this.fov,
            this.extraReach,
            this.elytraRange,
            this.elytraAimRange,
            this.ignoreWalls,
            this.protectFriends,
            this.weaponsOnly,
            this.lockTarget,
            this.breakCarts,
            this.rotationMode,
            this.turnCamera,
            this.minYawStep,
            this.maxYawStep,
            this.maxPitchStep,
            this.aimedPitchStep,
            this.smoothing,
            this.pitchAccelerate,
            this.accelerateOnHit,
            this.humanize,
            this.resolver,
            this.moveFix,
            this.revealPose,
            this.timing,
            this.charge,
            this.cpsRange,
            this.extraDelayTicks,
            this.tpsSync,
            this.randomHitDelay,
            this.critsMode,
            this.combo,
            this.comboRelease,
            this.comboHold,
            this.releaseShield,
            this.shieldBreaker,
            this.pauseShield,
            this.shieldCheck,
            this.pauseWhileEating,
            this.rayTrace,
            this.hitTolerance,
            this.switchTargets,
            this.requireMouseDown,
            this.disableOnDeath
         }
      );
   }

   // ================================================================ lifecycle

   @Override
   protected void onEnable() {
      this.resetState();
      this.lastTickNs = 0L;
   }

   @Override
   protected void onDisable() {
      this.resetState();
      MathClampUtils.updateFlag();
   }

   private void resetState() {
      this.target = null;
      this.onTarget = false;
      this.rotationInitialised = false;
      this.switchIndex = 0;
      this.hitBoostTicks = 0;
      this.lostTargetTicks = 0;
      this.prevYawStep = 0.0F;
      this.prevPitchStep = 0.0F;
      this.nextAttackAtMs = 0L;
      this.lastAttackMs = 0L;
      this.jumpHoldTicks = 0;
      this.sprintResetTicks = 0;
      this.sprintSuppressTicks = 0;
      this.critWaitTicks = 0;
      this.aimGraceTicks = 0;
      this.shieldRestoreSlot = -1;
      this.shieldRestoreAtMs = 0L;
      this.comboClock = 0L;
      if (mc.options != null) {
         // Restore before clearing the cycle: isReleased() is only true while a tap is live.
         this.restoreForwardKey();
         // Never leave the jump key latched down after the module stops.
         mc.options.jumpKey.setPressed(false);
      }
      this.comboCycle.reset();
      revealActive = false;
      if (mc.player != null) {
         this.managedYaw = mc.player.getYaw();
         this.managedPitch = mc.player.getPitch();
      }
   }

   // ================================================================ main loop

   @Override
   public void onReset() {
      this.updateTpsSample();

      ClientPlayerEntity player = mc.player;
      if (player == null || mc.world == null) {
         this.clearAim();
         return;
      }

      this.tickJumpRelease();
      this.tickShieldRestore(player);
      this.tickCombo();
      this.tickSprintRestore();

      if (this.disableOnDeath.isEnabled() && (player.isDead() || player.getHealth() <= 0.0F)) {
         this.setEnabled(false);
         return;
      }

      if (Freecam.isInstanceFlag()) {
         this.clearAim();
         return;
      }

      if (this.pauseWhileEating.isEnabled() && player.isUsingItem() && !player.isBlocking()) {
         this.clearAim();
         return;
      }

      if (this.pauseShield.isEnabled() && player.isBlocking()) {
         this.clearAim();
         return;
      }

      if (mc.currentScreen != null || !mc.isWindowFocused()) {
         this.clearAim();
         return;
      }

      if (this.requireMouseDown.isEnabled() && !isLeftMouseDown()) {
         this.clearAim();
         return;
      }

      if (this.weaponsOnly.isEnabled() && !WeaponStackChecks.isMeleeWeapon(player.getMainHandStack())) {
         this.clearAim();
         return;
      }

      if (this.breakCarts.isEnabled() && this.tryBreakNearestCart(player)) {
         return;
      }

      this.updateTarget(player);
      if (this.target == null) {
         this.clearAim();
         return;
      }

      this.updateRotation(player, this.target);
      this.handleAttack(player);
   }

   /** Drops the current aim and lets the silent clamp decay on its own. */
   private void clearAim() {
      this.target = null;
      this.onTarget = false;
      this.hitBoostTicks = 0;
      revealActive = false;
      // Keep the managed rotation for a moment so a one-tick flicker does not restart the
      // whole sweep from the camera; only a real loss re-seeds it.
      if (++this.lostTargetTicks > ROTATION_KEEP_TICKS) {
         this.rotationInitialised = false;
      }
   }

   // ================================================================ server tick rate

   /** Rolling estimate of the server tick length, sampled once per client tick. */
   private void updateTpsSample() {
      long now = System.nanoTime();
      if (this.lastTickNs != 0L) {
         float deltaMs = (now - this.lastTickNs) / 1.0E6F;
         if (deltaMs > 1.0F && deltaMs < 2000.0F) {
            this.tickMsAverage += (deltaMs - this.tickMsAverage) * 0.08F;
         }
      }
      this.lastTickNs = now;
      this.currentTps = MathHelper.clamp(1000.0F / Math.max(1.0F, this.tickMsAverage), 1.0F, 20.0F);
   }

   private double getTickLengthMs() {
      return 1000.0 / Math.max(1.0, this.currentTps);
   }

   // ================================================================ targeting

   private Options getTargetFilter() {
      return switch (this.targetsSetting.getCurrentOption()) {
         case "Players + Mobs" -> Options.INSTANCE;
         case "Mobs" -> MOBS_ONLY;
         default -> Options.INSTANCE2;
      };
   }

   private double getReach(ClientPlayerEntity player) {
      double base = 3.0 + this.extraReach.getValue();
      return player.isGliding() ? base + this.elytraRange.getValue() : base;
   }

   private double getAcquireRange(ClientPlayerEntity player) {
      double reach = this.getReach(player);
      return player.isGliding() ? Math.max(reach, this.elytraAimRange.getValue()) : reach;
   }

   private void updateTarget(ClientPlayerEntity player) {
      if (this.lockTarget.isEnabled() && this.isStillValid(player, this.target)) {
         return;
      }

      Options filter = this.getTargetFilter();
      double acquire = this.getAcquireRange(player);
      Box search = player.getBoundingBox().expand(acquire + 1.5);
      List<LivingEntity> candidates = new ArrayList<>();

      for (LivingEntity candidate : mc.world.getEntitiesByClass(LivingEntity.class, search, LivingEntity::isAlive)) {
         if (this.passesFilter(candidate, filter) && this.isValidTarget(player, candidate, acquire)) {
            candidates.add(candidate);
         }
      }

      if (candidates.isEmpty()) {
         this.target = null;
         return;
      }

      candidates.sort(this.comparatorFor(player));
      int index = this.switchTargets.isEnabled() ? this.switchIndex % candidates.size() : 0;
      LivingEntity selected = candidates.get(index);

      // The click timer deliberately survives a target change: resetting it here made the
      // aura fire once per tick whenever the target flickered in and out of the cone.
      if (this.target == null || !this.target.equals(selected)) {
         this.onTarget = false;
      }
      this.target = selected;
   }

   /** Target still alive and in range. A locked target is not dropped by the FOV cone. */
   private boolean isStillValid(ClientPlayerEntity player, LivingEntity entity) {
      if (entity == null || entity.isRemoved() || !entity.isAlive()) {
         return false;
      }
      return this.passesFilter(entity, this.getTargetFilter())
         && this.isValidTarget(player, entity, this.getAcquireRange(player), false);
   }

   /** Local re-implementation of the shared filter so Protect Friends can be toggled. */
   private boolean passesFilter(LivingEntity entity, Options filter) {
      if (!entity.isAlive() || entity.isRemoved() || entity.isDead() || entity.getHealth() <= 0.0F || entity.isSpectator()) {
         return false;
      }
      if (entity instanceof ArmorStandEntity) {
         return false;
      }
      if (!filter.invisibles() && EntityPlayerUtilsLiving.canStackEmpty(entity)) {
         return false;
      }
      if (this.protectFriends.isEnabled() && FriendNameStore.canFlag(entity)) {
         return false;
      }
      if (entity instanceof PlayerEntity other) {
         if (!filter.players()) {
            return false;
         }
         return filter.teammates() || !EntityPlayerUtilsLiving.canScoreboardTeam(other);
      }
      return EntityPlayerUtilsLiving.canFlag(entity) ? filter.mobs() : filter.animals();
   }

   private Comparator<LivingEntity> comparatorFor(ClientPlayerEntity player) {
      return switch (this.targetMode.getCurrentOption()) {
         case "Yaw" -> Comparator.comparingDouble(e -> {
            float[] angles = MathClampUtils.getWrapDegrees(player.getEyePos(), e.getBoundingBox().getCenter());
            return Math.abs(MathHelper.wrapDegrees(angles[0] - player.getYaw()));
         });
         case "Armor" -> Comparator.comparingInt(LivingEntity::getArmor).reversed();
         case "Threat" -> Comparator.comparingDouble((LivingEntity e) ->
            (e instanceof PlayerEntity ? e.getArmor() * 2.0 : 0.0) - e.getHealth() * 0.5 - EntityPlayerUtilsLiving.getMinMax(e)
         ).reversed();
         case "Health" -> Comparator.comparingDouble(LivingEntity::getHealth);
         default -> Comparator.comparingDouble(EntityPlayerUtilsLiving::getMinMax);
      };
   }

   private boolean isValidTarget(ClientPlayerEntity player, LivingEntity candidate, double acquireRange) {
      return this.isValidTarget(player, candidate, acquireRange, true);
   }

   private boolean isValidTarget(ClientPlayerEntity player, LivingEntity candidate, double acquireRange, boolean applyFov) {
      if (candidate == player || candidate == player.getVehicle()) {
         return false;
      }

      if (!this.ignoreWalls.isEnabled() && !EntityPlayerUtilsLiving.canSeeBounding(candidate)) {
         return false;
      }

      Vec3d aimPoint = this.getAimPoint(candidate);
      if (!this.isWithinReach(player, candidate, acquireRange)) {
         return false;
      }

      // 360 means no cone at all: the target may be anywhere around the player, including
      // directly behind the camera. The silent rotation still aims at it before the swing.
      if (applyFov && this.fov.getValue() < 360.0) {
         float[] angles = MathClampUtils.getWrapDegrees(player.getEyePos(), aimPoint);
         float yawDiff = Math.abs(MathHelper.wrapDegrees(angles[0] - this.getReferenceYaw(player)));
         if (yawDiff > this.fov.getValue() / 2.0) {
            return false;
         }
      }

      if (this.shieldCheck.isEnabled()
         && !this.hasShieldBypass(player)
         && candidate instanceof PlayerEntity other
         && other.isBlocking()) {
         return false;
      }

      return true;
   }

   /**
    * Reach measured from the eye to the <em>nearest point on the hitbox</em>, the same way the
    * server validates an attack.
    *
    * <p>The previous check measured eye-to-aimPoint, and with {@code Aim Point = Head} that
    * is roughly half a block farther than the hitbox edge. The aura therefore dropped a
    * target while the server would still have accepted the swing — visible as "it stops
    * hitting once the enemy is a little further away". Measuring the box keeps the full
    * vanilla 3.0 reach without raising Extra Reach.</p>
    */
   private boolean isWithinReach(ClientPlayerEntity player, LivingEntity entity, double range) {
      Vec3d eye = player.getEyePos();
      Box box = entity.getBoundingBox();
      double dx = eye.x - MathHelper.clamp(eye.x, box.minX, box.maxX);
      double dy = eye.y - MathHelper.clamp(eye.y, box.minY, box.maxY);
      double dz = eye.z - MathHelper.clamp(eye.z, box.minZ, box.maxZ);
      return dx * dx + dy * dy + dz * dz <= range * range;
   }

   /**
    * Yaw the acquisition cone is measured against.
    *
    * <p>In silent mode the camera stays where the player points it, so measuring the FOV
    * against the camera would drop the target every time the player looks away and reset
    * the aim mid-sweep. Once the managed rotation is live, that is the reference instead.</p>
    */
   private float getReferenceYaw(ClientPlayerEntity player) {
      if (!this.turnCamera.isEnabled() && this.rotationInitialised) {
         return this.managedYaw;
      }
      return player.getYaw();
   }

   private boolean hasShieldBypass(ClientPlayerEntity player) {
      if (player.getMainHandStack().getItem() instanceof AxeItem) {
         return true;
      }
      if (this.shieldBreaker.isEnabled() && this.findAxeSlot(player) >= 0) {
         return true;
      }
      if (ModuleRegistry.getModule(AutoShieldBreaker.class) instanceof AutoShieldBreaker breaker && breaker.isEnabled()) {
         return true;
      }
      if (ModuleRegistry.getModule(HitSwap.class) instanceof HitSwap swap && swap.isEnabled()) {
         return true;
      }
      return ModuleRegistry.getModule(MaceBomber.class) instanceof MaceBomber mace && mace.isEnabled();
   }

   /** Point on the target the aim converges to. */
   private Vec3d getAimPoint(LivingEntity entity) {
      Box box = entity.getBoundingBox();
      String mode = this.aimPoint.getCurrentOption();

      if ("Closest".equals(mode)) {
         Vec3d eye = mc.player != null ? mc.player.getEyePos() : box.getCenter();
         return new Vec3d(
            MathHelper.clamp(eye.x, box.minX, box.maxX),
            MathHelper.clamp(eye.y, box.minY, box.maxY),
            MathHelper.clamp(eye.z, box.minZ, box.maxZ)
         );
      }

      double height = box.maxY - box.minY;
      double y = switch (mode) {
         case "Head" -> box.maxY - 0.18;
         case "Neck" -> box.maxY - 0.35;
         case "Body" -> box.minY + height * 0.55;
         case "Feet" -> box.minY + 0.12;
         default -> box.getCenter().y;
      };
      return new Vec3d((box.minX + box.maxX) * 0.5, y, (box.minZ + box.maxZ) * 0.5);
   }

   // ================================================================ TNT carts

   private boolean tryBreakNearestCart(ClientPlayerEntity player) {
      double reach = this.getReach(player);
      Box search = player.getBoundingBox().expand(reach);
      List<TntMinecartEntity> carts = mc.world.getEntitiesByClass(TntMinecartEntity.class, search, Entity::isAlive);
      if (carts.isEmpty()) {
         return false;
      }

      TntMinecartEntity nearest = null;
      double bestDistance = Double.MAX_VALUE;
      for (TntMinecartEntity cart : carts) {
         double distance = player.getEyePos().distanceTo(cart.getBoundingBox().getCenter());
         if (distance <= reach && distance < bestDistance) {
            bestDistance = distance;
            nearest = cart;
         }
      }
      if (nearest == null) {
         return false;
      }

      this.target = null;
      this.rotationInitialised = false;
      Vec3d aimPoint = nearest.getBoundingBox().getCenter();
      float[] angles = MathClampUtils.getWrapDegrees(player.getEyePos(), aimPoint);
      this.managedYaw = angles[0];
      this.managedPitch = MathHelper.clamp(angles[1], -90.0F, 90.0F);
      this.applyRotation(player);

      if (this.isCooldownReady(player)) {
         this.attack(player, nearest);
      }
      return true;
   }

   // ================================================================ rotation

   private void updateRotation(ClientPlayerEntity player, LivingEntity entity) {
      this.lostTargetTicks = 0;
      Vec3d aimPoint = this.getAimPoint(entity);
      float[] desired = MathClampUtils.getWrapDegrees(player.getEyePos(), aimPoint);

      if (!this.rotationInitialised) {
         this.managedYaw = player.getYaw();
         this.managedPitch = player.getPitch();
         this.rotationInitialised = true;
      }

      float yawError = MathHelper.wrapDegrees(desired[0] - this.managedYaw);
      float pitchError = desired[1] - this.managedPitch;
      float absYawError = Math.abs(yawError);

      float yawLimit = (float)randomBetween(this.minYawStep.getValue(), this.maxYawStep.getValue());
      float pitchLimit = (float)this.maxPitchStep.getValue();

      if (absYawError < AIMED_YAW_THRESHOLD) {
         pitchLimit = (float)this.aimedPitchStep.getValue();
      }
      if (Math.abs(pitchError) > PITCH_ACCEL_THRESHOLD) {
         pitchLimit *= (float)this.pitchAccelerate.getValue();
      }

      if (this.hitBoostTicks > 0) {
         switch (this.accelerateOnHit.getCurrentOption()) {
            case "Yaw" -> yawLimit *= HIT_BOOST_MULTIPLIER;
            case "Pitch" -> pitchLimit *= HIT_BOOST_MULTIPLIER;
            case "Off" -> {
            }
            default -> {
               yawLimit *= HIT_BOOST_MULTIPLIER;
               pitchLimit *= HIT_BOOST_MULTIPLIER;
            }
         }
         this.hitBoostTicks--;
      }

      float yawStep;
      float pitchStep;
      switch (this.rotationMode.getCurrentOption()) {
         case "Instant" -> {
            yawStep = yawError;
            pitchStep = pitchError;
         }
         case "Smooth" -> {
            float constant = (float)this.minYawStep.getValue();
            yawStep = MathHelper.clamp(yawError, -constant, constant);
            pitchStep = MathHelper.clamp(pitchError, -constant, constant);
         }
         default -> {
            // Track: travel at full speed up to the limit, then ease the last part of the error.
            // Landing exactly on the target every tick is what made the head shake: the aim
            // mirrored every micro-move of the enemy. Giving up only part of the remaining
            // error per tick makes it follow instead of twitch.
            yawStep = this.softenStep(MathHelper.clamp(yawError, -yawLimit, yawLimit), yawError);
            pitchStep = this.softenStep(MathHelper.clamp(pitchError, -pitchLimit, pitchLimit), pitchError);
         }
      }

      yawStep = this.postProcessStep(yawStep, this.prevYawStep);
      pitchStep = this.postProcessStep(pitchStep, this.prevPitchStep);

      this.prevYawStep = yawStep;
      this.prevPitchStep = pitchStep;

      this.managedYaw = MathHelper.wrapDegrees(this.managedYaw + yawStep);
      this.managedPitch = MathHelper.clamp(this.managedPitch + pitchStep, -90.0F, 90.0F);

      this.applyRotation(player);

      // The swing gate is an angle cone, not a perfect ray. A strict ray against a Moving
      // hitbox flickers out for a tick at a time, which reads as "the aura stopped hitting".
      boolean aligned = this.isAngleOnTarget(entity);
      if (this.rayTrace.isEnabled()) {
         if (this.isAimingAt(player, entity, this.getReach(player))) {
            this.aimGraceTicks = AIM_GRACE_TICKS;
         }
         this.onTarget = aligned && this.aimGraceTicks > 0;
         if (this.aimGraceTicks > 0) {
            this.aimGraceTicks--;
         }
      } else {
         this.onTarget = aligned;
      }
   }

   /**
    * Eases one axis toward the target.
    *
    * <p>Takes a fixed share of the remaining error so the approach decays instead of snapping
    * onto every micro-move, then snaps the last fraction of a degree so the aim actually
    * settles instead of asymptotically trailing the target.</p>
    */
   private float softenStep(float step, float error) {
      float share = (float)this.smoothing.getValue();
      if (share <= 0.0F) {
         return step;
      }
      if (Math.abs(error) <= AIM_SNAP_EPSILON) {
         return error;
      }
      float eased = step * (1.0F - share);
      // Close at least a fixed share of the remaining error every tick. A flat floor alone
      // made a 180 degree turn take seconds: the exponential part died out long before the
      // aim got around, then crawled at 0.4 degrees per tick.
      float minStep = Math.signum(error) * Math.max(AIM_MIN_STEP, Math.abs(error) * AIM_MIN_SHARE);
      return Math.abs(eased) < Math.abs(minStep) ? minStep : eased;
   }

   /** Resolver + humanizer post-processing for one axis. */
   private float postProcessStep(float step, float previous) {
      String mode = this.resolver.getCurrentOption();
      float result = step;

      if (this.humanize.isEnabled() || "Strict".equals(mode)) {
         float gcd = ClampMath.getSensitivityMouse();
         if (gcd > 1.0E-5F) {
            result = Math.round(result / gcd) * gcd;
         }
      }
      if ("Smooth".equals(mode)) {
         result = (result + previous) * 0.5F;
      }
      return result;
   }

   private void applyRotation(ClientPlayerEntity player) {
      if (this.turnCamera.isEnabled()) {
         player.setYaw(this.managedYaw);
         player.setPitch(this.managedPitch);
         revealActive = false;
         return;
      }

      boolean moveFixOn = "Strict".equals(this.moveFix.getCurrentOption()) && isMoveKeyDown();
      lockedYaw = this.managedYaw;
      lockedPitch = this.managedPitch;
      revealActive = this.revealPose.isEnabled();
      MathClampUtils.handleWrapDegrees(
         this, this.managedYaw, this.managedPitch, ROTATION_PRIORITY, true, moveFixOn, false, 180.0F
      );
   }

   /** True when the managed rotation intersects the target hitbox. */
   private boolean isAimingAt(ClientPlayerEntity player, LivingEntity entity, double reach) {
      Vec3d eye = player.getEyePos();
      Vec3d direction = Vec3d.fromPolar(this.managedPitch, this.managedYaw);
      Vec3d end = eye.add(direction.multiply(reach + 0.5));
      Box box = entity.getBoundingBox().expand(entity.getTargetingMargin());
      return box.raycast(eye, end).isPresent();
   }

   /** Angle-only validation, with a tolerance wide enough to survive movement. */
   private boolean isAngleOnTarget(LivingEntity entity) {
      if (mc.player == null) {
         return false;
      }
      float[] desired = MathClampUtils.getWrapDegrees(mc.player.getEyePos(), this.getAimPoint(entity));
      float yawError = Math.abs(MathHelper.wrapDegrees(desired[0] - this.managedYaw));
      float pitchError = Math.abs(desired[1] - this.managedPitch);
      float tolerance = (float)this.hitTolerance.getValue();
      return yawError <= tolerance && pitchError <= tolerance;
   }

   // ================================================================ attacking

   private void handleAttack(ClientPlayerEntity player) {
      if (this.target == null || !this.onTarget) {
         return;
      }

      if (this.shieldBreaker.isEnabled() && this.tryShieldBreak(player)) {
         return;
      }

      long now = System.currentTimeMillis();
      if (!this.isSwingReady(player, now)) {
         return;
      }

      if (!this.critGate(player)) {
         return;
      }

      this.attack(player, this.target);
      this.lastAttackMs = now;
      this.nextAttackAtMs = now + this.computeClickDelayMs();
   }

   /** True when the current timing mode would allow a swing right now. */
   private boolean isSwingReady(ClientPlayerEntity player, long now) {
      if ("1.9".equals(this.timing.getCurrentOption())) {
         return now - this.lastAttackMs >= MIN_CLICK_INTERVAL_MS && this.isCooldownReady(player);
      }
      return now >= this.nextAttackAtMs;
   }

   /**
    * Crit driver. Returns true only when the swing that follows will actually be a crit.
    *
    * <p>Vanilla (1.9+) only awards the crit when the attack charge is above 0.9, the player is
    * airborne with {@code fallDistance > 0}, and the player is <em>not sprinting</em>. The last
    * condition is the one that silently killed every crit here: jumping always happens while
    * sprinting, so the aura waited for a window that could never open. Sprint is therefore
    * dropped on the tick the window opens, right before the attack goes out.</p>
    */
   private boolean critGate(ClientPlayerEntity player) {
      String mode = this.critsMode.getCurrentOption();
      if ("Off".equals(mode)) {
         this.critWaitTicks = 0;
         return true;
      }

      boolean airborne = !player.isOnGround();

      if ("Jump".equals(mode)) {
         if (!airborne) {
            // A hop can fail under a low ceiling or in a cobweb. Do not trade away the
            // whole fight waiting for a jump that never leaves the ground.
            if (this.critWaitTicks++ > MAX_CRIT_WAIT_TICKS) {
               this.critWaitTicks = 0;
               return true;
            }
            this.requestJump();
            return false;
         }
         if (player.getVelocity().y > 0.0) {
            // Still rising, fallDistance is 0 so a swing here cannot crit.
            return false;
         }
      } else {
         // Wait: swing freely on the ground, and in the air hold the swing until the descent.
         if (!airborne) {
            this.critWaitTicks = 0;
            this.sprintResetTicks = 0;
            return true;
         }
         if (player.getVelocity().y > 0.0) {
            return false;
         }
      }

      if (this.finishCritWindow(player)) {
         this.critWaitTicks = 0;
         return true;
      }

      // A crit is a bonus, never a reason to lose the trade. A cobweb keeps fallDistance
      // near zero for many ticks, so cap the wait and take the plain hit instead of
      // standing there doing nothing while the opponent keeps swinging.
      if (++this.critWaitTicks > MAX_CRIT_WAIT_TICKS) {
         this.critWaitTicks = 0;
         return true;
      }
      return false;
   }

   /**
    * Descending: clear what still blocks a crit, then report whether the window is open.
    *
    * <p>Sprint cannot simply be cleared on the attack tick. {@code setSprinting(false)} only
    * flips a local flag; the {@code ClientCommandC2SPacket} that tells the server rides along
    * with the <em>next</em> movement packet, which is sent before this module ticks. Attacking
    * in the same tick therefore still reaches the server as a sprint hit and no crit is
    * awarded. The swing waits one tick so the stop packet is already on the wire.</p>
    */
   private boolean finishCritWindow(ClientPlayerEntity player) {
      if (player.isSprinting()) {
         player.setSprinting(false);
         this.suppressSprintKey(true);
         this.sprintSuppressTicks = 2;
         this.sprintResetTicks = SPRINT_RESET_TICKS;
         return false;
      }
      if (this.sprintResetTicks > 0) {
         this.sprintResetTicks--;
         return false;
      }
      if (this.canCrit(player)) {
         return true;
      }
      // Water, ladders and vehicles make a crit impossible; do not freeze the aura there.
      return player.isTouchingWater() || player.isClimbing() || player.hasVehicle();
   }

   // ================================================================ combo (W-tap)

   /**
    * Starts a W-tap after a grounded hit.
    *
    * <p>A sprint hit knocks the target back further than a standing one. Letting go of W for a
    * tick resets the sprint flag, so the next swing is scored as a fresh sprint hit instead of a
    * weaker follow-up. Chaining that is what keeps an opponent from ever getting a swing back.</p>
    */
   private void armCombo(ClientPlayerEntity player) {
      if (!this.combo.isEnabled() || !player.isOnGround() || !this.comboCycle.isIdle()) {
         return;
      }
      // The standalone W Tap module owns the forward key while it is on; do not fight it.
      if (this.isWTapModuleActive()) {
         return;
      }
      if (mc.options == null || !this.isRawKeyHeld(mc.options.forwardKey)) {
         return;
      }
      int delay = KnockbackMath.msToTicks(this.comboRelease.getValue());
      int hold = Math.max(1, KnockbackMath.msToTicks(randomBetween(this.comboHold.getMin(), this.comboHold.getMax())));
      this.comboCycle.armTap(this.comboClock, delay, hold);
   }

   /** Drives the W-tap state machine once per client tick. */
   private void tickCombo() {
      this.comboClock++;
      if (this.comboCycle.isIdle() || mc.options == null) {
         return;
      }
      KeyBinding forward = mc.options.forwardKey;
      boolean held = this.isRawKeyHeld(forward);
      switch (this.comboCycle.advanceTap(this.comboClock, held)) {
         case RELEASE, HOLD -> ElytraAutoUtils.handleRawPressed(forward, false);
         case REPRESS -> ElytraAutoUtils.handleRawPressed(forward, held);
         default -> {
         }
      }
   }

   /** Puts the forward key back to its real state, e.g. when the module is switched off mid-tap. */
   private void restoreForwardKey() {
      if (mc.options != null && this.comboCycle.isReleased()) {
         ElytraAutoUtils.handleRawPressed(mc.options.forwardKey, this.isRawKeyHeld(mc.options.forwardKey));
      }
   }

   // ================================================================ key state

   /** Forces the sprint key up for the crit window, then restores whatever the user is holding. */
   private void suppressSprintKey(boolean suppress) {
      if (mc.options == null) {
         return;
      }
      ElytraAutoUtils.handleRawPressed(mc.options.sprintKey, !suppress && this.isRawKeyHeld(mc.options.sprintKey));
   }

   private void tickSprintRestore() {
      if (this.sprintSuppressTicks > 0 && --this.sprintSuppressTicks == 0) {
         this.suppressSprintKey(false);
      }
   }

   private boolean isWTapModuleActive() {
      return ModuleRegistry.getModule(WTap.class) instanceof WTap wTap && wTap.isEnabled();
   }

   /** Physical key state straight from GLFW, unaffected by any press we forced ourselves. */
   private static boolean isRawKeyHeld(KeyBinding keyBinding) {
      if (mc.getWindow() == null || !mc.isWindowFocused()) {
         return false;
      }
      Key bound = ((AccessorKeyBinding)keyBinding).getBoundKey();
      long handle = mc.getWindow().getHandle();
      if (bound.getCategory() == Type.KEYSYM) {
         return bound.getCode() != InputUtil.UNKNOWN_KEY.getCode() && GLFW.glfwGetKey(handle, bound.getCode()) == 1;
      }
      return bound.getCategory() == Type.MOUSE && GLFW.glfwGetMouseButton(handle, bound.getCode()) == 1;
   }

   /** Holds the jump key for a couple of ticks; released by {@link #tickJumpRelease()}. */
   private void requestJump() {
      if (this.jumpHoldTicks > 0) {
         return;
      }
      if (mc.options != null) {
         mc.options.jumpKey.setPressed(true);
         this.jumpHoldTicks = 2;
      } else if (mc.player != null) {
         mc.player.jump();
      }
   }

   private void tickJumpRelease() {
      if (this.jumpHoldTicks > 0 && --this.jumpHoldTicks == 0 && mc.options != null) {
         mc.options.jumpKey.setPressed(false);
      }
   }

   /** 1.9 charge gate: waits until the held item is charged to the configured level. */
   private boolean isCooldownReady(ClientPlayerEntity player) {
      double extraTicks = randomBetween(this.extraDelayTicks.getMin(), this.extraDelayTicks.getMax());
      float progress = player.getAttackCooldownProgress((float)-extraTicks);
      return progress >= (float)this.charge.getValue();
   }

   /** Randomized CPS interval, optionally snapped to the measured server tick length. */
   private long computeClickDelayMs() {
      double cps = randomBetween(this.cpsRange.getMin(), this.cpsRange.getMax());
      if (this.randomHitDelay.isEnabled()) {
         cps *= 0.85 + ThreadLocalRandom.current().nextDouble() * 0.3;
      }

      double delayMs = 1000.0 / Math.max(1.0, cps);
      if (this.tpsSync.isEnabled()) {
         double tickMs = this.getTickLengthMs();
         delayMs = Math.max(tickMs, Math.round(delayMs / tickMs) * tickMs);
      }
      return Math.max(MIN_CLICK_INTERVAL_MS, Math.round(delayMs));
   }

   private boolean canCrit(ClientPlayerEntity player) {
      return player.fallDistance > 0.0F
         && !player.isOnGround()
         && !player.isClimbing()
         && !player.isTouchingWater()
         && !player.hasVehicle()
         && !player.isSprinting();
   }

   private void attack(ClientPlayerEntity player, Entity entity) {
      if (mc.interactionManager == null) {
         return;
      }
      if (this.releaseShield.isEnabled() && player.isBlocking()) {
         mc.interactionManager.stopUsingItem(player);
      }
      mc.interactionManager.attackEntity(player, entity);
      player.swingHand(Hand.MAIN_HAND);
      player.resetTicksSinceLastAttack();
      this.armCombo(player);
      if (this.switchTargets.isEnabled()) {
         this.switchIndex++;
      }
      if (!"Off".equals(this.accelerateOnHit.getCurrentOption())) {
         this.hitBoostTicks = HIT_BOOST_TICKS;
      }
   }

   // ================================================================ shield breaker

   /** Swaps to an axe, hits once while the target is blocking, then swaps back. */
   private boolean tryShieldBreak(ClientPlayerEntity player) {
      if (!(this.target instanceof PlayerEntity other) || !other.isBlocking()) {
         return false;
      }
      if (player.getMainHandStack().getItem() instanceof AxeItem) {
         return false;
      }
      int axeSlot = this.findAxeSlot(player);
      if (axeSlot < 0) {
         return false;
      }

      PlayerInventory inventory = player.getInventory();
      if (inventory.getSelectedSlot() != axeSlot) {
         // Remember where we came from; without this the aura left you holding the axe.
         if (this.shieldRestoreSlot < 0) {
            this.shieldRestoreSlot = inventory.getSelectedSlot();
         }
         inventory.setSelectedSlot(axeSlot);
      }

      if ("1.8".equals(this.timing.getCurrentOption())) {
         if (System.currentTimeMillis() < this.nextAttackAtMs) {
            return true;
         }
         this.attack(player, this.target);
         this.nextAttackAtMs = System.currentTimeMillis() + this.computeClickDelayMs();
         this.shieldRestoreAtMs = System.currentTimeMillis() + 250L;
         return true;
      }

      if (this.isCooldownReady(player)) {
         this.attack(player, this.target);
         this.shieldRestoreAtMs = System.currentTimeMillis() + 250L;
      }
      return true;
   }

   /** Puts the original hotbar slot back a beat after the shield-break hit. */
   private void tickShieldRestore(ClientPlayerEntity player) {
      if (this.shieldRestoreSlot < 0 || System.currentTimeMillis() < this.shieldRestoreAtMs) {
         return;
      }
      int slot = this.shieldRestoreSlot;
      this.shieldRestoreSlot = -1;
      if (slot >= 0 && slot < 9) {
         player.getInventory().setSelectedSlot(slot);
      }
   }

   private int findAxeSlot(ClientPlayerEntity player) {
      PlayerInventory inventory = player.getInventory();
      for (int slot = 0; slot < 9; slot++) {
         if (inventory.getStack(slot).getItem() instanceof AxeItem) {
            return slot;
         }
      }
      return -1;
   }

   // ================================================================ helpers

   private static double randomBetween(double min, double max) {
      if (max <= min) {
         return min;
      }
      return min + ThreadLocalRandom.current().nextDouble() * (max - min);
   }

   private static boolean isLeftMouseDown() {
      return mc.getWindow() != null && GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), 0) == 1;
   }

   private static boolean isMoveKeyDown() {
      if (mc.options == null) {
         return false;
      }
      return CodeCategoryUtils.isKeyPressed(mc.options.forwardKey)
         || CodeCategoryUtils.isKeyPressed(mc.options.backKey)
         || CodeCategoryUtils.isKeyPressed(mc.options.leftKey)
         || CodeCategoryUtils.isKeyPressed(mc.options.rightKey);
   }

   // ================================================================ SwordBot

   @Override
   protected void onSwordBot(SwordBot swordBot) {
      if (!this.isEnabled() || mc.options == null || swordBot.getValue() != 1) {
         return;
      }
      if (CodeCategoryUtils.canCategoryCode(mc.options.attackKey, swordBot.getKey())) {
         this.nextAttackAtMs = 0L;
      }
   }

   // ================================================================ reveal pose API

   public static boolean isRevealPoseActive() {
      KillAura killAura = ModuleRegistry.getModule(KillAura.class) instanceof KillAura aura ? aura : null;
      return killAura != null && killAura.isEnabled() && revealActive;
   }

   public static float getLockedYaw() {
      return lockedYaw;
   }

   public static float getLockedPitch() {
      return lockedPitch;
   }
}
