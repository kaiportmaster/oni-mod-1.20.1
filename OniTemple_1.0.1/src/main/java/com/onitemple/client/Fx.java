package com.onitemple.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.onitemple.Abilities;
import com.onitemple.Net;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Efectos de las habilidades: circulos, cargas, cortes, explosiones, pilares, rayos y llamas. */
public final class Fx {
    private enum Kind { CHARGE, ARC, AIR_ARC, CIRCLE, BLAST, TRANSFORM, IMPACT, HURT, TRAIL, SWEEP }

    private static final class One {
        Kind kind;
        int entity, age, life, level;
        Vec3 pos;
        float yaw, scale;
        final List<Vec3> trail = new ArrayList<>();
    }

    private static final List<One> ACTIVE = new ArrayList<>();
    private static int clock;

    public static void clear() {
        ACTIVE.clear();
    }

    private static One add(Kind kind, Net.Effect m, int delay, int life, float scale) {
        One o = new One();
        o.kind = kind;
        o.entity = m.entity();
        o.pos = new Vec3(m.x(), m.y(), m.z());
        o.yaw = m.yaw();
        o.level = m.level();
        o.age = -delay;
        o.life = life;
        o.scale = scale;
        ACTIVE.add(o);
        return o;
    }

    public static void spawn(Net.Effect m) {
        switch (m.type()) {
            case Net.TRANSFORM -> {
                add(Kind.CIRCLE, m, 0, 60, 2.6F);
                add(Kind.TRANSFORM, m, 0, 60, 1F);
                add(Kind.BLAST, m, 52, 24, 4F);
            }
            case Net.SLASH, Net.AIR_SLASH -> {
                add(Kind.CHARGE, m, 0, 11, 1F);
                add(m.type() == Net.SLASH ? Kind.ARC : Kind.AIR_ARC, m, 10, 10, 1F + m.level() * 0.12F);
            }
            case Net.FURY -> {
                add(Kind.CIRCLE, m, 0, 44, 3F + m.level() * 0.3F);
                add(Kind.CHARGE, m, 0, 20, 2F);
                add(Kind.BLAST, m, 20, 26, 5F + m.level());
            }
            case Net.ROLL -> add(Kind.TRAIL, m, 0, 18, 1F);
            case Net.IMPACT -> add(Kind.IMPACT, m, 0, 20, m.scale());
            case Net.SLAM -> add(Kind.BLAST, m, 0, 24, m.scale());
            case Net.HURT -> add(Kind.HURT, m, 0, 9, 1F);
            case Net.SWEEP -> add(Kind.SWEEP, m, 0, 8, 1F);
            case Net.UPGRADE -> {
                add(Kind.CIRCLE, m, 0, 50, 3F);
                add(Kind.TRANSFORM, m, 0, 50, 1F);
                add(Kind.BLAST, m, 30, 24, 3F + m.level());
            }
            default -> {
            }
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        clock++;
        for (Player p : level.players()) {
            ClientState.Info i = ClientState.get(p);
            if (i.level == 0 || p.isInvisible()) continue;
            boolean strong = i.fury > 0 || i.hurt > 0;
            for (int n = 0; n < (strong ? 3 : 1); n++) {
                level.addParticle(p.getRandom().nextBoolean() ? Abilities.CRIMSON : Abilities.BLACK, p.getRandomX(0.8),
                        p.getY() + p.getRandom().nextDouble() * (p == mc.player ? 0.8 : 1.9), p.getRandomZ(0.8), 0, 0.05, 0);
            }
            if (i.fury > 0 && p.swinging && p.swingTime == 0) {
                spawn(new Net.Effect(Net.SWEEP, p.getId(), p.getX(), p.getY(), p.getZ(), p.getYRot(), 1F, i.level));
            }
        }
        for (Iterator<One> it = ACTIVE.iterator(); it.hasNext();) {
            One o = it.next();
            o.age++;
            if (o.age >= o.life) {
                it.remove();
                continue;
            }
            if (o.age < 0) continue;
            Entity e = level.getEntity(o.entity);
            if (e != null && o.kind != Kind.IMPACT) o.pos = e.position();
            if (o.kind == Kind.TRAIL) {
                if (o.age < 13) o.trail.add(o.pos.add(0, 0.7, 0));
                level.addParticle(Abilities.CRIMSON, o.pos.x, o.pos.y + 0.2, o.pos.z, 0, 0.05, 0);
                if (o.age % 3 == 0) level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, o.pos.x, o.pos.y, o.pos.z, 0, 0.01, 0);
            }
            if (o.kind == Kind.CHARGE) {
                // particulas absorbidas hacia la hoja
                Vec3 blade = o.pos.add(0, 1.2, 0);
                for (int n = 0; n < 6; n++) {
                    Vec3 d = new Vec3(level.random.nextDouble() - 0.5, level.random.nextDouble() - 0.5,
                            level.random.nextDouble() - 0.5).normalize().scale(2.2 * o.scale);
                    level.addParticle(ParticleTypes.PORTAL, blade.x, blade.y - 0.8, blade.z, d.x, d.y, d.z);
                    level.addParticle(Abilities.CRIMSON, blade.x + d.x * 0.5, blade.y + d.y * 0.5, blade.z + d.z * 0.5, 0, 0, 0);
                }
            }
            if (o.age == 0 && mc.player != null) {
                float power = switch (o.kind) {
                    case BLAST -> 3.5F;
                    case IMPACT -> 2.2F;
                    case ARC, AIR_ARC -> 1F;
                    default -> 0F;
                };
                double near = 1 - mc.player.position().distanceTo(o.pos) / 24;
                if (near > 0) ClientState.shake = Math.max(ClientState.shake, (float) (power * near));
                if (o.kind == Kind.BLAST || o.kind == Kind.IMPACT) debris(level, o);
            }
        }
    }

    private static void debris(ClientLevel level, One o) {
        for (int n = 0; n < 60; n++) {
            double a = level.random.nextDouble() * Math.PI * 2, s = 0.2 + level.random.nextDouble() * 0.5;
            level.addParticle(n % 3 == 0 ? ParticleTypes.LAVA : n % 3 == 1 ? ParticleTypes.LARGE_SMOKE : Abilities.CRIMSON,
                    o.pos.x + Math.cos(a) * s * 3, o.pos.y + 0.3, o.pos.z + Math.sin(a) * s * 3,
                    Math.cos(a) * s, 0.15, Math.sin(a) * s);
        }
        level.addParticle(ParticleTypes.EXPLOSION_EMITTER, o.pos.x, o.pos.y + 0.5, o.pos.z, 0, 0, 0);
    }

    public static void render(PoseStack pose, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Glow g = new Glow(pose, buffers);
        float time = clock + partial;
        for (Player p : mc.level.players()) {
            ClientState.Info i = ClientState.get(p);
            if (i.level > 0 && !p.isInvisible()) aura(g, p, i, cam, time, partial,
                    p == mc.player && mc.options.getCameraType().isFirstPerson());
        }
        for (One o : ACTIVE) {
            if (o.age < 0) continue;
            Entity e = mc.level.getEntity(o.entity);
            Vec3 pos = e != null && o.kind != Kind.IMPACT ? e.getPosition(partial) : o.pos;
            draw(g, o, pos, cam, o.age + partial, time);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lightning());
    }

    /** Llamas carmesi permanentes: mas altas y densas con cada nivel. */
    private static void aura(Glow g, Player p, ClientState.Info i, Vec3 cam, float time, float partial, boolean first) {
        Vec3 pos = p.getPosition(partial);
        boolean fury = i.fury > 0;
        float boost = (fury ? 1.7F : 1F) * (i.hurt > 0 ? 1.5F : 1F);
        int count = 4 + i.level * 3 + (fury ? 10 : 0);
        float alpha = 0.22F + i.level * 0.07F;
        for (int n = 0; n < count; n++) {
            double a = n * 2.39996 + time * 0.03, r = 0.38 + (n % 3) * 0.07;
            double cycle = (time * 0.07 + n * 0.37) % 1.0;
            double h = (0.35 + i.level * 0.12) * boost * Math.sin(cycle * Math.PI);
            if (first) h *= 0.5;
            Vec3 base = pos.add(Math.cos(a) * r, first ? 0.02 : (n % 4) * 0.28 + cycle * 0.3, Math.sin(a) * r);
            g.flame(base, cam, h, 0.09 * boost, time * 0.35 + n, Math.min(1F, alpha * boost));
        }
        if (i.level >= 3 || fury) g.ring(pos.add(0, 0.04, 0), 0.75 + Math.sin(time * 0.2) * 0.08, 0.3, Glow.RED, 0.45F);
        if (fury) {
            for (int k = 0; k < 3; k++) {
                double a = time * 0.22 + k * Math.PI * 2 / 3;
                Vec3 u = new Vec3(Math.cos(a), 0, Math.sin(a)), v = new Vec3(-u.z, 0.45, u.x).normalize();
                if (!first) g.arc(pos.add(0, 1.0, 0), u, v, 0.85, 1.0, 0, 2.4, Glow.DEEP, 0F, Glow.HOT, 0.8F, true);
            }
            if (!first && ((int) time / 3) % 3 == 0) {
                double a = time * 1.7;
                g.bolt(pos.add(Math.cos(a) * 0.9, 0, Math.sin(a) * 0.9), pos.add(0, 1.3, 0), cam, (long) time / 2, 0.5, 0.8F);
            }
        }
    }

    private static void draw(Glow g, One o, Vec3 pos, Vec3 cam, float age, float time) {
        float t = Mth.clamp(age / o.life, 0F, 1F);
        float fade = 1F - t;
        double rad = Math.toRadians(o.yaw);
        Vec3 fwd = new Vec3(-Math.sin(rad), 0, Math.cos(rad)), right = new Vec3(-fwd.z, 0, fwd.x), up = new Vec3(0, 1, 0);
        switch (o.kind) {
            case CHARGE -> {
                Vec3 c = pos.add(0, 1.2, 0);
                double r = 2.4 * o.scale * fade + 0.15;
                g.ring(c, r, 0.25, Glow.RED, t);
                g.ring(pos.add(0, 0.05, 0), r * 1.3, 0.4, Glow.DEEP, t);
                g.sphere(c, 0.15 + t * 0.3 * o.scale, Glow.HOT, t * 0.55F, false);
                for (int n = 0; n < 10; n++) {
                    double a = n * 0.628 + time * 0.1;
                    Vec3 d = new Vec3(Math.cos(a), Math.sin(n * 2.1) * 0.8, Math.sin(a));
                    g.beam(c.add(d.scale(r)), c.add(d.scale(r * 0.4)), cam, 0.01, 0.06, Glow.HOT, 0F, t);
                }
            }
            case ARC, SWEEP -> {
                boolean big = o.kind == Kind.ARC;
                float s = big ? o.scale : 0.65F;
                Vec3 c = pos.add(0, 1.1, 0);
                double sweep = Math.min(1F, age / (big ? 3.5F : 2.5F)) * 4.4;
                double from = -0.6, to = from + sweep;
                Vec3 tilt = big ? fwd : fwd.add(0, Math.sin(o.entity + o.age) * 0.3, 0).normalize();
                g.arc(c, right, tilt, 1.2 * s, 3.8 * s, from, to, Glow.DEEP, 0F, Glow.RED, fade, true);
                g.arc(c.add(0, 0.02, 0), right, tilt, 2.7 * s, 3.5 * s, from, to, Glow.RED, 0F, Glow.WHITE, fade, true);
                g.arc(c.add(0, -0.15, 0), right, tilt, 3.3 * s, 4.4 * s, from, to, Glow.HOT, fade * 0.6F, Glow.DEEP, 0F, true);
            }
            case AIR_ARC -> {
                Vec3 c = pos.add(0, 1.2, 0);
                double sweep = Math.min(1F, age / 3.5F) * 3.8;
                for (int k = -1; k <= 1; k += 2) {
                    Vec3 base = c.add(right.scale(k * 0.12));
                    g.arc(base, up, fwd, 1.0 * o.scale, 3.4 * o.scale, -0.3 + 2.6 - sweep, 2.3, Glow.DEEP, 0F,
                            Glow.RED, fade, true);
                    g.arc(base, up, fwd, 2.5 * o.scale, 3.1 * o.scale, -0.3 + 2.6 - sweep, 2.3, Glow.RED, 0F,
                            Glow.WHITE, fade, true);
                }
            }
            case CIRCLE -> circle(g, pos.add(0, 0.06, 0), cam, o.scale * Math.min(1F, age / 8F),
                    Math.min(1F, age / 5F) * Math.min(1F, (o.life - age) / 8F), time);
            case BLAST -> {
                double grow = 1 - Math.pow(1 - t, 3);
                double r = o.scale * grow;
                Vec3 c = pos.add(0, 0.1, 0);
                g.sphere(c, r, Glow.RED, fade * 0.4F, true);
                g.sphere(c, r * 0.72, Glow.HOT, fade * fade * 0.45F, true);
                g.ring(c, r * 1.35, 1.6, Glow.RED, fade);
                g.ring(c.add(0, 0.05, 0), r * 0.9, 0.7, Glow.WHITE, fade * fade);
                g.ring(c.add(0, 1.0, 0), r * 1.1, 0.4, Glow.DEEP, fade);
                pillar(g, c, cam, 1.3 * fade, 18, fade);
                for (int n = 0; n < 14; n++) {
                    double a = n * Math.PI / 7 + o.entity;
                    Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                    g.flame(c.add(d.scale(r)), cam, 2.2 * fade + 0.3, 0.3, time * 0.5 + n, fade);
                    if (n % 2 == 0 && t < 0.6F) g.bolt(c.add(0, 1, 0), c.add(d.scale(r * 1.2)), cam,
                            n * 31L + (long) (time / 2), 0.9, fade);
                }
            }
            case IMPACT -> {
                double grow = 1 - Math.pow(1 - t, 3);
                double r = o.scale * 1.5 * grow;
                g.sphere(pos, r, Glow.RED, fade * 0.55F, false);
                g.sphere(pos, r * 0.55, Glow.WHITE, fade * fade * 0.7F, false);
                g.ring(pos, r * 1.6, 1.0, Glow.HOT, fade);
                for (int n = 0; n < 20; n++) {
                    double y = 1 - 2 * (n + 0.5) / 20, k = Math.sqrt(1 - y * y), a = n * 2.39996;
                    Vec3 d = new Vec3(Math.cos(a) * k, y, Math.sin(a) * k);
                    g.beam(pos.add(d.scale(r * 0.5)), pos.add(d.scale(r * (1.5 + (n % 3) * 0.4))), cam, 0.13 * fade, 0,
                            n % 4 == 0 ? Glow.WHITE : Glow.RED, fade, 0F);
                }
                pillar(g, pos.add(0, -1, 0), cam, 0.6 * fade, 9, fade * 0.8F);
            }
            case TRANSFORM -> {
                float rise = Math.min(1F, age / (o.life * 0.75F));
                float a = Math.min(1F, (o.life - age) / 8F);
                // energia que sube desde los pies hasta la cabeza
                for (int strand = 0; strand < 3; strand++) {
                    Vec3 last = null;
                    for (int n = 0; n <= 40; n++) {
                        double h = n / 40.0 * 2.3 * rise, ang = h * 5 + time * 0.35 + strand * Math.PI * 2 / 3;
                        double r = 0.95 - h * 0.2;
                        Vec3 next = pos.add(Math.cos(ang) * r, h, Math.sin(ang) * r);
                        if (last != null) g.beam(last, next, cam, 0.07, 0.07, strand == 0 ? Glow.HOT : Glow.RED, a, a);
                        last = next;
                    }
                }
                g.ring(pos.add(0, rise * 2.2, 0), 1.0, 0.45, Glow.WHITE, a);
                for (int n = 0; n < 16; n++) {
                    double ang = n * Math.PI / 8 - time * 0.05;
                    g.flame(pos.add(Math.cos(ang) * 1.1, 0, Math.sin(ang) * 1.1), cam,
                            (1.2 + (n % 3) * 0.5) * rise, 0.25, time * 0.4 + n, a * 0.8F);
                }
                pillar(g, pos, cam, 0.9 * rise * a, 10, a * 0.35F);
            }
            case HURT -> {
                Vec3 c = pos.add(0, 1.1, 0);
                g.sphere(c, 0.5 + t, Glow.RED, fade * 0.45F, false);
                for (int n = 0; n < 8; n++) {
                    double a = n * 0.785 + o.entity;
                    Vec3 d = new Vec3(Math.cos(a), Math.sin(n * 2.7), Math.sin(a)).normalize();
                    g.beam(c.add(d.scale(0.4)), c.add(d.scale(0.8 + t)), cam, 0.07 * fade, 0, Glow.HOT, fade, 0F);
                }
            }
            case TRAIL -> {
                for (int n = 1; n < o.trail.size(); n++) {
                    float a = fade * n / o.trail.size();
                    Vec3 x = o.trail.get(n - 1), y = o.trail.get(n);
                    g.quad(x.add(0, 0.55, 0), y.add(0, 0.55, 0), y.add(0, -0.5, 0), x.add(0, -0.5, 0), Glow.RED, a * 0.55F,
                            Glow.DEEP, 0F);
                    g.beam(x, y, cam, 0.06, 0.06, Glow.HOT, a, a);
                }
            }
        }
    }

    private static void pillar(Glow g, Vec3 base, Vec3 cam, double width, double height, float alpha) {
        if (width <= 0.01) return;
        g.beam(base, base.add(0, height, 0), cam, width, width * 0.6, Glow.DEEP, alpha * 0.7F, 0F);
        g.beam(base, base.add(0, height * 0.8, 0), cam, width * 0.5, width * 0.2, Glow.RED, alpha * 0.8F, 0F);
        g.beam(base, base.add(0, height * 0.6, 0), cam, width * 0.15, 0.02, Glow.WHITE, alpha, 0F);
    }

    /** Sello demoniaco: anillos, dos estrellas giratorias y runas. */
    private static void circle(Glow g, Vec3 c, Vec3 cam, double r, float a, float time) {
        if (r <= 0.05 || a <= 0) return;
        g.ring(c, r, 0.22, Glow.HOT, a);
        g.ring(c, r * 0.86, 0.1, Glow.RED, a);
        g.ring(c, r * 0.42, 0.15, Glow.RED, a);
        g.ring(c, r * 1.12, 0.5, Glow.VIOLET, a);
        for (int k = 0; k < 2; k++) {
            double spin = (k == 0 ? 1 : -1) * time * 0.06;
            for (int n = 0; n < 5; n++) {
                double p = spin + n * Math.PI * 0.4, q = spin + (n + 2) * Math.PI * 0.4, rr = r * (k == 0 ? 0.86 : 0.6);
                g.beam(c.add(Math.cos(p) * rr, 0, Math.sin(p) * rr), c.add(Math.cos(q) * rr, 0, Math.sin(q) * rr),
                        cam, 0.05, 0.05, Glow.RED, a, a);
            }
        }
        for (int n = 0; n < 12; n++) {
            double p = n * Math.PI / 6 + time * 0.03;
            Vec3 at = c.add(Math.cos(p) * r * 0.93, 0, Math.sin(p) * r * 0.93);
            g.beam(at, at.add(0, 0.35 + 0.2 * Math.sin(time * 0.3 + n), 0), cam, 0.08, 0, Glow.HOT, a, 0F);
        }
    }
}
