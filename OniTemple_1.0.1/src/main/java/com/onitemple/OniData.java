package com.onitemple;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

/** Datos persistentes (sobreviven muerte, dimensiones y reinicios). Solo el servidor los escribe. */
public final class OniData {
    private static final UUID ARMOR = UUID.fromString("7a1c5e10-1b1f-4a4e-9c2d-0a1a2b3c4d01");
    private static final UUID TOUGH = UUID.fromString("7a1c5e10-1b1f-4a4e-9c2d-0a1a2b3c4d02");
    private static final UUID KNOCK = UUID.fromString("7a1c5e10-1b1f-4a4e-9c2d-0a1a2b3c4d03");
    private static final UUID DAMAGE = UUID.fromString("7a1c5e10-1b1f-4a4e-9c2d-0a1a2b3c4d04");
    private static final UUID HASTE = UUID.fromString("7a1c5e10-1b1f-4a4e-9c2d-0a1a2b3c4d05");
    private static final UUID SPEED = UUID.fromString("7a1c5e10-1b1f-4a4e-9c2d-0a1a2b3c4d06");

    public static CompoundTag tag(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains("onitemple")) persisted.put("onitemple", new CompoundTag());
        return persisted.getCompound("onitemple");
    }

    public static int level(Player p) {
        return tag(p).getInt("level");
    }

    public static boolean fury(Player p) {
        return tag(p).getLong("furyEnd") > p.level().getGameTime();
    }

    public static void attributes(Player p) {
        int lvl = level(p);
        boolean fury = lvl > 0 && fury(p);
        set(p, Attributes.ARMOR, ARMOR, lvl == 0 ? 0 : 1 + 3 * lvl, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ARMOR_TOUGHNESS, TOUGH, new double[] { 0, 1, 2, 4, 6 }[lvl], AttributeModifier.Operation.ADDITION);
        set(p, Attributes.KNOCKBACK_RESISTANCE, KNOCK, lvl * 0.1, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ATTACK_DAMAGE, DAMAGE, fury ? 3 + lvl : 0, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.ATTACK_SPEED, HASTE, fury ? 0.35 : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(p, Attributes.MOVEMENT_SPEED, SPEED, fury ? 0.25 : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    private static void set(Player p, Attribute attribute, UUID id, double value, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst == null) return;
        AttributeModifier old = inst.getModifier(id);
        if (old != null && old.getAmount() == value) return;
        if (old != null) inst.removeModifier(id);
        if (value != 0) inst.addTransientModifier(new AttributeModifier(id, "onitemple", value, op));
    }

    private static Net.State state(ServerPlayer p) {
        CompoundTag t = tag(p);
        long now = p.level().getGameTime();
        return new Net.State(p.getId(), level(p), left(t, "furyEnd", now), left(t, "cd_roll", now),
                left(t, "cd_slash", now), left(t, "cd_fury", now));
    }

    private static int left(CompoundTag t, String key, long now) {
        return (int) Math.max(0, Math.min(72000, t.getLong(key) - now));
    }

    public static void sync(ServerPlayer p) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), state(p));
    }

    public static void syncTo(ServerPlayer subject, ServerPlayer viewer) {
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), state(subject));
    }
}
