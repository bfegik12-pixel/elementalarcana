package com.elementalarcana.item;

import com.elementalarcana.client.ClientHooks;
import com.elementalarcana.registry.ModItems;
import com.elementalarcana.skill.Skills;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Магический фокус стихии: способности работают только пока он в руке. Выдаётся при чтении фолианта. */
public class FocusItem extends Item {
    private final int element;

    public FocusItem(int element) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.element = element;
    }

    public int getElement() { return element; }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openTree());
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(Skills.color(element) + "Фокус стихии: " + Skills.elementName(element)));
        tooltip.add(Component.literal("§7Держи в руке, чтобы колдовать (Z X C V F B)."));
        tooltip.add(Component.literal("§7ПКМ — открыть древо способностей."));
        tooltip.add(Component.literal("§8Привязан к тебе: нельзя выбросить или потерять."));
    }

    // ---------------- помощники ----------------
    private static boolean matches(ItemStack s, int el) {
        return s.getItem() instanceof FocusItem f && f.element == el;
    }

    public static boolean isHolding(Player p, int el) {
        return matches(p.getMainHandItem(), el) || matches(p.getOffhandItem(), el);
    }

    public static void give(ServerPlayer p, int el) {
        ItemStack st = new ItemStack(ModItems.focus(el));
        if (p.getMainHandItem().isEmpty()) p.setItemInHand(InteractionHand.MAIN_HAND, st);
        else if (!p.getInventory().add(st)) p.drop(st, false);
    }

    public static void removeAll(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).getItem() instanceof FocusItem) p.getInventory().setItem(i, ItemStack.EMPTY);
        }
    }

    /** Оставляет ровно один правильный фокус (лишние и чужие убирает); если его нет — выдаёт. */
    public static void maintain(ServerPlayer p, int el) {
        boolean kept = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!(s.getItem() instanceof FocusItem)) continue;
            if (el != 0 && matches(s, el) && !kept) kept = true;
            else p.getInventory().setItem(i, ItemStack.EMPTY);
        }
        if (el != 0 && !kept) give(p, el);
    }
}
