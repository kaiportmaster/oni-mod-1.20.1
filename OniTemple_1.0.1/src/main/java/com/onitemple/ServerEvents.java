package com.onitemple;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ServerEvents {
    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !p.isAlive()) return;
        int lvl = OniData.level(p);
        if (lvl == 0) return;
        Abilities.tick(p);
        Abilities.ejectHelmet(p);
        if (p.tickCount % 5 == 0) OniData.attributes(p);
        CompoundTag t = OniData.tag(p);
        long end = t.getLong("furyEnd");
        if (end != 0 && end <= p.level().getGameTime()) {
            t.putLong("furyEnd", 0);
            OniData.attributes(p);
            OniData.sync(p);
            Abilities.particles(p, Abilities.CRIMSON, p.getX(), p.getY() + 1, p.getZ(), 60, 0.7, 0.1);
        }
        if (p.tickCount % 20 == 0) keepKatana(p);
    }

    /** La katana no puede quedarse en cofres y reaparece si falta. */
    private static void keepKatana(ServerPlayer p) {
        for (Slot slot : p.containerMenu.slots) {
            if (slot.container != p.getInventory() && slot.getItem().is(OniMod.KATANA.get())) slot.set(ItemStack.EMPTY);
        }
        if (p.containerMenu.getCarried().is(OniMod.KATANA.get())) return;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(OniMod.KATANA.get())) return;
        }
        for (Slot slot : p.inventoryMenu.slots) {
            if (slot.getItem().is(OniMod.KATANA.get())) return;
        }
        p.getInventory().add(new ItemStack(OniMod.KATANA.get()));
    }

    /** Invulnerable solo durante la parte central de la voltereta. */
    @SubscribeEvent
    public void attacked(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || OniData.level(p) == 0) return;
        CompoundTag t = OniData.tag(p);
        long left = t.getLong("animEnd") - p.level().getGameTime();
        boolean dodge = t.getInt("anim") == Net.ROLL && left >= 4 && left <= 11;
        boolean casting = (t.getInt("anim") == Net.TRANSFORM || t.getInt("anim") == Net.FURY) && left > 0;
        if (dodge || casting) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        int lvl = OniData.level(p);
        if (lvl == 0 || e.getAmount() <= 0) return;
        e.setAmount(e.getAmount() * (1F - 0.05F * lvl));
        Net.effect(p, Net.HURT, p.getX(), p.getY() + 1.1, p.getZ(), p.getYRot(), 1F, lvl);
        Abilities.particles(p, Abilities.CRIMSON, p.getX(), p.getY() + 1.1, p.getZ(), 14, 0.35, 0.1);
    }

    @SubscribeEvent
    public void toss(ItemTossEvent e) {
        ItemStack stack = e.getEntity().getItem();
        if (!stack.is(OniMod.KATANA.get())) return;
        e.setCanceled(true);
        Player p = e.getPlayer();
        if (OniData.level(p) > 0) p.getInventory().add(stack.copy());
    }

    @SubscribeEvent
    public void drops(LivingDropsEvent e) {
        e.getDrops().removeIf(i -> i.getItem().is(OniMod.KATANA.get()));
        ItemStack extra = ItemStack.EMPTY;
        Object mob = e.getEntity();
        if (mob instanceof WitherSkeleton && e.getEntity().getRandom().nextInt(3) == 0) extra = new ItemStack(OniMod.STEEL.get());
        if (mob instanceof Blaze && e.getEntity().getRandom().nextInt(4) == 0) extra = new ItemStack(OniMod.STEEL.get());
        if (mob instanceof WitherBoss || mob instanceof Warden || mob instanceof EnderDragon) {
            extra = new ItemStack(OniMod.HEART.get());
        }
        if (!extra.isEmpty()) {
            e.getDrops().add(new ItemEntity(e.getEntity().level(), e.getEntity().getX(), e.getEntity().getY(),
                    e.getEntity().getZ(), extra));
        }
    }

    private static void refresh(Player player) {
        if (!(player instanceof ServerPlayer p)) return;
        CompoundTag t = OniData.tag(p);
        t.putInt("anim", 0);
        t.putLong("animEnd", 0);
        OniData.attributes(p);
        OniData.sync(p);
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        OniData.tag(e.getEntity()).putLong("furyEnd", 0);
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        refresh(e.getEntity());
    }

    @SubscribeEvent
    public void track(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer subject && e.getEntity() instanceof ServerPlayer viewer) {
            OniData.syncTo(subject, viewer);
        }
    }
}
