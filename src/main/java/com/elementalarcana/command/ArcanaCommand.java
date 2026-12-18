package com.elementalarcana.command;

import com.elementalarcana.data.MagicData;
import com.elementalarcana.item.FocusItem;
import com.elementalarcana.skill.Skills;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Команды для администраторов и тестирования: /arcana ... */
public final class ArcanaCommand {
    private ArcanaCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("arcana")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("points")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000))
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    int n = IntegerArgumentType.getInteger(c, "amount");
                                    MagicData.addPoints(p, n);
                                    MagicData.sync(p, n);
                                    c.getSource().sendSuccess(() -> Component.literal("Выдано эссенции: " + n), true);
                                    return 1;
                                })))
                .then(Commands.literal("element")
                        .then(Commands.literal("fire").executes(c -> setElement(c.getSource(), 1)))
                        .then(Commands.literal("ice").executes(c -> setElement(c.getSource(), 2)))
                        .then(Commands.literal("storm").executes(c -> setElement(c.getSource(), 3)))
                        .then(Commands.literal("dark").executes(c -> setElement(c.getSource(), 4)))
                        .then(Commands.literal("sand").executes(c -> setElement(c.getSource(), 5)))
                        .then(Commands.literal("water").executes(c -> setElement(c.getSource(), 6)))
                        .then(Commands.literal("nature").executes(c -> setElement(c.getSource(), 7)))
                        .then(Commands.literal("none").executes(c -> setElement(c.getSource(), 0))))
                .then(Commands.literal("unlockall").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MagicData.setUnlocked(p, Skills.COUNT);
                    MagicData.sync(p, 0);
                    c.getSource().sendSuccess(() -> Component.literal("Все способности открыты"), true);
                    return 1;
                }))
                .then(Commands.literal("resetcooldowns").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MagicData.clearCooldowns(p);
                    MagicData.sync(p, 0);
                    c.getSource().sendSuccess(() -> Component.literal("Перезарядки сброшены"), true);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MagicData.setElement(p, 0);
                    MagicData.setUnlocked(p, 0);
                    MagicData.setPoints(p, 0);
                    MagicData.clearCooldowns(p);
                    FocusItem.maintain(p, 0);
                    MagicData.sync(p, 0);
                    c.getSource().sendSuccess(() -> Component.literal("Магия сброшена"), true);
                    return 1;
                })));
    }

    private static int setElement(CommandSourceStack src, int el) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        MagicData.setElement(p, el);
        MagicData.setUnlocked(p, 0);
        MagicData.clearCooldowns(p);
        FocusItem.maintain(p, el);
        MagicData.sync(p, 0);
        src.sendSuccess(() -> Component.literal("Стихия: " + Skills.elementName(el)), true);
        return 1;
    }
}
