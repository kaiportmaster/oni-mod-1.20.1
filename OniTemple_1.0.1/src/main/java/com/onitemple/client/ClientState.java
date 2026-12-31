package com.onitemple.client;

import com.onitemple.Net;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

/** Estado visual de cada entidad, recibido del servidor. */
public final class ClientState {
    public static final class Info {
        public int level, fury, cdRoll, cdSlash, cdFury;
        public int anim, age, length, hurt;
        public float yaw;

        public float time(float partial) {
            return age + partial;
        }
    }

    private static final Map<Integer, Info> MAP = new HashMap<>();
    public static float shake;

    public static Info get(Entity e) {
        return MAP.computeIfAbsent(e.getId(), k -> new Info());
    }

    public static void state(Net.State s) {
        Info i = MAP.computeIfAbsent(s.entity(), k -> new Info());
        i.level = s.level();
        i.fury = s.fury();
        i.cdRoll = s.cdRoll();
        i.cdSlash = s.cdSlash();
        i.cdFury = s.cdFury();
    }

    public static void effect(Net.Effect m) {
        Info i = MAP.computeIfAbsent(m.entity(), k -> new Info());
        int length = switch (m.type()) {
            case Net.TRANSFORM -> 60;
            case Net.ROLL -> 13;
            case Net.SLASH, Net.AIR_SLASH -> 22;
            case Net.FURY -> 32;
            default -> 0;
        };
        if (length > 0) {
            i.anim = m.type();
            i.age = 0;
            i.length = length;
            i.yaw = m.yaw();
        }
        if (m.type() == Net.HURT) i.hurt = 10;
        Fx.spawn(m);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            MAP.clear();
            Fx.clear();
            return;
        }
        if (mc.isPaused()) return;
        for (Info i : MAP.values()) {
            if (i.anim != 0 && ++i.age >= i.length) i.anim = 0;
            if (i.hurt > 0) i.hurt--;
            if (i.fury > 0) i.fury--;
            if (i.cdRoll > 0) i.cdRoll--;
            if (i.cdSlash > 0) i.cdSlash--;
            if (i.cdFury > 0) i.cdFury--;
        }
        shake *= 0.82F;
        LocalPlayer p = mc.player;
        if (p == null) return;
        Info me = get(p);
        if (me.anim == Net.ROLL && me.age < 10) {
            // el cliente mueve a su propio jugador: avance rapido que frena al final
            double speed = me.age < 7 ? 0.55 : 0.25;
            double rad = Math.toRadians(me.yaw);
            p.setDeltaMovement(-Math.sin(rad) * speed, p.getDeltaMovement().y, Math.cos(rad) * speed);
        }
        if (me.anim == Net.FURY) p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0);
        Fx.tick();
    }
}
