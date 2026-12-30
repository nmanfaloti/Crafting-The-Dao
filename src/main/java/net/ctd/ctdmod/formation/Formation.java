package net.ctd.ctdmod.formation;

import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.rune.RuneSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * A kind of formation, loaded from datapack JSON in {@code data/<namespace>/ctdmod/formation/<name>.json}:
 *
 * <pre>{@code
 * {
 *   "effect": { "type": "ctdmod:qi_gathering", ... },   // see FormationEffect
 *   "max_radius": { "novice": 5, "intermediate": 9, "advanced": 16, "grandmaster": 24 },
 *   "height": { "novice": 4, "intermediate": 10, "advanced": 15, "grandmaster": 20 },   // optional
 *   "zone": "square",                                   // optional, round without it, see ZoneForm
 *   "zone_margin": 3,                                   // optional, blocks of the zone beyond the corners
 *   "min_level": "intermediate",                        // optional
 *   "energy_use": 2,                                    // optional, compared to the other formations
 *   "crystal_time": { "novice": 1, ... },               // optional, how many times longer a crystal lasts
 *   "one_per_owner": true,                              // optional
 *   "instant": false,                                   // optional, for those of no use in a fight
 *   "look": { "circle": "ctdmod:qi_gathering" },        // optional, see FormationLook
 *   "runes": { ... }                                    // optional, see RuneSupport
 * }
 * }</pre>
 * A plan item names the formation; its translation key is {@code formation.<namespace>.<name>}.
 *
 * @param maxRadius for each level of the owner, the largest distance from the core to the flags
 * @param height    for each level of the owner, how many blocks over the core the zone goes up to
 * @param zone      what the zone looks like, which should be like its circle
 * @param zoneMargin how many blocks the zone goes beyond the corners, for walls to fit around them
 * @param minLevel  the lowest level that can run it
 * @param energyUse how fast it uses its energy, 1 being the normal speed. With 0, it needs no fuel at all
 * @param crystalTime for each level of the owner, how many times longer a crystal lasts
 * @param onePerOwner whether a player can only run one at a time
 * @param instant   whether a skill can draw it for a moment, see {@link net.ctd.ctdmod.formation.brief.BriefFormations}
 * @param runes     what the runes added to it do
 */
public record Formation(FormationEffect effect, Map<FormationLevel, Integer> maxRadius,
        Map<FormationLevel, Integer> height, ZoneForm zone, int zoneMargin, FormationLevel minLevel,
        float energyUse, Map<FormationLevel, Float> crystalTime, boolean onePerOwner, boolean instant, FormationLook look,
        RuneSupport runes) {
    /** Keeps the search for the flags short, whatever a datapack asks for. */
    private static final int RADIUS_LIMIT = 48;
    private static final int HEIGHT_LIMIT = 64;
    private static final int MARGIN_LIMIT = 16;
    private static final int USUAL_MARGIN = 3;
    /** The height of the formations that do not choose theirs. */
    private static final Map<FormationLevel, Integer> USUAL_HEIGHT = Map.of(
            FormationLevel.NOVICE, FormationShape.LOWEST_HEIGHT,
            FormationLevel.INTERMEDIATE, 10,
            FormationLevel.ADVANCED, 15,
            FormationLevel.GRANDMASTER, 20);
    private static final Map<FormationLevel, Float> USUAL_CRYSTAL_TIME = Map.of(
            FormationLevel.NOVICE, 1f,
            FormationLevel.INTERMEDIATE, 1.5f,
            FormationLevel.ADVANCED, 2f,
            FormationLevel.GRANDMASTER, 4f);

    public static final Codec<Formation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            FormationEffect.CODEC.fieldOf("effect").forGetter(Formation::effect),
            FormationLevel.perLevelCodec(Codec.intRange(1, RADIUS_LIMIT)).fieldOf("max_radius")
                    .forGetter(Formation::maxRadius),
            FormationLevel.perLevelCodec(Codec.intRange(0, HEIGHT_LIMIT)).optionalFieldOf("height", USUAL_HEIGHT)
                    .forGetter(Formation::height),
            ZoneForm.CODEC.optionalFieldOf("zone", ZoneForm.ROUND).forGetter(Formation::zone),
            Codec.intRange(0, MARGIN_LIMIT).optionalFieldOf("zone_margin", USUAL_MARGIN)
                    .forGetter(Formation::zoneMargin),
            FormationLevel.CODEC.optionalFieldOf("min_level", FormationLevel.NOVICE).forGetter(Formation::minLevel),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("energy_use", 1f).forGetter(Formation::energyUse),
            FormationLevel.perLevelCodec(ExtraCodecs.POSITIVE_FLOAT)
                    .optionalFieldOf("crystal_time", USUAL_CRYSTAL_TIME).forGetter(Formation::crystalTime),
            Codec.BOOL.optionalFieldOf("one_per_owner", false).forGetter(Formation::onePerOwner),
            Codec.BOOL.optionalFieldOf("instant", true).forGetter(Formation::instant),
            FormationLook.CODEC.optionalFieldOf("look", FormationLook.DEFAULT).forGetter(Formation::look),
            RuneSupport.CODEC.optionalFieldOf("runes", RuneSupport.NONE).forGetter(Formation::runes)
    ).apply(instance, Formation::new));

    public int maxRadius(FormationLevel level) {
        return maxRadius.get(level);
    }

    public int height(FormationLevel level) {
        return height.get(level);
    }

    /** The largest zone around a core at a level. */
    public FormationShape largestZone(BlockPos core, FormationLevel level) {
        return new FormationShape(core, maxRadius(level), height(level), zone, zoneMargin);
    }

    public float crystalTime(FormationLevel level) {
        return crystalTime.get(level);
    }

    public boolean usesEnergy() {
        return energyUse > 0;
    }

    public static Component displayName(ResourceKey<Formation> key) {
        ResourceLocation id = key.location();
        return Component.translatable("formation." + id.getNamespace() + "." + id.getPath());
    }
}
