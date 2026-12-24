package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.Lingering;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;

/** The friends who leave the zone keep what the formation does for them for some time, see {@link Lingering}. */
public record KeepHelpEffect(float seconds) implements RuneEffect {
    /** Between two looks at who is in the zone. */
    private static final int TICKS_PER_LOOK = 20;

    public static final MapCodec<KeepHelpEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(KeepHelpEffect::new, KeepHelpEffect::seconds);

    @Override
    public MapCodec<KeepHelpEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("keep_help", RuneEffect.number(seconds * strength));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        int ticks = TICKS_PER_LOOK + CTDMobEffects.ticks(seconds * strength * formation.efficiency());
        for (ServerPlayer player : level.players()) {
            if (formation.shape().contains(player.position()) && FormationFriends.isFriend(formation, player)) {
                Lingering.keep(formation, player, ticks);
            }
        }
    }
}
