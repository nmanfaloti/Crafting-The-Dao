package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/** In the worlds of the heads of the sects nothing breaks, nothing is lost, and nobody stays once the fight is over. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class BossWorldRules {
    /** How far around its middle the one a place belongs to is looked for, in blocks. */
    private static final double SEARCH = 64;
    /** Ticks between two looks, and ticks without them before everyone goes home: time to see them fall. */
    private static final int LOOK = 10;
    private static final int STAYS = 80;
    /** How long before that petals fall before their eyes. */
    private static final int VEIL = 30;
    /** Whoever is this far under the ground has fallen out of it, in blocks. */
    private static final double FALLEN = 12;

    /** How long each has been there without anyone to fight, in ticks. */
    private static final Map<ServerPlayer, Integer> ALONE = new WeakHashMap<>();

    private BossWorldRules() {
    }

    // ------------------------------------------------------------------ nobody stays

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % LOOK != 0 || !player.isAlive() || !BossWorld.is(player.level())) {
            return;
        }
        Vec3 middle = Places.near(player.position());
        if (player.getY() < middle.y - FALLEN && !player.isSpectator()) {
            player.teleportTo(middle.x, middle.y, middle.z);
            player.resetFallDistance();
        }
        // someone who came by themselves, to look, is left alone
        boolean fights = player.hasData(CTDAttachments.BOSS_WORLD_VISIT) || player.gameMode.isSurvival();
        int alone = !fights || hasLord(player.serverLevel(), middle) ? 0 : ALONE.getOrDefault(player, 0) + LOOK;
        ALONE.put(player, alone);
        if (alone == STAYS - VEIL) {
            Passage.veil(List.of(player), VEIL, player.level().dimension());
        }
        if (alone >= STAYS) {
            ALONE.remove(player);
            Passage.home(player);
        }
    }

    private static boolean hasLord(ServerLevel level, Vec3 middle) {
        return !level.getEntitiesOfClass(WanderingCultivator.class, AABB.ofSize(middle, 2 * SEARCH, 2 * SEARCH, 2 * SEARCH), one -> one.isAlive() && one.exile().isPresent()).isEmpty();
    }

    /** Whoever left the game during a fight does not find it again. */
    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Passage.welcome(player);
        }
    }

    /** They left by another way. */
    @SubscribeEvent
    static void onLeave(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!BossWorld.is(event.getEntity().level())) {
            event.getEntity().removeData(CTDAttachments.BOSS_WORLD_VISIT);
        }
    }

    // ------------------------------------------------------------------ nothing is lost

    @Nullable
    private static Origin origin(LivingEntity body) {
        return !BossWorld.is(body.level()) ? null
                : body instanceof WanderingCultivator one ? one.exile().map(Exile::origin).orElse(null)
                : body.getExistingData(CTDAttachments.BOSS_WORLD_VISIT).orElse(null);
    }

    /** What the dead leave is where the fight began. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDrops(LivingDropsEvent event) {
        Origin origin = origin(event.getEntity());
        ServerLevel level = origin == null ? null : origin.level(event.getEntity().getServer());
        if (level == null) {
            return;
        }
        level.getChunkAt(net.minecraft.core.BlockPos.containing(origin.at()));
        for (ItemEntity left : event.getDrops()) {
            ItemEntity there = new ItemEntity(level, origin.at().x, origin.at().y + 0.5, origin.at().z, left.getItem().copy());
            there.setDefaultPickUpDelay();
            level.addFreshEntity(there);
        }
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onExperience(LivingExperienceDropEvent event) {
        Origin origin = origin(event.getEntity());
        ServerLevel level = origin == null ? null : origin.level(event.getEntity().getServer());
        if (level != null && event.getDroppedExperience() > 0) {
            level.getChunkAt(net.minecraft.core.BlockPos.containing(origin.at()));
            ExperienceOrb.award(level, origin.at(), event.getDroppedExperience());
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ nothing breaks

    private static void forbid(ICancellableEvent event, net.minecraft.world.level.LevelAccessor level, @Nullable net.minecraft.world.entity.Entity who) {
        if (level instanceof net.minecraft.world.level.Level place && BossWorld.is(place) && !(who instanceof ServerPlayer player ? player.gameMode.isCreative() : who instanceof Player other && other.isCreative())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) {
        forbid(event, event.getLevel(), event.getPlayer());
    }

    @SubscribeEvent
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        forbid(event, event.getLevel(), event.getEntity());
    }

    @SubscribeEvent
    static void onPour(PlayerInteractEvent.RightClickItem event) {
        if (event.getItemStack().getItem() instanceof BucketItem) {
            forbid(event, event.getLevel(), event.getEntity());
        }
    }

    @SubscribeEvent
    static void onGrow(BonemealEvent event) {
        forbid(event, event.getLevel(), event.getPlayer());
    }

    @SubscribeEvent
    static void onExplosion(ExplosionEvent.Detonate event) {
        if (BossWorld.is(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }
}
