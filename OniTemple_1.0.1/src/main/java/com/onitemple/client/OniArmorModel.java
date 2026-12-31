package com.onitemple.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/** Armadura samurai 3D. Las piezas "l2", "l3", "l4" aparecen al subir de nivel. */
public class OniArmorModel<T extends LivingEntity> extends HumanoidModel<T> {
    // regiones de la textura 128x128: metal oscuro, laca roja, oro, hueso
    private static final int DARK = 0, RED = 32, GOLD = 64, BONE = 96;

    public OniArmorModel(ModelPart root) {
        super(root);
    }

    private static void box(PartDefinition bone, String name, int color, float x, float y, float z, float w, float h,
            float d, float px, float py, float pz, float rx, float ry, float rz) {
        bone.addOrReplaceChild(name, CubeListBuilder.create().texOffs(64, color).addBox(x, y, z, w, h, d),
                PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(1.05F), 0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head"), body = root.getChild("body");
        // casco kabuto: visera, cubrenuca y cuernos curvos
        box(head, "visor", DARK, -5.5F, -7.6F, -6.4F, 11, 1, 3, 0, 0, 0, 0.12F, 0, 0);
        box(head, "neck", RED, -6F, -3F, 3.5F, 12, 4, 2, 0, 0, 0, 0.35F, 0, 0);
        box(head, "sideR", DARK, -6.6F, -5F, -2F, 2, 6, 7, 0, 0, 0, 0, 0, 0.2F);
        box(head, "sideL", DARK, 4.6F, -5F, -2F, 2, 6, 7, 0, 0, 0, 0, 0, -0.2F);
        box(head, "top", GOLD, -1F, -10.5F, -1F, 2, 2, 2, 0, 0, 0, 0, 0, 0);
        box(head, "hornR", BONE, -1F, -6F, -1F, 2, 6, 2, -3.5F, -7.5F, -4.5F, 0.25F, 0, -0.45F);
        box(head, "hornL", BONE, -1F, -6F, -1F, 2, 6, 2, 3.5F, -7.5F, -4.5F, 0.25F, 0, 0.45F);
        box(head, "l2crest", GOLD, -2.5F, -12F, -6F, 5, 3, 1, 0, 0, 0, 0, 0, 0);
        box(head, "l3hornR", BONE, -0.5F, -5F, -0.5F, 1, 5, 1, -5.6F, -12.2F, -5F, 0.3F, 0, 0.25F);
        box(head, "l3hornL", BONE, -0.5F, -5F, -0.5F, 1, 5, 1, 5.6F, -12.2F, -5F, 0.3F, 0, -0.25F);
        box(head, "l4moon", GOLD, -7F, -14.5F, -5.8F, 4, 2, 1, 0, 0, 0, 0, 0, 0);
        box(head, "l4moon2", GOLD, 3F, -14.5F, -5.8F, 4, 2, 1, 0, 0, 0, 0, 0, 0);
        box(head, "jaw", RED, -3.5F, -2F, -5.9F, 7, 2, 1, 0, 0, 0, 0, 0, 0);
        box(head, "fangR", BONE, -3F, -3.4F, -6.4F, 1, 2, 1, 0, 0, 0, 0, 0, 0);
        box(head, "fangL", BONE, 2F, -3.4F, -6.4F, 1, 2, 1, 0, 0, 0, 0, 0, 0);
        // peto, cinturon y faldar
        box(body, "plate", DARK, -4.5F, 1F, -4F, 9, 6, 1, 0, 0, 0, 0, 0, 0);
        box(body, "emblem", GOLD, -1.5F, 2.5F, -4.6F, 3, 3, 1, 0, 0, 0, 0, 0, 0);
        box(body, "belt", RED, -5.5F, 9.5F, -3.5F, 11, 2, 7, 0, 0, 0, 0, 0, 0);
        box(body, "tassetF", DARK, -3F, 0F, -1F, 6, 6, 1, 0, 11.5F, -2.8F, -0.12F, 0, 0);
        box(body, "tassetB", DARK, -3F, 0F, 0F, 6, 6, 1, 0, 11.5F, 2.8F, 0.12F, 0, 0);
        box(body, "l3collar", GOLD, -5.5F, -0.8F, -3.6F, 11, 2, 7, 0, 0, 0, 0, 0, 0);
        box(body, "l4poleR", DARK, -0.5F, -15F, 0F, 1, 17, 1, -3.5F, 3F, 4F, -0.12F, 0, -0.3F);
        box(body, "l4poleL", DARK, -0.5F, -15F, 0F, 1, 17, 1, 3.5F, 3F, 4F, -0.12F, 0, 0.3F);
        box(body, "l4bannerR", RED, -3F, -15F, 1F, 5, 9, 0.5F, -3.5F, 3F, 4F, -0.12F, 0, -0.3F);
        box(body, "l4bannerL", RED, -2F, -15F, 1F, 5, 9, 0.5F, 3.5F, 3F, 4F, -0.12F, 0, 0.3F);
        for (int s = -1; s <= 1; s += 2) {
            boolean right = s < 0;
            PartDefinition arm = root.getChild(right ? "right_arm" : "left_arm");
            PartDefinition leg = root.getChild(right ? "right_leg" : "left_leg");
            // sode: hombreras por laminas
            float x = right ? -7F : 1F;
            box(arm, "sode1", DARK, x, -4F, -4F, 6, 2, 8, 0, 0, 0, 0, 0, s * -0.12F);
            box(arm, "sode2", RED, x + s * 0.8F, -1.8F, -4F, 6, 2, 8, 0, 0, 0, 0, 0, s * -0.22F);
            box(arm, "l2sode3", DARK, x + s * 1.6F, 0.4F, -4F, 6, 2, 8, 0, 0, 0, 0, 0, s * -0.32F);
            box(arm, "l3spike", BONE, right ? -6F : 4F, -8F, -1F, 2, 5, 2, 0, 0, 0, 0, 0, s * 0.35F);
            box(arm, "gauntlet", DARK, right ? -4.6F : -2.4F, 4.5F, -3.6F, 7, 5, 7, 0, 0, 0, 0, 0, 0);
            box(arm, "cuff", GOLD, right ? -4.8F : -2.6F, 8.5F, -3.8F, 7, 1, 7, 0, 0, 0, 0, 0, 0);
            box(leg, "thigh", RED, right ? -4F : 2F, -0.5F, -3.5F, 2, 7, 7, 0, 0, 0, 0, 0, s * -0.1F);
            box(leg, "knee", GOLD, -2F, 4F, -4F, 4, 3, 1, 0, 0, 0, 0, 0, 0);
            box(leg, "boot", DARK, -3.5F, 8F, -4.5F, 7, 4, 8, 0, 0, 0, 0, 0, 0);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    public void level(int level) {
        hat.visible = false;
        for (ModelPart part : new ModelPart[] { head, body, rightArm, leftArm }) {
            for (int l = 2; l <= 4; l++) {
                for (String name : new String[] { "crest", "hornR", "hornL", "moon", "moon2", "collar", "poleR", "poleL",
                        "bannerR", "bannerL", "sode3", "spike" }) {
                    String child = "l" + l + name;
                    if (part.hasChild(child)) part.getChild(child).visible = level >= l;
                }
            }
        }
    }
}
