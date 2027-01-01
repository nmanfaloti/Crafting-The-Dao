package net.ctd.ctdmod.village.murim.event.raid;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** What happens to those who attack a village. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Raids {
    private static final int FLEES = 1;
    private static final int DOORS = 2;
    private static final int GOES = 3;
    private static final int HUNTS = 2;
    /** They come from far, over any land. */
    private static final float FARTHER = 10;
    /** Ticks between two looks at whether their raid still goes on; it is only known a moment after they come. */
    private static final int LOOKS = 40;

    private Raids() {
    }

    /** That this one is part of, if it still goes on. */
    public static Optional<Raid> of(LivingEntity one) {
        if (!one.hasData(CTDAttachments.RAIDER) || !(one.level() instanceof ServerLevel level)) {
            return Optional.empty();
        }
        Raider raider = one.getData(CTDAttachments.RAIDER);
        return village(level, raider).flatMap(Raids::now).filter(raid -> raid.isOf(raider));
    }

    static Optional<Village> village(ServerLevel level, Raider raider) {
        return Villages.of(level).get(raider.village());
    }

    private static Optional<Raid> now(Village village) {
        return village.chronicle().now().filter(Raid.class::isInstance).map(Raid.class::cast);
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof WanderingCultivator one && one.hasData(CTDAttachments.RAIDER)) {
            one.getNavigation().setMaxVisitedNodesMultiplier(FARTHER);
            if (one.getNavigation() instanceof GroundPathNavigation way) {
                way.setCanOpenDoors(true);
            }
            one.goalSelector.addGoal(FLEES, new FleeGoal(one));
            one.goalSelector.addGoal(DOORS, new OpenDoorGoal(one, false));
            one.goalSelector.addGoal(GOES, new PlunderGoal(one));
            one.goalSelector.addGoal(GOES + 1, new StalkGoal(one));
            one.targetSelector.addGoal(HUNTS, new HuntGoal(one));
        }
    }

    /** Nobody stays after the end. */
    @SubscribeEvent
    static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof WanderingCultivator one && one.tickCount % LOOKS == 0 && !one.level().isClientSide && one.hasData(CTDAttachments.RAIDER) && of(one).isEmpty()) {
            one.discard();
        }
    }

    @SubscribeEvent
    static void onHurt(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getEntity() instanceof Player player) {
            of(event.getEntity()).ifPresent(raid -> raid.struck(player));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        LivingEntity one = event.getEntity();
        if (!(one.level() instanceof ServerLevel level)) {
            return;
        }
        if (one instanceof WanderingCultivator raider) {
            of(one).ifPresent(raid -> raid.fall(level, raider, one.getData(CTDAttachments.RAIDER)));
        }
        if (one.hasData(CTDAttachments.RESIDENT)) {
            Villages.of(one).flatMap(Raids::now).filter(raid -> !raid.isOver()).ifPresent(Raid::mourn);
        }
    }

    @SubscribeEvent
    static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof WanderingCultivator one && one.getRemovalReason() != null && one.getRemovalReason().shouldDestroy()) {
            of(one).ifPresent(raid -> raid.lose(one));
        }
    }
}
