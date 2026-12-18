package com.elementalarcana;

import net.minecraftforge.common.ForgeConfigSpec;

/** Настройки мода: файл config/elementalarcana-common.toml */
public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue DAMAGE_MULTIPLIER = BUILDER
            .comment("Множитель урона ВСЕХ способностей. 1.0 = исходный урон, 0.7 = на 30% слабее (по умолчанию).")
            .defineInRange("damageMultiplier", 0.7, 0.05, 5.0);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
