package net.ctd.ctdmod.combat.feat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** What a {@link Feat} still does after it was set loose, tick after tick, whatever its author does next. On the server only. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Ongoing {
    /** One tick of it. */
    public interface Course {
        /** Tells whether it goes on. */
        boolean tick();
    }

    private static final Map<LivingEntity, List<Course>> COURSES = new HashMap<>();

    private Ongoing() {
    }

    /** From the next tick on, until it says it is over or its author is gone. */
    public static void start(LivingEntity author, Course course) {
        COURSES.computeIfAbsent(author, any -> new ArrayList<>()).add(course);
    }

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide || COURSES.isEmpty()) {
            return;
        }
        COURSES.entrySet().removeIf(entry -> entry.getKey().isRemoved() || !entry.getKey().isAlive());
        for (LivingEntity author : List.copyOf(COURSES.keySet())) {
            if (author.level() == event.getLevel()) {
                advance(author);
            }
        }
    }

    private static void advance(LivingEntity author) {
        List<Course> courses = COURSES.get(author);
        for (Course course : List.copyOf(courses)) {
            if (!course.tick()) {
                courses.remove(course);
            }
        }
        if (courses.isEmpty()) {
            COURSES.remove(author);
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        COURSES.clear();
    }
}
