package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;

/**
 * A {@link FormationBolt} falls on an enemy who opens a chest of a Storage.
 *
 * @param seconds before the same enemy can be struck again
 */
public record StrikeThievesEffect(float damage, int seconds) implements RuneEffect {
    public static final MapCodec<StrikeThievesEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(StrikeThievesEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(StrikeThievesEffect::seconds)
    ).apply(instance, StrikeThievesEffect::new));

    @Override
    public MapCodec<StrikeThievesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("strike_thieves", RuneEffect.number(damage * strength), seconds);
    }

    public void onOpened(ActiveFormation formation, ServerPlayer thief, float strength) {
        if (FormationFriends.isEnemy(formation, thief)
                && Cooldowns.start(thief, "thief", CTDMobEffects.ticks(seconds))) {
            FormationBolt.strike(formation, thief, damage * strength);
        }
    }
}
