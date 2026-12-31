package com.onitemple.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.onitemple.Abilities;
import com.onitemple.Net;
import com.onitemple.OniMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = OniMod.ID, value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ClientState.tick();
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        press(ClientSetup.ROLL, Abilities.ROLL, p);
        press(ClientSetup.SLASH, Abilities.SLASH, p);
        press(ClientSetup.FURY, Abilities.FURY, p);
    }

    private static void press(KeyMapping key, int ability, LocalPlayer p) {
        while (key.consumeClick()) {
            if (ClientState.get(p).level > 0) {
                Net.CHANNEL.sendToServer(new Net.Use(ability, p.input.forwardImpulse, p.input.leftImpulse));
            }
        }
    }

    @SubscribeEvent
    public static void world(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || Minecraft.getInstance().level == null) return;
        Fx.render(e.getPoseStack(), e.getCamera().getPosition(), e.getPartialTick());
    }

    /** Voltereta completa: todo el cuerpo (y la armadura) gira alrededor de su centro. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rollPre(RenderPlayerEvent.Pre e) {
        ClientState.Info i = ClientState.get(e.getEntity());
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        if (i.anim != Net.ROLL) return;
        float t = Mth.clamp(i.time(e.getPartialTick()) / 13F, 0F, 1F);
        float spin = t * t * (3F - 2F * t) * 360F;
        float crouch = Mth.sin(t * Mth.PI);
        double rad = Math.toRadians(i.yaw);
        float dx = (float) -Math.sin(rad), dz = (float) Math.cos(rad);
        float center = 0.9F - 0.4F * crouch;
        pose.translate(0, center, 0);
        pose.mulPose(Axis.of(new Vector3f(dz, 0, -dx)).rotationDegrees(spin));
        pose.scale(1F - 0.1F * crouch, 1F - 0.25F * crouch, 1F - 0.1F * crouch);
        pose.translate(0, -0.9F, 0);
    }

    @SubscribeEvent
    public static void rollPost(RenderPlayerEvent.Post e) {
        e.getPoseStack().popPose();
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || e.getHand() != InteractionHand.MAIN_HAND || !e.getItemStack().is(OniMod.KATANA.get())) return;
        ClientState.Info i = ClientState.get(p);
        float t = i.time(e.getPartialTick());
        PoseStack pose = e.getPoseStack();
        if (i.anim == Net.SLASH) {
            float wind = Mth.clamp(t / 9F, 0, 1), cut = Mth.clamp((t - 10F) / 3F, 0, 1), back = Mth.clamp((t - 17F) / 5F, 0, 1);
            float x = Mth.lerp(cut, wind * 0.45F, -1.1F) * (1 - back);
            pose.translate(x, 0.15F * wind * (1 - back), 0);
            pose.mulPose(Axis.ZP.rotationDegrees((wind * -35F + cut * 100F) * (1 - back)));
            pose.mulPose(Axis.XP.rotationDegrees(-40F * cut * (1 - back)));
        } else if (i.anim == Net.AIR_SLASH) {
            float wind = Mth.clamp(t / 9F, 0, 1), cut = Mth.clamp((t - 10F) / 3F, 0, 1);
            pose.translate(-0.35F * wind, Mth.lerp(cut, wind * 0.4F, -0.6F), 0);
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(cut, wind * 40F, -90F)));
        } else if (i.anim == Net.FURY) {
            float up = Mth.clamp(t / 12F, 0, 1) * (1 - Mth.clamp((t - 22F) / 8F, 0, 1));
            pose.translate(-0.55F * up, 0.45F * up, -0.1F * up);
            pose.mulPose(Axis.ZP.rotationDegrees(20F * up));
        }
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        float s = ClientState.shake;
        if (s < 0.05F) return;
        double t = System.currentTimeMillis() / 18.0;
        e.setPitch(e.getPitch() + (float) Math.sin(t * 1.7) * s * 0.8F);
        e.setYaw(e.getYaw() + (float) Math.sin(t * 2.3) * s * 0.6F);
        e.setRoll(e.getRoll() + (float) Math.sin(t) * s);
    }
}
