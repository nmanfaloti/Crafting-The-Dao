package net.ctd.ctdmod.village.murim.folk;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.village.murim.post.ClimbOutGoal;
import net.ctd.ctdmod.village.murim.post.DefendGoal;
import net.ctd.ctdmod.village.murim.post.OnDutyGoal;
import net.ctd.ctdmod.village.murim.post.RallyGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** What happens to the people of the villages. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class Folk {
    /** Before they follow or stroll. */
    private static final int DUTY = 3;
    private static final int DOORS = 2;
    private static final int DEFENDS = 2;
    /** A village has many corners: they look for their way through this many times more places than the game would. */
    private static final float FARTHER = 4;

    private Folk() {
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || Villages.enrolled(event.getEntity()).isEmpty()) {
            return;
        }
        Villages.enroll(level, event.getEntity());
        if (event.getEntity() instanceof Mob one) {
            one.getNavigation().setMaxVisitedNodesMultiplier(FARTHER);
        }
        if (event.getEntity() instanceof Villager one) {
            one.refreshBrain(level);
        } else if (event.getEntity() instanceof WanderingCultivator one && !one.isIdle() && one.hasData(CTDAttachments.DUTY)) {
            if (one.getNavigation() instanceof GroundPathNavigation way) {
                way.setCanOpenDoors(true);
            }
            one.goalSelector.addGoal(DOORS, new OpenDoorGoal(one, true));
            one.goalSelector.addGoal(DUTY, new OnDutyGoal(one));
            one.goalSelector.addGoal(DUTY, new ClimbOutGoal(one));
            if (!one.getData(CTDAttachments.DUTY).isGuest()) {
                one.targetSelector.addGoal(DEFENDS, new DefendGoal(one));
                one.goalSelector.addGoal(DEFENDS, new RallyGoal(one, FARTHER));
            }
        }
    }

    @SubscribeEvent
    static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity().getRemovalReason() != null && event.getEntity().getRemovalReason().shouldDestroy() && !isZombie(event.getEntity())) {
            Villages.lose(level, event.getEntity());
        }
    }

    private static boolean isZombie(net.minecraft.world.entity.Entity one) {
        return !(one instanceof Villager || one instanceof WanderingCultivator);
    }

    @SubscribeEvent
    static void onBirth(BabyEntitySpawnEvent event) {
        if (event.getChild() instanceof Villager child && event.getParentA().hasData(CTDAttachments.RESIDENT) && child.level() instanceof ServerLevel level) {
            Resident parent = event.getParentA().getData(CTDAttachments.RESIDENT);
            child.setData(CTDAttachments.RESIDENT, Resident.draw(VillageLife.of(level.registryAccess()).looks(), parent.village(), Optional.empty(), parent.cut(), level.getRandom()));
        }
    }

    /** A zombie remembers who it was, and is them again once cured; their place may be taken by then. */
    @SubscribeEvent
    static void onConversion(LivingConversionEvent.Post event) {
        LivingEntity after = event.getOutcome();
        if (event.getEntity().hasData(CTDAttachments.RESIDENT) && after.level() instanceof ServerLevel level) {
            after.setData(CTDAttachments.RESIDENT, event.getEntity().getData(CTDAttachments.RESIDENT));
            if (after instanceof Villager one) {
                Villages.enroll(level, one);
                one.refreshBrain(level);
            }
        }
    }

    @SubscribeEvent
    static void onHurt(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getEntity() instanceof Villager victim && victim.hasData(CTDAttachments.RESIDENT) && event.getSource().getEntity() instanceof Player player
                && !player.getAbilities().instabuild && victim.level() instanceof ServerLevel level) {
            Villages.of(victim).ifPresent(village -> village.watch().struck(level, victim, player));
        }
    }
}
