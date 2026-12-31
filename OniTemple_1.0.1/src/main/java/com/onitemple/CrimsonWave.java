package com.onitemple;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Media luna carmesi: atraviesa enemigos y estalla al chocar o al final del recorrido. */
public class CrimsonWave extends Entity {
    private static final EntityDataAccessor<Boolean> VERTICAL =
            SynchedEntityData.defineId(CrimsonWave.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> POWER =
            SynchedEntityData.defineId(CrimsonWave.class, EntityDataSerializers.INT);
    private final Set<Integer> hit = new HashSet<>();
    private LivingEntity owner;
    private float damage;

    public CrimsonWave(EntityType<? extends CrimsonWave> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public CrimsonWave(Level level, LivingEntity owner, Vec3 dir, float damage, boolean vertical, int power) {
        this(OniMod.WAVE.get(), level);
        this.owner = owner;
        this.damage = damage;
        entityData.set(VERTICAL, vertical);
        entityData.set(POWER, power);
        setPos(owner.getX() + dir.x, owner.getEyeY() - 0.5 + dir.y, owner.getZ() + dir.z);
        setDeltaMovement(dir.scale(1.5));
        setYRot((float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        setXRot((float) Math.toDegrees(-Math.asin(dir.y)));
    }

    public boolean vertical() {
        return entityData.get(VERTICAL);
    }

    public float size() {
        return 2.2F + entityData.get(POWER) * 0.3F;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(VERTICAL, false);
        entityData.define(POWER, 1);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        if (level().isClientSide) {
            setPos(to.x, to.y, to.z);
            for (int i = 0; i < 4; i++) {
                double side = (random.nextDouble() - 0.5) * size() * 2;
                Vec3 right = new Vec3(-getDeltaMovement().z, 0, getDeltaMovement().x).normalize();
                double x = from.x + (vertical() ? 0 : right.x * side);
                double y = from.y + (vertical() ? side : 0);
                double z = from.z + (vertical() ? 0 : right.z * side);
                level().addParticle(i % 2 == 0 ? Abilities.CRIMSON : ParticleTypes.SMOKE, x, y, z, 0, 0.02, 0);
            }
            return;
        }
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        float s = size();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().expandTowards(getDeltaMovement()).inflate(vertical() ? 0.8 : s, vertical() ? s : 0.9,
                        vertical() ? 0.8 : s))) {
            if (Abilities.target(owner, e) && hit.add(e.getId())) {
                Abilities.hurt(owner, e, damage);
                e.push(getDeltaMovement().x * 0.5, 0.35, getDeltaMovement().z * 0.5);
                e.hurtMarked = true;
            }
        }
        BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) {
            burst(block.getLocation());
            return;
        }
        setPos(to.x, to.y, to.z);
        if (tickCount > 22) burst(to);
    }

    private void burst(Vec3 at) {
        Abilities.blast(owner, at.x, at.y, at.z, size() + 0.8, damage * 0.6F, 1.0);
        Net.effect(this, Net.IMPACT, at.x, at.y, at.z, getYRot(), size(), entityData.get(POWER));
        Abilities.sound(this, SoundEvents.GENERIC_EXPLODE, 1.6F, 1.1F);
        Abilities.sound(this, SoundEvents.TRIDENT_THUNDER, 0.8F, 1.6F);
        Abilities.particles(this, Abilities.CRIMSON, at.x, at.y, at.z, 80, 1.2, 0.3);
        Abilities.particles(this, ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 20, 0.8, 0.05);
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
