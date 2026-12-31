package com.onitemple;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

public class SealItem extends Item {
    private final int target;

    public SealItem(int target) {
        super(new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
        this.target = target;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            if (OniData.level(sp) != target - 1) {
                sp.displayClientMessage(Component.translatable("msg.onitemple.seal", target - 1), true);
                return InteractionResultHolder.fail(stack);
            }
            stack.shrink(1);
            Abilities.upgrade(sp, target);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
