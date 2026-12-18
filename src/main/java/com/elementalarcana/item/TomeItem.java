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

/** Фолиант стихии. ПКМ — овладеть стихией (1 = Огонь, 2 = Лёд, 3 = Молния). */
public class TomeItem extends Item {
    private final int element;

    public TomeItem(int element) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.element = element;
    }

    private String color() { return Skills.color(element); }
    private String title() { return element == 1 ? "Огня" : element == 2 ? "Льда" : element == 3 ? "Молнии" : element == 4 ? "Тьмы" : element == 5 ? "Песка" : element == 6 ? "Воды" : "Природы"; }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.sidedSuccess(stack, true);
        ServerPlayer sp = (ServerPlayer) player;
        if (MagicData.getElement(sp) != 0) {
            sp.displayClientMessage(Component.literal("§cТы уже овладел стихией. Книга молчит."), true);
            return InteractionResultHolder.fail(stack);
        }
        MagicData.setElement(sp, element);
        MagicData.setUnlocked(sp, 0);
        MagicData.clearCooldowns(sp);
        stack.shrink(1);

        sp.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 25));
        sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(
                "§7Нажми " + color() + "N§7, чтобы открыть древо способностей")));
        sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal(
                color() + "§l✦ Ты овладел стихией " + title())));
        Fx.awaken(sp, element);
        FocusItem.removeAll(sp);
        FocusItem.give(sp, element);
        Fx.focusFx(sp, element);
        sp.displayClientMessage(Component.literal("§7Тебе вручён фокус стихии: §f" + Skills.focusName(element)), false);
        MagicData.sync(sp, 0);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(element == 1 ? "§6Древний фолиант, дышащий жаром."
                : element == 2 ? "§bДревний фолиант, покрытый инеем."
                : element == 3 ? "§eДревний фолиант, искрящийся электричеством."
                : element == 4 ? "§5Древний фолиант, поглощающий свет."
                : element == 5 ? "§6Древний фолиант, шуршащий песком."
                : element == 6 ? "§9Древний фолиант, пропитанный морской водой."
                : "§aДревний фолиант, оплетённый лозами."));
        tooltip.add(Component.literal("§7ПКМ — овладеть стихией (один раз и навсегда)."));
    }
}
