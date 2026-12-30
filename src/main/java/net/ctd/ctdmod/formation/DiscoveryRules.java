package net.ctd.ctdmod.formation;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;

/**
 * How the formations are discovered, in {@code data/ctdmod/ctdmod/formation_discovery/default.json}. The chests, the
 * merchants and the guide all read it.
 *
 * @param knownAtStart what every player knows
 * @param places       where the manuscripts are found
 * @param merchants    who sells some
 * @param copy         what writing one costs
 */
public record DiscoveryRules(Set<ResourceKey<Formation>> knownAtStart, List<Place> places, List<Merchant> merchants,
        Copy copy) {
    private static final Codec<List<ResourceKey<Formation>>> FORMATIONS =
            ResourceKey.codec(CTDRegistries.FORMATION).listOf();

    private static <T> Codec<Set<T>> setOf(Codec<List<T>> list) {
        return list.xmap(Set::copyOf, List::copyOf);
    }

    /**
     * Some chests, or a boss.
     *
     * @param name       in the guide
     * @param lootTables those of the game that may give a manuscript there
     * @param level      gives any formation of this level...
     * @param formations ...or one of these
     */
    public record Place(Component name, Set<ResourceLocation> lootTables, Optional<FormationLevel> level,
            List<ResourceKey<Formation>> formations, float chance) {
        static final Codec<Place> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ComponentSerialization.CODEC.fieldOf("name").forGetter(Place::name),
                setOf(ResourceLocation.CODEC.listOf()).fieldOf("loot_tables").forGetter(Place::lootTables),
                FormationLevel.CODEC.optionalFieldOf("level").forGetter(Place::level),
                FORMATIONS.optionalFieldOf("formations", List.of()).forGetter(Place::formations),
                Codec.floatRange(0, 1).optionalFieldOf("chance", 1f).forGetter(Place::chance)
        ).apply(instance, Place::new));

        boolean gives(Holder.Reference<Formation> formation) {
            return formations.contains(formation.key())
                    || level.filter(formation.value().minLevel()::equals).isPresent();
        }
    }

    /**
     * Sells one manuscript, always the same.
     *
     * @param profession      of the villager, or empty for the wandering trader
     * @param professionLevel from which the villager may sell it
     * @param xp              what the villager learns by selling it
     */
    public record Merchant(Optional<VillagerProfession> profession, int professionLevel, FormationLevel level,
            int emeralds, int xp) {
        static final Codec<Merchant> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.VILLAGER_PROFESSION.byNameCodec().optionalFieldOf("profession")
                        .forGetter(Merchant::profession),
                Codec.intRange(1, 5).optionalFieldOf("profession_level", 1).forGetter(Merchant::professionLevel),
                FormationLevel.CODEC.fieldOf("level").forGetter(Merchant::level),
                Codec.intRange(1, Item.DEFAULT_MAX_STACK_SIZE).fieldOf("emeralds").forGetter(Merchant::emeralds),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("xp", 0).forGetter(Merchant::xp)
        ).apply(instance, Merchant::new));
    }

    /**
     * @param items    always asked for, with how many of each
     * @param crystal  also asked for, whatever its grade
     * @param crystals how many of these for each level of the formation
     */
    public record Copy(Map<Item, Integer> items, Item crystal, Map<FormationLevel, Integer> crystals) {
        private static final Codec<Item> ITEM = BuiltInRegistries.ITEM.byNameCodec();
        static final Codec<Copy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(ITEM, ExtraCodecs.POSITIVE_INT).fieldOf("items").forGetter(Copy::items),
                ITEM.fieldOf("crystal").forGetter(Copy::crystal),
                FormationLevel.perLevelCodec(ExtraCodecs.NON_NEGATIVE_INT).fieldOf("crystals")
                        .forGetter(Copy::crystals)
        ).apply(instance, Copy::new));
    }

    public static final Codec<DiscoveryRules> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            setOf(FORMATIONS).fieldOf("known_at_start").forGetter(DiscoveryRules::knownAtStart),
            Place.CODEC.listOf().fieldOf("places").forGetter(DiscoveryRules::places),
            Merchant.CODEC.listOf().fieldOf("merchants").forGetter(DiscoveryRules::merchants),
            Copy.CODEC.fieldOf("copy").forGetter(DiscoveryRules::copy)
    ).apply(instance, DiscoveryRules::new));

    private static final ResourceKey<DiscoveryRules> DEFAULT = ResourceKey.create(CTDRegistries.FORMATION_DISCOVERY,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "default"));

    /** Also known on the client. */
    public static DiscoveryRules of(RegistryAccess registries) {
        return registries.registryOrThrow(CTDRegistries.FORMATION_DISCOVERY).getOrThrow(DEFAULT);
    }

    /** What a place may give. */
    public List<ResourceKey<Formation>> givenBy(Place place, RegistryAccess registries) {
        return toDiscover(registries, place::gives);
    }

    /** What a merchant may sell. */
    public List<ResourceKey<Formation>> soldBy(Merchant merchant, RegistryAccess registries) {
        return toDiscover(registries, formation -> formation.value().minLevel() == merchant.level());
    }

    /** Never those that everyone knows. */
    private List<ResourceKey<Formation>> toDiscover(RegistryAccess registries,
            Predicate<Holder.Reference<Formation>> wanted) {
        return registries.registryOrThrow(CTDRegistries.FORMATION).holders()
                .filter(formation -> !knownAtStart.contains(formation.key()) && wanted.test(formation))
                .map(Holder.Reference::key).toList();
    }
}
