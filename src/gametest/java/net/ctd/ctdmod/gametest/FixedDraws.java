package net.ctd.ctdmod.gametest;

import java.util.Objects;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.season.beast.BeastVisits;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Nothing is left to chance in a test: the same code always gives the same result. The game seeds its draws from the clock;
 * here whoever joins the world gets a seed of their own, and a test that makes the world draw calls {@link #fix} right before.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
final class FixedDraws {
    private static final long SEED = 20251226;

    private FixedDraws() {
    }

    /** What the world draws from here on, during this tick, is always the same: the other tests draw from it too. */
    static void fix(GameTestHelper h) {
        h.getLevel().random.setSeed(SEED);
    }

    /** One of these who always decides the same; what tells them apart from the others of their kind goes in the seed. */
    static void fix(Entity entity, Object... who) {
        entity.getRandom().setSeed(SEED + Objects.hash(who));
    }

    /**
     * One of these whose mind works at the same ages each time: the game wakes it every other tick, on the even or the odd
     * ones by its number, that depends on all that came before it.
     */
    static <T extends Entity> T inStep(GameTestHelper h, EntityType<T> type) {
        T entity = type.create(h.getLevel());
        return entity.getId() % 2 == 0 ? entity : inStep(h, type);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().getServer() instanceof GameTestServer) {
            fix(event.getEntity(), EntityType.getKey(event.getEntity().getType()).toString());
        }
    }

    /** The game puts the tests somewhere at random in the world, right after its first tick. */
    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (event.getServer() instanceof GameTestServer server && server.getTickCount() <= 1) {
            server.overworld().random.setSeed(SEED);
        }
    }

    /** The divine beasts come by themselves, once a year at a moment drawn at random: one would be there in the middle of any test. Sent back before they show. */
    @SubscribeEvent
    static void beforeTick(ServerTickEvent.Pre event) {
        if (event.getServer() instanceof GameTestServer server) {
            for (DivineKind kind : DivineKind.values()) {
                if (BeastVisits.place(server.overworld(), kind).isPresent()) {
                    BeastVisits.leave(server.overworld(), kind);
                }
            }
        }
    }
}
