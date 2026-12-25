package net.ctd.ctdmod.minigame;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.alchemy.repair.RepairGame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.breach.SealView;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mini-games of the mod. Addons register theirs the same way, in their own
 * {@link DeferredRegister} on {@link CTDRegistries#MINIGAME_TYPE_KEY}.
 */
public final class MiniGameTypes {
    public static final DeferredRegister<MiniGameType<?>> DR =
            DeferredRegister.create(CTDRegistries.MINIGAME_TYPE_KEY, CTDMod.MODID);

    /** Alchemy: keep the cauldron's temperature in the moving zone ("Le Souffle du Chaudron"). */
    public static final DeferredHolder<MiniGameType<?>, MiniGameType<RefiningGame.State>> ALCHEMY_REFINING =
            DR.register("alchemy_refining", () -> new MiniGameType<>(RefiningGame.State.STREAM_CODEC));

    /** Alchemy: melt metal into a worn cauldron, and seal its cracks. */
    public static final DeferredHolder<MiniGameType<?>, MiniGameType<RepairGame.State>> CAULDRON_REPAIR =
            DR.register("cauldron_repair", () -> new MiniGameType<>(RepairGame.State.STREAM_CODEC));

    /** Formations: guide a spark to the middle of a seal ("Le Sceau aux anneaux"). */
    public static final DeferredHolder<MiniGameType<?>, MiniGameType<SealView>> FORMATION_BREACH =
            DR.register("formation_breach", () -> new MiniGameType<>(SealView.STREAM_CODEC));

    private MiniGameTypes() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
