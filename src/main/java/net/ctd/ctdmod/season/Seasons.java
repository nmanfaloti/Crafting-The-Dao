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

    /** On a client: what the server told. */
    private static volatile SkyCalendar told = SkyCalendar.NEW;

    private SkyCalendar calendar = SkyCalendar.NEW;

    private Seasons() {
    }

    private static Seasons of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Seasons::new, Seasons::load), FILE);
    }

    private static Seasons load(CompoundTag tag, HolderLookup.Provider registries) {
        Seasons seasons = new Seasons();
        SkyCalendar.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG)).result().ifPresent(calendar -> seasons.calendar = calendar);
        return seasons;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(TAG, SkyCalendar.CODEC.encodeStart(NbtOps.INSTANCE, calendar).getOrThrow());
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
        set(level.getServer(), calendar(level).at(season, level.getGameTime()));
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
            set(level.getServer(), calendar(level).later(Math.max(0, event.getNewTime() - level.getDayTime())));
        }
    }
}
