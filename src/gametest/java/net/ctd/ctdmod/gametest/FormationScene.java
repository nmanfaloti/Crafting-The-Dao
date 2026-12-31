package net.ctd.ctdmod.gametest;

import java.util.*;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;

import net.ctd.ctdmod.blockentity.formation.*;
import net.ctd.ctdmod.core.definition.*;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.*;
import net.ctd.ctdmod.formation.guest.GuestActions;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.items.formation.FormationPlanItem;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * The world of one test of formations, where nothing is left to chance: the whole test runs within one tick of the
 * game, on a clock that starts at the same time and that only {@link #ticks} moves forward, and always at the same
 * place, while the game draws the one of each test. Closing it gives the clock back and removes everything.
 */
final class FormationScene implements AutoCloseable {
    /** Any time, as long as it is the same at each run. */
    private static final long START = 20_000;
    /** Any place, in the air and in the middle of a chunk. */
    private static final BlockPos ORIGIN = new BlockPos(1604, 100, 1604);
    /** What is emptied before a test: how far around the floor, and how high, in blocks. */
    private static final int ROOM = 6;
    private static final int HEADROOM = 24;
    /** Enough for the largest zone of the tests. */
    private static final int CHUNKS_AROUND = 2;

    final GameTestHelper h;
    final ServerLevel level;
    private final String name;
    private final long realTime;
    private final boolean realPvp;
    private final List<ServerPlayer> players = new ArrayList<>();
    private final List<Entity> mobs = new ArrayList<>();
    private final Set<BlockPos> cores = new LinkedHashSet<>();
    private final Set<BlockPos> parts = new LinkedHashSet<>();
    private long time = START;

    /**
     * Plays a test once the chunks are ready, however long the computer takes.
     *
     * @param name a short one, that no other test has
     */
    static void play(GameTestHelper h, String name, Consumer<FormationScene> test) {
        List<ChunkPos> around = ChunkPos.rangeClosed(new ChunkPos(ORIGIN), CHUNKS_AROUND).toList();
        around.forEach(chunk -> h.getLevel().setChunkForced(chunk.x, chunk.z, true));
        h.startSequence()
                .thenWaitUntil(() -> CombatGameTests.check(h, around.stream().allMatch(chunk -> h.getLevel().isPositionEntityTicking(chunk.getWorldPosition())), "chunks are loading"))
                .thenExecute(() -> {
                    try (FormationScene scene = new FormationScene(h, name)) {
                        test.accept(scene);
                    }
                })
                .thenSucceed();
    }

    private FormationScene(GameTestHelper h, String name) {
        this.h = h;
        this.name = name;
        level = h.getLevel();
        realTime = level.getGameTime();
        realPvp = level.getServer().isPvpAllowed();
        level.getServer().setPvpAllowed(true);
        setTime(START);
        // another test may have left something at this very place
        BlockPos.betweenClosedStream(ORIGIN.offset(-ROOM, 1, -ROOM), ORIGIN.offset(8 + ROOM, HEADROOM, 8 + ROOM)).filter(place -> !level.isEmptyBlock(place)).map(BlockPos::immutable).toList()
                .forEach(place -> level.setBlockAndUpdate(place, Blocks.AIR.defaultBlockState()));
        BlockPos.betweenClosed(ORIGIN.offset(0, 1, 0), ORIGIN.offset(8, 1, 8))
                .forEach(floor -> level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState()));
    }

    static ResourceKey<Formation> formation(String path) { return ResourceKey.create(CTDRegistries.FORMATION, id(path)); }
    static ResourceKey<FormationRune> rune(String path) { return ResourceKey.create(CTDRegistries.FORMATION_RUNE, id(path)); }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("ctdmod", path); }

    /** A player in survival who knows every formation, over a block of the scene, who can be hurt. Not the mock one: they all have the same name. */
    ServerPlayer player(String role, FormationLevel mastery, BlockPos at) {
        String full = name + "_" + role;
        GameProfile profile = new GameProfile(UUIDUtil.createOfflinePlayerUUID(full), full);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, profile, cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        players.add(p);
        p.removeData(CTDAttachments.INVITATIONS); // The world may be the one of the last run
        p.setGameMode(GameType.SURVIVAL);
        p.setHealth(p.getMaxHealth());
        CombatGameTests.unprotected(p);
        FormationProgress.setLevel(p, mastery);
        FormationKnowledge.set(p, level.registryAccess().registryOrThrow(CTDRegistries.FORMATION).registryKeySet());
        p.setPos(over(at));
        return p;
    }

    /** A creature that does nothing by itself. */
    <T extends Mob> T mob(EntityType<T> type, BlockPos at) {
        T mob = type.create(level);
        mob.setPos(over(at));
        mob.setNoAi(true);
        level.addFreshEntity(mob);
        mobs.add(mob);
        return mob;
    }

    /** Where a block of the scene is in the world. */
    BlockPos at(BlockPos block) { return ORIGIN.offset(block); }

    private Vec3 over(BlockPos at) { return Vec3.atBottomCenterOf(ORIGIN.offset(at)); }

    /** A core with its plan, its flags and this many crystals, turned off. */
    FormationCoreEntity build(ServerPlayer owner, ResourceKey<Formation> formation, BlockPos at, int radius, int crystals) {
        FormationCoreEntity entity = core(owner, formation, at);
        BlockPos core = entity.getBlockPos();
        flags(core, radius).forEach(flag -> level.setBlockAndUpdate(flag, CTDBlocks.FORMATION_FLAG.block().defaultBlockState()));
        parts.addAll(flags(core, radius));
        if (crystals > 0) entity.insert(CTDItems.SPIRIT_CRYSTAL.stack(crystals), owner);
        return entity;
    }

    /** Only a core with its plan. */
    FormationCoreEntity core(ServerPlayer owner, ResourceKey<Formation> formation, BlockPos at) {
        BlockPos core = ORIGIN.offset(at);
        level.setBlockAndUpdate(core, CTDBlocks.FORMATION_CORE.block().defaultBlockState());
        cores.add(core);
        FormationCoreEntity entity = (FormationCoreEntity) level.getBlockEntity(core);
        entity.runner().setOwner(owner);
        entity.insert(FormationPlanItem.planOf(formation), owner);
        return entity;
    }

    static List<BlockPos> flags(BlockPos core, int radius) { return new FormationShape(core, radius).corners(); }

    /** The same, turned on. */
    FormationRunner run(ServerPlayer owner, ResourceKey<Formation> formation, BlockPos at, int radius) {
        FormationRunner runner = build(owner, formation, at, radius, 4).runner();
        runner.toggle(owner);
        CombatGameTests.check(h, runner.isActive(), formation.location() + " starts, " + runner.problem());
        return runner;
    }

    /** Draws runes in the first places of a running formation, instead of those that were there. */
    @SafeVarargs
    final void runes(FormationRunner runner, ResourceKey<FormationRune>... runes) {
        List<BlockPos> slots = runner.shape().runeSlots();
        for (int i = 0; i < slots.size(); i++) {
            level.setBlockAndUpdate(slots.get(i), Blocks.AIR.defaultBlockState());
            if (i < runes.length) {
                level.setBlockAndUpdate(slots.get(i), CTDBlocks.ELEMENTAL_RUNE.get().defaultBlockState());
                ((ElementalRuneEntity) level.getBlockEntity(slots.get(i))).setRune(runes[i]);
            }
        }
        parts.addAll(slots);
        ticks(20);
    }

    /** Time passes for the formations, and for nothing else. */
    void ticks(int count) {
        for (int i = 0; i < count; i++) {
            setTime(++time);
            for (BlockPos core : cores) if (level.getBlockEntity(core) instanceof FormationCoreEntity entity) entity.serverTick();
        }
    }

    private void setTime(long now) { ((ServerLevelData) level.getLevelData()).setGameTime(now); }

    /** Takes the formations away, but not the players nor the creatures. */
    void clear() {
        for (BlockPos core : cores) {
            if (level.getBlockEntity(core) instanceof FormationCoreEntity entity) entity.runner().deactivate();
            level.removeBlockEntity(core); // Drops nothing
            level.setBlockAndUpdate(core, Blocks.AIR.defaultBlockState());
        }
        parts.forEach(part -> level.setBlockAndUpdate(part, Blocks.AIR.defaultBlockState()));
        cores.clear();
        parts.clear();
    }

    @Override
    public void close() {
        clear();
        mobs.forEach(Entity::discard);
        players.forEach(owner -> players.forEach(guest -> GuestActions.remove(owner, guest.getUUID())));
        players.forEach(level.getServer().getPlayerList()::remove);
        level.getServer().setPvpAllowed(realPvp);
        setTime(realTime);
    }
}
