package com.onitemple;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Jefe del templo: corte carmesi y salto sismico, con avisos antes de cada golpe. */
public class OniGuardian extends Monster {
    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.onitemple.oni_guardian"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int cooldown = 60, attack, timer;

    public OniGuardian(EntityType<? extends OniGuardian> type, Level level) {
        super(type, level);
        xpReward = 100;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(OniMod.KATANA.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 250).add(Attributes.ARMOR, 10)
                .add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth() / getMaxHealth());
        LivingEntity t = getTarget();
        if (attack == 0) {
            if (t == null || --cooldown > 0) return;
            attack = distanceTo(t) > 6 || random.nextBoolean() ? Net.SLASH : Net.SLAM;
            timer = 22;
            Net.effect(this, attack == Net.SLASH ? Net.SLASH : Net.AIR_SLASH, getX(), getY(), getZ(), getYRot(), 1F, 3);
            Abilities.sound(this, SoundEvents.WARDEN_SONIC_CHARGE, 1.2F, 1.5F);
            if (attack == Net.SLAM) {
                Vec3 to = t.position().subtract(position()).multiply(0.11, 0, 0.11);
                setDeltaMovement(to.x, 0.85, to.z);
                hasImpulse = true;
            }
            return;
        }
        getNavigation().stop();
        timer--;
        if (t != null) getLookControl().setLookAt(t, 30F, 30F);
        if (attack == Net.SLASH && timer == 10 && t != null) {
            Vec3 dir = t.getEyePosition().subtract(getEyePosition()).normalize();
            level().addFreshEntity(new CrimsonWave(level(), this, dir, 10F, false, 2));
            Abilities.sound(this, SoundEvents.PLAYER_ATTACK_SWEEP, 2F, 0.5F);
        }
        if (attack == Net.SLAM && timer < 15 && onGround()) {
            Abilities.blast(this, getX(), getY(), getZ(), 6, 12F, 1.4);
            Net.effect(this, Net.SLAM, getX(), getY(), getZ(), getYRot(), 6F, 3);
            Abilities.sound(this, SoundEvents.GENERIC_EXPLODE, 2F, 0.6F);
            timer = 0;
        }
        if (timer <= 0) {
            attack = 0;
            cooldown = getHealth() < getMaxHealth() / 2 ? 40 : 75;
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(OniMod.MASK.get());
        spawnAtLocation(new ItemStack(OniMod.SOUL.get(), 2));
        spawnAtLocation(new ItemStack(OniMod.STEEL.get(), 3 + random.nextInt(3)));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }
}
