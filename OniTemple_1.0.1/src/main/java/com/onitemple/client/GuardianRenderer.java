package com.onitemple.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.onitemple.OniGuardian;
import com.onitemple.OniMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GuardianRenderer extends HumanoidMobRenderer<OniGuardian, HumanoidModel<OniGuardian>> {
    public GuardianRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<OniGuardian>(ctx.bakeLayer(ModelLayers.PLAYER)) {
            @Override
            public void setupAnim(OniGuardian e, float a, float b, float c, float yaw, float pitch) {
                super.setupAnim(e, a, b, c, yaw, pitch);
                OniPose.apply(this, e);
            }
        }, 0.8F);
        addLayer(new OniLayer<>(this, new OniArmorModel<>(ctx.bakeLayer(ClientSetup.ARMOR))));
    }

    @Override
    protected void scale(OniGuardian entity, PoseStack pose, float partial) {
        pose.scale(1.4F, 1.4F, 1.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(OniGuardian entity) {
        return OniMod.id("textures/entity/guardian.png");
    }
}
