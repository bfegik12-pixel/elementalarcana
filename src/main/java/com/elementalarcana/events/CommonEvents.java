package com.elementalarcana.events;

import com.elementalarcana.ElementalArcana;
import com.elementalarcana.command.ArcanaCommand;
import com.elementalarcana.data.MagicData;
import com.elementalarcana.effect.Fx;
import com.elementalarcana.item.FocusItem;
import com.elementalarcana.registry.ModParticles;
import com.elementalarcana.effect.Stun;
import com.elementalarcana.effect.Tasks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ElementalArcana.MODID)
public final class CommonEvents {
    private CommonEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            Tasks.tickAll();
            Stun.tick();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent e) {
        Tasks.clear();
        Stun.clear();
        MagicData.clearAll();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        ArcanaCommand.register(e.getDispatcher());
    }

    /** Эссенция за убийство: чем грознее моб — тем больше. */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer sp)) return;
        LivingEntity victim = e.getEntity();
        if (victim == sp) return;
        double hp = victim.getMaxHealth();
        double atk = victim.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? victim.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0;
        double armor = victim.getArmorValue();
        int pts = (int) Math.round(hp * 0.4 + atk * 1.5 + armor * 0.5);
        if (victim instanceof WitherBoss) pts += 250;
        if (victim instanceof EnderDragon) pts += 400;
        if (victim instanceof Warden) pts += 200;
        if (victim instanceof ElderGuardian) pts += 60;
        pts = Math.max(1, pts);
        MagicData.addPoints(sp, pts);
        MagicData.sync(sp, pts);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        MagicData.copy(e.getOriginal(), e.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) MagicData.sync(sp, 0);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            MagicData.clearCooldowns(sp);
            FocusItem.maintain(sp, MagicData.getElement(sp));
            MagicData.sync(sp, 0);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) MagicData.sync(sp, 0);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        MagicData.clearCooldowns(e.getEntity());
    }

    /** Владеющий Огнём не горит, владеющий Льдом не мёрзнет. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (e.getSource().getEntity() instanceof LivingEntity att && Stun.isStunned(att)) {
            e.setCanceled(true);
            return;
        }
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        int el = MagicData.getElement(sp);
        if (el == 1 && e.getSource().is(DamageTypeTags.IS_FIRE)) {
            e.setCanceled(true);
            sp.clearFire();
        } else if (el == 2 && e.getSource().is(DamageTypes.FREEZE)) {
            e.setCanceled(true);
        } else if (el == 3 && e.getSource().is(DamageTypes.LIGHTNING_BOLT)) {
            e.setCanceled(true);
        } else if (el == 4 && e.getSource().is(DamageTypes.WITHER)) {
            e.setCanceled(true);
        } else if (el == 5 && (e.getSource().is(DamageTypes.CACTUS) || e.getSource().is(DamageTypes.IN_WALL))) {
            e.setCanceled(true);
        } else if (el == 6 && e.getSource().is(DamageTypes.DROWN)) {
            e.setCanceled(true);
        } else if (el == 7 && (e.getSource().is(DamageTypes.SWEET_BERRY_BUSH) || e.getSource().is(DamageTypes.CACTUS))) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent e) {
        if (e.getEntity().getItem().getItem() instanceof FocusItem) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (e.getEntity() instanceof ServerPlayer) e.getDrops().removeIf(ie -> ie.getItem().getItem() instanceof FocusItem);
    }

    /** Аура стихии вокруг игрока. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        int el = MagicData.getElement(p);
        long gt = p.level().getGameTime();
        if (gt % 40 == 7) FocusItem.maintain(p, el);
        if (el == 0 || p.isSpectator()) return;
        if (gt % 2 == 0 && FocusItem.isHolding(p, el)) Fx.focusAura(p, el);
        if (el == 1 && p.isOnFire() && gt % 10 == 0) p.clearFire();
        if (el == 4 && gt % 40 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 460, 0, false, false, false));
            p.removeEffect(MobEffects.WITHER);
        }
        if (el == 5 && gt % 20 == 0 && p.level().getBlockState(p.blockPosition().below()).is(BlockTags.SAND)) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, false, false, false));
        }
        if (el == 6 && gt % 20 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, false, false, false));
            if (p.isInWater()) p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0, false, false, false));
        }
        if (el == 7 && gt % 20 == 0) {
            p.removeEffect(MobEffects.POISON);
            if (gt % 60 == 0 && p.getHealth() < p.getMaxHealth() && p.level().getBlockState(p.blockPosition().below()).is(BlockTags.DIRT)) p.heal(1f);
        }
        if (gt % 3 != 0) return;
        ServerLevel l = p.serverLevel();
        Vec3 pos = p.position();
        for (int k = 0; k < 3; k++) {
            double ang = gt * 0.12 + k * 2.094;
            double y = 0.2 + (Math.sin(gt * 0.1 + k * 2.0) * 0.5 + 0.5) * 1.5;
            Vec3 v = pos.add(Math.cos(ang) * 0.85, y, Math.sin(ang) * 0.85);
            Fx.dot(l, el == 1 ? ModParticles.FIRE_EMBER.get() : el == 2 ? ParticleTypes.SNOWFLAKE : el == 3 ? ParticleTypes.ELECTRIC_SPARK : el == 4 ? ParticleTypes.PORTAL : el == 5 ? Fx.SAND_FALL : el == 6 ? ParticleTypes.SPLASH : ParticleTypes.HAPPY_VILLAGER, v);
        }
        if (gt % 12 == 0) {
            Fx.part(l, el == 1 ? ModParticles.FIRE_TONGUE.get() : el == 5 ? Fx.GOLD_DUST : el == 6 ? Fx.WATER_DUST : el == 7 ? Fx.LEAF_DUST : ParticleTypes.END_ROD, pos.add(0, el == 3 ? 1.0 : 0.1, 0), 2, 0.4, 0.05, 0.4, 0.01);
        }
    }
}
