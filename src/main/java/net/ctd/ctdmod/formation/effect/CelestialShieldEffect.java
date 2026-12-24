package net.ctd.ctdmod.formation.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * Absorbs the lightning that hits the players of the zone.
 *
 * @param powers   what the shield does at each level
 * @param xpPerHit XP of the owner for each hit of a tribulation
 * @param energyPerProjectile energy used by each projectile repelled, in ticks of normal use
 */
public record CelestialShieldEffect(Map<FormationLevel, Power> powers, int xpPerHit, int energyPerProjectile)
        implements FormationEffect {
    /**
     * @param absorption  share of the damage absorbed
     * @param breakChance chance to break after each hit
     * @param qiPerDamage for each point of tribulation damage absorbed, the share of their full Qi the player gets
     */
    public record Power(float absorption, float breakChance, float qiPerDamage) {
        private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

        static final Codec<Power> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                SHARE.fieldOf("absorption").forGetter(Power::absorption),
                SHARE.optionalFieldOf("break_chance", 0f).forGetter(Power::breakChance),
                SHARE.optionalFieldOf("qi_per_damage", 0f).forGetter(Power::qiPerDamage)
        ).apply(instance, Power::new));
    }

    public static final MapCodec<CelestialShieldEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            FormationLevel.perLevelCodec(Power.CODEC).fieldOf("powers").forGetter(CelestialShieldEffect::powers),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("xp_per_hit").forGetter(CelestialShieldEffect::xpPerHit),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("energy_per_projectile", 0)
                    .forGetter(CelestialShieldEffect::energyPerProjectile)
    ).apply(instance, CelestialShieldEffect::new));

    @Override
    public MapCodec<CelestialShieldEffect> codec() {
        return CODEC;
    }

    @Override
    public List<Component> describe(FormationLevel level) {
        Power power = powers.get(level);
        List<Component> lines = new ArrayList<>();
        lines.add(FormationEffect.line("celestial_shield", FormationEffect.percent(power.absorption())));
        if (power.breakChance() > 0) {
            lines.add(FormationEffect.line("celestial_shield.break", FormationEffect.percent(power.breakChance())));
        }
        if (power.qiPerDamage() > 0) {
            lines.add(FormationEffect.line("celestial_shield.qi", FormationEffect.percent(power.qiPerDamage())));
        }
        if (energyPerProjectile > 0) {
            lines.add(FormationEffect.line("celestial_shield.projectile",
                    FormationEffect.seconds(energyPerProjectile)));
        }
        return lines;
    }

    public Power powerOf(ActiveFormation formation) {
        return powers.get(formation.powerLevel());
    }

    /** Share of the damage the formation absorbs now. */
    public float absorptionOf(ActiveFormation formation) {
        float absorption = formation.runes().change(RuneValues.ABSORPTION, powerOf(formation).absorption(), 1);
        return formation.formation().runes().limit(RuneValues.ABSORPTION,
                formation.protectedValue(RuneValues.LINKED_ABSORPTION, absorption)) * formation.efficiency();
    }

    /** Chance to break after a hit. */
    float breakChanceOf(ActiveFormation formation) {
        return powerOf(formation).breakChance() * factorOf(formation, RuneValues.BREAK_CHANCE);
    }

    /** Energy a projectile uses, in ticks of normal use. */
    int projectileCostOf(ActiveFormation formation) {
        return Math.round(energyPerProjectile * factorOf(formation, RuneValues.PROJECTILE_COST));
    }

    /** What the damage of explosions is multiplied by in the zone. */
    float explosionFactorOf(ActiveFormation formation) {
        return factorOf(formation, RuneValues.EXPLOSION_DAMAGE);
    }

    private static float factorOf(ActiveFormation formation, ResourceLocation value) {
        return formation.runes().change(value, 1, formation.efficiency());
    }
}
