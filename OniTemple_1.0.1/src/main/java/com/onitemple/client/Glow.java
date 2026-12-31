package com.onitemple.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Geometria luminosa (mezcla aditiva) sin texturas. */
public final class Glow {
    public static final int WHITE = 0xFFE0D8, HOT = 0xFF4048, RED = 0xE0001C, DEEP = 0x70000E, VIOLET = 0x3A0030;

    private final VertexConsumer buffer;
    private final Matrix4f matrix;

    public Glow(PoseStack pose, MultiBufferSource buffers) {
        buffer = buffers.getBuffer(RenderType.lightning());
        matrix = pose.last().pose();
    }

    private void vertex(Vec3 p, int rgb, float a) {
        buffer.vertex(matrix, (float) p.x, (float) p.y, (float) p.z)
                .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0F, 1F) * 255)).endVertex();
    }

    /** Cuadrilatero visible por ambas caras; a,b con alfa 1 y c,d con alfa 2. */
    public void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb1, float a1, int rgb2, float a2) {
        vertex(a, rgb1, a1);
        vertex(b, rgb1, a1);
        vertex(c, rgb2, a2);
        vertex(d, rgb2, a2);
        vertex(d, rgb2, a2);
        vertex(c, rgb2, a2);
        vertex(b, rgb1, a1);
        vertex(a, rgb1, a1);
    }

    private static Vec3 at(Vec3 c, Vec3 u, Vec3 v, double r, double ang) {
        return c.add(u.scale(Math.cos(ang) * r)).add(v.scale(Math.sin(ang) * r));
    }

    /** Cinta curva en el plano u-v; taper afina las puntas (forma de media luna). */
    public void arc(Vec3 c, Vec3 u, Vec3 v, double inner, double outer, double from, double to, int rgbIn, float aIn,
            int rgbOut, float aOut, boolean taper) {
        int n = 32;
        double mid = (inner + outer) / 2, half = (outer - inner) / 2;
        for (int i = 0; i < n; i++) {
            double a = from + (to - from) * i / n, b = from + (to - from) * (i + 1) / n;
            double wa = taper ? Math.sin(Math.PI * i / n) : 1, wb = taper ? Math.sin(Math.PI * (i + 1) / n) : 1;
            quad(at(c, u, v, mid - half * wa, a), at(c, u, v, mid - half * wb, b), at(c, u, v, mid + half * wb, b),
                    at(c, u, v, mid + half * wa, a), rgbIn, aIn, rgbOut, aOut);
        }
    }

    public void ring(Vec3 c, double r, double width, int rgb, float alpha) {
        if (r <= 0 || alpha <= 0) return;
        Vec3 u = new Vec3(1, 0, 0), v = new Vec3(0, 0, 1);
        arc(c, u, v, Math.max(0, r - width), r, 0, Math.PI * 2, rgb, 0F, rgb, alpha, false);
        arc(c, u, v, r, r + width * 0.35, 0, Math.PI * 2, rgb, alpha, rgb, 0F, false);
    }

    /** Haz orientado hacia la camara (cam en las mismas coordenadas). */
    public void beam(Vec3 a, Vec3 b, Vec3 cam, double wa, double wb, int rgb, float aa, float ab) {
        Vec3 side = b.subtract(a).cross(cam.subtract(a)).normalize();
        quad(a.add(side.scale(wa)), a.subtract(side.scale(wa)), b.subtract(side.scale(wb)), b.add(side.scale(wb)),
                rgb, aa, rgb, ab);
    }

    /** Lengua de fuego que ondula y se afina hacia arriba. */
    public void flame(Vec3 base, Vec3 cam, double height, double width, double phase, float alpha) {
        Vec3 last = base;
        for (int i = 1; i <= 4; i++) {
            float f = i / 4F;
            Vec3 next = base.add(Math.sin(phase + f * 4) * width * f, height * f, Math.cos(phase * 1.3 + f * 3) * width * f);
            double wa = width * (1 - (i - 1) / 4F), wb = width * (1 - f);
            beam(last, next, cam, wa, wb, i < 3 ? RED : DEEP, alpha * (1 - (i - 1) / 4F), alpha * (1 - f));
            beam(last, next, cam, wa * 0.35, wb * 0.35, HOT, alpha * (1 - (i - 1) / 4F), 0F);
            last = next;
        }
    }

    /** Rayo quebrado. */
    public void bolt(Vec3 a, Vec3 b, Vec3 cam, long seed, double jitter, float alpha) {
        java.util.Random r = new java.util.Random(seed);
        Vec3 last = a;
        for (int i = 1; i <= 8; i++) {
            Vec3 next = a.lerp(b, i / 8.0);
            if (i < 8) next = next.add((r.nextDouble() - 0.5) * jitter, (r.nextDouble() - 0.5) * jitter,
                    (r.nextDouble() - 0.5) * jitter);
            beam(last, next, cam, 0.09, 0.09, RED, alpha, alpha);
            beam(last, next, cam, 0.025, 0.025, WHITE, alpha, alpha);
            last = next;
        }
    }

    /** Cupula o esfera expansiva. */
    public void sphere(Vec3 c, double r, int rgb, float alpha, boolean dome) {
        int lat = 8, lon = 24;
        double low = dome ? 0 : -Math.PI / 2;
        for (int i = 0; i < lat; i++) {
            double p = low + (Math.PI / 2 - low) * i / lat, q = low + (Math.PI / 2 - low) * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                double a = Math.PI * 2 * j / lon, b = Math.PI * 2 * (j + 1) / lon;
                quad(point(c, r, p, a), point(c, r, p, b), point(c, r, q, b), point(c, r, q, a),
                        rgb, alpha * (float) (1 - 0.7 * i / lat), rgb, alpha * (float) (1 - 0.7 * (i + 1) / lat));
            }
        }
    }

    private static Vec3 point(Vec3 c, double r, double lat, double lon) {
        return c.add(Math.cos(lat) * Math.cos(lon) * r, Math.sin(lat) * r, Math.cos(lat) * Math.sin(lon) * r);
    }
}
