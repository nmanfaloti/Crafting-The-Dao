package net.ctd.ctdmod.village.murim.folk;

import java.util.Optional;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;

import net.ctd.ctdmod.core.definition.CTDVillages;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.notable.Keeping;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.ctd.ctdmod.village.murim.notable.Notables;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.DoNothing;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTarget;
import net.minecraft.world.entity.ai.behavior.SetLookAndInteract;
import net.minecraft.world.entity.ai.behavior.ShowTradesToPlayer;
import net.minecraft.world.entity.ai.behavior.UpdateActivityFromSchedule;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import net.minecraft.world.entity.schedule.ScheduleBuilder;

/** The day of a villager of the murim, on top of what every villager can do. */
public final class DayPlan {
    private static final float SEES = 8;
    private static final int TALKS = 4;
    /** When those everybody knows are up. */
    private static final int WAKES = 10;

    private DayPlan() {
    }

    /** After the game gave them its own; nothing for the other villagers. */
    public static void give(Villager one, Brain<Villager> brain) {
        if (!(one.level() instanceof ServerLevel level) || !one.hasData(CTDAttachments.RESIDENT)) {
            return;
        }
        Optional<Notable> notable = Notables.role(one).flatMap(role -> Notable.of(level.registryAccess(), role));
        if (notable.isPresent()) {
            brain.setSchedule(new ScheduleBuilder(new Schedule()).changeActivityAt(WAKES, CTDVillages.KEEPING.get()).changeActivityAt(notable.get().rest(), Activity.REST).build());
            brain.addActivity(CTDVillages.KEEPING.get(), doing(new Keeping(notable.get())));
            return;
        }
        VillageLife.Day day = VillageLife.of(level.registryAccess()).day();
        ScheduleBuilder hours = new ScheduleBuilder(new Schedule());
        (one.isBaby() ? day.children() : day.adults()).forEach(moment -> hours.changeActivityAt(moment.at(), likes(one, day, moment.activity())));
        brain.setSchedule(hours.build());
        day.outings().forEach((activity, kinds) -> brain.addActivity(activity, doing(new Outing(activity, kinds, day.stays()))));
        brain.addActivity(CTDVillages.MIMICRY.get(), doing(new Mimicry()));
    }

    /** Not every child cares about the disciples. */
    private static Activity likes(Villager one, VillageLife.Day day, Activity activity) {
        return activity == CTDVillages.MIMICRY.get() && Math.floorMod(one.getUUID().hashCode(), 100) >= day.mimics() * 100 ? Activity.PLAY : activity;
    }

    private static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super Villager>>> doing(BehaviorControl<Villager> what) {
        return ImmutableList.of(
                Pair.of(2, what),
                Pair.of(3, SetLookAndInteract.create(EntityType.PLAYER, TALKS)),
                Pair.of(3, new ShowTradesToPlayer(400, 1600)),
                Pair.of(5, new RunOne<>(ImmutableList.of(
                        Pair.of(SetEntityLookTarget.create(EntityType.VILLAGER, SEES), 4),
                        Pair.of(SetEntityLookTarget.create(EntityType.PLAYER, SEES), 2),
                        Pair.of(new DoNothing(30, 60), 2)))),
                Pair.of(99, UpdateActivityFromSchedule.create()));
    }
}
