package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;

/** A {@link FormationBolt} falls on an enemy of the zone from time to time. */
public record StrikeEnemyEffect(float damage, int seconds) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<StrikeEnemyEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(StrikeEnemyEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(StrikeEnemyEffect::seconds)
    ).apply(instance, StrikeEnemyEffect::new));

    @Override
    public MapCodec<StrikeEnemyEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("strike_enemy", RuneEffect.number(damage * strength), seconds);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (level.getGameTime() / TICKS_PER_SECOND % seconds == 0) {
            Util.getRandomSafe(FormationFriends.enemiesIn(formation), level.getRandom())
                    .ifPresent(enemy -> FormationBolt.strike(formation, enemy, damage * strength));
        }
    }
}
