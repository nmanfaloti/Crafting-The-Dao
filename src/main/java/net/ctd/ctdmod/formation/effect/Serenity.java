package net.ctd.ctdmod.formation.effect;

import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** How calm a player has become in a {@link SereneHeartEffect}. Forgotten when they leave it. */
public final class Serenity {
    /** Share added to the Qi gain. */
    private float bonus;
    /** Ticks of calm since the bonus grew, or since the last move. */
    private int calmTicks;
    /** Ticks of meditation without a move or an attack. */
    private int stillTicks;
    /** A move that goes on only counts once. */
    private boolean isDisturbed;
    @Nullable
    private Vec3 place;

    public float bonus() {
        return bonus;
    }

    /** The players of a zone who have been meditating for some time without a move or an attack. */
    public static Stream<ServerPlayer> calmFor(ActiveFormation formation, ServerLevel level, int seconds) {
        return level.players().stream().filter(player -> formation.shape().contains(player.position())
                && player.getExistingData(CTDAttachments.SERENITY)
                        .filter(serenity -> serenity.stillTicks >= CTDMobEffects.ticks(seconds)).isPresent());
    }

    /** The player attacked someone. */
    void onAttack() {
        stillTicks = 0;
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
        stillTicks++;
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
        stillTicks = 0;
        calmTicks = 0;
        if (!isDisturbed) {
            isDisturbed = true;
            bonus *= keptShare;
        }
    }
}
