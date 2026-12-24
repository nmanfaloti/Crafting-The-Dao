package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.LevelReader;

/**
 * Lets the plants of the zone live and grow with less light. The distance of the owner does not matter: crops would
 * fall when they leave.
 *
 * @param levels of light they do not need any more
 */
public record LightPlantsEffect(int levels) implements RuneEffect {
    /** The most light plants of the game ask for. */
    private static final int ENOUGH_LIGHT = 9;

    public static final MapCodec<LightPlantsEffect> CODEC = ExtraCodecs.POSITIVE_INT.fieldOf("levels")
            .xmap(LightPlantsEffect::new, LightPlantsEffect::levels);

    @Override
    public MapCodec<LightPlantsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("light_plants", Math.round(levels * strength));
    }

    /** The light a plant feels, given the real one. */
    public static int feltLight(LevelReader level, BlockPos pos, int light) {
        if (light >= ENOUGH_LIGHT || !(level instanceof ServerLevel server)) {
            return light;
        }
        return light + FormationManager.at(server, pos.getCenter()).stream().mapToInt(LightPlantsEffect::levelsOf)
                .max().orElse(0);
    }

    private static int levelsOf(ActiveFormation formation) {
        return (int) Math.round(formation.runes().effects(LightPlantsEffect.class)
                .mapToDouble(applied -> applied.effect().levels() * applied.strength()).sum());
    }
}
