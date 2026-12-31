package net.ctd.ctdmod.village.murim.furniture;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cooks food as fast as a smoker. It smokes by its chimney. */
public class BrickStoveBlock extends AbstractFurnaceBlock {
    private static final MapCodec<BrickStoveBlock> CODEC = simpleCodec(BrickStoveBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = FurnitureBlock.shapes(Outline.box(0, 0, 0, 16, 14, 16).and(0.5, 14, 0, 5.5, 23, 3));
    /** The top of the chimney: to the left of the middle, behind it, and up, in blocks. */
    private static final double LEFT = 0.31;
    private static final double BEHIND = 0.42;
    private static final double UP = 1.45;
    private static final double CRACKLE = 0.1;

    public BrickStoveBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BrickStoveBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof BrickStoveEntity stove) {
            player.openMenu(stove);
            player.awardStat(Stats.INTERACT_WITH_SMOKER);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrickStoveEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createFurnaceTicker(level, type, CTDBlockEntities.BRICK_STOVE.get());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        Direction front = state.getValue(FACING);
        // To the left for whoever looks at the front
        Vec3 left = Vec3.atLowerCornerOf(front.getClockWise().getNormal());
        Vec3 chimney = Vec3.atBottomCenterOf(pos).add(left.scale(LEFT)).add(Vec3.atLowerCornerOf(front.getNormal()).scale(-BEHIND)).add(0, UP, 0);
        level.addParticle(ParticleTypes.SMOKE, chimney.x, chimney.y, chimney.z, 0, 0, 0);
        if (random.nextDouble() < CRACKLE) {
            level.playLocalSound(pos, SoundEvents.SMOKER_SMOKE, SoundSource.BLOCKS, 1, 1, false);
        }
    }

    /** The game takes what is not a full block for a way through. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
