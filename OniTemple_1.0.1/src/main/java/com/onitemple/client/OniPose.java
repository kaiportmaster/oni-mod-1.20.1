package com.onitemple.client;

import com.onitemple.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** Animaciones en tercera persona con la katana. */
public final class OniPose {
    public static final HumanoidModel.ArmPose KATANA = HumanoidModel.ArmPose.create("ONI_KATANA", true,
            (model, entity, arm) -> apply(model, entity));

    /**
     * Fuerza el registro de la pose al cargar el mod. Si se crea mas tarde, despues de que
     * HumanoidModel haya construido su tabla interna del switch (10 poses), el juego se cierra
     * con ArrayIndexOutOfBoundsException: Index 10.
     */
    public static void init() {
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0F, 1F);
        return x * x * (3F - 2F * x);
    }

    private static void arms(HumanoidModel<?> m, float rx, float ry, float rz, float lx, float ly, float lz) {
        m.rightArm.xRot = rx;
        m.rightArm.yRot = ry;
        m.rightArm.zRot = rz;
        m.leftArm.xRot = lx;
        m.leftArm.yRot = ly;
        m.leftArm.zRot = lz;
    }

    static void apply(HumanoidModel<?> m, LivingEntity e) {
        ClientState.Info i = ClientState.get(e);
        float t = i.time(Minecraft.getInstance().getFrameTime());
        switch (i.anim) {
            case Net.SLASH -> {
                float wind = ease(t / 9F), cut = ease((t - 10F) / 3F), back = ease((t - 17F) / 5F);
                float yaw = Mth.lerp(cut, wind * 1.5F, -1.6F) * (1F - back);
                arms(m, -1.5F, yaw + 0.2F, 0F, -1.45F, yaw + 0.7F, 0F);
                m.body.yRot = yaw * 0.45F;
                m.rightLeg.xRot = -0.55F * (1F - back);
                m.leftLeg.xRot = 0.55F * (1F - back);
            }
            case Net.AIR_SLASH -> {
                float wind = ease(t / 9F), cut = ease((t - 10F) / 3F);
                float x = Mth.lerp(cut, -0.6F - wind * 2.5F, -0.4F);
                arms(m, x, -0.3F, 0F, x, 0.5F, 0F);
                m.rightLeg.xRot = -0.9F;
                m.leftLeg.xRot = 0.3F;
            }
            case Net.FURY -> {
                float up = ease(t / 12F), out = ease((t - 20F) / 3F);
                arms(m, Mth.lerp(out, -0.3F - up * 2.8F, -0.5F), 0F, out * 1.3F,
                        Mth.lerp(out, -0.2F - up * 1.2F, -0.5F), 0F, -out * 1.3F);
                m.head.xRot = Mth.lerp(out, up * 0.3F, -0.6F);
                m.rightLeg.zRot = 0.25F;
                m.leftLeg.zRot = -0.25F;
            }
            case Net.ROLL -> {
                float tuck = Mth.sin(Mth.clamp(t / 13F, 0F, 1F) * Mth.PI);
                arms(m, -1.7F * tuck, -0.5F * tuck, 0F, -1.7F * tuck, 0.5F * tuck, 0F);
                m.rightLeg.xRot = m.leftLeg.xRot = -1.7F * tuck;
                m.head.xRot = 0.9F * tuck;
            }
            default -> {
                // guardia de samurai
                float breathe = Mth.sin((e.tickCount + Minecraft.getInstance().getFrameTime()) * 0.08F) * 0.04F;
                if (e.attackAnim > 0F) {
                    float s = Mth.sin(Mth.sqrt(e.attackAnim) * Mth.PI);
                    arms(m, -1.6F + s * 0.5F, 0.9F - e.attackAnim * 2.2F, 0F, -1.2F, 0.7F - e.attackAnim, 0F);
                } else {
                    arms(m, -0.75F + breathe, -0.15F, 0.05F, -0.8F + breathe, 0.65F, 0F);
                }
            }
        }
    }
}
