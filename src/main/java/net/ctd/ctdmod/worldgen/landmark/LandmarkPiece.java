package net.ctd.ctdmod.worldgen.landmark;

import net.ctd.ctdmod.core.definition.CTDLandmarks;
import net.ctd.ctdmod.worldgen.land.LandNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** A building made by tools/builds.py. Its walls and its posts go down to the ground, whatever its slope. */
public class LandmarkPiece extends TemplateStructurePiece {
    private static final int DEEPEST = 48;
    /** Under these layers of bricks, plain rock. */
    private static final int MASONRY = 3;
    private final Direction front;
    private final boolean rooted;

    private LandmarkPiece(StructureTemplateManager templates, ResourceLocation template, BlockPos corner, Direction front, boolean rooted) {
        super(CTDLandmarks.BUILDING.get(), 0, templates, template, template.toString(), settings(templates, template, front), corner);
        this.front = front;
        this.rooted = rooted;
    }

    public LandmarkPiece(StructureTemplateManager templates, CompoundTag tag) {
        super(CTDLandmarks.BUILDING.get(), tag, templates, template -> settings(templates, template, Direction.from2DDataValue(tag.getInt("Front"))));
        front = Direction.from2DDataValue(tag.getInt("Front"));
        rooted = tag.getBoolean("Rooted");
    }

    /** @param at the ground under its middle @param front where its south side will look */
    static LandmarkPiece of(StructureTemplateManager templates, ResourceLocation template, BlockPos at, Direction front, boolean rooted) {
        return new LandmarkPiece(templates, template, at.subtract(middle(templates, template)), front, rooted);
    }

    private static BlockPos middle(StructureTemplateManager templates, ResourceLocation template) {
        Vec3i size = templates.getOrCreate(template).getSize();
        return new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
    }

    private static StructurePlaceSettings settings(StructureTemplateManager templates, ResourceLocation template, Direction front) {
        Rotation turn = switch (front) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
        return new StructurePlaceSettings().setRotation(turn).setRotationPivot(middle(templates, template));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putInt("Front", front.get2DDataValue());
        tag.putBoolean("Rooted", rooted);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        super.postProcess(level, structures, generator, random, box, chunk, pivot);
        if (!rooted) {
            return;
        }
        for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                BlockPos base = new BlockPos(x, templatePosition.getY(), z);
                BlockState state = level.getBlockState(base);
                if (state.is(BlockTags.LOGS) || state.is(BlockTags.STONE_BRICKS) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.POLISHED_BLACKSTONE_BRICKS)) {
                    root(level, base, state);
                }
            }
        }
    }

    static void root(WorldGenLevel level, BlockPos base, BlockState state) {
        for (int down = 1; down <= DEEPEST && !level.getBlockState(base.below(down)).isSolid(); down++) {
            BlockPos at = base.below(down);
            level.setBlock(at, down > MASONRY && state.is(BlockTags.STONE_BRICKS) ? LandNoise.cliff(at, 0) : state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void handleDataMarker(String name, BlockPos at, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
        // None is used
    }
}
