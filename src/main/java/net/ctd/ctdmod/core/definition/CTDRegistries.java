package net.ctd.ctdmod.core.definition;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.ctd.ctdmod.combat.foe.world.ArrivalRules;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.cultivation.flight.FlyingArtifact;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.effect.FlyingWeapon;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.alchemy.ExplosionReaction;
import net.ctd.ctdmod.alchemy.flame.FlameAttack;
import net.ctd.ctdmod.alchemy.flame.FlamePassive;
import net.ctd.ctdmod.alchemy.pill.Pill;
import net.ctd.ctdmod.alchemy.pill.PillEffect;
import net.ctd.ctdmod.cultivation.CultivationGains;
import net.ctd.ctdmod.formation.DiscoveryRules;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.breach.BreachRules;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.fusion.FormationFusion;
import net.ctd.ctdmod.formation.fusion.FusionPower;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneCombination;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
import net.ctd.ctdmod.recipe.CompletionEffect;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.sect.outfit.Outfit;
import net.ctd.ctdmod.village.murim.event.EventType;
import net.ctd.ctdmod.village.murim.event.VillageEvent;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.ctd.ctdmod.village.murim.talk.TalkScript;
import net.ctd.ctdmod.village.murim.talk.Treasures;
import net.ctd.ctdmod.village.murim.talk.reply.Reply;
import net.ctd.ctdmod.village.murim.plan.VillageBuilding;
import net.ctd.ctdmod.village.murim.plan.VillageSize;
import net.ctd.ctdmod.village.murim.plan.VillageStyle;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

/**
 * The mod's own registries. Anything listed in one of them can be added by this mod, by an addon
 * or (for datapack registries) by a datapack, without touching the code that uses it.
 * <ul>
 * <li>{@link #MINIGAME_TYPES}: kinds of mini-games (code, synced to clients);</li>
 * <li>{@link #COMPLETION_EFFECTS}: effects played at the end of a craft (code, synced);</li>
 * <li>{@link #ALCHEMY_FLAME}: flames that can heat an alchemy cauldron (datapack JSON in
 * {@code data/<namespace>/ctdmod/alchemy_flame/}, synced);</li>
 * <li>{@link #EXPLOSION_REACTIONS}: what a cauldron suffers when a refining explodes (code, synced);</li>
 * <li>{@link #MULTIBLOCK_PATTERN}: shapes of multiblock structures (datapack JSON in
 * {@code data/<namespace>/ctdmod/multiblock/}, synced);</li>
 * <li>{@link #CAULDRON_TIER}: kinds of alchemy cauldrons (datapack JSON in
 * {@code data/<namespace>/ctdmod/cauldron_tier/}, synced);</li>
 * <li>{@link #PILL_EFFECT_TYPES}: kinds of pill effects (code, synced);</li>
 * <li>{@link #FLAME_ATTACK_TYPES}: kinds of attacks made with flames (code, synced);</li>
 * <li>{@link #FLAME_PASSIVE_TYPES}: kinds of permanent bonuses given by flames (code, synced);</li>
 * <li>{@link #PILL}: what each pill does (datapack JSON in {@code data/<namespace>/ctdmod/pill/},
 * synced for tooltips and colours);</li>
 * <li>{@link #FORMATION_EFFECT_TYPES}: kinds of formation effects (code);</li>
 * <li>{@link #FORMATION}: formations (datapack JSON in {@code data/<namespace>/ctdmod/formation/}, synced);</li>
 * <li>{@link #RUNE_EFFECT_TYPES}: kinds of effects of the runes added to a formation (code);</li>
 * <li>{@link #FORMATION_RUNE}: these runes (datapack JSON in {@code data/<namespace>/ctdmod/formation_rune/},
 * synced);</li>
 * <li>{@link #RUNE_COMBINATION}: runes that have a name together (datapack JSON in
 * {@code data/<namespace>/ctdmod/rune_combination/}, synced);</li>
 * <li>{@link #FUSION_POWER_TYPES}: kinds of powers of merged formations (code);</li>
 * <li>{@link #FORMATION_FUSION}: formations that merge, and what they do then (datapack JSON in
 * {@code data/<namespace>/ctdmod/formation_fusion/}, synced);</li>
 * <li>{@link #FORMATION_BREACH}: the numbers of breaching a formation (datapack JSON in
 * {@code data/<namespace>/ctdmod/formation_breach/}, synced);</li>
 * <li>{@link #CULTIVATION_GAINS}: what a body gains as its cultivation rises (datapack JSON in
 * {@code data/<namespace>/ctdmod/cultivation_gains/}, synced);</li>
 * <li>{@link #FLYING_ARTIFACT}: items that carry whoever stands on them (datapack JSON in
 * {@code data/<namespace>/ctdmod/flying_artifact/}, synced);</li>
 * <li>{@link #FORMATION_DISCOVERY}: how the formations are discovered (datapack JSON in
 * {@code data/<namespace>/ctdmod/formation_discovery/}, synced for the guide);</li>
 * <li>{@link #SKILL_EFFECT_TYPES}: kinds of effects of skills (code);</li>
 * <li>{@link #SKILL}: the skills (datapack JSON in {@code data/<namespace>/ctdmod/skill/}, synced);</li>
 * <li>{@link #FLYING_WEAPON}: how each kind of weapon flies (datapack JSON in {@code data/<namespace>/ctdmod/flying_weapon/},
 * synced);</li>
 * <li>{@link #VILLAGE_STYLE}, {@link #VILLAGE_SIZE}, {@link #VILLAGE_BUILDING}: what the villages of the murim are made of (datapack JSON in
 * {@code data/<namespace>/ctdmod/village_style/}, {@code village_size/} and {@code village_building/}).</li>
 * </ul>
 */
public final class CTDRegistries {
    public static final ResourceKey<Registry<MiniGameType<?>>> MINIGAME_TYPE_KEY = key("minigame_type");
    public static final ResourceKey<Registry<CompletionEffect>> COMPLETION_EFFECT_KEY = key("completion_effect");
    public static final ResourceKey<Registry<AlchemyFlame>> ALCHEMY_FLAME = key("alchemy_flame");
    public static final ResourceKey<Registry<MapCodec<? extends FormationEffect>>> FORMATION_EFFECT_TYPE_KEY =
            key("formation_effect_type");
    public static final ResourceKey<Registry<Formation>> FORMATION = key("formation");
    public static final ResourceKey<Registry<MapCodec<? extends RuneEffect>>> RUNE_EFFECT_TYPE_KEY =
            key("rune_effect_type");
    public static final ResourceKey<Registry<FormationRune>> FORMATION_RUNE = key("formation_rune");
    public static final ResourceKey<Registry<RuneCombination>> RUNE_COMBINATION = key("rune_combination");
    public static final ResourceKey<Registry<MapCodec<? extends FusionPower>>> FUSION_POWER_TYPE_KEY =
            key("fusion_power_type");
    public static final ResourceKey<Registry<FormationFusion>> FORMATION_FUSION = key("formation_fusion");
    public static final ResourceKey<Registry<BreachRules>> FORMATION_BREACH = key("formation_breach");
    public static final ResourceKey<Registry<DiscoveryRules>> FORMATION_DISCOVERY = key("formation_discovery");
    public static final ResourceKey<Registry<CultivationGains>> CULTIVATION_GAINS = key("cultivation_gains");
    public static final ResourceKey<Registry<FlyingArtifact>> FLYING_ARTIFACT = key("flying_artifact");
    public static final ResourceKey<Registry<ExplosionReaction>> EXPLOSION_REACTION_KEY = key("explosion_reaction");
    public static final ResourceKey<Registry<MultiblockPattern>> MULTIBLOCK_PATTERN = key("multiblock");
    public static final ResourceKey<Registry<CauldronTier>> CAULDRON_TIER = key("cauldron_tier");
    public static final ResourceKey<Registry<MapCodec<? extends PillEffect>>> PILL_EFFECT_TYPE_KEY = key("pill_effect_type");
    public static final ResourceKey<Registry<Pill>> PILL = key("pill");
    /** How each kind of weapon fights. */
    public static final ResourceKey<Registry<CombatStyle>> COMBAT_STYLE = key("combat_style");
    /** What the mastery of the styles asks for: one entry, {@code default}. */
    public static final ResourceKey<Registry<MasteryRules>> COMBAT_MASTERY = key("combat_mastery");
    /** The ways the cultivators of the world follow. */
    public static final ResourceKey<Registry<CultivatorPath>> CULTIVATOR_PATH = key("cultivator_path");
    /** How they are met: one entry, {@code default}. */
    public static final ResourceKey<Registry<ArrivalRules>> CULTIVATOR_ARRIVALS = key("cultivator_arrivals");
    /** The sects, with who is met there. */
    public static final ResourceKey<Registry<Sect>> SECT = key("sect");
    /** What their members wear. */
    public static final ResourceKey<Registry<Outfit>> OUTFIT = key("outfit");
    /** The villages of the murim: what they are like, how big, and what they are made of. */
    public static final ResourceKey<Registry<VillageStyle>> VILLAGE_STYLE = key("village_style");
    public static final ResourceKey<Registry<VillageSize>> VILLAGE_SIZE = key("village_size");
    public static final ResourceKey<Registry<VillageBuilding>> VILLAGE_BUILDING = key("village_building");
    /** How people live there. */
    public static final ResourceKey<Registry<VillageLife>> VILLAGE_LIFE = key("village_life");
    /** Those everybody knows there, what they say and what they sell. */
    public static final ResourceKey<Registry<Notable>> VILLAGE_NOTABLE = key("village_notable");
    /** What happens there from time to time. */
    public static final ResourceKey<Registry<VillageEvent>> VILLAGE_EVENT = key("village_event");
    public static final ResourceKey<Registry<EventType>> VILLAGE_EVENT_TYPE_KEY = key("village_event_type");
    public static final ResourceKey<Registry<TalkScript>> TALK = key("talk");
    public static final ResourceKey<Registry<Treasures>> TREASURE = key("treasure");
    public static final ResourceKey<Registry<MapCodec<? extends Reply>>> REPLY_TYPE_KEY = key("reply_type");
    public static final ResourceKey<Registry<Skill>> SKILL = key("skill");
    public static final ResourceKey<Registry<FlyingWeapon>> FLYING_WEAPON = key("flying_weapon");
    public static final ResourceKey<Registry<MapCodec<? extends SkillEffect>>> SKILL_EFFECT_TYPE_KEY = key("skill_effect_type");
    public static final ResourceKey<Registry<MapCodec<? extends FlamePassive>>> FLAME_PASSIVE_TYPE_KEY = key("flame_passive_type");
    public static final ResourceKey<Registry<MapCodec<? extends FlameAttack>>> FLAME_ATTACK_TYPE_KEY = key("flame_attack_type");

    public static final Registry<MiniGameType<?>> MINIGAME_TYPES =
            new RegistryBuilder<>(MINIGAME_TYPE_KEY).sync(true).create();
    public static final Registry<CompletionEffect> COMPLETION_EFFECTS =
            new RegistryBuilder<>(COMPLETION_EFFECT_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends FormationEffect>> FORMATION_EFFECT_TYPES =
            new RegistryBuilder<>(FORMATION_EFFECT_TYPE_KEY).create();
    public static final Registry<MapCodec<? extends RuneEffect>> RUNE_EFFECT_TYPES =
            new RegistryBuilder<>(RUNE_EFFECT_TYPE_KEY).create();
    public static final Registry<MapCodec<? extends FusionPower>> FUSION_POWER_TYPES =
            new RegistryBuilder<>(FUSION_POWER_TYPE_KEY).create();
    public static final Registry<ExplosionReaction> EXPLOSION_REACTIONS =
            new RegistryBuilder<>(EXPLOSION_REACTION_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends PillEffect>> PILL_EFFECT_TYPES =
            new RegistryBuilder<>(PILL_EFFECT_TYPE_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends FlamePassive>> FLAME_PASSIVE_TYPES =
            new RegistryBuilder<>(FLAME_PASSIVE_TYPE_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends FlameAttack>> FLAME_ATTACK_TYPES =
            new RegistryBuilder<>(FLAME_ATTACK_TYPE_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends SkillEffect>> SKILL_EFFECT_TYPES =
            new RegistryBuilder<>(SKILL_EFFECT_TYPE_KEY).create();
    public static final Registry<MapCodec<? extends Reply>> REPLY_TYPES = new RegistryBuilder<>(REPLY_TYPE_KEY).create();
    public static final Registry<EventType> VILLAGE_EVENT_TYPES = new RegistryBuilder<>(VILLAGE_EVENT_TYPE_KEY).create();

    private CTDRegistries() {
    }

    private static <T> ResourceKey<Registry<T>> key(String name) {
        return ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name));
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(CTDRegistries::onNewRegistry);
        modEventBus.addListener(CTDRegistries::onNewDataPackRegistry);
    }

    private static void onNewRegistry(NewRegistryEvent event) {
        event.register(MINIGAME_TYPES);
        event.register(COMPLETION_EFFECTS);
        event.register(EXPLOSION_REACTIONS);
        event.register(PILL_EFFECT_TYPES);
        event.register(FLAME_PASSIVE_TYPES);
        event.register(FLAME_ATTACK_TYPES);
        event.register(FORMATION_EFFECT_TYPES);
        event.register(RUNE_EFFECT_TYPES);
        event.register(FUSION_POWER_TYPES);
        event.register(SKILL_EFFECT_TYPES);
        event.register(REPLY_TYPES);
        event.register(VILLAGE_EVENT_TYPES);
    }

    /**
     * All are sent to clients: flames and structures for the insight tooltip, tiers also for the
     * model of formed cauldrons, formations for the creative tab, which lists their plans, runes for their colours,
     * paths and sects for the looks and the names of the cultivators, and outfits for the creative tab.
     */
    private static void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(ALCHEMY_FLAME, AlchemyFlame.CODEC, AlchemyFlame.CODEC);
        event.dataPackRegistry(MULTIBLOCK_PATTERN, MultiblockPattern.CODEC, MultiblockPattern.CODEC);
        event.dataPackRegistry(CAULDRON_TIER, CauldronTier.CODEC, CauldronTier.CODEC);
        event.dataPackRegistry(PILL, Pill.CODEC, Pill.CODEC);
        event.dataPackRegistry(FORMATION, Formation.CODEC, Formation.CODEC);
        event.dataPackRegistry(FORMATION_RUNE, FormationRune.CODEC, FormationRune.CODEC);
        event.dataPackRegistry(RUNE_COMBINATION, RuneCombination.CODEC, RuneCombination.CODEC);
        event.dataPackRegistry(FORMATION_FUSION, FormationFusion.CODEC, FormationFusion.CODEC);
        event.dataPackRegistry(FORMATION_BREACH, BreachRules.CODEC, BreachRules.CODEC);
        event.dataPackRegistry(FORMATION_DISCOVERY, DiscoveryRules.CODEC, DiscoveryRules.CODEC);
        event.dataPackRegistry(CULTIVATION_GAINS, CultivationGains.CODEC, CultivationGains.CODEC);
        event.dataPackRegistry(FLYING_ARTIFACT, FlyingArtifact.CODEC, FlyingArtifact.CODEC);
        event.dataPackRegistry(COMBAT_STYLE, CombatStyle.CODEC, CombatStyle.CODEC);
        event.dataPackRegistry(COMBAT_MASTERY, MasteryRules.CODEC, MasteryRules.CODEC);
        event.dataPackRegistry(CULTIVATOR_PATH, CultivatorPath.CODEC, CultivatorPath.CODEC);
        event.dataPackRegistry(SECT, Sect.CODEC, Sect.CODEC);
        event.dataPackRegistry(OUTFIT, Outfit.CODEC, Outfit.CODEC);
        // only the server brings them
        event.dataPackRegistry(CULTIVATOR_ARRIVALS, ArrivalRules.CODEC);
        event.dataPackRegistry(VILLAGE_STYLE, VillageStyle.CODEC);
        event.dataPackRegistry(VILLAGE_SIZE, VillageSize.CODEC);
        event.dataPackRegistry(VILLAGE_BUILDING, VillageBuilding.CODEC);
        event.dataPackRegistry(VILLAGE_LIFE, VillageLife.CODEC);
        event.dataPackRegistry(VILLAGE_NOTABLE, Notable.CODEC);
        event.dataPackRegistry(VILLAGE_EVENT, VillageEvent.CODEC);
        event.dataPackRegistry(TALK, TalkScript.CODEC);
        event.dataPackRegistry(TREASURE, Treasures.CODEC);
        event.dataPackRegistry(SKILL, Skill.CODEC, Skill.CODEC);
        event.dataPackRegistry(FLYING_WEAPON, FlyingWeapon.CODEC, FlyingWeapon.CODEC);
    }
}
