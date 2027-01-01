package net.ctd.ctdmod.core;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameSeedItem;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StyleManualItem;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.core.definition.CTDFurniture;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.ctd.ctdmod.core.definition.CTDGuardians;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDInsects;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDLands;
import net.ctd.ctdmod.core.definition.CTDMurim;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.CTDRemedies;
import net.ctd.ctdmod.core.definition.CTDSeasons;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.insect.InsectKind;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.formation.FormationManuscriptItem;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.ctd.ctdmod.sect.outfit.SectOutfits;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillManualItem;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The creative tabs, in order, and all that each of them shows, in order too. A new item is a word in one of them; a test tells which ones were forgotten. */
public final class CreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CTDMod.MODID);

    /** Some of what a tab shows. */
    @FunctionalInterface
    private interface Section {
        Stream<ItemStack> of(HolderLookup.Provider registries);
    }

    public static final ResourceKey<CreativeModeTab> CULTIVATION = tab("cultivation", null, CTDItems.CULTIVATION_BOOK::stack,
            items(CTDItems.CULTIVATION_BOOK, CTDItems.SPIRIT_CRYSTAL, CTDBlocks.SPIRIT_STONES, CTDBlocks.SPIRIT_VEIN, CTDItems.FLYING_SWORD, CTDItems.SOUL_BANNER),
            CreativeTabs::styles, CreativeTabs::skills);

    public static final ResourceKey<CreativeModeTab> ALCHEMY = tab("alchemy", CULTIVATION, CTDBlocks.ALCHEMY_CAULDRON::stack,
            items(CTDBlocks.ALCHEMY_CAULDRON, CTDBlocks.BRONZE_CAULDRON, CTDBlocks.BRONZE_CAULDRON_LEG, CTDBlocks.BRONZE_CAULDRON_LID,
                    CTDBlocks.JADE_CAULDRON, CTDBlocks.JADE_CAULDRON_LEG, CTDBlocks.JADE_CAULDRON_WALL, CTDBlocks.JADE_CAULDRON_LID,
                    CTDBlocks.DRAGON_CAULDRON, CTDBlocks.DRAGON_CAULDRON_BASE, CTDBlocks.DRAGON_CAULDRON_WALL, CTDBlocks.DRAGON_CAULDRON_LID,
                    CTDBlocks.FLAME_HEARTH),
            CreativeTabs::flames, items(CTDItems.JADE_VIAL, CTDItems.PILL_CASKET), registries -> CTDItems.pills().stream().flatMap(CreativeTabs::forms), items(CTDItems.RECIPE_SCROLL));

    public static final ResourceKey<CreativeModeTab> GARDEN = tab("garden", ALCHEMY, CTDHerbs.GINSENG.item()::stack,
            items(CTDItems.HERBALIST_MANUAL, CTDHerbs.JADE_SHEARS, CTDHerbs.SANDALWOOD_BOX, CTDBlocks.DRYING_RACK, CTDBlocks.MORTAR, CTDBlocks.HERB_STALL, CTDBlocks.SPIRIT_SOIL, CTDBlocks.SPIRIT_HIVE),
            items(CTDGarden.SPIRIT_HONEY),
            items(CTDHerbs.all().stream().map(CTDHerbs.Herb::seeds).toList()), items(CTDOrchard.TEA_SEEDS, CTDOrchard.PEACH_PIT, CTDLands.MAPLE_SAPLING),
            items(CTDHerbs.all().stream().map(CTDHerbs.Herb::item).toList()),
            items(CTDOrchard.TEA_LEAVES, CTDOrchard.SPIRIT_PEACH, CTDOrchard.IMMORTAL_PEACH, CTDHerbs.JADE_WHEAT_EAR, CTDHerbs.TOXIC_SLUDGE,
                    CTDRemedies.DRIED_HERB, CTDRemedies.INFUSION, CTDRemedies.POULTICE,
                    CTDOrchard.JADE_BAMBOO, CTDLands.GIANT_BAMBOO, CTDLands.BAMBOO_CANOPY, CTDOrchard.PEACH_LEAVES, CTDLands.PLUM_BLOSSOMS,
                    CTDLands.RED_MAPLE_LEAVES, CTDLands.GOLDEN_MAPLE_LEAVES, CTDLands.CLOUD_PINE_NEEDLES, CTDLands.HOT_SPRING_STONE));

    public static final ResourceKey<CreativeModeTab> COOKING = tab("cooking", GARDEN, CTDBlocks.COOKING_POT::stack,
            items(CTDBlocks.COOKING_POT, CTDBlocks.FEAST, CTDCuisine.FAN, CTDCuisine.LADLE),
            registries -> Arrays.stream(GuardianKind.values()).map(CTDCuisine::meat).flatMap(CreativeTabs::forms), items(CTDHerbs.JADE_BREAD),
            registries -> Arrays.stream(Dish.values()).map(CTDCuisine::dish).flatMap(CreativeTabs::forms));

    public static final ResourceKey<CreativeModeTab> FORMATIONS = tab("formations", COOKING, CTDBlocks.FORMATION_CORE::stack,
            items(CTDItems.FORMATION_TREATISE, CTDBlocks.FORMATION_CORE, CTDBlocks.FORMATION_FLAG, CTDItems.RUNE_BRUSH, CTDItems.VOID_STONE, CTDItems.DISCERNING_LORGNETTE),
            registries -> registries.lookupOrThrow(CTDRegistries.FORMATION).listElementIds().map(FormationPlanItem::planOf),
            registries -> registries.lookupOrThrow(CTDRegistries.FORMATION).listElementIds().map(FormationManuscriptItem::of));

    public static final ResourceKey<CreativeModeTab> FORGE = tab("forge", FORMATIONS, Forge.SPIRIT_ANVIL::toStack, items(Forge.ALL));

    public static final ResourceKey<CreativeModeTab> WEAPONS = tab("weapons", FORGE, ForgeWeapons.PRIMORDIAL_SWORD::toStack,
            items(ForgeWeapons.ALL), SectOutfits::weapons);

    public static final ResourceKey<CreativeModeTab> ARMOR = tab("armor", WEAPONS, SectOutfits::icon, SectOutfits::outfits);

    public static final ResourceKey<CreativeModeTab> EGGS = tab("eggs", ARMOR, CTDItems.WANDERING_CULTIVATOR_EGG::stack,
            items(CTDItems.WANDERING_CULTIVATOR_EGG), SectOutfits::eggs,
            eggs(() -> Arrays.stream(GuardianKind.values()).map(CTDGuardians::type)), eggs(() -> Arrays.stream(InsectKind.values()).map(CTDInsects::type)),
            eggs(() -> Stream.of(CTDGarden.SPIRIT_BEE.get())),
            items(CTDBlocks.TRAINING_DUMMY, CTDBlocks.INSECT_JAR, CTDInsects.VENOM, CTDSeasons.STAR_SHARD,
                    CTDDivineBeasts.AZURE_ESSENCE, CTDDivineBeasts.VERMILION_ESSENCE, CTDDivineBeasts.WHITE_ESSENCE, CTDDivineBeasts.BLACK_ESSENCE, CTDDivineBeasts.SEASONS_SEAL));

    public static final ResourceKey<CreativeModeTab> DECOR = tab("decor", EGGS, CTDMurim.RED_PAPER_LANTERN::stack,
            items(CTDMurim.all()), items(CTDFurniture.all()), registries -> CTDBlocks.decor().flatMap(CreativeTabs::forms));

    private CreativeTabs() {
    }

    /** @param before the tab on its left, if it is not the first */
    private static ResourceKey<CreativeModeTab> tab(String id, ResourceKey<CreativeModeTab> before, Supplier<ItemStack> icon, Section... sections) {
        TABS.register(id, () -> {
            CreativeModeTab.Builder tab = CreativeModeTab.builder().title(Component.translatable("creative_tab." + CTDMod.MODID + "." + id)).icon(icon)
                    .displayItems((parameters, output) -> Arrays.stream(sections).flatMap(section -> section.of(parameters.holders())).forEach(output::accept));
            return (before == null ? tab : tab.withTabsBefore(before)).build();
        });
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, id));
    }

    // SECTIONS

    private static Section items(ItemLike... items) {
        return items(List.of(items));
    }

    private static Section items(List<? extends ItemLike> items) {
        return registries -> items.stream().flatMap(CreativeTabs::forms);
    }

    private static Stream<ItemStack> forms(ItemLike item) {
        return item.asItem() instanceof CTDBaseItem many ? many.shown() : Stream.of(new ItemStack(item));
    }

    private static Section eggs(Supplier<Stream<EntityType<? extends Mob>>> beasts) {
        return registries -> beasts.get().map(SpawnEggItem::byId).map(ItemStack::new);
    }

    /** What anyone may learn first, then sect by sect; the lowest realms first. */
    private static <T> Stream<Holder.Reference<T>> taught(HolderLookup.Provider registries, ResourceKey<Registry<T>> registry, Function<T, Optional<ResourceLocation>> sect, Function<T, Integer> realm) {
        return registries.lookupOrThrow(registry).listElements().sorted(Comparator
                .<Holder.Reference<T>, String>comparing(one -> sect.apply(one.value()).map(ResourceLocation::toString).orElse(""))
                .thenComparing(one -> realm.apply(one.value())).thenComparing(one -> one.key().location()));
    }

    private static Stream<ItemStack> styles(HolderLookup.Provider registries) {
        return taught(registries, CTDRegistries.COMBAT_STYLE, CombatStyle::sect, CombatStyle::realm).map(style -> style.key().location().getPath())
                .filter(CombatStyles::isLearnt).map(StyleManualItem::of);
    }

    private static Stream<ItemStack> skills(HolderLookup.Provider registries) {
        return taught(registries, CTDRegistries.SKILL, Skill::sect, Skill::realm).map(skill -> SkillManualItem.of(skill.key().location()));
    }

    private static Stream<ItemStack> flames(HolderLookup.Provider registries) {
        return registries.lookupOrThrow(CTDRegistries.ALCHEMY_FLAME).listElements().filter(flame -> grade(flame) > 0)
                .sorted(Comparator.<Holder.Reference<AlchemyFlame>>comparingInt(CreativeTabs::grade).thenComparing(flame -> flame.key().location()))
                .map(flame -> FlameSeedItem.of(flame.key().location()));
    }

    /** Level of the grade of the flame; 0 for those that are not found as seeds. */
    private static int grade(Holder<AlchemyFlame> flame) {
        return flame.value().carried().flatMap(AlchemyFlame.Carried::grade).map(ItemGrade::level).orElse(0);
    }

    /** To call once the items are known. */
    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
