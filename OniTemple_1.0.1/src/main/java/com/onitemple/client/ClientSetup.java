package com.onitemple.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.onitemple.OniMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = OniMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final ModelLayerLocation ARMOR = new ModelLayerLocation(OniMod.id("oni_armor"), "main");
    public static final KeyMapping ROLL = key("roll", GLFW.GLFW_KEY_R);
    public static final KeyMapping SLASH = key("slash", GLFW.GLFW_KEY_G);
    public static final KeyMapping FURY = key("fury", GLFW.GLFW_KEY_V);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.onitemple." + name, InputConstants.Type.KEYSYM, code, "key.categories.onitemple");
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(ROLL);
        e.register(SLASH);
        e.register(FURY);
    }

    @SubscribeEvent
    public static void definitions(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(ARMOR, OniArmorModel::create);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(OniMod.WAVE.get(), WaveRenderer::new);
        e.registerEntityRenderer(OniMod.GUARDIAN.get(), GuardianRenderer::new);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            PlayerRenderer renderer = e.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new OniLayer<>(renderer, new OniArmorModel<>(e.getEntityModels().bakeLayer(ARMOR))));
            }
        }
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("abilities", (gui, g, partial, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;
            ClientState.Info i = ClientState.get(mc.player);
            if (i.level == 0) return;
            KeyMapping[] keys = { ROLL, SLASH, FURY };
            int[] cd = { i.cdRoll, i.cdSlash, i.cdFury };
            int[] max = { 24, 90 - i.level * 8, 900 };
            String[] names = { "roll", "slash", "fury" };
            int x = width - 112, y = height - 58;
            g.drawString(mc.font, "Oni " + "I II III IV".split(" ")[Math.min(3, i.level - 1)], x, y - 12, 0xFFFF4048);
            for (int n = 0; n < 3; n++) {
                int row = y + n * 14;
                g.fill(x, row, x + 106, row + 12, 0xB0100006);
                int ready = (int) (106 * (1F - Math.min(1F, cd[n] / (float) max[n])));
                g.fill(x, row + 10, x + ready, row + 12, cd[n] == 0 ? 0xFFFF2030 : 0xFF701018);
                String text = "[" + keys[n].getTranslatedKeyMessage().getString() + "] "
                        + net.minecraft.client.resources.language.I18n.get("hud.onitemple." + names[n]);
                g.drawString(mc.font, text, x + 3, row + 1, cd[n] == 0 ? 0xFFFFE0D8 : 0xFF908080);
            }
        });
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> ItemProperties.register(OniMod.KATANA.get(), OniMod.id("fury"),
                (stack, level, entity, seed) -> entity != null && ClientState.get(entity).fury > 0 ? 1F : 0F));
    }
}
