package com.elementalarcana.registry;

import com.elementalarcana.ElementalArcana;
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
                        out.accept(RESET_TOME.get());
                    })
                    .build());

    private ModItems() {}
}
