package com.onitemple.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.onitemple.Net;
import com.onitemple.OniGuardian;
import com.onitemple.OniMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public class OniLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private final OniArmorModel<T> armor;

    public OniLayer(RenderLayerParent<T, M> parent, OniArmorModel<T> armor) {
        super(parent);
        this.armor = armor;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbAmount,
            float partial, float age, float headYaw, float headPitch) {
        int level = 3;
        boolean fury = false;
        float reveal = 1F;
        if (!(entity instanceof OniGuardian)) {
            ClientState.Info i = ClientState.get(entity);
            level = i.level;
            fury = i.fury > 0;
            // durante la transformacion la armadura aparece poco a poco
            if (i.anim == Net.TRANSFORM) reveal = Math.max(0F, (i.time(partial) - 15F) / 35F);
        }
        if (level == 0 || entity.isInvisible() || reveal <= 0F) return;
        getParentModel().copyPropertiesTo(armor);
        armor.level(level);
        boolean legs = reveal > 0.05F, body = reveal > 0.4F, head = reveal > 0.7F;
        armor.rightLeg.visible = armor.leftLeg.visible = legs;
        armor.body.visible = armor.rightArm.visible = armor.leftArm.visible = body;
        armor.head.visible = head;
        ResourceLocation texture = OniMod.id("textures/entity/oni_" + level + ".png");
        armor.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light,
                OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        ResourceLocation glow = OniMod.id("textures/entity/oni_glow_" + (fury ? 4 : level) + ".png");
        float pulse = 0.8F + 0.2F * (float) Math.sin(age * (fury ? 0.6F : 0.12F));
        armor.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glow)), 15728640, OverlayTexture.NO_OVERLAY,
                pulse, pulse, pulse, 1F);
    }
}
