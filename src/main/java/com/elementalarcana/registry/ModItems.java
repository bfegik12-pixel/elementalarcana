package com.elementalarcana.registry;

import com.elementalarcana.ElementalArcana;
import com.elementalarcana.item.FocusItem;
import com.elementalarcana.item.ResetTomeItem;
import com.elementalarcana.item.TomeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ElementalArcana.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ElementalArcana.MODID);

    public static final RegistryObject<Item> FIRE_TOME = ITEMS.register("fire_tome", () -> new TomeItem(1));
    public static final RegistryObject<Item> ICE_TOME = ITEMS.register("ice_tome", () -> new TomeItem(2));

    public static final RegistryObject<Item> STORM_TOME = ITEMS.register("storm_tome", () -> new TomeItem(3));

    public static final RegistryObject<Item> DARK_TOME = ITEMS.register("dark_tome", () -> new TomeItem(4));
    public static final RegistryObject<Item> SAND_TOME = ITEMS.register("sand_tome", () -> new TomeItem(5));
    public static final RegistryObject<Item> WATER_TOME = ITEMS.register("water_tome", () -> new TomeItem(6));
    public static final RegistryObject<Item> NATURE_TOME = ITEMS.register("nature_tome", () -> new TomeItem(7));
    public static final RegistryObject<Item> RESET_TOME = ITEMS.register("reset_tome", ResetTomeItem::new);

    public static final RegistryObject<Item> FIRE_FOCUS = ITEMS.register("fire_focus", () -> new FocusItem(1));
    public static final RegistryObject<Item> ICE_FOCUS = ITEMS.register("ice_focus", () -> new FocusItem(2));
    public static final RegistryObject<Item> STORM_FOCUS = ITEMS.register("storm_focus", () -> new FocusItem(3));
    public static final RegistryObject<Item> DARK_FOCUS = ITEMS.register("dark_focus", () -> new FocusItem(4));
    public static final RegistryObject<Item> SAND_FOCUS = ITEMS.register("sand_focus", () -> new FocusItem(5));
    public static final RegistryObject<Item> WATER_FOCUS = ITEMS.register("water_focus", () -> new FocusItem(6));
    public static final RegistryObject<Item> NATURE_FOCUS = ITEMS.register("nature_focus", () -> new FocusItem(7));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.elementalarcana"))
                    .icon(() -> new ItemStack(FIRE_TOME.get()))
                    .displayItems((params, out) -> {
                        out.accept(FIRE_TOME.get());
                        out.accept(ICE_TOME.get());
                        out.accept(STORM_TOME.get());
                        out.accept(DARK_TOME.get());
                        out.accept(SAND_TOME.get());
                        out.accept(WATER_TOME.get());
                        out.accept(NATURE_TOME.get());
                        out.accept(FIRE_FOCUS.get());
                        out.accept(ICE_FOCUS.get());
                        out.accept(STORM_FOCUS.get());
                        out.accept(DARK_FOCUS.get());
                        out.accept(SAND_FOCUS.get());
                        out.accept(WATER_FOCUS.get());
                        out.accept(NATURE_FOCUS.get());
                        out.accept(RESET_TOME.get());
                    })
                    .build());

    public static Item focus(int el) {
        return switch (el) {
            case 1 -> FIRE_FOCUS.get();
            case 2 -> ICE_FOCUS.get();
            case 3 -> STORM_FOCUS.get();
            case 4 -> DARK_FOCUS.get();
            case 5 -> SAND_FOCUS.get();
            case 6 -> WATER_FOCUS.get();
            default -> NATURE_FOCUS.get();
        };
    }

    private ModItems() {}
}
