package net.ctd.ctdmod.combat.foe.path;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * The way a cultivator follows, from {@code data/<namespace>/ctdmod/cultivator_path/}: it tells whom they fight, when they are met and how they look.
 * Their outfits are {@code textures/entity/combat/cultivator/<path>_<skill>.png}.
 *
 * @param color     of their name
 * @param attacks   chance to be born someone who attacks players on sight; the others only strike back
 * @param enemies   the paths whose followers they attack on sight
 * @param day       how often they are met by day, next to the other paths, and {@code night} by night
 * @param better    how many levels they are above what the player would meet
 * @param companion chance that one who is not a disciple walks with a disciple of the same path
 * @param weapons   how often they fight with each kind of weapon; when it tells nothing, all are the same to them
 * @param mist      color of the mist around them
 * @param hat       texture of the wide hat they wear
 * @param armour    what those of each skill may wear instead of the clothes of their path
 */
public record CultivatorPath(TextColor color, float attacks, List<ResourceLocation> enemies, int day, int night, int better, float companion, Map<String, Integer> weapons,
        Optional<TextColor> mist, Optional<ResourceLocation> hat, Map<DuelSkill, PathArmour> armour) {
    private static final Codec<Float> CHANCE = Codec.floatRange(0, 1);

    public static final Codec<CultivatorPath> CODEC = RecordCodecBuilder.create(in -> in.group(
            TextColor.CODEC.fieldOf("color").forGetter(CultivatorPath::color),
            CHANCE.fieldOf("attacks").forGetter(CultivatorPath::attacks),
            ResourceLocation.CODEC.listOf().optionalFieldOf("enemies", List.of()).forGetter(CultivatorPath::enemies),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("day").forGetter(CultivatorPath::day),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("night").forGetter(CultivatorPath::night),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("better", 0).forGetter(CultivatorPath::better),
            CHANCE.optionalFieldOf("companion", 0f).forGetter(CultivatorPath::companion),
            Codec.unboundedMap(Codec.STRING, ExtraCodecs.POSITIVE_INT).optionalFieldOf("weapons", Map.of()).forGetter(CultivatorPath::weapons),
            TextColor.CODEC.optionalFieldOf("mist").forGetter(CultivatorPath::mist),
            ResourceLocation.CODEC.optionalFieldOf("hat").forGetter(CultivatorPath::hat),
            Codec.unboundedMap(DuelSkill.CODEC, PathArmour.CODEC).optionalFieldOf("armour", Map.of()).forGetter(CultivatorPath::armour)).apply(in, CultivatorPath::new));

    /** The path of those from before there were any. */
    public static final ResourceKey<CultivatorPath> UNORTHODOX = ResourceKey.create(CTDRegistries.CULTIVATOR_PATH, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "unorthodox"));

    /** Always in the same order. */
    public static List<Holder.Reference<CultivatorPath>> all(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.CULTIVATOR_PATH).holders().sorted(Comparator.comparing(path -> path.key().location())).toList();
    }

    public static Component title(ResourceLocation path) {
        return Component.translatable(path.toLanguageKey("cultivator_path"));
    }

    /** How often they fight with this kind of weapon, next to the others. */
    public int likes(String weapon) {
        return weapons.isEmpty() ? 1 : weapons.getOrDefault(weapon, 0);
    }

    public int often(boolean isDay) {
        return isDay ? day : night;
    }
}
