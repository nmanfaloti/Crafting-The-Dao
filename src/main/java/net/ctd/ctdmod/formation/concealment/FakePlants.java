package net.ctd.ctdmod.formation.concealment;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.formation.rune.effect.GrowIllusionEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** The plants and the trees of a fake terrain, like those around it. Empty without the rune that makes them grow. */
record FakePlants(Optional<GrowIllusionEffect> rune) {
    /** How far around the zone it looks for plants to copy. */
    private static final int SEARCH_DISTANCE = 12;
    private static final int LEAVES_RADIUS = 2;
    private static final int LEAVES_LAYERS = 4;
    private static final int MIN_TRUNK = 4;
    private static final int TRUNK_VARIATION = 3;

    void grow(ServerLevel level, FakeTerrain terrain) {
        rune.ifPresent(effect -> new Growth(level, terrain).grow(effect));
    }

    private static final class Growth {
        private final ServerLevel level;
        private final FakeTerrain terrain;
        private final HiddenZone zone;
        /** Always the same in the same place. */
        private final RandomSource random;
        private final List<BlockState> plants = new ArrayList<>();
        private BlockState log = Blocks.OAK_LOG.defaultBlockState();
        private BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState();

        Growth(ServerLevel level, FakeTerrain terrain) {
            this.level = level;
            this.terrain = terrain;
            this.zone = terrain.zone();
            this.random = RandomSource.create(zone.core().asLong());
        }

        void grow(GrowIllusionEffect effect) {
            lookAround();
            for (int left = zone.side() * zone.side() / effect.blocksPerTree(); left >= 0; left--) {
                growTree();
            }
            for (int x = zone.minX(); x <= zone.maxX(); x++) {
                for (int z = zone.minZ(); z <= zone.maxZ(); z++) {
                    if (!zone.containsColumn(x, z)) {
                        continue;
                    }
                    int y = groundAt(x, z);
                    if (y < zone.top() && random.nextFloat() < effect.plantChance() && !plants.isEmpty()
                            && canGrowOn(x, y, z)) {
                        terrain.set(x, y + 1, z, plants.get(random.nextInt(plants.size())));
                    }
                }
            }
        }

        /** Finds the kinds of plants and of tree near the zone. */
        private void lookAround() {
            int closestTree = Integer.MAX_VALUE;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = zone.minX() - SEARCH_DISTANCE; x <= zone.maxX() + SEARCH_DISTANCE; x++) {
                for (int z = zone.minZ() - SEARCH_DISTANCE; z <= zone.maxZ() + SEARCH_DISTANCE; z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x),
                            SectionPos.blockToSectionCoord(z));
                    int distance = zone.distanceTo(x, z);
                    if (chunk == null || distance == 0) {
                        continue;
                    }
                    int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                    BlockState highest = chunk.getBlockState(pos.set(x, y, z));
                    if (highest.getBlock() instanceof BushBlock && !(highest.getBlock() instanceof DoublePlantBlock)
                            && chunk.getBlockState(pos.setY(y - 1)).is(BlockTags.DIRT)) {
                        plants.add(highest);
                    } else if (distance < closestTree && highest.is(BlockTags.LEAVES)) {
                        for (int down = y; down > y - 8; down--) {
                            BlockState wood = chunk.getBlockState(pos.setY(down));
                            if (wood.is(BlockTags.LOGS)) {
                                closestTree = distance;
                                leaves = highest;
                                log = wood;
                                break;
                            }
                        }
                    }
                }
            }
            if (plants.isEmpty()) {
                plants.add(Blocks.SHORT_GRASS.defaultBlockState());
            }
        }

        private int groundAt(int x, int z) {
            int y = zone.top();
            while (y > zone.bottom() && !FakeTerrain.isSolid(terrain.at(x, y, z))) {
                y--;
            }
            return y;
        }

        private boolean canGrowOn(int x, int y, int z) {
            return terrain.at(x, y, z).is(BlockTags.DIRT) && terrain.at(x, y + 1, z).isAir();
        }

        private boolean hasRoomForLeaves(int x, int z) {
            return zone.containsColumn(x - LEAVES_RADIUS, z - LEAVES_RADIUS)
                    && zone.containsColumn(x - LEAVES_RADIUS, z + LEAVES_RADIUS)
                    && zone.containsColumn(x + LEAVES_RADIUS, z - LEAVES_RADIUS)
                    && zone.containsColumn(x + LEAVES_RADIUS, z + LEAVES_RADIUS);
        }

        /** Grows a tree that stays whole in the zone, if there is room for it. */
        private void growTree() {
            int x = zone.minX() + random.nextInt(zone.side());
            int z = zone.minZ() + random.nextInt(zone.side());
            if (!hasRoomForLeaves(x, z)) {
                return;
            }
            int ground = groundAt(x, z);
            int top = ground + MIN_TRUNK + random.nextInt(TRUNK_VARIATION);
            if (top + 1 > zone.top() || !canGrowOn(x, ground, z)) {
                return;
            }
            for (int layer = 0; layer < LEAVES_LAYERS; layer++) {
                int y = top + 1 - layer;
                int radius = layer < 2 ? 1 : LEAVES_RADIUS;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        boolean corner = Math.abs(dx) == radius && Math.abs(dz) == radius;
                        if (!(corner && (layer == 0 || random.nextBoolean()))
                                && terrain.at(x + dx, y, z + dz).isAir()) {
                            terrain.set(x + dx, y, z + dz, leaves);
                        }
                    }
                }
            }
            for (int y = ground + 1; y <= top; y++) {
                terrain.set(x, y, z, log);
            }
        }
    }
}
