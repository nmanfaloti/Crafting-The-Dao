package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.Tags;

/**
 * Makes the enemies of the zone heavy, see {@link GravityField}.
 *
 * @param powers what it does at each level
 */
public record GravityFieldEffect(Map<FormationLevel, Power> powers) implements FormationEffect {
    /** What is left of the effect on bosses, which also keep flying. */
    private static final float WEAKNESS_ON_BOSSES = 0.5f;

    /**
     * @param slowness     share of their speed the enemies lose
     * @param jumpWeakness share of the strength of their jumps they lose. The height goes down about twice as fast
     * @param grounds      whether they cannot fly
     */
    public record Power(float slowness, float jumpWeakness, boolean grounds) {
        private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                SHARE.fieldOf("slowness").forGetter(Power::slowness),
                SHARE.fieldOf("jump_weakness").forGetter(Power::jumpWeakness),
                Codec.BOOL.optionalFieldOf("grounds", false).forGetter(Power::grounds)
        ).apply(instance, Power::new));
    }

    public static final MapCodec<GravityFieldEffect> CODEC = FormationLevel.perLevelCodec(Power.CODEC)
            .fieldOf("powers").xmap(GravityFieldEffect::new, GravityFieldEffect::powers);

    @Override
    public MapCodec<GravityFieldEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        List<Component> lines = new ArrayList<>();
        lines.add(FormationEffect.line("gravity_field", FormationEffect.percent(power.slowness())));
        lines.add(power.jumpWeakness() < 1
                ? FormationEffect.line("gravity_field.jump", FormationEffect.percent(power.jumpWeakness()))
                : FormationEffect.line("gravity_field.no_jump"));
        if (power.grounds()) {
            lines.add(FormationEffect.line("gravity_field.no_flight"));
        }
        lines.add(FormationEffect.line("gravity_field.boss", FormationEffect.percent(WEAKNESS_ON_BOSSES)));
        return lines;
    }

    Power powerOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel());
    }

    public static boolean isBoss(LivingEntity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES);
    }

    /** What an effect that holds an enemy is multiplied by. */
    public static float weaknessOf(LivingEntity entity) {
        return isBoss(entity) ? WEAKNESS_ON_BOSSES : 1;
    }

    @Override
    public FormationTicker start(ActiveFormation formation) {
        return new GravityField(formation, this);
    }
}
