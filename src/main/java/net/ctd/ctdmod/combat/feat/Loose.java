package net.ctd.ctdmod.combat.feat;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** What a blow has set loose and goes on by itself, whatever happens to who gave it. On the server only. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Loose {
    /** Something under way. */
    public interface Thing {
        ServerLevel level();

        /** One tick more. Tells whether it goes on. */
        boolean tick();
    }

    private static final List<Thing> RUNNING = new ArrayList<>();

    private Loose() {
    }

    /** From this very tick. */
    public static void add(Thing thing) {
        if (thing.tick()) {
            RUNNING.add(thing);
        }
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (!RUNNING.isEmpty() && event.getLevel() instanceof ServerLevel level) {
            // what they do may set other things loose
            List<Thing> over = new ArrayList<>(RUNNING).stream().filter(thing -> thing.level() == level && !thing.tick()).toList();
            RUNNING.removeAll(over);
        }
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        RUNNING.clear();
    }
}
