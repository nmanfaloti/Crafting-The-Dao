package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationPush;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** Pushes away the enemies that enter the zone. */
public record RepelVisitorsEffect(float blocks, int seconds) implements RuneEffect {
    public static final MapCodec<RepelVisitorsEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(RepelVisitorsEffect::blocks),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(RepelVisitorsEffect::seconds)
    ).apply(instance, RepelVisitorsEffect::new));

    @Override
    public MapCodec<RepelVisitorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("repel_visitors", RuneEffect.number(blocks * strength), seconds);
    }

    /** The same enemy is left alone for some time after that. */
    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        for (LivingEntity enemy : FormationFriends.enemiesIn(formation)) {
            if (Cooldowns.startOnEntry(formation, enemy, "repelled", CTDMobEffects.ticks(seconds))) {
                FormationPush.away(enemy, formation.shape().core().getCenter(),
                        blocks * strength * formation.efficiency());
            }
        }
    }
}
