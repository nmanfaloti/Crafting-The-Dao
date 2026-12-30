package net.ctd.ctdmod.village.murim.furniture;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A piece of furniture, whose front is towards the one who places it. Its {@link Role} says what it is for. */
public class FurnitureBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** Villagers walk over what is no higher, in sixteenths of a block. */
    private static final double STEP = 3;

    private final Role role;
    private final Support support;
    private final Map<Direction, VoxelShape> shapes;
    private final boolean low;
    private final MapCodec<? extends FurnitureBlock> codec;

    public FurnitureBlock(Outline outline, Support support, Role role, Properties properties) {
        super(properties);
        this.role = role;
        this.support = support;
        this.shapes = shapes(outline);
        this.low = outline.top() <= STEP;
        this.codec = simpleCodec(p -> new FurnitureBlock(outline, support, role, p));
    }

    public FurnitureBlock(Outline outline, Role role, Properties properties) {
        this(outline, Support.NONE, role, properties);
    }

    static Map<Direction, VoxelShape> shapes(Outline outline) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        Direction.Plane.HORIZONTAL.forEach(front -> shapes.put(front, outline.towards(front)));
        return shapes;
    }

    public Role role() {
        return role;
    }

    @Override
    protected MapCodec<? extends FurnitureBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return support.holds(level, pos, state.getValue(FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos beside) {
        return side == support.side(state.getValue(FACING)) && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return low && type == PathComputationType.LAND;
    }

    // WHAT IT IS FOR

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return role.use(state, level, pos, player);
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide) {
            role.struck(state, level, pos, player.getDirection());
        }
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!level.isClientSide) {
            Vec3 flight = projectile.getDeltaMovement();
            role.struck(state, level, hit.getBlockPos(), Direction.getNearest(flight.x, 0, flight.z));
        }
    }

    // WHAT IT KEEPS

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return role.entity(pos, state);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int data) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity != null && entity.triggerEvent(event, data);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        Containers.dropContentsOnDestroy(state, newState, level, pos);
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof StorageEntity storage) {
            storage.checkOpeners();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return role instanceof Storing;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }
}
