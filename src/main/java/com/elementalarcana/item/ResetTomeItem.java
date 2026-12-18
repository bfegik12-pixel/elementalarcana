package com.elementalarcana.item;

import com.elementalarcana.data.MagicData;
import com.elementalarcana.effect.Fx;
import com.elementalarcana.skill.Skills;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Фолиант Забвения: сбрасывает стихию и способности, возвращая потраченную эссенцию. */
public class ResetTomeItem extends Item {
    public ResetTomeItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        ServerPlayer sp = (ServerPlayer) player;
        int el = MagicData.getElement(sp);
        if (el == 0) {
            sp.displayClientMessage(Component.literal("§7У тебя нет магии, которую можно забыть."), true);
            return InteractionResultHolder.fail(stack);
        }
        int refund = 0;
        for (int i = 0; i < MagicData.getUnlocked(sp); i++) refund += Skills.COST[i];
        MagicData.addPoints(sp, refund);
        MagicData.setElement(sp, 0);
        MagicData.setUnlocked(sp, 0);
        MagicData.clearCooldowns(sp);
        FocusItem.removeAll(sp);
        stack.shrink(1);
        sp.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(
                "§7Эссенция возвращена: §f" + refund + "§7. Найди новый фолиант стихии.")));
        sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§f§l✦ Магия забыта")));
        Fx.resetFx(sp, el);
        MagicData.sync(sp, 0);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§fФолиант, стирающий память о стихии."));
        tooltip.add(Component.literal("§7ПКМ — сбросить стихию и способности."));
        tooltip.add(Component.literal("§7Потраченная эссенция возвращается."));
    }
}
