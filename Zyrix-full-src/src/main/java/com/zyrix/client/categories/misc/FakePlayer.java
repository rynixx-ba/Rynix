package com.zyrix.client.categories.misc;

import ai.auth.Module;
import ai.auth.ModuleRegistry;
import com.zyrix.client.config.BooleanSetting;
import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.StringBase;
import com.zyrix.client.gui.TickProgress;
import com.zyrix.client.inventory.BlockEntityUtils;
import com.zyrix.client.mixins.AccessorPlayerInteractEntityC2SPacket;
import com.zyrix.client.utils.AutoVanish;
import com.zyrix.client.utils.IconsPngType;
import com.zyrix.client.utils.InventoryPlayer;
import com.zyrix.client.world.BoxLengthUtils;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Fake player for testing PvP modules.
 *
 * Ported from OpenVCore's FakePlayer (vcore.features.modules.misc.FakePlayer,
 * https://github.com/ftl2ndofficial/OpenVCore) and adapted to the ZyrixClient
 * module/event system and Yarn mappings. Adaptations and fixes over the port:
 * - always spawns with a unique random UUID (duplicate UUIDs make
 *   ClientWorld.addEntity fail silently, so "Copy Skin" hid the entity)
 * - skin is copied via a getSkin() override on FakePlayerEntity instead of
 *   cloning the local GameProfile
 * - inventory is deep-copied stack by stack (PlayerInventory.clone shares
 *   ItemStack instances, so popping the fake player's totem used to decrement
 *   the real one)
 * - explosion handling runs on the client thread (the packet hook is on the
 *   Netty IO thread; calling EntityStatusS2CPacket.apply from there throws
 *   OffThreadException and disconnects you)
 * - attack/interact packets aimed at the fake player are cancelled so the
 *   real server never receives an entity id that only exists client-side
 * - dimension/server changes respawn the clone in the new world instead of
 *   leaving a stale entity behind
 *
 * Combat behaviour (matches a real player, verified against 1.21.11):
 * - spawns CLEAN: 20 HP, no absorption and no Regeneration/Absorption/
 *   Resistance buffs (the old god-spawn made it regenerate faster than a
 *   sword could damage it, so health never dropped and the totem never popped)
 * - "Copy Armor" is a separate setting (default off) - without it every melee
 *   hit lands like on an unarmored player
 * - melee math is vanilla 1.21.11: ATTACK_DAMAGE * (0.2 + cd^2 * 0.8) (the
 *   cd^3 formula is pre-1.21.2), crit only when the cooldown passed 0.9 plus
 *   the falling conditions, the weapon's getBonusAttackDamage (mace smash),
 *   then armor/toughness/resistance/EPF from the fake player's equipment;
 *   melee is NEVER difficulty-scaled (vanilla never scales player attacks)
 * - ALL attack feedback is audible: ClientWorld.playSound silently drops
 *   every sound not sourced by the local player, so vanilla's hurt sound
 *   (Entity.playSound -> source=null), the swing/crit/sweep/knockback attack
 *   sounds and even this module's own sounds never played. Hurt/death sounds
 *   are now played with playSoundFromEntityClient (exactly what the server's
 *   PlaySoundFromEntityS2CPacket does) and attack sounds through
 *   mc.player.playSound (sourced by the local player, so the client plays it)
 * - totem pop is vanilla: health set to 1.0 (not 10), the vanilla
 *   DeathProtectionComponent.TOTEM_OF_UNDYING effects (clears effects, then
 *   Regeneration II 45s / Absorption II 5s / Fire Resistance I 40s), status 35
 *   for the totem particles + ITEM_TOTEM_USE sound, and the packet is routed
 *   through ModuleRegistry so NameTags' pop counter and the Particles module
 *   see the pop like for a real player
 * - the Absorption II hearts really appear: client entities never apply a
 *   status effect's attribute modifiers, so MAX_ABSORPTION stays 0 and
 *   setAbsorptionAmount clamps everything to 0 - the modifier is added
 *   manually before granting the hearts
 * - Regeneration is applied manually at the vanilla rate (client entities
 *   never tick their status effects) and only for the totem's 900 ticks
 * - death plays like a real player: 0 HP, DYING pose (the fall-over
 *   animation - deathTime advances in baseTick), death sound, the poof
 *   particles at 20 ticks, then the entity is removed
 * - 10-tick hurt immunity (hurtTime) so spam-clicking cannot machine-gun it
 *
 * Not simulated: Sharpness-like enchant bonus on swords (in 1.21.11 that math
 * only exists server-side - Item.getBonusAttackDamage returns 0 for everything
 * except the mace on the client) and knockback (the dummy would drift away
 * with nothing pulling it back).
 */
public class FakePlayer extends Module {
   /** Profile UUID used when "Copy Skin" is off (same skin account as OpenVCore's fake player). */
   private static final UUID VCORE_FAKE_UUID = UUID.fromString("66123666-6666-6666-6666-666666666600");
   /** Milliseconds without a totem in the offhand before Auto Totem re-gives one. */
   private static final long AUTO_TOTEM_DELAY_MS = 250L;
   /** How long the corpse stays visible (the death animation itself takes 20 ticks / 1s). */
   private static final long DEATH_REMOVE_DELAY_MS = 1500L;
   /** Equipment slots that contribute armor/toughness points. */
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   /** Identifier of the MAX_ABSORPTION modifier granted with a totem's Absorption II hearts. */
   private static final Identifier TOTEM_ABSORPTION_ID = Identifier.of("zyrixclient", "fake_player_totem_absorption");
   /** Regeneration II granted by a totem lasts 900 ticks in vanilla. */
   private static final int TOTEM_REGEN_TICKS = 900;

   public static OtherClientPlayerEntity fakePlayer;

   private final BooleanSetting copyInventory = new BooleanSetting("Copy Inventory", "Copy your hotbar, inventory and hands to the fake player.", true);
   private final BooleanSetting copyArmor = new BooleanSetting("Copy Armor", "Also copy your armor. Off = the fake player takes melee damage like an unarmored player.", false);
   private final BooleanSetting copySkin = new BooleanSetting("Copy Skin", "Give the fake player your skin and name instead of the default one.", true);
   private final BooleanSetting autoTotem = new BooleanSetting("Auto Totem", "Automatically put a new totem in the fake player's offhand after it pops.", true);
   private final StringBase fakeName = new StringBase("Name", "Name shown above the fake player when Copy Skin is off.", "Fake Player");
   private long lastTotemPopAt;
   private long deadSince;
   private boolean deathPoofPlayed;
   private int totemEffectTicks;

   public FakePlayer() {
      super("Fake Player", IconsPngType.MISC);
      this.addSettings(new ConfigSetting[]{this.fakeName, this.copyInventory, this.copyArmor, this.copySkin, this.autoTotem});
   }

   @Override
   public void onEnable() {
      if (mc.world != null && mc.player != null) {
         this.spawnFakePlayer();
      } else {
         this.setEnabled(false);
      }
   }

   /**
    * (Re-)spawns the fake player in the current world. Always uses a fresh
    * random UUID so EntityIndex never sees a duplicate; the skin (when "Copy
    * Skin" is on) is carried by the FakePlayerEntity getSkin() override.
    *
    * The dummy spawns CLEAN like a real player: 20 HP, empty absorption
    * hearts, no buffs. The old permanent Regeneration III / Absorption V /
    * Resistance II made it regen ~1.7 HP/s forever, so sword damage was
    * cancelled out and the totem never popped.
    */
   private void spawnFakePlayer() {
      if (fakePlayer != null) {
         fakePlayer.discard();
         fakePlayer = null;
      }

      boolean copySkin = this.copySkin.isEnabled();
      String name = copySkin
         ? mc.player.getGameProfile().name()
         : (this.fakeName.getText().isEmpty() ? "Fake Player" : this.fakeName.getText());
      UUID uuid = copySkin ? UUID.randomUUID() : VCORE_FAKE_UUID;
      SkinTextures skin = copySkin ? mc.player.getSkin() : null;
      fakePlayer = new FakePlayerEntity(mc.world, new GameProfile(uuid, name), skin);
      this.copyPlayerState();
      if (this.copyInventory.isEnabled()) {
         this.copyInventoryDeep();
      }

      mc.world.addEntity(fakePlayer);
      this.lastTotemPopAt = 0L;
      this.deadSince = 0L;
      this.deathPoofPlayed = false;
      this.totemEffectTicks = 0;
   }

   /**
    * Deep-copies the inventory stack by stack. NEVER use
    * PlayerInventory.clone: it forwards the very same ItemStack instances
    * (verified in 1.21.11 bytecode - getStack -> setStack with no copy), so
    * decrementing the fake player's totem would decrement the real one.
    *
    * Armor (slots 36-39) is only copied with "Copy Armor" on - the whole
    * point of the dummy is feeling real sword damage.
    */
   private void copyInventoryDeep() {
      PlayerInventory source = mc.player.getInventory();
      PlayerInventory target = fakePlayer.getInventory();
      int slots = Math.min(source.size(), target.size());
      for (int slot = 0; slot < slots; slot++) {
         if (!this.copyArmor.isEnabled() && slot >= PlayerInventory.MAIN_SIZE && slot < PlayerInventory.OFF_HAND_SLOT) {
            continue;
         }

         target.setStack(slot, source.getStack(slot).copy());
      }

      target.setSelectedSlot(source.getSelectedSlot());
   }

   /** Copies position, rotations, pose, movement flags and velocity from the local player. */
   private void copyPlayerState() {
      fakePlayer.copyPositionAndRotation(mc.player);
      fakePlayer.lastYaw = mc.player.lastYaw;
      fakePlayer.lastPitch = mc.player.lastPitch;
      fakePlayer.headYaw = mc.player.headYaw;
      fakePlayer.lastHeadYaw = mc.player.lastHeadYaw;
      fakePlayer.bodyYaw = mc.player.bodyYaw;
      fakePlayer.lastBodyYaw = mc.player.lastBodyYaw;
      fakePlayer.setPose(mc.player.getPose());
      fakePlayer.setSneaking(mc.player.isSneaking());
      fakePlayer.setSprinting(mc.player.isSprinting());
      fakePlayer.setSwimming(mc.player.isSwimming());
      fakePlayer.setOnGround(mc.player.isOnGround());
      fakePlayer.setVelocity(mc.player.getVelocity());
   }

   @Override
   public void onDisable() {
      if (fakePlayer != null) {
         // discard() removes the entity through its own world reference; looking
         // the id up in mc.world could hit a different entity after a dimension change
         fakePlayer.discard();
         fakePlayer = null;
         this.lastTotemPopAt = 0L;
         this.deadSince = 0L;
         this.deathPoofPlayed = false;
         this.totemEffectTicks = 0;
      }
   }

   /**
    * Simulates explosion damage (crystals, TNT, beds, ...) whenever the server
    * sends an explosion packet.
    *
    * This hook runs on the Netty IO thread (ClientConnection.channelRead0), so
    * the actual world/entity work must be scheduled onto the client thread:
    * the raycast, setHealth and especially EntityStatusS2CPacket.apply (which
    * calls NetworkThreadUtils.forceMainThread) all throw or corrupt state when
    * run off-thread - the totem pop used to disconnect you with an
    * OffThreadException instead.
    */
   @Override
   protected void onPacketReceive(AutoVanish packetReceiveEvent) {
      if (fakePlayer == null || mc.world == null || mc.player == null) {
         return;
      }

      if (packetReceiveEvent.packet instanceof ExplosionS2CPacket explosion && explosion.radius() > 0.0F) {
         Vec3d center = explosion.center();
         float radius = explosion.radius();
         if (mc.isOnThread()) {
            this.handleExplosion(center, radius);
         } else {
            mc.execute(() -> this.handleExplosion(center, radius));
         }
      }
   }

   /** Runs on the client thread only. */
   private void handleExplosion(Vec3d center, float radius) {
      if (fakePlayer == null || mc.world == null || mc.player == null || fakePlayer.getEntityWorld() != mc.world) {
         return;
      }

      if (fakePlayer.hurtTime == 0) {
         this.applyExplosionDamage(center, radius);
      }
   }

   /** Cancels attack/interact packets that target the fake player. */
   @Override
   protected void onPacketSend(InventoryPlayer packetSendEvent) {
      if (fakePlayer != null
         && packetSendEvent.packet instanceof PlayerInteractEntityC2SPacket interactPacket
         && ((AccessorPlayerInteractEntityC2SPacket)(Object)interactPacket).getEntityId() == fakePlayer.getId()) {
         packetSendEvent.updateFlag();
      }
   }

   /** Runs the vanilla explosion formula with ZyrixClient's exposure + armor math. */
   private void applyExplosionDamage(Vec3d center, float power) {
      double distance = Math.sqrt(fakePlayer.squaredDistanceTo(center));
      float exposure = BlockEntityUtils.getAmount(center, fakePlayer.getBoundingBox(), fakePlayer, null);
      float rawDamage = (float)BoxLengthUtils.getAmount3(distance, exposure, power);
      this.applyDamage(mc.world.getDamageSources().generic(), this.reduceByEquipment(rawDamage, true));
   }

   /**
    * Called from MixinPlayerEntityAttack when the local player (or one of the
    * client's combat modules) swings at the fake player. {@code attackCooldown}
    * is the 0..1 attack charge captured before vanilla resets it.
    */
   public void handleAttacked(float attackCooldown) {
      if (fakePlayer == null || mc.world == null || mc.player == null || fakePlayer.getEntityWorld() != mc.world || fakePlayer.hurtTime != 0 || fakePlayer.isDead()) {
         return;
      }

      // vanilla isCriticalHit (PlayerEntity, 1.21.11); a crit also needs a >0.9 cooldown
      boolean crit = attackCooldown > 0.9F
         && mc.player.fallDistance > 0.0F
         && !mc.player.isOnGround()
         && !mc.player.isClimbing()
         && !mc.player.isTouchingWater()
         && !mc.player.hasBlindnessEffect()
         && !mc.player.hasVehicle()
         && !mc.player.isSprinting();

      // vanilla melee damage (PlayerEntity.attack, 1.21.11):
      // ATTACK_DAMAGE * (0.2 + cd^2 * 0.8) - the cd^3 formula was changed in
      // 1.21.2 - plus the weapon's getBonusAttackDamage (covers the mace
      // smash; swords have no client-computable enchant bonus in 1.21.11,
      // Sharpness is server-side)
      ItemStack weapon = mc.player.getWeaponStack();
      DamageSource damageSource = mc.world.getDamageSources().playerAttack(mc.player);
      float baseDamage = (float)(mc.player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) * (0.2F + attackCooldown * attackCooldown * 0.8F));
      float damage = baseDamage + weapon.getItem().getBonusAttackDamage(fakePlayer, baseDamage, damageSource);
      if (crit) {
         damage *= 1.5F;
      }

      // ---- attack feedback (vanilla addAttackParticlesAndSounds order) ----
      // ClientWorld.playSound only plays sounds whose source is the LOCAL
      // player; vanilla's playAttackSound passes null (server sends the sound
      // back), and our attack packet is cancelled - so play them here.
      boolean sprintKnockback = mc.player.isSprinting() && attackCooldown > 0.9F;
      if (sprintKnockback) {
         mc.player.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.0F);
      }

      if (crit) {
         mc.player.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 1.0F);
         mc.player.addCritParticles(fakePlayer);
      }

      boolean sweep = attackCooldown > 0.9F
         && !crit
         && !sprintKnockback
         && mc.player.isOnGround()
         && mc.player.getMovement().horizontalLengthSquared() < MathHelper.square((double)(mc.player.getMovementSpeed() * 2.5F))
         && mc.player.getMainHandStack().isIn(ItemTags.SWORDS);
      if (sweep) {
         mc.player.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 1.0F);
         double dirX = -MathHelper.sin(mc.player.getYaw() * (float)(Math.PI / 180.0));
         double dirZ = MathHelper.cos(mc.player.getYaw() * (float)(Math.PI / 180.0));
         mc.world.addParticleClient(ParticleTypes.SWEEP_ATTACK, mc.player.getX() + dirX, mc.player.getBodyY(0.5), mc.player.getZ() + dirZ, dirX, 0.0, dirZ);
      }

      if (!crit && !sweep && !sprintKnockback) {
         mc.player.playSound(attackCooldown > 0.9F ? SoundEvents.ENTITY_PLAYER_ATTACK_STRONG : SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
      }

      this.applyDamage(damageSource, this.reduceByEquipment(damage, false));
   }

   /**
    * Armor/resistance reduction. Armor and toughness are read from the fake
    * player's (copied) equipment via the ATTRIBUTE_MODIFIERS component, because
    * client-only entities never have their armor attributes synced by the
    * server (reading getAttributeValue would always see 0).
    *
    * {@code scaleDifficulty} passes the world difficulty into the shared combat
    * math, which zeroes ALL damage on Peaceful and scales it on Easy/Hard -
    * that is correct for the crystal-prediction path (matches what the client
    * predicts for real players) but WRONG for melee: vanilla never
    * difficulty-scales player attacks, so melee passes -1 (no scaling).
    */
   private float reduceByEquipment(float damage, boolean scaleDifficulty) {
      float armor = 0.0F;
      float toughness = 0.0F;

      for (EquipmentSlot slot : ARMOR_SLOTS) {
         ItemStack equipped = fakePlayer.getEquippedStack(slot);
         if (equipped.isEmpty()) {
            continue;
         }

         AttributeModifiersComponent modifiers = equipped.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
         for (AttributeModifiersComponent.Entry entry : modifiers.modifiers()) {
            if (entry.modifier().operation() != EntityAttributeModifier.Operation.ADD_VALUE) {
               continue;
            }

            AttributeModifierSlot entrySlot = entry.slot();
            if (entrySlot != AttributeModifierSlot.ANY && !entrySlot.matches(slot)) {
               continue;
            }

            if (entry.attribute().matches(EntityAttributes.ARMOR)) {
               armor += entry.modifier().value();
            } else if (entry.attribute().matches(EntityAttributes.ARMOR_TOUGHNESS)) {
               toughness += entry.modifier().value();
            }
         }
      }

      StatusEffectInstance resistance = fakePlayer.getStatusEffect(StatusEffects.RESISTANCE);
      return BoxLengthUtils.getAmount(
         damage,
         scaleDifficulty ? BlockEntityUtils.getDifficultyInstance(fakePlayer) : -1,
         armor,
         toughness,
         resistance == null ? -1 : resistance.getAmplifier(),
         BlockEntityUtils.getRegistryLevel(fakePlayer)
      );
   }

   /**
    * Applies damage like vanilla: hurt flash + i-frames and an audible hurt
    * sound, absorption soaks first and is actually depleted, health drops
    * once absorption is gone, a totem pops on lethal damage and a real death
    * happens when there is no totem.
    */
   private void applyDamage(DamageSource source, float damage) {
      if (damage <= 0.0F) {
         return;
      }

      // hurt flash + 10-tick i-frames. onDamaged's own playSound call is a
      // no-op on the client for anyone but the local player, so the hurt
      // sound is played below, exactly the way the server's
      // PlaySoundFromEntityS2CPacket would play it.
      fakePlayer.onDamaged(source);
      mc.world.playSoundFromEntityClient(fakePlayer, SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.PLAYERS, 1.0F, hurtPitch());

      float absorption = fakePlayer.getAbsorptionAmount();
      if (absorption > 0.0F) {
         fakePlayer.setAbsorptionAmount(Math.max(0.0F, absorption - damage));
      }

      float healthDamage = damage - absorption;
      if (healthDamage <= 0.0F) {
         return;
      }

      float newHealth = fakePlayer.getHealth() - healthDamage;
      if (newHealth <= 0.0F) {
         ItemStack totem = this.consumeDeathProtector();
         if (!totem.isEmpty()) {
            this.handleTotemPop(totem);
            return;
         }

         this.handleDeath();
         return;
      }

      fakePlayer.setHealth(newHealth);
   }

   /** Vanilla hurt/death sound pitch: (rand - rand) * 0.2 + 1.0. */
   private static float hurtPitch() {
      return (float)(Math.random() - Math.random()) * 0.2F + 1.0F;
   }

   /**
    * Consumes a death protector (totem of undying) from the fake player's own
    * (deep-copied) hands, exactly like vanilla's tryUseDeathProtector: it
    * looks for the DEATH_PROTECTION component, not for the totem item, and
    * returns a copy of the consumed stack for the death effects.
    */
   private ItemStack consumeDeathProtector() {
      for (Hand hand : Hand.values()) {
         ItemStack stackInHand = fakePlayer.getStackInHand(hand);
         if (stackInHand.contains(DataComponentTypes.DEATH_PROTECTION)) {
            ItemStack consumed = stackInHand.copy();
            stackInHand.decrement(1);
            return consumed;
         }
      }

      return ItemStack.EMPTY;
   }

   /**
    * Vanilla totem pop: health 1.0 (NOT 10), the vanilla totem death effects
    * (ClearAllEffects + Regeneration II 45s / Absorption II 5s / Fire
    * Resistance I 40s via DeathProtectionComponent.TOTEM_OF_UNDYING) and the
    * status 35 totem effect (green particles + ITEM_TOTEM_USE sound).
    *
    * Only ever called on the client thread (melee hook / mc.execute), so
    * EntityStatusS2CPacket.apply -> onEntityStatus -> forceMainThread passes.
    */
   private void handleTotemPop(ItemStack totem) {
      this.lastTotemPopAt = System.currentTimeMillis();
      this.totemEffectTicks = TOTEM_REGEN_TICKS;
      fakePlayer.setHealth(1.0F);
      DeathProtectionComponent.TOTEM_OF_UNDYING.applyDeathEffects(totem, fakePlayer);
      this.grantTotemAbsorption(8.0F);
      this.dispatchEntityStatus((byte)35);
   }

   /**
    * Grants the totem's Absorption II hearts (4 * (1 + 1) = 8). Client
    * entities never apply a status effect's attribute modifiers
    * (LivingEntity.onStatusEffectApplied only runs that part on the server),
    * so MAX_ABSORPTION stays at its base value 0 and setAbsorptionAmount
    * clamps every value to 0 - the modifier is added manually first.
    */
   private void grantTotemAbsorption(float amount) {
      EntityAttributeInstance maxAbsorption = fakePlayer.getAttributeInstance(EntityAttributes.MAX_ABSORPTION);
      if (maxAbsorption != null) {
         maxAbsorption.removeModifier(TOTEM_ABSORPTION_ID);
         maxAbsorption.addPersistentModifier(new EntityAttributeModifier(TOTEM_ABSORPTION_ID, amount, EntityAttributeModifier.Operation.ADD_VALUE));
      }

      fakePlayer.setAbsorptionAmount(amount);
   }

   /**
    * Vanilla death: 0 HP + the DYING pose (the fall-over animation - deathTime
    * advances by itself in baseTick while the entity is dead) + the death
    * sound. onDeath() itself is not called because its server-only bookkeeping
    * (drops, advancement criteria) makes no sense for a client-side dummy.
    */
   private void handleDeath() {
      fakePlayer.setHealth(0.0F);
      fakePlayer.setPose(EntityPose.DYING);
      mc.world.playSoundFromEntityClient(fakePlayer, SoundEvents.ENTITY_PLAYER_DEATH, SoundCategory.PLAYERS, 1.0F, hurtPitch());
   }

   /**
    * Applies an EntityStatusS2CPacket on the fake player the way the server
    * would have sent it: first through the mod's packet-receive events (so
    * NameTags' totem pop counter and the Particles module see the pop), then
    * to the real network handler (particles + sounds) unless a module
    * cancelled it.
    */
   private void dispatchEntityStatus(byte status) {
      if (mc.player == null || mc.player.networkHandler == null) {
         return;
      }

      EntityStatusS2CPacket packet = new EntityStatusS2CPacket(fakePlayer, status);
      AutoVanish event = new AutoVanish(packet);
      ModuleRegistry.dispatchPacketReceive(event);
      if (!event.isFlag()) {
         packet.apply(mc.player.networkHandler);
      }
   }

   /**
    * Per-game-tick upkeep (ModuleRegistry.onGameTick -> onReset, world != null,
    * 20 ticks/s). Client-side entities never tick their status effects, so the
    * totem's Regeneration II is applied manually at the vanilla rate
    * (1 HP every 50 >> amplifier ticks) for the totem's 900 ticks; afterwards
    * the totem effects are cleared. The death poof particles (status 60) are
    * sent once the 20-tick death animation is over, like the server does.
    */
   @Override
   protected void onReset() {
      if (fakePlayer == null || mc.world == null || fakePlayer.getEntityWorld() != mc.world) {
         return;
      }

      if (fakePlayer.isDead()) {
         if (fakePlayer.deathTime >= 20 && !this.deathPoofPlayed) {
            this.deathPoofPlayed = true;
            this.dispatchEntityStatus((byte)60);
         }

         return;
      }

      if (this.totemEffectTicks > 0) {
         this.totemEffectTicks--;
         StatusEffectInstance regeneration = fakePlayer.getStatusEffect(StatusEffects.REGENERATION);
         if (regeneration != null && this.totemEffectTicks % Math.max(1, 50 >> regeneration.getAmplifier()) == 0) {
            fakePlayer.setHealth(Math.min(fakePlayer.getMaxHealth(), fakePlayer.getHealth() + 1.0F));
         }

         if (this.totemEffectTicks == 0) {
            fakePlayer.clearStatusEffects();
         }
      }
   }

   /** Per-frame upkeep: world-change detection, auto totem refill and death cleanup. */
   @Override
   protected void onRender2D(TickProgress render2DEvent) {
      if (fakePlayer == null) {
         return;
      }

      if (mc.world == null) {
         return;
      }

      if (fakePlayer.isRemoved()) {
         this.setEnabled(false);
         return;
      }

      if (fakePlayer.getEntityWorld() != mc.world) {
         // dimension or server change: the entity is stuck in the previous
         // world, respawn a fresh clone in the current one
         this.spawnFakePlayer();
         return;
      }

      if (this.autoTotem.isEnabled()
         && !fakePlayer.isDead()
         && fakePlayer.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING
         && System.currentTimeMillis() - this.lastTotemPopAt >= AUTO_TOTEM_DELAY_MS) {
         fakePlayer.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
      }

      if (fakePlayer.isDead()) {
         if (this.deadSince == 0L) {
            this.deadSince = System.currentTimeMillis();
         } else if (System.currentTimeMillis() - this.deadSince >= DEATH_REMOVE_DELAY_MS) {
            this.setEnabled(false);
         }
      } else {
         this.deadSince = 0L;
      }
   }
}
