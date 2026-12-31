package com.onitemple.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.onitemple.CrimsonWave;
import com.onitemple.OniMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class WaveRenderer extends EntityRenderer<CrimsonWave> {
    public WaveRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(CrimsonWave e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Glow g = new Glow(pose, buffers);
        Vec3 motion = e.getDeltaMovement();
        Vec3 fwd = motion.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : motion.normalize();
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 u = e.vertical() ? side.cross(fwd).normalize() : side;
        float age = e.tickCount + partial;
        double s = e.size() * Math.min(1F, 0.4F + age / 6F);
        Vec3 c = new Vec3(0, 0.25, 0).subtract(fwd.scale(s * 0.6));
        double from = Math.PI / 2 - 1.35, to = Math.PI / 2 + 1.35;
        // estelas: copias cada vez mas tenues por detras
        for (int n = 4; n >= 1; n--) {
            if (age < n) continue;
            float a = 0.4F - n * 0.08F;
            g.arc(c.subtract(fwd.scale(n * 0.8)), u, fwd, s * (0.75 - n * 0.02), s * 1.05, from, to,
                    Glow.DEEP, 0F, Glow.RED, a, true);
        }
        double flicker = 1 + Math.sin(age * 2.3) * 0.04;
        g.arc(c, u, fwd, s * 0.55, s * 1.12 * flicker, from, to, Glow.DEEP, 0F, Glow.RED, 0.95F, true);
        g.arc(c, u, fwd, s * 0.86, s * 1.04, from + 0.1, to - 0.1, Glow.RED, 0.2F, Glow.WHITE, 1F, true);
        g.arc(c, u, fwd, s * 1.04, s * 1.35 * flicker, from, to, Glow.HOT, 0.7F, Glow.DEEP, 0F, true);
        // grosor: la misma media luna desplazada
        Vec3 n = u.cross(fwd).normalize().scale(0.16);
        g.arc(c.add(n), u, fwd, s * 0.75, s * 1.02, from, to, Glow.DEEP, 0F, Glow.HOT, 0.6F, true);
        g.arc(c.subtract(n), u, fwd, s * 0.75, s * 1.02, from, to, Glow.DEEP, 0F, Glow.HOT, 0.6F, true);
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(CrimsonWave e) {
        return OniMod.id("textures/entity/oni_1.png");
    }
}
