package net.ctd.ctdmod.client.sect;

import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** How ready to fight someone is, from 0 to 1, for what opens on their outfit: it takes a little time, and more to calm down. */
final class OutfitReadiness {
    /** Ticks to be ready, and to calm down. */
    private static final float OPENS = 14;
    private static final float CLOSES = 30;
    private static final Map<LivingEntity, OutfitReadiness> ALL = new WeakHashMap<>();

    private float ready;
    private float seen;

    private OutfitReadiness(float now) {
        seen = now;
    }

    /** The age of someone in ticks, with the part of the one under way. */
    static float age(LivingEntity one) {
        return one.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    static float of(LivingEntity one) {
        float now = age(one);
        OutfitReadiness state = ALL.computeIfAbsent(one, any -> new OutfitReadiness(now));
        float passed = Math.max(0, now - state.seen);
        state.seen = now;
        boolean fights = CombatAnimator.isAlert(one) || one instanceof Mob mob && mob.isAggressive();
        state.ready = Mth.clamp(state.ready + (fights ? passed / OPENS : -passed / CLOSES), 0, 1);
        return state.ready;
    }
}
