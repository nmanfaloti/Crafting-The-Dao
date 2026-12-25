package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationSight;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;

/** The friends of a formation see the outline of the enemies of its zone, up to a distance. */
public record HighlightEnemiesEffect(float blocks) implements RuneEffect {
    /** Until the next time, with a margin. */
    private static final int SIGHT_TICKS = 30;

    public static final MapCodec<HighlightEnemiesEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks")
            .xmap(HighlightEnemiesEffect::new, HighlightEnemiesEffect::blocks);

    @Override
    public MapCodec<HighlightEnemiesEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("highlight_enemies", RuneEffect.number(blocks * strength));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        FormationFriends.enemiesIn(formation).forEach(enemy ->
                FormationSight.highlightNear(formation, enemy, SIGHT_TICKS, blocks * strength));
    }
}
