package net.ctd.ctdmod.client.render.formation.phantom;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.phantom.PhantomBlocks;
import net.ctd.ctdmod.formation.phantom.PhantomWallEffect;
import net.ctd.ctdmod.formation.phantom.PhantomWalls;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Puts the phantom blocks in the copy of the world this client has, so that the game draws them as any other block, and
 * takes away those the player comes close to. They are never solid, see {@link #isPhantom}.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PhantomWorld {
    /** The clients are told, but the neighbors do not change. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** The neighbors a block can look at to know how it stands. */
    private static final int NEIGHBORHOOD = 2;

    /** The phantom blocks of a formation. */
    static final class Wall {
        private final Map<BlockPos, PhantomCell> cells = new HashMap<>();
        private Map<BlockPos, BlockState> blocks = Map.of();
        private AABB bounds = new AABB(BlockPos.ZERO);
        /** Those that vanish or come back now, drawn by hand. */
        private final List<PhantomCell> fading = new ArrayList<>();
        /** All of them together, while they are only drawn. */
        private final PhantomMesh mesh = new PhantomMesh();
        /** Whether nothing changes until the player moves. */
        private boolean still;
        /** Whether some blocks vanished. */
        private boolean open;
        /** Where the player was close to blocks when they were last looked at. */
        private AABB near = bounds;
        /** Whether the player of this client places its blocks now: they are then only drawn. */
        private boolean placing;

        Collection<PhantomCell> cells() {
            return cells.values();
        }

        AABB bounds() {
            return bounds;
        }

        List<PhantomCell> fading() {
            return fading;
        }

        PhantomMesh mesh() {
            return mesh;
        }

        @Nullable
        PhantomCell cellAt(BlockPos pos) {
            return cells.get(pos);
        }

        boolean isPlacing() {
            return placing;
        }
    }

    private static final Map<ActiveFormation, Wall> WALLS = new HashMap<>();
    private static final Long2ObjectOpenHashMap<PhantomCell> CELLS = new Long2ObjectOpenHashMap<>();
    private static Optional<Map.Entry<ActiveFormation, Wall>> placed = Optional.empty();
    @Nullable
    private static ClientLevel level;

    private PhantomWorld() {
    }

    // WHAT IS THERE

    static Map<ActiveFormation, Wall> walls() {
        return WALLS;
    }

    @Nullable
    static PhantomCell cellAt(BlockPos pos) {
        return CELLS.isEmpty() ? null : CELLS.get(pos.asLong());
    }

    /** Whether the block of the client at a position is not there for the server. Anything goes through it. */
    public static boolean isPhantom(BlockPos pos) {
        PhantomCell cell = cellAt(pos);
        return cell != null && cell.placed;
    }

    /** The wall whose blocks the player of this client places now, with its formation. */
    static Optional<Map.Entry<ActiveFormation, Wall>> placedByPlayer() {
        return placed;
    }

    /**
     * Called when the server tells what is at a position, before the client puts it there.
     *
     * @return whether a phantom block has to stay there
     */
    public static boolean keepsAfter(BlockPos pos, BlockState real) {
        PhantomCell cell = cellAt(pos);
        if (cell == null) {
            return false;
        }
        cell.real = real;
        if (cell.placed && !PhantomWalls.hasRoom(real)) {
            cell.placed = false;
        }
        wake(cell.pos);
        return cell.placed;
    }

    private static void wake(BlockPos pos) {
        for (Wall wall : WALLS.values()) {
            if (wall.cells.containsKey(pos)) {
                wall.still = false;
            }
        }
    }

    // FOLLOWING THE FORMATIONS

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != level) {
            WALLS.values().forEach(wall -> wall.mesh.close());
            WALLS.clear();
            CELLS.clear();
            placed = Optional.empty();
            level = minecraft.level;
        }
        if (level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        Set<ActiveFormation> formations = FormationGuard.in(level);
        if (formations.isEmpty() && WALLS.isEmpty()) {
            return;
        }
        WALLS.entrySet().removeIf(entry -> {
            boolean gone = !formations.contains(entry.getKey()) || PhantomWalls.effectOf(entry.getKey()).isEmpty();
            if (gone) {
                entry.getValue().cells.values().forEach(PhantomWorld::remove);
                entry.getValue().mesh.close();
            }
            return gone;
        });
        placed = Optional.empty();
        for (ActiveFormation formation : formations) {
            PhantomWalls.effectOf(formation).ifPresent(effect -> follow(formation, effect, minecraft.player));
        }
    }

    private static void follow(ActiveFormation formation, PhantomWallEffect effect, Player player) {
        Wall wall = WALLS.computeIfAbsent(formation, key -> new Wall());
        Map<BlockPos, BlockState> blocks = effect.shownBy(formation);
        long time = level.getGameTime();
        if (blocks != wall.blocks) {
            change(wall, blocks, time);
        }
        boolean placing = PhantomBlocks.of(formation).isPlacedBy(player);
        if (placing != wall.placing) {
            wall.placing = placing;
            wall.still = false;
            wall.mesh.close();
        }
        if (placing) {
            placed = Optional.of(Map.entry(formation, wall));
            if (wall.still) {
                return;
            }
        }
        int distance = effect.distanceFor(formation, player);
        AABB body = PhantomWalls.bodyOf(player);
        // Where they will be at the next tick, for a block not to be seen from inside
        AABB near = body.expandTowards(player.getDeltaMovement()).inflate(distance);
        if (wall.still && (near.equals(wall.near) || !wall.open && !near.intersects(wall.bounds))) {
            return;
        }
        AABB far = body.inflate(distance + PhantomWalls.RETURN);
        wall.near = near;
        wall.open = false;
        wall.fading.clear();
        for (PhantomCell cell : wall.cells.values()) {
            update(cell, placing, near, far, time);
            wall.open |= cell.vanished;
            if (!placing && cell.isFading(time)) {
                wall.fading.add(cell);
            }
        }
        wall.still = wall.fading.isEmpty();
    }

    private static void update(PhantomCell cell, boolean placing, AABB near, AABB far, long time) {
        boolean vanished = !placing && (touches(near, cell.pos) || cell.vanished && touches(far, cell.pos));
        if (vanished != cell.vanished) {
            cell.setVanished(vanished, time);
        }
        boolean wanted = !vanished && !placing && !cell.isFading(time);
        if (wanted != cell.placed) {
            if (wanted) {
                put(cell);
            } else {
                takeAway(cell);
            }
        }
    }

    private static boolean touches(AABB box, BlockPos pos) {
        return box.intersects(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
    }

    private static void change(Wall wall, Map<BlockPos, BlockState> blocks, long time) {
        wall.cells.values().removeIf(cell -> {
            boolean gone = blocks.get(cell.pos) != cell.state;
            if (gone) {
                remove(cell);
            }
            return gone;
        });
        List<BlockPos> added = new ArrayList<>(blocks.keySet());
        added.removeIf(pos -> wall.cells.containsKey(pos) || CELLS.containsKey(pos.asLong()));
        for (BlockPos pos : added) {
            PhantomCell cell = new PhantomCell(pos, blocks.get(pos), level.getBlockState(pos), time);
            wall.cells.put(pos, cell);
            CELLS.put(pos.asLong(), cell);
        }
        wall.blocks = blocks;
        wall.bounds = blocks.keySet().stream().map(AABB::new).reduce(AABB::minmax)
                .orElse(new AABB(BlockPos.ZERO));
        wall.still = false;
        wall.mesh.markOutdated();
    }

    // THE COPY OF THE WORLD

    private static void put(PhantomCell cell) {
        if (level.isLoaded(cell.pos) && PhantomWalls.hasRoom(cell.real)) {
            cell.placed = true;
            level.setBlock(cell.pos, cell.state, FLAGS);
        }
    }

    private static void takeAway(PhantomCell cell) {
        cell.placed = false;
        if (level.isLoaded(cell.pos)) {
            level.setBlock(cell.pos, cell.real, FLAGS);
        }
    }

    private static void remove(PhantomCell cell) {
        if (cell.placed) {
            takeAway(cell);
        }
        CELLS.remove(cell.pos.asLong());
    }

    /** The server sent the chunk again, without the phantom blocks. */
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() == level) {
            forgetIn(event.getChunk().getPos(), cell -> cell.real = event.getChunk().getBlockState(cell.pos));
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() == level) {
            forgetIn(event.getChunk().getPos(), cell -> { });
        }
    }

    private static void forgetIn(ChunkPos chunk, Consumer<PhantomCell> action) {
        for (Wall wall : WALLS.values()) {
            if (wall.bounds.maxX <= chunk.getMinBlockX() || wall.bounds.minX > chunk.getMaxBlockX()
                    || wall.bounds.maxZ <= chunk.getMinBlockZ() || wall.bounds.minZ > chunk.getMaxBlockZ()) {
                continue;
            }
            for (PhantomCell cell : wall.cells.values()) {
                if (SectionPos.blockToSectionCoord(cell.pos.getX()) == chunk.x
                        && SectionPos.blockToSectionCoord(cell.pos.getZ()) == chunk.z) {
                    cell.placed = false;
                    wall.still = false;
                    action.accept(cell);
                }
            }
        }
    }

    /**
     * Does something as if the phantom blocks around a position were in the world, even while they are only drawn.
     * Nothing else hears of it: the sections are put back at once.
     */
    static <T> T withBlocksAround(BlockPos center, Supplier<T> action) {
        List<PhantomCell> put = new ArrayList<>();
        BlockPos.betweenClosedStream(new AABB(center).inflate(NEIGHBORHOOD)).forEach(pos -> {
            PhantomCell cell = cellAt(pos);
            if (cell != null && !cell.placed && level.isLoaded(pos) && level.getBlockState(pos) == cell.real) {
                put.add(cell);
            }
        });
        put.forEach(cell -> setQuietly(cell.pos, cell.state));
        try {
            return action.get();
        } finally {
            put.forEach(cell -> setQuietly(cell.pos, cell.real));
        }
    }

    private static void setQuietly(BlockPos pos, BlockState state) {
        LevelChunkSection section = level.getChunk(pos).getSection(level.getSectionIndex(pos.getY()));
        section.setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state, false);
    }
}
