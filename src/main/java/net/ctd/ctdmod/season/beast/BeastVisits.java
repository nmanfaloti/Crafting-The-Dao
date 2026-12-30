package net.ctd.ctdmod.season.beast;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.Seasons;
import net.ctd.ctdmod.season.SkyCalendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * When the divine beasts come: each once in its season, at a moment nobody knows, for a day. The world keeps the visit; the beast
 * itself is made again whenever someone is close enough to see it.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class BeastVisits extends SavedData {
    private static final String FILE = "ctdmod_divine_beasts";
    private static final int TRIES = 24;
    /** Ticks after its arrival during which one still comes down from the sky. */
    private static final int ARRIVES = 200;

    /** @param health part of its strength it has left */
    public record Visit(BlockPos place, long until, float health) {
        private static final Codec<Visit> CODEC = RecordCodecBuilder.create(in -> in.group(
                BlockPos.CODEC.fieldOf("place").forGetter(Visit::place),
                Codec.LONG.fieldOf("until").forGetter(Visit::until),
                Codec.FLOAT.fieldOf("health").forGetter(Visit::health)).apply(in, Visit::new));
    }

    /**
     * What is known of this year.
     *
     * @param when part of its season at which it comes, once it is drawn
     * @param came whether it has come this year
     */
    public record Year(Optional<Float> when, boolean came, Optional<Visit> visit) {
        public static final Year NEW = new Year(Optional.empty(), false, Optional.empty());
        private static final Codec<Year> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.FLOAT.optionalFieldOf("when").forGetter(Year::when),
                Codec.BOOL.optionalFieldOf("came", false).forGetter(Year::came),
                Visit.CODEC.optionalFieldOf("visit").forGetter(Year::visit)).apply(in, Year::new));
    }

    /** On a client: what the server told. */
    private static final Map<DivineKind, BlockPos> TOLD = new ConcurrentHashMap<>();

    private final Map<DivineKind, Year> years = new EnumMap<>(DivineKind.class);
    /** Those that are there now. */
    private final Map<DivineKind, DivineBeast> beasts = new EnumMap<>(DivineKind.class);

    private BeastVisits() {
    }

    private static BeastVisits of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(BeastVisits::new, BeastVisits::load), FILE);
    }

    private static BeastVisits load(CompoundTag tag, HolderLookup.Provider registries) {
        BeastVisits visits = new BeastVisits();
        for (DivineKind kind : DivineKind.values()) {
            Year.CODEC.parse(NbtOps.INSTANCE, tag.get(kind.id())).result().ifPresent(year -> visits.years.put(kind, year));
        }
        return visits;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        years.forEach((kind, year) -> tag.put(kind.id(), Year.CODEC.encodeStart(NbtOps.INSTANCE, year).getOrThrow()));
        return tag;
    }

    private Year year(DivineKind kind) {
        return years.getOrDefault(kind, Year.NEW);
    }

    private void set(MinecraftServer server, DivineKind kind, Year now) {
        boolean isTold = !now.visit.map(Visit::place).equals(year(kind).visit.map(Visit::place));
        years.put(kind, now);
        setDirty();
        if (isTold) {
            BeastVisitPayload payload = new BeastVisitPayload(kind, now.visit.map(Visit::place));
            server.getPlayerList().getPlayers().forEach(player -> tell(player, payload));
        }
    }

    // ON A CLIENT

    static void hear(DivineKind kind, Optional<BlockPos> place) {
        place.ifPresentOrElse(there -> TOLD.put(kind, there), () -> TOLD.remove(kind));
    }

    /** On a client that leaves a world. */
    public static void forget() {
        TOLD.clear();
    }

    /** Where it is, on either side. */
    public static Optional<BlockPos> place(Level level, DivineKind kind) {
        if (level.dimension() != Level.OVERWORLD) {
            return Optional.empty();
        }
        return level instanceof ServerLevel server ? of(server.getServer()).year(kind).visit.map(Visit::place) : Optional.ofNullable(TOLD.get(kind));
    }

    private static void tell(ServerPlayer player, BeastVisitPayload payload) {
        if (player.connection != null && player.connection.hasChannel(BeastVisitPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            for (DivineKind kind : DivineKind.values()) {
                tell(player, new BeastVisitPayload(kind, place(player.server.overworld(), kind)));
            }
        }
    }

    // THE YEAR

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            BeastVisits visits = of(level.getServer());
            for (DivineKind kind : DivineKind.values()) {
                visits.tick(level, kind);
            }
        }
    }

    private void tick(ServerLevel level, DivineKind kind) {
        Year year = year(kind);
        if (year.visit.isPresent()) {
            Visit visit = year.visit.get();
            boolean isBusy = isThere(kind) && beasts.get(kind).mode() == DivineBeast.Mode.FIGHTS;
            if (level.getGameTime() >= visit.until && !isBusy) {
                leave(level, kind);
            } else if (!isThere(kind) && level.isPositionEntityTicking(visit.place)) {
                beasts.put(kind, appear(level, kind, visit));
            }
            return;
        }
        SkyCalendar calendar = Seasons.calendar(level);
        Year now = turned(year, kind.season(), calendar, level.getGameTime(), level.getRandom());
        if (now != year) {
            set(level.getServer(), kind, now);
        }
        if (isDue(now, kind.season(), calendar, level.getGameTime()) && !level.players().isEmpty()) {
            come(level, kind, level.players().get(level.getRandom().nextInt(level.players().size())));
        }
    }

    /** Draws the moment of this year, and forgets it once the season is over. */
    public static Year turned(Year year, Season season, SkyCalendar calendar, long age, RandomSource random) {
        if (calendar.season(age) != season) {
            return year.when.isEmpty() && !year.came ? year : new Year(Optional.empty(), false, year.visit);
        }
        return year.when.isPresent() || year.came ? year
                : new Year(Optional.of(Mth.lerp(random.nextFloat(), BeastSettings.SOONEST, BeastSettings.LATEST)), false, year.visit);
    }

    public static boolean isDue(Year year, Season season, SkyCalendar calendar, long age) {
        return !year.came && calendar.season(age) == season && year.when.isPresent() && calendar.part(age) >= year.when.get();
    }

    /** It comes, some way from this player. */
    private void come(ServerLevel level, DivineKind kind, ServerPlayer player) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < TRIES; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float far = Mth.lerp(random.nextFloat(), BeastSettings.NEAR, BeastSettings.FAR) * (1 - i / (float) TRIES);
            BlockPos at = player.blockPosition().offset(Mth.floor(Mth.cos(angle) * far), 0, Mth.floor(Mth.sin(angle) * far));
            if (level.hasChunkAt(at)) {
                come(level, kind, at);
                return;
            }
        }
    }

    /** It comes there. */
    public static void come(ServerLevel level, DivineKind kind, BlockPos there) {
        leave(level, kind);
        BeastVisits visits = of(level.getServer());
        visits.set(level.getServer(), kind, new Year(visits.year(kind).when, true, Optional.of(
                new Visit(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, there), level.getGameTime() + BeastSettings.STAYS, 1))));
    }

    private boolean isThere(DivineKind kind) {
        return beasts.containsKey(kind) && !beasts.get(kind).isRemoved();
    }

    private static DivineBeast appear(ServerLevel level, DivineKind kind, Visit visit) {
        DivineBeast beast = CTDDivineBeasts.type(kind).create(level);
        boolean isArriving = visit.until - level.getGameTime() > BeastSettings.STAYS - ARRIVES;
        beast.settle(visit.place);
        beast.moveTo(visit.place.getX() + BeastSettings.ROAMS, visit.place.getY() + (isArriving ? BeastSettings.HEAVEN : BeastSettings.CLOUDS), visit.place.getZ() + 0.5,
                level.getRandom().nextFloat() * 360, 0);
        beast.setHealth(beast.getMaxHealth() * visit.health);
        level.addFreshEntity(beast);
        return beast;
    }

    /** Its wounds stay when nobody sees it. */
    static void remember(ServerLevel level, DivineBeast beast) {
        BeastVisits visits = of(level.getServer());
        DivineKind kind = beast.kind();
        float health = beast.getHealth() / beast.getMaxHealth();
        if (visits.beasts.get(kind) == beast) {
            visits.year(kind).visit.filter(visit -> visit.health != health).ifPresent(visit ->
                    visits.set(level.getServer(), kind, new Year(visits.year(kind).when, true, Optional.of(new Visit(visit.place, visit.until, health)))));
        }
    }

    /** Sends it back to the sky. */
    public static void leave(ServerLevel level, DivineKind kind) {
        BeastVisits visits = of(level.getServer());
        if (visits.isThere(kind) && visits.beasts.get(kind).mode() != DivineBeast.Mode.LEAVES) {
            visits.beasts.get(kind).goAway();
        }
        end(level, kind);
    }

    /** It got what it came for: it will not come back this year. */
    static void end(ServerLevel level, DivineKind kind) {
        BeastVisits visits = of(level.getServer());
        if (visits.year(kind).visit.isPresent()) {
            visits.set(level.getServer(), kind, new Year(visits.year(kind).when, true, Optional.empty()));
        }
        visits.beasts.remove(kind);
    }
}
