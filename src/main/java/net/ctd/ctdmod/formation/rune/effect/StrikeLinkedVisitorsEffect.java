package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationBolt;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * A {@link FormationBolt} falls on the enemies that enter a formation linked to a Great Protection.
 *
 * @param damage  of the bolt
 * @param seconds before the same formation strikes the same enemy again
 */
public record StrikeLinkedVisitorsEffect(float damage, int seconds) implements RuneEffect {
    public static final MapCodec<StrikeLinkedVisitorsEffect> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(StrikeLinkedVisitorsEffect::damage),
                    ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(StrikeLinkedVisitorsEffect::seconds)
            ).apply(instance, StrikeLinkedVisitorsEffect::new));

    @Override
    public MapCodec<StrikeLinkedVisitorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("strike_linked_visitors", RuneEffect.number(damage * strength), seconds);
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        ProtectorEffect.helpedBy(formation).forEach(linked -> {
            for (LivingEntity enemy : FormationFriends.enemiesIn(linked)) {
                if (Cooldowns.startOnEntry(linked, enemy, "linked_strike", CTDMobEffects.ticks(seconds))) {
                    FormationBolt.strike(linked, enemy, damage * strength);
                }
            }
        });
    }
}
