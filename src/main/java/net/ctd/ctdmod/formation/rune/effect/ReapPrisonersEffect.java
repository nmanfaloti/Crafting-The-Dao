package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationHealing;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

/** A prisoner who dies gives some health to the owner of the formation, if they are in the zone. */
public record ReapPrisonersEffect(float health) implements RuneEffect {
    public static final MapCodec<ReapPrisonersEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("health")
            .xmap(ReapPrisonersEffect::new, ReapPrisonersEffect::health);

    @Override
    public MapCodec<ReapPrisonersEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("reap_prisoners", RuneEffect.number(health * strength));
    }

    /** Called when a prisoner dies. */
    public void onDeath(ActiveFormation formation, float strength) {
        formation.onlineOwner().filter(owner -> owner.level() == formation.level()
                        && formation.shape().contains(owner.position()))
                .ifPresent(owner -> FormationHealing.heal(owner, health * strength * formation.efficiency()));
    }
}
