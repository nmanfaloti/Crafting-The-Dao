package net.ctd.ctdmod.core.definition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.api.CTDCreativeTabIds;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.herb.AgedHerbIngredient;
import net.ctd.ctdmod.herb.Constitution;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbNeed;
import net.ctd.ctdmod.herb.HerbSeedItem;
import net.ctd.ctdmod.herb.JadeBreadItem;
import net.ctd.ctdmod.herb.JadeShearsItem;
import net.ctd.ctdmod.herb.JadeWheat;
import net.ctd.ctdmod.herb.PoisonHerbBlock;
import net.ctd.ctdmod.herb.SandalwoodBoxItem;
import net.ctd.ctdmod.herb.WildHerbFeature;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The spirit herbs and what goes with them. */
public final class CTDHerbs {
    private static final DeferredRegister<IngredientType<?>> INGREDIENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, CTDMod.MODID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, CTDMod.MODID);

    public static final DeferredHolder<IngredientType<?>, IngredientType<AgedHerbIngredient>> AGED_HERB =
            INGREDIENTS.register("aged_herb", () -> new IngredientType<>(AgedHerbIngredient.CODEC, AgedHerbIngredient.STREAM_CODEC));
    public static final DeferredHolder<Feature<?>, WildHerbFeature> WILD_HERB = FEATURES.register("wild_herb", WildHerbFeature::new);

    /**
     * @param plant in the ground; its item is the seeds
     * @param wild  whether it grows by itself in the world: the others come from a {@link net.ctd.ctdmod.garden.Crossing}
     */
    public record Herb(DeferredBlock<HerbBlock> plant, ItemDefinition<HerbSeedItem> seeds, ItemDefinition<HerbItem> item, boolean wild) {
    }

    private static final List<Herb> HERBS = new ArrayList<>();
    private static final int PICKED = 16;

    public static final Herb GINSENG = common("Ginseng", "ginseng", HerbNeed.LIGHT, ForgeElement.EARTH, SoundType.CROP);
    public static final Herb MILLENNIAL_GINGER = common("Millennial Ginger", "millennial_ginger", HerbNeed.LIGHT, ForgeElement.FIRE, SoundType.CROP);
    public static final Herb SPIRIT_DEW_GRASS = common("Spirit Dew Grass", "spirit_dew_grass", HerbNeed.WATER, ForgeElement.WATER, SoundType.WET_GRASS);
    public static final Herb SHADOW_MUSHROOM = common("Shadow Mushroom", "shadow_mushroom", HerbNeed.DARK, ForgeElement.WOOD, SoundType.FUNGUS);

    public static final Herb HEARTBREAK_GRASS = poison("Heartbreak Grass", "heartbreak_grass", HerbNeed.LIGHT, ForgeElement.FIRE, SoundType.CAVE_VINES);
    public static final Herb BLACK_ACONITE = poison("Black Aconite", "black_aconite", HerbNeed.DARK, ForgeElement.WATER, SoundType.CROP);
    public static final Herb MOON_DATURA = poison("Moon Datura", "moon_datura", HerbNeed.MOON, ForgeElement.METAL, SoundType.AZALEA_LEAVES);

    public static final Herb THUNDER_ESSENCE_FRUIT = rare("Thunder Essence Fruit", "thunder_essence_fruit", HerbNeed.SKY, ForgeElement.WOOD, SoundType.AZALEA_LEAVES, Constitution.LIGHTNING);
    public static final Herb PRIMORDIAL_BLOOD_GINGER = rare("Primordial Blood Ginger", "primordial_blood_ginger", HerbNeed.NONE, ForgeElement.FIRE, SoundType.NETHER_WART, Constitution.INDESTRUCTIBLE);
    public static final Herb ICE_SOUL_FLOWER = rare("Ice Soul Flower", "ice_soul_flower", HerbNeed.NONE, ForgeElement.WATER, SoundType.AMETHYST_CLUSTER, Constitution.PURE_HEART);

    public static final Herb DAWN_GINSENG = crossed("Dawn Ginseng", "dawn_ginseng", HerbNeed.LIGHT, ForgeElement.FIRE, SoundType.CROP);
    public static final Herb MOON_DEW_LILY = crossed("Moon Dew Lily", "moon_dew_lily", HerbNeed.WATER, ForgeElement.METAL, SoundType.WET_GRASS);
    public static final Herb BLOOD_LINGZHI = crossed("Blood Lingzhi", "blood_lingzhi", HerbNeed.DARK, ForgeElement.WOOD, SoundType.FUNGUS);

    public static final ItemDefinition<JadeShearsItem> JADE_SHEARS = CTDItems.item("Jade Shears", id("jade_shears"),
            properties -> new JadeShearsItem(properties.durability(250)), CTDCreativeTabIds.ALCHEMY);
    public static final ItemDefinition<SandalwoodBoxItem> SANDALWOOD_BOX = CTDItems.item("Sandalwood Box", id("sandalwood_box"),
            SandalwoodBoxItem::new, CTDCreativeTabIds.ALCHEMY);
    /** What a failed refining leaves. */
    public static final ItemDefinition<CTDBaseItem> TOXIC_SLUDGE = CTDItems.item("Toxic Sludge", id("toxic_sludge"),
            CTDBaseItem::new, CTDCreativeTabIds.ALCHEMY);

    public static final DeferredBlock<JadeWheat> JADE_WHEAT = CTDBlocks.DR.registerBlock("jade_wheat", JadeWheat::new,
            plant(SoundType.CROP).mapColor(MapColor.EMERALD).lightLevel(state -> 4));
    public static final ItemDefinition<CTDBaseItem> JADE_WHEAT_EAR = CTDItems.item("Jade Wheat", id("jade_wheat"),
            CTDBaseItem::new, CTDCreativeTabIds.ALCHEMY);
    public static final ItemDefinition<JadeBreadItem> JADE_BREAD = CTDItems.item("Jade Bread", id("jade_bread"),
            properties -> new JadeBreadItem(properties.food(new FoodProperties.Builder().nutrition(8).saturationModifier(1).build())),
            CTDCreativeTabIds.ALCHEMY);

    private CTDHerbs() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path);
    }

    private static BlockBehaviour.Properties plant(SoundType sound) {
        return BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().sound(sound).pushReaction(PushReaction.DESTROY);
    }

    private static Herb common(String name, String path, HerbNeed need, ForgeElement element, SoundType sound) {
        return herb(name, path, need, element, sound, Optional.empty(), HerbBlock::new, true);
    }

    private static Herb rare(String name, String path, HerbNeed need, ForgeElement element, SoundType sound, Constitution constitution) {
        return herb(name, path, need, element, sound, Optional.of(constitution), HerbBlock::new, true);
    }

    private static Herb poison(String name, String path, HerbNeed need, ForgeElement element, SoundType sound) {
        return herb(name, path, need, element, sound, Optional.empty(), PoisonHerbBlock::new, true);
    }

    private static Herb crossed(String name, String path, HerbNeed need, ForgeElement element, SoundType sound) {
        return herb(name, path, need, element, sound, Optional.empty(), HerbBlock::new, false);
    }

    private interface BlockFactory {
        HerbBlock make(BlockBehaviour.Properties properties, HerbNeed need, ForgeElement element, Supplier<HerbItem> herb, boolean common);
    }

    private static Herb herb(String name, String path, HerbNeed need, ForgeElement element, SoundType sound, Optional<Constitution> constitution, BlockFactory block, boolean wild) {
        ItemDefinition<HerbItem> item = CTDItems.item(name, id(path),
                properties -> new HerbItem(properties.stacksTo(PICKED), constitution), CTDCreativeTabIds.ALCHEMY);
        // Its drops depend on its age: see HerbBlock
        DeferredBlock<HerbBlock> plant = CTDBlocks.DR.registerBlock(path,
                properties -> block.make(properties, need, element, item::get, constitution.isEmpty()),
                plant(sound).mapColor(MapColor.PLANT).randomTicks().noLootTable().lightLevel(HerbBlock::light));
        ItemDefinition<HerbSeedItem> seeds = CTDItems.item(name + " Seeds", id(path + "_seeds"),
                properties -> new HerbSeedItem(plant.get(), properties), CTDCreativeTabIds.ALCHEMY);
        Herb herb = new Herb(plant, seeds, item, wild);
        HERBS.add(herb);
        return herb;
    }

    public static List<Herb> all() {
        return Collections.unmodifiableList(HERBS);
    }

    public static List<Herb> wild() {
        return HERBS.stream().filter(Herb::wild).toList();
    }

    /** To call before the blocks and items are registered. */
    public static void register(IEventBus modEventBus) {
        INGREDIENTS.register(modEventBus);
        FEATURES.register(modEventBus);
    }
}
