package net.ctd.ctdmod.formation.rune.effect;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.rune.ActiveRunes.Applied;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;

/**
 * Friends who meditate together in a Serene Heart gain more Qi.
 *
 * @param share   added to the gain for each other friend
 * @param friends how many count at most
 */
public record CalmTogetherEffect(float share, int friends) implements RuneEffect {
    public static final MapCodec<CalmTogetherEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(CalmTogetherEffect::share),
            ExtraCodecs.POSITIVE_INT.fieldOf("friends").forGetter(CalmTogetherEffect::friends)
    ).apply(instance, CalmTogetherEffect::new));

    @Override
    public MapCodec<CalmTogetherEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("calm_together", RuneEffect.number(share * strength * 100), friends);
    }

    /** What the runes of a formation add to the bonus of a player who meditates. */
    public static float bonusOf(ActiveFormation formation, Player player) {
        List<Applied<CalmTogetherEffect>> effects = formation.runes().effects(CalmTogetherEffect.class).toList();
        if (effects.isEmpty() || !FormationFriends.isFriend(formation, player)) {
            return 0;
        }
        long others = player.level().players().stream().filter(other -> other != player
                && MeditationServerHandler.estEnMeditation(other) && formation.shape().contains(other.position())
                && FormationFriends.isFriend(formation, other)).count();
        return (float) effects.stream().mapToDouble(applied -> applied.effect().share() * applied.strength()
                * Math.min(others, applied.effect().friends())).sum();
    }
}
