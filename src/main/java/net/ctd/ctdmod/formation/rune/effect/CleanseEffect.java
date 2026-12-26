package net.ctd.ctdmod.formation.rune.effect;

import java.util.Comparator;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Takes a harmful effect away from each friendly player of the zone. Overlapping zones do not add up.
 *
 * @param seconds between two times
 */
public record CleanseEffect(int seconds) implements RuneEffect {
    public static final MapCodec<CleanseEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(CleanseEffect::seconds)
    ).apply(instance, CleanseEffect::new));

    @Override
    public MapCodec<CleanseEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("cleanse", seconds);
    }

    /** All formations do it at the same moments, so that only one of them helps a player. */
    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (!RuneEffect.isMoment(level, seconds)) {
            return;
        }
        for (ServerPlayer friend : FormationFriends.friendsIn(formation)) {
            worstOf(friend).filter(effect -> FormationManager.isStrongestAt(formation, friend.position(),
                    one -> one.runes().total(CleanseEffect.class,
                            cleanse -> 1.0 / cleanse.seconds()))).ifPresent(effect -> {
                        friend.removeEffect(effect.getEffect());
                        CombinationLight.show(formation, friend, 6);
                    });
        }
    }

    /** The harmful effect that lasts the longest, among those that something can cure. */
    private static Optional<MobEffectInstance> worstOf(ServerPlayer friend) {
        return friend.getActiveEffects().stream()
                .filter(effect -> effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                        && !effect.getCures().isEmpty())
                .max(Comparator.comparingInt(
                        effect -> effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration()));
    }
}
