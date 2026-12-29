package net.ctd.ctdmod.season.beast;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import javax.annotation.Nullable;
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
 * When the Azure Dragon comes: once each spring, at a moment nobody knows, for a day. The world keeps the visit; the dragon itself is
 * made again whenever someone is close enough to see it.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class DragonVisits extends SavedData {
    private static final String FILE = "ctdmod_azure_dragon";
    private static final String TAG = "Year";
    private static final int TRIES = 24;
    /** Ticks after its arrival during which it still comes down from the sky. */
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
     * @param when part of the spring at which it comes, once it is drawn
     * @param came whether it has come this spring
     */
    public record Year(Optional<Float> when, boolean came, Optional<Visit> visit) {
        public static final Year NEW = new Year(Optional.empty(), false, Optional.empty());
        private static final Codec<Year> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.FLOAT.optionalFieldOf("when").forGetter(Year::when),
                Codec.BOOL.optionalFieldOf("came", false).forGetter(Year::came),
                Visit.CODEC.optionalFieldOf("visit").forGetter(Year::visit)).apply(in, Year::new));
    }

    /** On a client: what the server told. */
    private static volatile Optional<BlockPos> told = Optional.empty();

    private Year year = Year.NEW;
    @Nullable
    private AzureDragon dragon;

    private DragonVisits() {
    }

    private static DragonVisits of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(DragonVisits::new, DragonVisits::load), FILE);
    }

    private static DragonVisits load(CompoundTag tag, HolderLookup.Provider registries) {
        DragonVisits visits = new DragonVisits();
        Year.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG)).result().ifPresent(year -> visits.year = year);
        return visits;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(TAG, Year.CODEC.encodeStart(NbtOps.INSTANCE, year).getOrThrow());
        return tag;
    }

    private void set(MinecraftServer server, Year now) {
        boolean isTold = !now.visit.map(Visit::place).equals(year.visit.map(Visit::place));
        year = now;
        setDirty();
        if (isTold) {
            DragonVisitPayload payload = new DragonVisitPayload(year.visit.map(Visit::place));
            server.getPlayerList().getPlayers().forEach(player -> tell(player, payload));
        }
    }

    // ON A CLIENT

    static void hear(Optional<BlockPos> place) {
        told = place;
    }

    /** On a client that leaves a world. */
    public static void forget() {
        told = Optional.empty();
    }

    /** Where it is, on either side. */
    public static Optional<BlockPos> place(Level level) {
        if (level.dimension() != Level.OVERWORLD) {
            return Optional.empty();
        }
        return level instanceof ServerLevel server ? of(server.getServer()).year.visit.map(Visit::place) : told;
    }

    private static void tell(ServerPlayer player, DragonVisitPayload payload) {
        if (player.connection != null && player.connection.hasChannel(DragonVisitPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tell(player, new DragonVisitPayload(place(player.server.overworld())));
        }
    }

    // THE YEAR

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            of(level.getServer()).tick(level);
        }
    }

    private void tick(ServerLevel level) {
        if (year.visit.isPresent()) {
            Visit visit = year.visit.get();
            boolean isBusy = isThere() && dragon.mode() == AzureDragon.Mode.FIGHTS;
            if (level.getGameTime() >= visit.until && !isBusy) {
                send(level);
            } else if (!isThere() && level.isPositionEntityTicking(visit.place)) {
                dragon = appear(level, visit);
            }
            return;
        }
        Year now = turned(year, Seasons.calendar(level), level.getGameTime(), level.getRandom());
        if (now != year) {
            set(level.getServer(), now);
        }
        if (isDue(year, Seasons.calendar(level), level.getGameTime()) && !level.players().isEmpty()) {
            come(level, level.players().get(level.getRandom().nextInt(level.players().size())));
        }
    }

    /** Draws the moment of this spring, and forgets it when it is over. */
    public static Year turned(Year year, SkyCalendar calendar, long age, RandomSource random) {
        if (calendar.season(age) != Season.SPRING) {
            return year.when.isEmpty() && !year.came ? year : new Year(Optional.empty(), false, year.visit);
        }
        return year.when.isPresent() || year.came ? year
                : new Year(Optional.of(Mth.lerp(random.nextFloat(), DragonSettings.SOONEST, DragonSettings.LATEST)), false, year.visit);
    }

    public static boolean isDue(Year year, SkyCalendar calendar, long age) {
        return !year.came && calendar.season(age) == Season.SPRING && year.when.isPresent() && calendar.part(age) >= year.when.get();
    }

    /** It comes, some way from this player. */
    private void come(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < TRIES; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float far = Mth.lerp(random.nextFloat(), DragonSettings.NEAR, DragonSettings.FAR) * (1 - i / (float) TRIES);
            BlockPos at = player.blockPosition().offset(Mth.floor(Mth.cos(angle) * far), 0, Mth.floor(Mth.sin(angle) * far));
            if (level.hasChunkAt(at)) {
                come(level, at);
                return;
            }
        }
    }

    /** It comes there. */
    public static void come(ServerLevel level, BlockPos there) {
        DragonVisits visits = of(level.getServer());
        visits.send(level);
        visits.set(level.getServer(), new Year(visits.year.when, true, Optional.of(
                new Visit(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, there), level.getGameTime() + DragonSettings.STAYS, 1))));
    }

    private boolean isThere() {
        return dragon != null && !dragon.isRemoved();
    }

    private static AzureDragon appear(ServerLevel level, Visit visit) {
        AzureDragon dragon = CTDDivineBeasts.AZURE_DRAGON.get().create(level);
        boolean isArriving = visit.until - level.getGameTime() > DragonSettings.STAYS - ARRIVES;
        dragon.settle(visit.place);
        dragon.moveTo(visit.place.getX() + DragonSettings.ROAMS, visit.place.getY() + (isArriving ? DragonSettings.HEAVEN : DragonSettings.CLOUDS), visit.place.getZ() + 0.5,
                level.getRandom().nextFloat() * 360, 0);
        dragon.setHealth(dragon.getMaxHealth() * visit.health);
        level.addFreshEntity(dragon);
        return dragon;
    }

    /** Its wounds stay when nobody sees it. */
    static void remember(ServerLevel level, AzureDragon dragon) {
        DragonVisits visits = of(level.getServer());
        float health = dragon.getHealth() / dragon.getMaxHealth();
        if (visits.dragon == dragon) {
            visits.year.visit.filter(visit -> visit.health != health).ifPresent(visit ->
                    visits.set(level.getServer(), new Year(visits.year.when, true, Optional.of(new Visit(visit.place, visit.until, health)))));
        }
    }

    /** Sends it back to the sky. */
    public static void leave(ServerLevel level) {
        of(level.getServer()).send(level);
    }

    private void send(ServerLevel level) {
        if (isThere() && dragon.mode() != AzureDragon.Mode.LEAVES) {
            dragon.goAway();
        }
        end(level);
    }

    /** It got what it came for: it will not come back this year. */
    static void end(ServerLevel level) {
        DragonVisits visits = of(level.getServer());
        if (visits.year.visit.isPresent()) {
            visits.set(level.getServer(), new Year(visits.year.when, true, Optional.empty()));
        }
        visits.dragon = null;
    }
}
