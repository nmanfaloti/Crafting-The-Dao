package net.ctd.ctdmod.season;

import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The seasons of the overworld: kept with the world, and known to the clients. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Seasons extends SavedData {
    private static final String FILE = "ctdmod_seasons";
    private static final String TAG = "Calendar";
    private static final String SEALED = "SealedUntil";

    /** On a client: what the server told. */
    private static volatile SkyCalendar told = SkyCalendar.NEW;

    private SkyCalendar calendar = SkyCalendar.NEW;
    /** Age of the world until which no seal can turn the season again. */
    private long sealedUntil;

    private Seasons() {
    }

    private static Seasons of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Seasons::new, Seasons::load), FILE);
    }

    private static Seasons load(CompoundTag tag, HolderLookup.Provider registries) {
        Seasons seasons = new Seasons();
        SkyCalendar.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG)).result().ifPresent(calendar -> seasons.calendar = calendar);
        seasons.sealedUntil = tag.getLong(SEALED);
        return seasons;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(TAG, SkyCalendar.CODEC.encodeStart(NbtOps.INSTANCE, calendar).getOrThrow());
        tag.putLong(SEALED, sealedUntil);
        return tag;
    }

    public static SkyCalendar calendar(Level level) {
        return level instanceof ServerLevel server ? of(server.getServer()).calendar : told;
    }

    /** Changes it for everyone. */
    public static void set(MinecraftServer server, SkyCalendar calendar) {
        Seasons seasons = of(server);
        seasons.calendar = calendar;
        seasons.setDirty();
        CalendarPayload payload = new CalendarPayload(calendar);
        server.getPlayerList().getPlayers().forEach(player -> tell(player, payload));
    }

    public static void set(ServerLevel level, Season season) {
        of(level.getServer()).sealedUntil = 0;
        set(level.getServer(), calendar(level).at(season, level.getGameTime()));
    }

    /** What a seal does: only once until the season it brings is over, and never for the one that is there. */
    public static boolean turn(ServerLevel level, Season season) {
        Seasons seasons = of(level.getServer());
        long age = level.getServer().overworld().getGameTime();
        if (age < seasons.sealedUntil || seasons.calendar.season(age) == season) {
            return false;
        }
        seasons.sealedUntil = age + SeasonSettings.LENGTH;
        set(level.getServer(), seasons.calendar.at(season, age));
        return true;
    }

    /** On a client. */
    static void hear(SkyCalendar calendar) {
        told = calendar;
    }

    private static void tell(ServerPlayer player, CalendarPayload payload) {
        if (player.connection != null && player.connection.hasChannel(CalendarPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Only the overworld has seasons. */
    public static Optional<Season> season(Level level) {
        return level.dimension() == Level.OVERWORLD ? Optional.of(calendar(level).season(level.getGameTime())) : Optional.empty();
    }

    /** Whether nothing is over the block that is there, not even glass. */
    static boolean isInTheOpen(Level level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1;
    }

    /** How fast the season makes an herb grow. Under a roof, be it of glass, it feels none. */
    public static float speed(Level level, BlockPos herb, ForgeElement element) {
        if (!isInTheOpen(level, herb)) {
            return 1;
        }
        return season(level).map(season -> season.speed(element)).orElse(1f);
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player, new CalendarPayload(calendar(player.server.overworld())));
        }
    }

    /** The age of the world does not feel the nights that are slept through. */
    @SubscribeEvent
    static void onSleep(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            long slept = Math.max(0, event.getNewTime() - level.getDayTime());
            of(level.getServer()).sealedUntil -= slept;
            set(level.getServer(), calendar(level).later(slept));
        }
    }
}
