package net.ctd.ctdmod.formation;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.rune.RuneSupport;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * A kind of formation, loaded from datapack JSON in {@code data/<namespace>/ctdmod/formation/<name>.json}:
 *
 * <pre>{@code
 * {
 *   "effect": { "type": "ctdmod:qi_gathering", ... },   // see FormationEffect
 *   "max_radius": { "novice": 3, "intermediate": 5, "advanced": 8, "grandmaster": 12 },
 *   "min_level": "intermediate",                        // optional
 *   "energy_use": 2,                                    // optional, compared to the other formations
 *   "one_per_owner": true,                              // optional
 *   "look": { "circle": "ctdmod:qi_gathering" },        // optional, see FormationLook
 *   "runes": { ... }                                    // optional, see RuneSupport
 * }
 * }</pre>
 * A plan item names the formation; its translation key is {@code formation.<namespace>.<name>}.
 *
 * @param maxRadius for each level of the owner, the largest distance from the core to the flags
 * @param minLevel  the lowest level that can run it
 * @param energyUse how fast it uses its energy, 1 being the normal speed. With 0, it needs no fuel at all
 * @param onePerOwner whether a player can only run one at a time
 * @param runes     what the runes added to it do
 */
public record Formation(FormationEffect effect, Map<FormationLevel, Integer> maxRadius, FormationLevel minLevel,
        float energyUse, boolean onePerOwner, FormationLook look, RuneSupport runes) {
    /** Keeps the search for the flags short, whatever a datapack asks for. */
    private static final int RADIUS_LIMIT = 32;

    public static final Codec<Formation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FormationEffect.CODEC.fieldOf("effect").forGetter(Formation::effect),
            FormationLevel.perLevelCodec(Codec.intRange(1, RADIUS_LIMIT)).fieldOf("max_radius")
                    .forGetter(Formation::maxRadius),
            FormationLevel.CODEC.optionalFieldOf("min_level", FormationLevel.NOVICE).forGetter(Formation::minLevel),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("energy_use", 1f).forGetter(Formation::energyUse),
            Codec.BOOL.optionalFieldOf("one_per_owner", false).forGetter(Formation::onePerOwner),
            FormationLook.CODEC.optionalFieldOf("look", FormationLook.DEFAULT).forGetter(Formation::look),
            RuneSupport.CODEC.optionalFieldOf("runes", RuneSupport.NONE).forGetter(Formation::runes)
    ).apply(instance, Formation::new));

    public int maxRadius(FormationLevel level) {
        return maxRadius.get(level);
    }

    public boolean usesEnergy() {
        return energyUse > 0;
    }

    public static Component displayName(ResourceKey<Formation> key) {
        ResourceLocation id = key.location();
        return Component.translatable("formation." + id.getNamespace() + "." + id.getPath());
    }
}
