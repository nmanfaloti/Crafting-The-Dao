package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * A {@link FormationBolt} falls on an enemy who enters the zone.
 *
 * @param seconds before the same enemy can be struck again
 */
public record StrikeVisitorsEffect(float damage, int seconds) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;
    public static final MapCodec<StrikeVisitorsEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(StrikeVisitorsEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(StrikeVisitorsEffect::seconds)
    ).apply(instance, StrikeVisitorsEffect::new));

    @Override
    public MapCodec<StrikeVisitorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("strike_visitors", RuneEffect.number(damage * strength), seconds);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        for (LivingEntity visitor : formation.formation().effect().targetsOf(formation)) {
            // Some formations also watch players they may not hurt
            if (FormationFriends.isEnemy(formation, visitor)
                    && Cooldowns.startOnEntry(formation, visitor, "struck", seconds * TICKS_PER_SECOND)) {
                FormationBolt.strike(formation, visitor, damage * strength);
            }
        }
    }
}
