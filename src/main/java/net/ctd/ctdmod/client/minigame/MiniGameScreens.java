package net.ctd.ctdmod.client.minigame;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.client.minigame.alchemy.RefiningScreen;
import net.ctd.ctdmod.client.minigame.alchemy.RepairScreen;
import net.ctd.ctdmod.client.minigame.formation.BreachScreen;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.ctd.ctdmod.minigame.MiniGameTypes;

/** Client-side registry: which screen draws which kind of mini-game. */
public final class MiniGameScreens {
    @FunctionalInterface
    public interface Factory<S> {
        MiniGameScreen<S> create(int sessionId, S initialState);
    }

    private static final Map<MiniGameType<?>, Factory<?>> FACTORIES = new HashMap<>();

    private MiniGameScreens() {
    }

    /** Links a screen to a mini-game type. Call it during client setup, once the registries exist. */
    public static <S> void register(Supplier<? extends MiniGameType<S>> type, Factory<S> factory) {
        if (FACTORIES.putIfAbsent(type.get(), factory) != null) {
            throw new IllegalStateException("Duplicate mini-game screen for " + type.get().id());
        }
    }

    /** Registers the screens of the mod. Called once during client setup. */
    public static void registerDefaults() {
        register(MiniGameTypes.ALCHEMY_REFINING, RefiningScreen::new);
        register(MiniGameTypes.CAULDRON_REPAIR, RepairScreen::new);
        register(MiniGameTypes.FORMATION_BREACH, BreachScreen::new);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    static <S> MiniGameScreen<S> create(MiniGameType<S> type, int sessionId, Object initialState) {
        Factory<S> factory = (Factory<S>) FACTORIES.get(type);
        return factory == null ? null : factory.create(sessionId, (S) initialState);
    }
}
