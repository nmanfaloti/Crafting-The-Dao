package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.BlockDefinition;
import net.ctd.ctdmod.core.definition.CTDMurim;
import net.ctd.ctdmod.village.murim.block.AwningBlock;
import net.ctd.ctdmod.village.murim.block.BracketBlock;
import net.ctd.ctdmod.village.murim.block.FramedPlasterBlock;
import net.ctd.ctdmod.village.murim.block.LanternStringBlock;
import net.ctd.ctdmod.village.murim.block.PillarBlock;
import net.ctd.ctdmod.village.murim.block.RakedBlock;
import net.ctd.ctdmod.village.murim.block.RidgeEndBlock;
import net.ctd.ctdmod.village.murim.block.SectBannerBlock;
import net.ctd.ctdmod.village.murim.block.SignboardBlock;
import net.ctd.ctdmod.village.murim.block.SlidingDoorBlock;
import net.ctd.ctdmod.village.murim.block.StoneLanternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The blocks of the murim villages: what they drop, how they are made, how they are placed and how the door slides. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class MurimBlockGameTests {
    private static final BlockPos POS = new BlockPos(3, 2, 3);
    /** What one climbs without a jump. */
    private static final double STEP = 0.6;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    /** The state the block takes when placed against this side of what is behind it, seen in the way of `look`. */
    private static BlockState placed(GameTestHelper h, Block block, BlockPos pos, Direction side, Direction look, boolean sneaking, double height) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(look.toYRot());
        player.setShiftKeyDown(sneaking);
        BlockPos at = h.absolutePos(pos);
        // Clicked from inside the place itself, so that the block goes there
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at).relative(side.getOpposite(), 0.5).add(0, height - 0.5, 0), side, at, true);
        return block.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit));
    }

    private static int count(List<ItemStack> drops, Block block) {
        return drops.stream().filter(stack -> stack.is(block.asItem())).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty")
    public static void everyBlockDropsItself(GameTestHelper h) {
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        for (BlockDefinition<?> definition : CTDMurim.all()) {
            Block block = definition.block();
            BlockState state = block.defaultBlockState();
            check(h, count(Block.getDrops(state, h.getLevel(), h.absolutePos(POS), null, null, tool), block) == 1, definition.id() + " does not drop itself");
        }
        BlockState slab = CTDMurim.GRAY_ROOF.slab.block().defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE);
        check(h, count(Block.getDrops(slab, h.getLevel(), h.absolutePos(POS), null, null, tool), slab.getBlock()) == 2, "a double slab does not drop two");
        BlockState top = CTDMurim.LATTICE_DOOR.block().defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        check(h, Block.getDrops(top, h.getLevel(), h.absolutePos(POS), null, null, tool).isEmpty(), "a door drops twice");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void allButBannersAreCrafted(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        Set<Item> made = h.getLevel().getRecipeManager().getRecipes().stream().map(recipe -> recipe.value().getResultItem(registries).getItem()).collect(Collectors.toSet());
        for (BlockDefinition<?> definition : CTDMurim.all()) {
            boolean banner = definition.block() instanceof SectBannerBlock;
            check(h, made.contains(definition.asItem()) != banner, definition.id() + (banner ? " can be crafted" : " cannot be crafted"));
        }
        h.succeed();
    }

    /** A tool digs each of them faster than the hand, but for cloth. */
    @GameTest(template = "empty")
    public static void tilesNeedAPickaxe(GameTestHelper h) {
        for (BlockDefinition<?> definition : CTDMurim.all()) {
            BlockState state = definition.block().defaultBlockState();
            check(h, !state.requiresCorrectToolForDrops() || state.is(BlockTags.MINEABLE_WITH_PICKAXE), definition.id() + " can never be dug");
        }
        check(h, CTDMurim.GRAY_ROOF.eave.block().defaultBlockState().requiresCorrectToolForDrops(), "tiles are dug by hand");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eavesTurnTheCorner(GameTestHelper h) {
        Block eave = CTDMurim.GRAY_ROOF.eave.block();
        // A roof whose south side and west side meet: the south eave faces north, the west one faces east
        h.setBlock(POS.north(), eave.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        BlockState corner = placed(h, eave, POS, Direction.UP, Direction.NORTH, false, 0);
        check(h, corner.getValue(StairBlock.FACING) == Direction.NORTH && corner.getValue(StairBlock.SHAPE) == StairsShape.OUTER_RIGHT, "the corner is " + corner);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void slopesAreWalkedWithoutJumping(GameTestHelper h) {
        BlockState steep = CTDMurim.GRAY_ROOF.slope.block().defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        BlockState gentle = CTDMurim.GRAY_ROOF.gentleSlope.block().defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
        double[] steepTops = tops(h, steep);
        double[] low = tops(h, gentle.setValue(StairBlock.HALF, Half.BOTTOM));
        double[] high = tops(h, gentle.setValue(StairBlock.HALF, Half.TOP));
        check(h, steepTops[15] == 1 && steepTops[0] <= 0.25, "the steep slope does not rise by a block");
        check(h, low[15] == 0.5 && high[0] <= 0.625 && high[15] == 1, "the two halves of the gentle slope do not meet");
        for (double[] tops : List.of(steepTops, low, high)) {
            for (int i = 1; i < 16; i++) {
                check(h, tops[i] >= tops[i - 1] && tops[i] - tops[i - 1] <= 0.25, "a step too high");
            }
        }
        BlockState upsideDown = placed(h, steep.getBlock(), POS, Direction.DOWN, Direction.NORTH, false, 1);
        check(h, upsideDown.getValue(StairBlock.HALF) == Half.BOTTOM, "a steep slope hangs upside down");
        h.succeed();
    }

    /** The height of the state, from west to east. */
    private static double[] tops(GameTestHelper h, BlockState state) {
        double[] tops = new double[16];
        for (AABB box : state.getCollisionShape(h.getLevel(), h.absolutePos(POS)).toAabbs()) {
            for (int i = 0; i < 16; i++) {
                double x = (i + 0.5) / 16;
                if (box.minX < x && box.maxX > x) {
                    tops[i] = Math.max(tops[i], box.maxY);
                }
            }
        }
        return tops;
    }

    private static void door(GameTestHelper h, DoorHingeSide hinge) {
        BlockState door = CTDMurim.LATTICE_DOOR.block().defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HINGE, hinge);
        h.setBlock(POS.below(), Blocks.STONE);
        h.setBlock(POS, door);
        h.setBlock(POS.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void is(GameTestHelper h, boolean open, boolean sliding) {
        for (BlockPos half : List.of(POS, POS.above())) {
            BlockState state = h.getBlockState(half);
            check(h, state.getValue(DoorBlock.OPEN) == open && state.getValue(SlidingDoorBlock.SLIDING) == sliding, "expected open " + open + " sliding " + sliding + ", found " + state);
        }
    }

    @GameTest(template = "empty")
    public static void doorSlidesThenRests(GameTestHelper h) {
        door(h, DoorHingeSide.LEFT);
        check(h, DoorBlock.isWoodenDoor(h.getBlockState(POS)) && h.getBlockState(POS).is(BlockTags.WOODEN_DOORS), "villagers do not know this door");
        SlidingDoorBlock block = CTDMurim.LATTICE_DOOR.block();
        block.setOpen(null, h.getLevel(), h.getBlockState(POS), h.absolutePos(POS), true);
        is(h, true, true);
        BlockState open = h.getBlockState(POS);
        check(h, SlidingDoorBlock.way(open) == Direction.NORTH, "it slides " + SlidingDoorBlock.way(open));
        AABB left = open.getCollisionShape(h.getLevel(), h.absolutePos(POS)).bounds();
        check(h, left.maxZ <= 3 / 16.0, "the open door is in the way");
        h.runAfterDelay(SlidingDoorBlock.SLIDE + 1, () -> {
            is(h, true, false);
            h.useBlock(POS.above());
            is(h, false, true);
        });
        h.runAfterDelay(2 * SlidingDoorBlock.SLIDE + 3, () -> {
            is(h, false, false);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void doorObeysRedstone(GameTestHelper h) {
        door(h, DoorHingeSide.RIGHT);
        h.setBlock(POS.east(), Blocks.REDSTONE_BLOCK);
        is(h, true, true);
        check(h, SlidingDoorBlock.way(h.getBlockState(POS)) == Direction.SOUTH, "it goes to the wrong side");
        h.runAfterDelay(SlidingDoorBlock.SLIDE + 1, () -> {
            is(h, true, false);
            h.setBlock(POS.east(), Blocks.AIR);
            is(h, false, true);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void awningsGoOnWithTheirSlope(GameTestHelper h) {
        Block awning = CTDMurim.AWNINGS.get(0).block();
        h.setBlock(POS.north(), Blocks.STONE);
        // Set against the south side of the wall, at the top
        BlockState high = placed(h, awning, POS, Direction.SOUTH, Direction.NORTH, false, 0.9);
        check(h, high.getValue(AwningBlock.FACING) == Direction.NORTH && high.getValue(AwningBlock.HALF) == Half.TOP && high.getValue(AwningBlock.VALANCE), "against the wall: " + high);
        h.setBlock(POS, high);
        BlockState low = placed(h, awning, POS.south(), Direction.SOUTH, Direction.NORTH, false, 0.9);
        check(h, low.getValue(AwningBlock.FACING) == Direction.NORTH && low.getValue(AwningBlock.HALF) == Half.BOTTOM, "the slope does not go on: " + low);
        h.setBlock(POS.south(), low);
        check(h, !h.getBlockState(POS).getValue(AwningBlock.VALANCE) && h.getBlockState(POS.south()).getValue(AwningBlock.VALANCE), "the hem is not at the edge");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void signsHoldToTheirWall(GameTestHelper h) {
        SignboardBlock sign = CTDMurim.SIGNS.get(0).block();
        check(h, placed(h, sign, POS, Direction.EAST, Direction.WEST, false, 0.5) == null, "a sign holds to nothing");
        h.setBlock(POS.west(), Blocks.STONE);
        BlockState flat = placed(h, sign, POS, Direction.EAST, Direction.WEST, false, 0.5);
        BlockState hanging = placed(h, sign, POS, Direction.EAST, Direction.WEST, true, 0.5);
        check(h, !flat.getValue(SignboardBlock.HANGING) && sign.swinging(flat) == null, "the flat sign is " + flat);
        check(h, hanging.getValue(SignboardBlock.HANGING) && hanging.getValue(SignboardBlock.FACING) == Direction.EAST, "the hanging sign is " + hanging);
        h.setBlock(POS, hanging);
        check(h, h.getLevel().getBlockEntity(h.absolutePos(POS)) != null, "the hanging sign cannot swing");
        h.setBlock(POS.west(), Blocks.AIR);
        h.assertBlockPresent(Blocks.AIR, POS);
        h.succeed();
    }

    /** No gap between the string and its posts, whichever comes first. */
    @GameTest(template = "empty")
    public static void theStringIsTiedToItsPosts(GameTestHelper h) {
        Block string = CTDMurim.LANTERN_STRING.block();
        Block post = CTDMurim.MURIM_WOOD.fence.block();
        h.setBlock(POS.west(), post);
        h.setBlock(POS, placed(h, string, POS, Direction.EAST, Direction.WEST, false, 0.5));
        tied(h, h.getBlockState(POS), Direction.Axis.X, true, false);
        h.setBlock(POS.east(), post);
        tied(h, h.getBlockState(POS), Direction.Axis.X, true, true);
        h.setBlock(POS.east(), string);
        tied(h, h.getBlockState(POS), Direction.Axis.X, true, false);
        BlockState state = h.getBlockState(POS);
        // The west turns to the north, then to the east
        tied(h, state.rotate(Rotation.CLOCKWISE_90), Direction.Axis.Z, true, false);
        tied(h, state.rotate(Rotation.CLOCKWISE_180), Direction.Axis.X, false, true);
        tied(h, state.rotate(Rotation.COUNTERCLOCKWISE_90), Direction.Axis.Z, false, true);
        tied(h, state.mirror(Mirror.FRONT_BACK), Direction.Axis.X, false, true);
        h.succeed();
    }

    private static void tied(GameTestHelper h, BlockState state, Direction.Axis axis, boolean start, boolean end) {
        check(h, state.getValue(LanternStringBlock.AXIS) == axis && state.getValue(LanternStringBlock.START) == start && state.getValue(LanternStringBlock.END) == end,
                "the string should be along " + axis + ", tied " + start + " and " + end + ": " + state);
    }

    @GameTest(template = "empty")
    public static void stringBannerAndRidgeFollowWhereTheyArePlaced(GameTestHelper h) {
        Block string = CTDMurim.LANTERN_STRING.block();
        BlockState first = placed(h, string, POS, Direction.EAST, Direction.WEST, false, 0.5);
        h.setBlock(POS, first);
        BlockState second = placed(h, string, POS.east(), Direction.EAST, Direction.WEST, false, 0.5);
        check(h, first.getValue(LanternStringBlock.AXIS) == Direction.Axis.X && first.getValue(LanternStringBlock.LANTERN) && !second.getValue(LanternStringBlock.LANTERN), "one lantern out of two: " + first + second);

        Block banner = CTDMurim.BANNERS.get(0).block();
        BlockState wall = placed(h, banner, POS, Direction.SOUTH, Direction.NORTH, false, 0.5);
        BlockState mast = placed(h, banner, POS, Direction.UP, Direction.NORTH, true, 0);
        check(h, !wall.getValue(SectBannerBlock.MAST) && !wall.getValue(SectBannerBlock.GREAT) && wall.getValue(SectBannerBlock.FACING) == Direction.SOUTH, "on a wall: " + wall);
        check(h, mast.getValue(SectBannerBlock.MAST) && mast.getValue(SectBannerBlock.GREAT) && mast.getValue(SectBannerBlock.FACING) == Direction.SOUTH, "on a mast: " + mast);

        h.setBlock(POS, CTDMurim.GRAY_ROOF.ridge.block());
        BlockState end = placed(h, CTDMurim.GRAY_ROOF.ridgeEnd.block(), POS.west(), Direction.UP, Direction.NORTH, false, 0);
        check(h, end.getValue(RidgeEndBlock.FACING) == Direction.WEST, "the end of the ridge does not leave it: " + end);
        h.succeed();
    }

    /** No gap beside a post: a window, a door and a fence hold to it, whichever comes first. */
    @GameTest(template = "empty")
    public static void postsCloseTheWall(GameTestHelper h) {
        Block post = CTDMurim.MURIM_WOOD.pillar.block();
        h.setBlock(POS, post);
        h.setBlock(POS.east(), placed(h, CTDMurim.SQUARE_LATTICE.block(), POS.east(), Direction.UP, Direction.NORTH, false, 0));
        check(h, h.getBlockState(POS.east()).getValue(BlockStateProperties.WEST), "the window does not reach the post");
        h.setBlock(POS.west(), CTDMurim.LATTICE_DOOR.block().defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH));
        h.setBlock(POS.south(), placed(h, CTDMurim.MURIM_WOOD.balustrade.block(), POS.south(), Direction.UP, Direction.NORTH, false, 0));
        check(h, h.getBlockState(POS.south()).getValue(BlockStateProperties.NORTH), "the balustrade does not reach the post");
        joints(h, h.getBlockState(POS), PillarBlock.Joint.NONE, PillarBlock.Joint.RAIL, PillarBlock.Joint.WALL, PillarBlock.Joint.WALL);
        joints(h, h.getBlockState(POS).rotate(Rotation.CLOCKWISE_90), PillarBlock.Joint.WALL, PillarBlock.Joint.WALL, PillarBlock.Joint.RAIL, PillarBlock.Joint.NONE);
        // Placed last, it finds them there
        h.setBlock(POS, Blocks.AIR);
        joints(h, placed(h, post, POS, Direction.UP, Direction.NORTH, false, 0), PillarBlock.Joint.NONE, PillarBlock.Joint.RAIL, PillarBlock.Joint.WALL, PillarBlock.Joint.WALL);
        // Lying, or beside another post, it stays round
        joints(h, placed(h, post, POS, Direction.EAST, Direction.WEST, false, 0.5), PillarBlock.Joint.NONE, PillarBlock.Joint.NONE, PillarBlock.Joint.NONE, PillarBlock.Joint.NONE);
        h.setBlock(POS, post);
        h.setBlock(POS.east(), post);
        check(h, h.getBlockState(POS).getValue(PillarBlock.JOINTS.get(Direction.EAST)) == PillarBlock.Joint.NONE, "two posts are joined");
        h.succeed();
    }

    private static void joints(GameTestHelper h, BlockState post, PillarBlock.Joint north, PillarBlock.Joint south, PillarBlock.Joint west, PillarBlock.Joint east) {
        boolean ok = post.getValue(PillarBlock.JOINTS.get(Direction.NORTH)) == north && post.getValue(PillarBlock.JOINTS.get(Direction.SOUTH)) == south
                && post.getValue(PillarBlock.JOINTS.get(Direction.WEST)) == west && post.getValue(PillarBlock.JOINTS.get(Direction.EAST)) == east;
        check(h, ok, "the post is " + post);
    }

    @GameTest(template = "empty")
    public static void theFrameGoesAroundTheWall(GameTestHelper h) {
        Block white = CTDMurim.FRAMED_WHITE_PLASTER.block();
        h.setBlock(POS, white);
        h.setBlock(POS.above(), CTDMurim.FRAMED_OCHRE_PLASTER.block());
        h.setBlock(POS.east(), placed(h, white, POS.east(), Direction.UP, Direction.NORTH, false, 0));
        BlockState first = h.getBlockState(POS);
        check(h, h.getBlockState(POS.east()).getValue(FramedPlasterBlock.JOINED.get(Direction.WEST)), "a new block does not see the wall");
        for (Direction side : Direction.values()) {
            check(h, first.getValue(FramedPlasterBlock.JOINED.get(side)) == (side == Direction.EAST), "the frame is " + first);
        }
        check(h, first.rotate(Rotation.CLOCKWISE_90).getValue(FramedPlasterBlock.JOINED.get(Direction.SOUTH)), "the frame does not turn with the wall");
        h.setBlock(POS.east(), Blocks.AIR);
        check(h, !h.getBlockState(POS).getValue(FramedPlasterBlock.JOINED.get(Direction.EAST)), "the frame stays open");
        h.succeed();
    }

    /** What the item does to the block at POS, held by someone who looks to the east. */
    private static void use(GameTestHelper h, Item item) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(Direction.EAST.toYRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        BlockPos at = h.absolutePos(POS);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
    }

    @GameTest(template = "empty")
    public static void sandIsRakedAndSmoothed(GameTestHelper h) {
        for (BlockDefinition<RakedBlock> raked : List.of(CTDMurim.ZEN_SAND, CTDMurim.ZEN_GRAVEL)) {
            h.setBlock(POS, raked.block());
            for (RakedBlock.Pattern pattern : List.of(RakedBlock.Pattern.STRAIGHT, RakedBlock.Pattern.CURVE, RakedBlock.Pattern.WAVES, RakedBlock.Pattern.STRAIGHT)) {
                use(h, Items.WOODEN_HOE);
                BlockState state = h.getBlockState(POS);
                check(h, state.is(raked.block()) && state.getValue(RakedBlock.PATTERN) == pattern && state.getValue(RakedBlock.FACING) == Direction.EAST, "expected " + pattern + ", found " + state);
            }
            use(h, Items.WOODEN_SHOVEL);
            check(h, h.getBlockState(POS).getValue(RakedBlock.PATTERN) == RakedBlock.Pattern.SMOOTH, "a shovel does not smooth it");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void stoneLanternIsLitAndPutOut(GameTestHelper h) {
        h.setBlock(POS, CTDMurim.STONE_LANTERN.block());
        lit(h, false);
        use(h, Items.FLINT_AND_STEEL);
        lit(h, true);
        h.assertBlockPresent(Blocks.AIR, POS.above());
        use(h, Items.WOODEN_SHOVEL);
        lit(h, false);
        use(h, Items.FIRE_CHARGE);
        lit(h, true);
        h.useBlock(POS);
        lit(h, false);
        h.succeed();
    }

    private static void lit(GameTestHelper h, boolean lit) {
        BlockState state = h.getBlockState(POS);
        check(h, state.getValue(StoneLanternBlock.LIT) == lit && state.getLightEmission(h.getLevel(), h.absolutePos(POS)) > 0 == lit, "expected lit " + lit + ", found " + state);
    }

    @GameTest(template = "empty")
    public static void bracketsFencesAndGatesHoldTogether(GameTestHelper h) {
        CTDMurim.Wood wood = CTDMurim.RED_LACQUER;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState bracket = placed(h, wood.bracket.block(), POS, side, side.getOpposite(), false, 0.5);
            check(h, bracket.getValue(BracketBlock.FACING) == side, "the bracket does not leave its post: " + bracket);
        }
        h.setBlock(POS, wood.pillar.block());
        h.setBlock(POS.west(), wood.gate.block().defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH));
        h.setBlock(POS.west(2), CTDMurim.MURIM_WOOD.fence.block());
        h.setBlock(POS.west(2), Block.updateFromNeighbourShapes(h.getBlockState(POS.west(2)), h.getLevel(), h.absolutePos(POS.west(2))));
        check(h, h.getBlockState(POS.west(2)).getValue(BlockStateProperties.EAST), "the fence does not reach the gate");
        check(h, h.getBlockState(POS).getValue(PillarBlock.JOINTS.get(Direction.WEST)) == PillarBlock.Joint.RAIL, "the gate leaves a gap beside the post");
        h.succeed();
    }

    /** The great eave turns the corner with the slopes and the eaves of the roof. */
    @GameTest(template = "empty")
    public static void greatEavesTurnTheCorner(GameTestHelper h) {
        h.setBlock(POS.north(), CTDMurim.GRAY_ROOF.eave.block().defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        BlockState corner = placed(h, CTDMurim.GRAY_ROOF.greatEave.block(), POS, Direction.UP, Direction.NORTH, false, 0);
        check(h, corner.getValue(StairBlock.SHAPE) == StairsShape.OUTER_RIGHT, "the corner is " + corner);
        h.succeed();
    }

    /** Whoever walks goes around what stops them: the game takes all that is not a full block for a way through. */
    @GameTest(template = "empty")
    public static void nobodyWalksIntoThem(GameTestHelper h) {
        BlockPos at = h.absolutePos(POS);
        List<String> wrong = BuiltInRegistries.BLOCK.stream().filter(block -> block.getClass().getPackageName().startsWith("net.ctd.ctdmod.village.murim") && !(block instanceof DoorBlock))
            .filter(block -> block.getStateDefinition().getPossibleStates().stream().anyMatch(state -> state.isPathfindable(PathComputationType.LAND) && state.getCollisionShape(h.getLevel(), at).max(Direction.Axis.Y) > STEP))
            .map(block -> BuiltInRegistries.BLOCK.getKey(block).getPath()).toList();
        check(h, wrong.isEmpty(), "One would walk into " + wrong);
        h.succeed();
    }

    /** Both leaves of a double door go together, and the windows beside it leave no gap. */
    @GameTest(template = "empty")
    public static void aDoubleDoorOpensWhole(GameTestHelper h) {
        BlockState left = CTDMurim.LATTICE_DOOR.block().defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        BlockPos one = POS;
        BlockPos two = POS.relative(SlidingDoorBlock.way(left).getOpposite());
        h.setBlock(one, left);
        h.setBlock(two, left.setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT));
        BlockPos beside = POS.relative(SlidingDoorBlock.way(left));
        h.setBlock(beside, Block.updateFromNeighbourShapes(CTDMurim.SQUARE_LATTICE.block().defaultBlockState(), h.getLevel(), h.absolutePos(beside)));
        check(h, h.getBlockState(beside).getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(SlidingDoorBlock.way(left).getOpposite())), "a gap beside the door");
        for (boolean open : new boolean[] {true, false}) {
            ((SlidingDoorBlock) CTDMurim.LATTICE_DOOR.block()).setOpen(null, h.getLevel(), h.getBlockState(two), h.absolutePos(two), open);
            check(h, h.getBlockState(one).getValue(DoorBlock.OPEN) == open && h.getBlockState(two).getValue(DoorBlock.OPEN) == open, "one leaf stays behind");
        }
        h.succeed();
    }
}
