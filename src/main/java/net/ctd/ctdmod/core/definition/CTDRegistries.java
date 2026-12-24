package net.ctd.ctdmod.core.definition;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneCombination;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.minigame.MiniGameType;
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
 * <li>{@link #FORMATION_EFFECT_TYPES}: kinds of formation effects (code);</li>
 * <li>{@link #FORMATION}: formations (datapack JSON in {@code data/<namespace>/ctdmod/formation/}, synced);</li>
 * <li>{@link #RUNE_EFFECT_TYPES}: kinds of effects of the runes added to a formation (code);</li>
 * <li>{@link #FORMATION_RUNE}: these runes (datapack JSON in {@code data/<namespace>/ctdmod/formation_rune/},
 * synced);</li>
 * <li>{@link #RUNE_COMBINATION}: runes that have a name together (datapack JSON in
 * {@code data/<namespace>/ctdmod/rune_combination/}, synced).</li>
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

    public static final Registry<MiniGameType<?>> MINIGAME_TYPES =
            new RegistryBuilder<>(MINIGAME_TYPE_KEY).sync(true).create();
    public static final Registry<CompletionEffect> COMPLETION_EFFECTS =
            new RegistryBuilder<>(COMPLETION_EFFECT_KEY).sync(true).create();
    public static final Registry<MapCodec<? extends FormationEffect>> FORMATION_EFFECT_TYPES =
            new RegistryBuilder<>(FORMATION_EFFECT_TYPE_KEY).create();
    public static final Registry<MapCodec<? extends RuneEffect>> RUNE_EFFECT_TYPES =
            new RegistryBuilder<>(RUNE_EFFECT_TYPE_KEY).create();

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
        event.register(FORMATION_EFFECT_TYPES);
        event.register(RUNE_EFFECT_TYPES);
    }

    /**
     * All are also sent to clients: the insight tooltip shows the flame under a cauldron, the
     * creative tab lists the plans of the formations, and the runes are drawn with their colours.
     */
    private static void onNewDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(ALCHEMY_FLAME, AlchemyFlame.CODEC, AlchemyFlame.CODEC);
        event.dataPackRegistry(FORMATION, Formation.CODEC, Formation.CODEC);
        event.dataPackRegistry(FORMATION_RUNE, FormationRune.CODEC, FormationRune.CODEC);
        event.dataPackRegistry(RUNE_COMBINATION, RuneCombination.CODEC, RuneCombination.CODEC);
    }
}
