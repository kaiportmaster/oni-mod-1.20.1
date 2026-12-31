package com.onitemple;

import com.onitemple.client.OniPose;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(OniMod.ID)
public class OniMod {
    public static final String ID = "onitemple";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<EntityType<CrimsonWave>> WAVE = ENTITIES.register("crimson_wave",
            () -> EntityType.Builder.<CrimsonWave>of(CrimsonWave::new, MobCategory.MISC).sized(1.0F, 0.5F)
                    .clientTrackingRange(8).updateInterval(1).build("crimson_wave"));
    public static final RegistryObject<EntityType<OniGuardian>> GUARDIAN = ENTITIES.register("oni_guardian",
            () -> EntityType.Builder.<OniGuardian>of(OniGuardian::new, MobCategory.MONSTER).sized(0.9F, 2.7F)
                    .fireImmune().clientTrackingRange(10).build("oni_guardian"));

    public static final RegistryObject<Item> MASK = ITEMS.register("oni_mask", MaskItem::new);
    public static final RegistryObject<Item> KATANA = ITEMS.register("oni_katana", KatanaItem::new);
    public static final RegistryObject<Item> STEEL = ITEMS.register("crimson_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SOUL = ITEMS.register("oni_soul", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> HEART = ITEMS.register("demon_heart", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SEAL2 = ITEMS.register("seal_crimson", () -> new SealItem(2));
    public static final RegistryObject<Item> SEAL3 = ITEMS.register("seal_demonic", () -> new SealItem(3));
    public static final RegistryObject<Item> SEAL4 = ITEMS.register("seal_true_oni", () -> new SealItem(4));
    public static final RegistryObject<Item> EGG = ITEMS.register("oni_guardian_spawn_egg",
            () -> new ForgeSpawnEggItem(GUARDIAN, 0x141014, 0xB0101C, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.onitemple"))
            .icon(() -> new ItemStack(MASK.get()))
            .displayItems((params, out) -> {
                for (RegistryObject<Item> item : ITEMS.getEntries()) {
                    if (item != KATANA) out.accept(item.get());
                }
            }).build());

    public OniMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(GUARDIAN.get(), OniGuardian.attributes().build()));
        // antes de que se dibuje ningun jugador (ver OniPose.init)
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> OniPose.init());
        Net.init();
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }
}
