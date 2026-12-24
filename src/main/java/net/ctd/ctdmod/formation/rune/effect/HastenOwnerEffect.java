package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** The owner walks faster in the zone. */
public record HastenOwnerEffect(float share) implements RuneEffect {
    /** A little more than the time between two ticks of a rune. */
    private static final int DURATION = 25;

    public static final MapCodec<HastenOwnerEffect> CODEC = Codec.floatRange(0, 1).fieldOf("share")
            .xmap(HastenOwnerEffect::new, HastenOwnerEffect::share);

    @Override
    public MapCodec<HastenOwnerEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hasten_owner", RuneEffect.number(share * strength * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        formation.onlineOwner().filter(owner -> owner.level() == level
                        && formation.shape().contains(owner.position()))
                .ifPresent(owner -> CTDMobEffects.give(owner, CTDMobEffects.HASTENED,
                        share * strength * formation.efficiency(), DURATION));
    }
}
