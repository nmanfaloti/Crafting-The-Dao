package net.ctd.ctdmod.skill.effect;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.mixin.CreeperAccessor;
import net.ctd.ctdmod.skill.Seal;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.SpellcasterIllager;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** A creature of the game whose Qi is sealed: it casts, shoots and blows up nothing, and only has its hands left. */
final class SealedMob {
    /** Before all that it usually does. */
    private static final int FIRST = -1;
    private static final double RUN = 1.1;

    private final Mob mob;
    /** What it does without moving nor looking: its spells. */
    private final List<WrappedGoal> spells;
    @Nullable
    private final Goal melee;

    SealedMob(Mob mob) {
        this.mob = mob;
        List<WrappedGoal> goals = List.copyOf(mob.goalSelector.getAvailableGoals());
        spells = mob instanceof SpellcasterIllager ? goals.stream().filter(goal -> goal.getFlags().isEmpty()).toList() : List.of();
        spells.forEach(goal -> mob.goalSelector.removeGoal(goal.getGoal()));
        melee = mob instanceof PathfinderMob walker && mob.getAttribute(Attributes.ATTACK_DAMAGE) != null ? new MeleeAttackGoal(walker, RUN, true) : null;
        if (melee != null) {
            mob.goalSelector.addGoal(FIRST, melee);
        }
        mob.stopUsingItem();
    }

    void tick() {
        if (mob instanceof Creeper creeper) {
            // even lit by hand, it waits
            creeper.setSwellDir(-1);
            ((CreeperAccessor) creeper).ctdmod$setSwell(0);
        }
    }

    void free() {
        if (melee != null) {
            mob.goalSelector.removeGoal(melee);
        }
        spells.forEach(goal -> mob.goalSelector.addGoal(goal.getPriority(), goal.getGoal()));
    }

    private static boolean is(@Nullable Entity entity) {
        return entity instanceof Mob && !(entity instanceof CombatFoe) && Seal.isSealed(entity);
    }

    /** Those that do not think with goals still try. */
    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Attempts {
        private Attempts() {
        }

        @SubscribeEvent
        static void onJoin(EntityJoinLevelEvent event) {
            if (event.getLevel().isClientSide || event.loadedFromDisk()) {
                return;
            }
            Entity owner = switch (event.getEntity()) {
                case Projectile projectile -> projectile.getOwner();
                case EvokerFangs fangs -> fangs.getOwner();
                case Vex vex -> vex.getOwner();
                default -> null;
            };
            if (is(owner)) {
                event.setCanceled(true);
            }
        }

        /** A ray or a cry. */
        @SubscribeEvent
        static void onDamage(LivingIncomingDamageEvent event) {
            DamageSource source = event.getSource();
            if ((source.is(DamageTypes.SONIC_BOOM) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.MAGIC))
                    && source.getDirectEntity() == source.getEntity() && is(source.getEntity())) {
                event.setCanceled(true);
            }
        }
    }
}
