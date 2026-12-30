package net.ctd.ctdmod.season;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDSeasons;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.ctd.ctdmod.network.CTDNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Some clear nights, stars rain: Qi comes twice as fast to those who meditate under them, and a few reach the ground. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class StarRain {
    private static final double SEEN = 160;
    /** Where a star comes from, over where it falls. */
    private static final double HIGH = 80;
    private static final double AWAY = 45;

    /** One that is on its way. */
    private record Falling(long lands, Vec3 at) {
    }

    private static final List<Falling> FALLING = new ArrayList<>();

    private StarRain() {
    }

    public static boolean isOver(Level level) {
        return level.dimension() == Level.OVERWORLD && Seasons.calendar(level).isStarRain(level.getGameTime());
    }

    private static boolean isNight(Level level) {
        long hour = level.getDayTime() % Level.TICKS_PER_DAY;
        return hour >= SeasonSettings.DUSK && hour < SeasonSettings.DAWN;
    }

    public static void start(ServerLevel level) {
        Seasons.set(level.getServer(), Seasons.calendar(level).starsUntil(level.getGameTime() + SeasonSettings.STAR_TICKS));
    }

    private static void stop(ServerLevel level) {
        Seasons.set(level.getServer(), Seasons.calendar(level).starsUntil(0));
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        land(level);
        RandomSource random = level.getRandom();
        if (isOver(level)) {
            if (level.isRaining() || !isNight(level)) {
                stop(level);
                return;
            }
            for (ServerPlayer player : level.players()) {
                if (random.nextInt(SeasonSettings.STAR_EVERY) == 0 && !player.isSpectator()) {
                    fall(level, player.blockPosition(), random);
                }
            }
        } else if (level.getDayTime() % Level.TICKS_PER_DAY == SeasonSettings.DUSK && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)
                && !level.isRaining() && !level.players().isEmpty() && random.nextFloat() < SeasonSettings.STAR_NIGHT) {
            start(level);
        }
    }

    /** One star falls some way from there. */
    public static void fall(ServerLevel level, BlockPos near, RandomSource random) {
        float angle = random.nextFloat() * Mth.TWO_PI;
        float far = Mth.lerp(random.nextFloat(), SeasonSettings.STAR_NEAR, SeasonSettings.STAR_FAR);
        int x = near.getX() + Mth.floor(Mth.cos(angle) * far);
        int z = near.getZ() + Mth.floor(Mth.sin(angle) * far);
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return;
        }
        Vec3 to = new Vec3(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5);
        float way = random.nextFloat() * Mth.TWO_PI;
        FALLING.add(new Falling(level.getGameTime() + SeasonSettings.STAR_FALLS, to));
        CTDNetworking.sendNear(level, to, SEEN, new FallingStarPayload(to.add(Mth.cos(way) * AWAY, HIGH, Mth.sin(way) * AWAY), to));
    }

    private static void land(ServerLevel level) {
        FALLING.removeIf(star -> {
            if (level.getGameTime() < star.lands) {
                return false;
            }
            if (level.isLoaded(BlockPos.containing(star.at))) {
                ItemEntity shard = new ItemEntity(level, star.at.x, star.at.y + 0.2, star.at.z, CTDSeasons.STAR_SHARD.stack(1), 0, 0.2, 0);
                shard.setDefaultPickUpDelay();
                level.addFreshEntity(shard);
            }
            return true;
        });
    }

    @SubscribeEvent
    static void onStopped(ServerStoppedEvent event) {
        FALLING.clear();
    }

    @SubscribeEvent
    static void onMeditation(MeditationGainEvent event) {
        ServerPlayer player = event.getPlayer();
        if (isOver(player.level()) && Seasons.isInTheOpen(player.level(), player.blockPosition())) {
            event.multiply(SeasonSettings.STAR_QI);
        }
    }
}
