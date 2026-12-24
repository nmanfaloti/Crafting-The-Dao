package net.ctd.ctdmod.core.definition;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.alchemy.pill.Pill;
import net.ctd.ctdmod.alchemy.flame.FlameAttack;
import net.ctd.ctdmod.alchemy.flame.FlamePassive;
import net.ctd.ctdmod.alchemy.pill.PillEffect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.alchemy.ExplosionReaction;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.ctd.ctdmod.multiblock.MultiblockPattern;
import net.ctd.ctdmod.recipe.CompletionEffect;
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
 * synced for tooltips and colours).</li>
 * </ul>
 */
public final class CTDRegistries {
    public static final ResourceKey<Registry<MiniGameType<?>>> MINIGAME_TYPE_KEY = key("minigame_type");
    public static final ResourceKey<Registry<CompletionEffect>> COMPLETION_EFFECT_KEY = key("completion_effect");
    public static final ResourceKey<Registry<AlchemyFlame>> ALCHEMY_FLAME = key("alchemy_flame");
    public static final ResourceKey<Registry<ExplosionReaction>> EXPLOSION_REACTION_KEY = key("explosion_reaction");
    public static final ResourceKey<Registry<MultiblockPattern>> MULTIBLOCK_PATTERN = key("multiblock");
    public static final ResourceKey<Registry<CauldronTier>> CAULDRON_TIER = key("cauldron_tier");
    public static final ResourceKey<Registry<MapCodec<? extends PillEffect>>> PILL_EFFECT_TYPE_KEY = key("pill_effect_type");
    public static final ResourceKey<Registry<Pill>> PILL = key("pill");
    public static final ResourceKey<Registry<MapCodec<? extends FlamePassive>>> FLAME_PASSIVE_TYPE_KEY = key("flame_passive_type");
    public static final ResourceKey<Registry<MapCodec<? extends FlameAttack>>> FLAME_ATTACK_TYPE_KEY = key("flame_attack_type");

    public static final Registry<MiniGameType<?>> MINIGAME_TYPES =
            new RegistryBuilder<>(MINIGAME_TYPE_KEY).sync(true).create();
    public static final Registry<CompletionEffect> COMPLETION_EFFECTS =
            new RegistryBuilder<>(COMPLETION_EFFECT_KEY).sync(true).create();
    public static final Registry<ExplosionReaction> EXPLOSION_REACTIONS =
            new RegistryBuilder<>(EXPLOSION_REACTION_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends PillEffect>> PILL_EFFECT_TYPES =
            new RegistryBuilder<>(PILL_EFFECT_TYPE_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends FlamePassive>> FLAME_PASSIVE_TYPES =
            new RegistryBuilder<>(FLAME_PASSIVE_TYPE_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends FlameAttack>> FLAME_ATTACK_TYPES =
            new RegistryBuilder<>(FLAME_ATTACK_TYPE_KEY).sync(true).create();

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
    }

    /**
     * All are sent to clients: flames and structures for the insight tooltip, tiers also for the
     * model of formed cauldrons.
     */
    private static void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(ALCHEMY_FLAME, AlchemyFlame.CODEC, AlchemyFlame.CODEC);
        event.dataPackRegistry(MULTIBLOCK_PATTERN, MultiblockPattern.CODEC, MultiblockPattern.CODEC);
        event.dataPackRegistry(CAULDRON_TIER, CauldronTier.CODEC, CauldronTier.CODEC);
        event.dataPackRegistry(PILL, Pill.CODEC, Pill.CODEC);
    }
}
