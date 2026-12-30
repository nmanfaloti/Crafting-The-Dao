package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.alchemy.pill.JadeVialItem;
import net.ctd.ctdmod.alchemy.manual.RecipeScrollItem;
import net.ctd.ctdmod.alchemy.pill.PillCasketItem;
import net.ctd.ctdmod.alchemy.pill.PillItem;
import net.ctd.ctdmod.items.AuraSource;
import net.ctd.ctdmod.api.CTDCreativeTabIds;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.google.common.base.Preconditions;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.MainCreativeTab;
import net.ctd.ctdmod.items.LorgnetteItem;
import net.ctd.ctdmod.items.formation.FormationManuscriptItem;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.ctd.ctdmod.combat.style.StyleManualItem;
import net.ctd.ctdmod.items.cultivation.FlyingArtifactItem;
import net.ctd.ctdmod.items.cultivation.LivreCultivationItem;
import net.ctd.ctdmod.items.formation.FormationTreatiseItem;
import net.ctd.ctdmod.items.formation.RuneBrushItem;
import net.ctd.ctdmod.items.formation.VoidStoneItem;
import net.ctd.ctdmod.items.misc.Elbaboss;

import net.ctd.ctdmod.items.ore.SpiritCrystal;
import net.ctd.ctdmod.items.weapons.Katana;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredRegister;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.function.Function;

/**
 * Central registry for all custom items in the mod.
 * <p>
 * Items are registered via {@link #DR} and stored as {@link ItemDefinition}s. Use
 * {@link #item(String, ResourceLocation, Function)} or its overload to register new items.
 */
public class CTDItems {
    public static final DeferredRegister.Items DR = DeferredRegister.createItems(CTDMod.MODID);

    private static final List<ItemDefinition<?>> ITEMS = new ArrayList<>();

    // -------------------------------------------------------------------------
    // ITEMS
    // -------------------------------------------------------------------------

    public static final ItemDefinition<Item> ELBABOSS = item(
            "elbaboss",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "elbaboss"),
            properties -> new Elbaboss(properties)
    );

    public static final ItemDefinition<Item> KATANA = item(
            "katana",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "katana"),
            properties -> new Katana(properties),
            CTDCreativeTabIds.ALCHEMY
    );

    public static final ItemDefinition<LorgnetteItem> DISCERNING_LORGNETTE = item(
            "Discerning Lorgnette",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "discerning_lorgnette"),
            properties -> new LorgnetteItem(properties.stacksTo(1))
    );

    public static final ItemDefinition<SpiritCrystal> SPIRIT_CRYSTAL = item(
            "Spirit Crystal",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit_crystal"),
            SpiritCrystal::new
    );

    /** Not in a tab by itself: {@code FormationTabContents} adds one plan per formation. */
    public static final ItemDefinition<FormationPlanItem> FORMATION_PLAN = item(
            "formation_plan",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_plan"),
            FormationPlanItem::new,
            null
    );

    /** Not in a tab by itself: {@code FormationTabContents} adds one manuscript per formation. */
    public static final ItemDefinition<FormationManuscriptItem> FORMATION_MANUSCRIPT = item(
            "formation_manuscript",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_manuscript"),
            FormationManuscriptItem::new,
            null
    );

    public static final ItemDefinition<RuneBrushItem> RUNE_BRUSH = item(
            "rune_brush",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "rune_brush"),
            properties -> new RuneBrushItem(properties.durability(64))
    );

    public static final ItemDefinition<VoidStoneItem> VOID_STONE = item(
            "void_stone",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "void_stone"),
            VoidStoneItem::new
    );

    /** To fly on, in every grade. */
    public static final ItemDefinition<FlyingArtifactItem> FLYING_SWORD = item(
            "Flying Sword",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flying_sword"),
            FlyingArtifactItem::new
    );

    public static final ItemDefinition<FormationTreatiseItem> FORMATION_TREATISE = item(
            "formation_treatise",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "formation_treatise"),
            properties -> new FormationTreatiseItem(properties.stacksTo(1))
    );

    public static final ItemDefinition<LivreCultivationItem> CULTIVATION_BOOK = item(
            "cultivation_book",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cultivation_book"),
            properties -> new LivreCultivationItem(properties.stacksTo(1))
    );

    public static final ItemDefinition<net.ctd.ctdmod.items.cultivation.ManuelHerboristeItem> HERBALIST_MANUAL = item(
            "herbalist_manual",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "herbalist_manual"),
            properties -> new net.ctd.ctdmod.items.cultivation.ManuelHerboristeItem(properties.stacksTo(1))
    );

    public static final ItemDefinition<net.neoforged.neoforge.common.DeferredSpawnEggItem> WANDERING_CULTIVATOR_EGG = item(
            "wandering_cultivator_spawn_egg",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "wandering_cultivator_spawn_egg"),
            properties -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(CTDEntities.WANDERING_CULTIVATOR, 0x2F5D62, 0xE8D9A8, properties)
    );

    /** Manual of a style of fight. */
    public static final ItemDefinition<StyleManualItem> STYLE_MANUAL = item(
            "style_manual",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "style_manual"),
            StyleManualItem::new
    );

    /** Manual of a skill. */
    public static final ItemDefinition<net.ctd.ctdmod.skill.SkillManualItem> SKILL_MANUAL = item(
            "skill_manual",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "skill_manual"),
            net.ctd.ctdmod.skill.SkillManualItem::new
    );

    /** Keeps the souls that a skill lets go. */
    public static final ItemDefinition<net.ctd.ctdmod.skill.SoulBannerItem> SOUL_BANNER = item(
            "soul_banner",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "soul_banner"),
            net.ctd.ctdmod.skill.SoulBannerItem::new
    );

    // -------------------------------------------------------------------------
    // PILLS (what they do: data/ctdmod/ctdmod/pill/)
    // -------------------------------------------------------------------------

    public static final ItemDefinition<PillItem> HEALING_PILL = pill("Healing Pill", "healing_pill");
    public static final ItemDefinition<PillItem> QI_RECOVERY_PILL = pill("Qi Recovery Pill", "qi_recovery_pill");
    public static final ItemDefinition<PillItem> SHADOW_PILL = pill("Shadow Pill", "shadow_pill");
    public static final ItemDefinition<PillItem> ACCUMULATION_PILL = pill("Accumulation Pill", "accumulation_pill");
    public static final ItemDefinition<PillItem> PURIFYING_PILL = pill("Purifying Pill", "purifying_pill");
    public static final ItemDefinition<PillItem> HUNDRED_VENOMS_PILL = pill("Hundred Venoms Pill", "hundred_venoms_pill");
    public static final ItemDefinition<PillItem> CELESTIAL_PROTECTION_PILL_1 = pill("Celestial Protection Pill (1)", "celestial_protection_pill_1");
    public static final ItemDefinition<PillItem> BREAKTHROUGH_PILL_1 = pill("Breakthrough Pill (1)", "breakthrough_pill_1");
    public static final ItemDefinition<PillItem> CELESTIAL_PROTECTION_PILL_2 = pill("Celestial Protection Pill (2)", "celestial_protection_pill_2");
    public static final ItemDefinition<PillItem> BREAKTHROUGH_PILL_2 = pill("Breakthrough Pill (2)", "breakthrough_pill_2");
    public static final ItemDefinition<PillItem> CELESTIAL_PROTECTION_PILL_3 = pill("Celestial Protection Pill (3)", "celestial_protection_pill_3");
    public static final ItemDefinition<PillItem> BREAKTHROUGH_PILL_3 = pill("Breakthrough Pill (3)", "breakthrough_pill_3");
    public static final ItemDefinition<PillItem> CELESTIAL_PROTECTION_PILL_4 = pill("Celestial Protection Pill (4)", "celestial_protection_pill_4");
    public static final ItemDefinition<PillItem> BREAKTHROUGH_PILL_4 = pill("Breakthrough Pill (4)", "breakthrough_pill_4");

    public static final ItemDefinition<JadeVialItem> JADE_VIAL = item(
            "Jade Vial",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "jade_vial"),
            JadeVialItem::new,
            CTDCreativeTabIds.ALCHEMY
    );

    /** A flame waiting to be tamed. */
    public static final ItemDefinition<net.ctd.ctdmod.alchemy.flame.FlameSeedItem> FLAME_SEED = item(
            "Flame Seed",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "flame_seed"),
            net.ctd.ctdmod.alchemy.flame.FlameSeedItem::new,
            CTDCreativeTabIds.ALCHEMY);

    /** Manual of an alchemy recipe. */
    public static final ItemDefinition<RecipeScrollItem> RECIPE_SCROLL = item(
            "Alchemy Recipe Scroll",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "recipe_scroll"),
            RecipeScrollItem::new,
            CTDCreativeTabIds.ALCHEMY
    );

    /** Casket that a precious pill is kept in. */
    public static final ItemDefinition<PillCasketItem> PILL_CASKET = item(
            "Pill Casket",
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "pill_casket"),
            PillCasketItem::new,
            CTDCreativeTabIds.ALCHEMY
    );

    private static ItemDefinition<PillItem> pill(String name, String id) {
        return item(name, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, id), PillItem::new, CTDCreativeTabIds.ALCHEMY);
    }

    /** Every pill item, for colours and tests. */
    public static List<ItemDefinition<PillItem>> pills() {
        return ITEMS.stream()
                .filter(definition -> definition.get() instanceof PillItem)
                .map(definition -> {
                    @SuppressWarnings("unchecked")
                    ItemDefinition<PillItem> pill = (ItemDefinition<PillItem>) definition;
                    return pill;
                })
                .toList();
    }

    /** Items drawn from an item look (sculpted mesh and aura) instead of a Minecraft model. */
    public static List<Item> sculpted() {
        return ITEMS.stream().<Item>map(ItemDefinition::get).filter(item -> item instanceof AuraSource).toList();
    }

    // -------------------------------------------------------------------------
    // Registration API
    // -------------------------------------------------------------------------

    /**
     * Returns an unmodifiable list of all registered item definitions.
     *
     * @return the list of {@link ItemDefinition}s
     */
    public static List<ItemDefinition<?>> getItems(){
        return Collections.unmodifiableList(ITEMS);
    }

    /**
     * Registers a new item and adds it to the main creative tab.
     *
     * @param name    The readable English name (for internal and localization use).
     * @param id      The {@link ResourceLocation} identifying the item (must use this mod's namespace).
     * @param factory A factory that creates the item from {@link Item.Properties}.
     * @return A {@link ItemDefinition} containing the registered item.
     * @throws IllegalArgumentException If {@code id} does not belong to this mod's namespace.
     */
    static <T extends Item> ItemDefinition<T> item(String name, ResourceLocation id, Function<Item.Properties, T> factory){
        return item(name, id, factory, CTDCreativeTabIds.MAIN);
    }

    /**
     * Registers a new item and optionally assigns it to a creative tab.
     *
     * @param name    The readable English name (for internal and localization use).
     * @param id      The {@link ResourceLocation} identifying the item (must use this mod's namespace).
     * @param factory A factory that creates the item from {@link Item.Properties}.
     * @param group   The creative tab for this item, or {@code null} for none. Use {@link CTDCreativeTabIds#MAIN} or {@link CTDCreativeTabIds#ALCHEMY}.
     * @return A {@link ItemDefinition} containing the registered item.
     * @throws IllegalArgumentException If {@code id} does not belong to this mod's namespace.
     */
    static <T extends Item> ItemDefinition<T> item(String name, ResourceLocation id,
                                                   Function<Item.Properties, T> factory,
                                                   @Nullable ResourceKey<CreativeModeTab> group){

        Preconditions.checkArgument(id.getNamespace().equals(CTDMod.MODID), "Namespace mismatch!");

        var deferredItem = DR.registerItem(id.getPath(), factory);

        var definition = new ItemDefinition<>(name, deferredItem);

        if (Objects.equals(group, CTDCreativeTabIds.MAIN)) {
            MainCreativeTab.add(definition);
        } else if (group != null) {
            MainCreativeTab.addExternal(group, definition);
        }

        ITEMS.add(definition);
        return definition;
    }
}
