package net.ctd.ctdmod.formation.effect;

import javax.annotation.Nullable;

import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.world.phys.Vec3;

/** How calm a player has become in a {@link SereneHeartEffect}. Forgotten when they leave it. */
public final class Serenity {
    /** Share added to the Qi gain. */
    private float bonus;
    /** Ticks of calm since the bonus grew, or since the last move. */
    private int calmTicks;
    /** A move that goes on only counts once. */
    private boolean isDisturbed;
    @Nullable
    private Vec3 place;

    public float bonus() {
        return bonus;
    }

    /**
     * Called at each tick in the zone.
     *
     * @return whether the bonus grew
     */
    boolean tick(ActiveFormation formation, SereneHeartEffect effect, Vec3 position, boolean isMeditating) {
        boolean isStill = place != null && place.x == position.x && place.z == position.z;
        place = position;
        if (!isStill || !isMeditating) {
            disturb(SereneHeartEffect.keptShare(formation));
            return false;
        }
        calmTicks++;
        if (calmTicks >= CultivationSettings.MEDITATION_INTERVAL_TICKS) {
            isDisturbed = false;
        }
        if (calmTicks < effect.ticksPerStep(formation)) {
            return false;
        }
        calmTicks = 0;
        float before = bonus;
        bonus = Math.min(effect.maxBonusOf(formation), bonus + effect.bonusPerMinute());
        return bonus > before;
    }

    private void disturb(float keptShare) {
        calmTicks = 0;
        if (!isDisturbed) {
            isDisturbed = true;
            bonus *= keptShare;
        }
    }
}
