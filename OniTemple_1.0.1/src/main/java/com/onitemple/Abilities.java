package com.onitemple;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Toda la logica de las habilidades corre en el servidor. */
public final class Abilities {
    public static final int ROLL = 0, SLASH = 1, FURY = 2;
    public static final DustParticleOptions CRIMSON = new DustParticleOptions(new Vector3f(0.9F, 0.02F, 0.08F), 1.6F);
    public static final DustParticleOptions BLACK = new DustParticleOptions(new Vector3f(0.05F, 0.0F, 0.02F), 1.8F);

    public static void sound(Entity e, SoundEvent s, float volume, float pitch) {
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), s, SoundSource.PLAYERS, volume, pitch);
    }

    public static void particles(Entity e, ParticleOptions type, double x, double y, double z, int n, double spread, double speed) {
        if (e.level() instanceof ServerLevel s) s.sendParticles(type, x, y, z, n, spread, spread, spread, speed);
    }

    public static void transform(ServerPlayer p) {
        CompoundTag t = OniData.tag(p);
        t.putInt("level", 1);
        t.putLong("animEnd", p.level().getGameTime() + 60);
        t.putInt("anim", Net.TRANSFORM);
        ejectHelmet(p);
        OniData.attributes(p);
        OniData.sync(p);
        Net.effect(p, Net.TRANSFORM, p.getX(), p.getY(), p.getZ(), p.getYRot(), 1F, 1);
        sound(p, SoundEvents.WITHER_SPAWN, 0.7F, 1.4F);
        sound(p, SoundEvents.BEACON_ACTIVATE, 1F, 0.5F);
        p.displayClientMessage(Component.translatable("msg.onitemple.bound"), false);
    }

    public static void upgrade(ServerPlayer p, int level) {
        OniData.tag(p).putInt("level", level);
        OniData.attributes(p);
        OniData.sync(p);
        Net.effect(p, Net.UPGRADE, p.getX(), p.getY(), p.getZ(), p.getYRot(), 1F, level);
        sound(p, SoundEvents.ENDER_DRAGON_GROWL, 0.8F, 0.8F + level * 0.1F);
    }

    /** La mascara ocupa la cabeza: cualquier casco vuelve al inventario. */
    public static void ejectHelmet(ServerPlayer p) {
        ItemStack helmet = p.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isEmpty()) return;
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        if (!p.getInventory().add(helmet)) p.drop(helmet, false);
    }

    public static void use(ServerPlayer p, int ability, float forward, float left) {
        int lvl = OniData.level(p);
        if (lvl == 0 || !p.isAlive() || p.isSpectator() || p.isPassenger()) return;
        CompoundTag t = OniData.tag(p);
        long now = p.level().getGameTime();
        if (t.getLong("animEnd") > now) return;
        boolean katana = p.getMainHandItem().is(OniMod.KATANA.get());
        if (ability == ROLL) {
            if (t.getLong("cd_roll") > now || !p.onGround()) return;
            if (forward == 0 && left == 0) forward = 1;
            // direccion del giro segun las teclas, relativa a donde mira
            float yaw = p.getYRot() - (float) Math.toDegrees(Math.atan2(left, forward));
            begin(t, Net.ROLL, now, 13);
            t.putLong("cd_roll", now + 24);
            Net.effect(p, Net.ROLL, p.getX(), p.getY(), p.getZ(), yaw, 1F, lvl);
            sound(p, SoundEvents.ARMOR_EQUIP_LEATHER, 1F, 0.7F);
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 0.6F);
        } else if (ability == SLASH) {
            if (!katana) {
                p.displayClientMessage(Component.translatable("msg.onitemple.katana"), true);
                return;
            }
            if (t.getLong("cd_slash") > now) return;
            int anim = p.onGround() ? Net.SLASH : Net.AIR_SLASH;
            begin(t, anim, now, 22);
            t.putLong("cd_slash", now + 90 - lvl * 8);
            Net.effect(p, anim, p.getX(), p.getY(), p.getZ(), p.getYRot(), 1F, lvl);
            sound(p, SoundEvents.BEACON_POWER_SELECT, 1F, 1.8F);
        } else if (ability == FURY) {
            if (!katana) {
                p.displayClientMessage(Component.translatable("msg.onitemple.katana"), true);
                return;
            }
            if (t.getLong("cd_fury") > now) return;
            begin(t, Net.FURY, now, 32);
            t.putLong("cd_fury", now + 900);
            Net.effect(p, Net.FURY, p.getX(), p.getY(), p.getZ(), p.getYRot(), 1F, lvl);
            sound(p, SoundEvents.WARDEN_SONIC_CHARGE, 1.2F, 1.3F);
        }
        OniData.sync(p);
    }

    private static void begin(CompoundTag t, int anim, long now, int ticks) {
        t.putInt("anim", anim);
        t.putLong("animEnd", now + ticks);
    }

    /** Momentos clave de cada animacion. */
    public static void tick(ServerPlayer p) {
        CompoundTag t = OniData.tag(p);
        long now = p.level().getGameTime();
        int anim = t.getInt("anim");
        if (anim == 0) return;
        long left = t.getLong("animEnd") - now;
        int lvl = OniData.level(p);
        if (anim == Net.SLASH && left == 10) release(p, lvl, false);
        if (anim == Net.AIR_SLASH && left == 10) release(p, lvl, true);
        if (anim == Net.FURY) {
            p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0);
            p.hurtMarked = true;
            if (left == 12) explode(p, lvl);
        }
        if (left <= 0) t.putInt("anim", 0);
    }

    private static void release(ServerPlayer p, int lvl, boolean air) {
        boolean fury = OniData.fury(p);
        Vec3 look = p.getLookAngle();
        Vec3 dir = air ? new Vec3(look.x, Math.min(look.y, -0.65), look.z).normalize() : look;
        float damage = 9F + lvl * 3F + (fury ? 6F : 0F);
        CrimsonWave wave = new CrimsonWave(p.level(), p, dir, damage, air, lvl + (fury ? 2 : 0));
        p.level().addFreshEntity(wave);
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.5F);
        sound(p, SoundEvents.TRIDENT_RIPTIDE_3, 1F, 0.8F);
        sound(p, SoundEvents.BLAZE_SHOOT, 1F, 0.6F);
    }

    private static void explode(ServerPlayer p, int lvl) {
        OniData.tag(p).putLong("furyEnd", p.level().getGameTime() + 200 + lvl * 60);
        OniData.attributes(p);
        OniData.sync(p);
        blast(p, p.getX(), p.getY() + 1, p.getZ(), 5 + lvl, 6F + lvl * 3F, 1.6);
        sound(p, SoundEvents.GENERIC_EXPLODE, 2F, 0.6F);
        sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5F, 0.8F);
        sound(p, SoundEvents.ENDER_DRAGON_GROWL, 1F, 1.5F);
        particles(p, CRIMSON, p.getX(), p.getY() + 1, p.getZ(), 150, 1.8, 0.4);
        particles(p, BLACK, p.getX(), p.getY() + 0.5, p.getZ(), 80, 2.2, 0.1);
    }

    /** Dano en area sin romper bloques. */
    public static void blast(LivingEntity owner, double x, double y, double z, double radius, float damage, double push) {
        Vec3 center = new Vec3(x, y, z);
        for (LivingEntity e : owner.level().getEntitiesOfClass(LivingEntity.class,
                owner.getBoundingBox().move(x - owner.getX(), y - owner.getY(), z - owner.getZ()).inflate(radius))) {
            if (!target(owner, e) || e.position().distanceTo(center) > radius + 1) continue;
            hurt(owner, e, damage);
            Vec3 away = e.position().subtract(center).multiply(1, 0, 1).normalize().scale(push);
            e.push(away.x, 0.55, away.z);
            e.hurtMarked = true;
            e.setSecondsOnFire(3);
        }
    }

    public static boolean target(LivingEntity owner, Entity e) {
        return e != owner && e.isAlive() && !e.isAlliedTo(owner) && e instanceof LivingEntity
                && !(e instanceof TamableAnimal pet && pet.isOwnedBy(owner));
    }

    public static void hurt(LivingEntity owner, LivingEntity e, float damage) {
        e.invulnerableTime = 0;
        e.hurt(owner instanceof ServerPlayer p ? p.damageSources().playerAttack(p)
                : owner.damageSources().mobAttack(owner), damage);
        particles(e, CRIMSON, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 20, 0.3, 0.2);
        particles(e, ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 1, 0, 0);
    }
}
