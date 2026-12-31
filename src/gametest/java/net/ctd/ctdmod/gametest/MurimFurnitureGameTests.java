package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.BlockDefinition;
import net.ctd.ctdmod.core.definition.CTDFurniture;
import net.ctd.ctdmod.core.definition.CTDMurim;
import net.ctd.ctdmod.village.murim.furniture.BrickStoveBlock;
import net.ctd.ctdmod.village.murim.furniture.BrickStoveEntity;
import net.ctd.ctdmod.village.murim.furniture.FurnitureBlock;
import net.ctd.ctdmod.village.murim.furniture.Seat;
import net.ctd.ctdmod.village.murim.furniture.Sitting;
import net.ctd.ctdmod.village.murim.furniture.StorageEntity;
import net.ctd.ctdmod.village.murim.furniture.Storing;
import net.ctd.ctdmod.village.murim.furniture.Struck;
import net.ctd.ctdmod.village.murim.furniture.StruckEntity;
import net.ctd.ctdmod.village.murim.furniture.TabletopBlock;
import net.ctd.ctdmod.village.murim.furniture.TallFurnitureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The furniture of the murim villages: what it drops, how it stands, and what each piece is for. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class MurimFurnitureGameTests {
    private static final BlockPos POS = new BlockPos(3, 2, 3);
    private static final int CHEST_SLOTS = 27;
    /** A smoker cooks in 100 ticks. */
    private static final int COOKED = 120;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static BlockHitResult hit(GameTestHelper h, BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), true);
    }

    /** Placed by a player who looks to the north, as from an item: true if it went there. */
    private static boolean place(GameTestHelper h, Block block, BlockPos pos) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(Direction.NORTH.toYRot());
        ItemStack stack = new ItemStack(block);
        return ((net.minecraft.world.item.BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit(h, pos))).consumesAction();
    }

    private static InteractionResult use(GameTestHelper h, BlockPos pos, Player player) {
        return h.getBlockState(pos).useWithoutItem(h.getLevel(), player, hit(h, pos));
    }

    private static boolean isTall(Block block) {
        return block instanceof TallFurnitureBlock;
    }

    /** All the states of a whole piece drop it once. */
    @GameTest(template = "empty")
    public static void everyPieceDropsItselfOnce(GameTestHelper h) {
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        for (BlockDefinition<?> definition : CTDFurniture.all()) {
            Block block = definition.block();
            BlockState state = block.defaultBlockState();
            List<BlockState> whole = isTall(block) ? List.of(state, state.setValue(TallFurnitureBlock.HALF, DoubleBlockHalf.UPPER))
                    : block instanceof BedBlock ? List.of(state, state.setValue(BedBlock.PART, BedPart.HEAD)) : List.of(state);
            int count = whole.stream().flatMap(part -> Block.getDrops(part, h.getLevel(), h.absolutePos(POS), null, null, tool).stream())
                    .filter(stack -> stack.is(block.asItem())).mapToInt(ItemStack::getCount).sum();
            check(h, count == 1, definition.id() + " drops " + count + " times");
            check(h, !state.requiresCorrectToolForDrops() || state.is(BlockTags.MINEABLE_WITH_PICKAXE), definition.id() + " can never be dug");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyPieceIsCrafted(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        Set<Item> made = h.getLevel().getRecipeManager().getRecipes().stream().map(recipe -> recipe.value().getResultItem(registries).getItem()).collect(Collectors.toSet());
        CTDFurniture.all().forEach(definition -> check(h, made.contains(definition.asItem()), definition.id() + " cannot be crafted"));
        h.succeed();
    }

    /** Its front is towards who places it, and its shape follows. */
    @GameTest(template = "empty")
    public static void theFrontIsTowardsThePlayer(GameTestHelper h) {
        check(h, place(h, CTDFurniture.MURIM.armchair.block(), POS), "the armchair is not placed");
        check(h, h.getBlockState(POS).getValue(FurnitureBlock.FACING) == Direction.SOUTH, "the armchair turns its back");
        for (Direction front : Direction.Plane.HORIZONTAL) {
            BlockState back = h.getBlockState(POS.above()).setValue(FurnitureBlock.FACING, front);
            AABB bounds = back.getShape(h.getLevel(), h.absolutePos(POS.above())).bounds();
            Vec3 middle = bounds.getCenter();
            check(h, (middle.x - 0.5) * front.getStepX() + (middle.z - 0.5) * front.getStepZ() < -0.2, "the back of the armchair is not behind, facing " + front);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void tallPiecesStandWhole(GameTestHelper h) {
        Block wardrobe = CTDFurniture.MURIM.wardrobe.block();
        h.setBlock(POS.above(), Blocks.STONE);
        check(h, !place(h, wardrobe, POS), "a wardrobe goes in a hole one block high");
        h.setBlock(POS.above(), Blocks.AIR);
        check(h, place(h, wardrobe, POS) && h.getBlockState(POS.above()).is(wardrobe), "it has no upper half");
        h.getLevel().destroyBlock(h.absolutePos(POS.above()), true);
        h.assertBlockPresent(Blocks.AIR, POS);
        h.assertItemEntityCountIs(wardrobe.asItem(), POS, 2, 1);
        h.killAllEntities();
        // In creative mode, by the upper half: nothing is left, nothing falls
        check(h, place(h, wardrobe, POS), "it is not placed again");
        Player player = h.makeMockPlayer(GameType.CREATIVE);
        BlockPos above = h.absolutePos(POS.above());
        wardrobe.playerWillDestroy(h.getLevel(), above, h.getLevel().getBlockState(above), player);
        h.getLevel().removeBlock(above, false);
        h.assertBlockPresent(Blocks.AIR, POS);
        h.assertItemEntityCountIs(wardrobe.asItem(), POS, 2, 0);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void smallThingsComeDownToALowTable(GameTestHelper h) {
        Block teapot = CTDFurniture.TEAPOT.block();
        BlockPos on = POS.above();
        check(h, !place(h, teapot, on), "a teapot floats");
        h.setBlock(POS, CTDFurniture.MURIM.lowTable.block());
        check(h, place(h, teapot, on) && h.getBlockState(on).getValue(TabletopBlock.LOW), "it does not come down to the table");
        check(h, h.getBlockState(on).getShape(h.getLevel(), h.absolutePos(on)).min(Direction.Axis.Y) == -0.5, "its shape does not come down");
        h.setBlock(POS, CTDFurniture.MURIM.counter.block());
        check(h, h.getBlockState(on).is(teapot) && !h.getBlockState(on).getValue(TabletopBlock.LOW), "it is not on the counter");
        h.setBlock(POS, Blocks.AIR);
        h.assertBlockPresent(Blocks.AIR, on);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whatHangsNeedsSomethingToHangFrom(GameTestHelper h) {
        Block bag = CTDFurniture.PUNCHING_BAG.block();
        Block keys = CTDFurniture.RED_LACQUER.keyRack.block();
        check(h, !place(h, bag, POS) && !place(h, keys, POS), "they hang from nothing");
        h.setBlock(POS.above(), CTDMurim.MURIM_WOOD.beam.block());
        check(h, place(h, bag, POS), "the bag does not hang from a beam");
        h.setBlock(POS.above(), Blocks.AIR);
        h.assertBlockPresent(Blocks.AIR, POS);
        h.setBlock(POS.north(), CTDMurim.WHITE_PLASTER.block());
        check(h, place(h, keys, POS), "the keys do not hang from a wall");
        h.setBlock(POS.north(), Blocks.AIR);
        h.assertBlockPresent(Blocks.AIR, POS);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneSitsOnEachSeat(GameTestHelper h) {
        int seats = 0;
        for (BlockDefinition<?> definition : CTDFurniture.all()) {
            if (!(definition.block() instanceof FurnitureBlock furniture && furniture.role() instanceof Sitting sitting)) {
                continue;
            }
            seats++;
            h.setBlock(POS, furniture);
            Player first = h.makeMockPlayer(GameType.SURVIVAL);
            Player second = h.makeMockPlayer(GameType.SURVIVAL);
            check(h, use(h, POS, first).consumesAction() && first.getVehicle() instanceof Seat, definition.id() + " is no seat");
            check(h, Math.abs(first.getVehicle().getY() - h.absolutePos(POS).getY() - sitting.height() / 16) < 1e-6, definition.id() + " is not at its height");
            check(h, use(h, POS, second) == InteractionResult.PASS && !second.isPassenger(), "two on " + definition.id());
            Seat seat = (Seat) first.getVehicle();
            seat.tick();
            check(h, !seat.isRemoved(), "the seat goes away under them");
            first.stopRiding();
            seat.tick();
            check(h, seat.isRemoved(), "an empty seat stays");
        }
        check(h, seats == 8, seats + " seats");
        h.succeed();
    }

    /** The seat goes with the piece. */
    @GameTest(template = "empty")
    public static void aBrokenStoolHoldsNobody(GameTestHelper h) {
        h.setBlock(POS, CTDFurniture.MURIM.stool.block());
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        use(h, POS, player);
        h.setBlock(POS, Blocks.AIR);
        h.succeedWhen(() -> check(h, !player.isPassenger(), "they still sit on nothing"));
    }

    @GameTest(template = "empty")
    public static void closedPiecesKeepThings(GameTestHelper h) {
        int kept = 0;
        for (BlockDefinition<?> definition : CTDFurniture.all()) {
            if (!(definition.block() instanceof FurnitureBlock furniture && furniture.role() instanceof Storing)) {
                continue;
            }
            kept++;
            h.setBlock(POS, Blocks.AIR);
            check(h, place(h, furniture, POS), definition.id() + " is not placed");
            StorageEntity storage = h.getBlockEntity(POS);
            check(h, storage.getContainerSize() == CHEST_SLOTS, definition.id() + " is not as big as a chest");
            storage.setItem(CHEST_SLOTS - 1, new ItemStack(Items.DIAMOND, 3));
            check(h, h.getBlockState(POS).getAnalogOutputSignal(h.getLevel(), h.absolutePos(POS)) == 1, definition.id() + " gives no signal");
            h.getLevel().destroyBlock(h.absolutePos(POS), false);
            h.assertItemEntityCountIs(Items.DIAMOND, POS, 2, 3);
            h.killAllEntities();
        }
        check(h, kept == 9, kept + " pieces keep things");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aNamedTrunkKeepsItsName(GameTestHelper h) {
        Block trunk = CTDFurniture.MURIM.trunk.block();
        h.setBlock(POS, trunk);
        StorageEntity storage = h.getBlockEntity(POS);
        ItemStack named = new ItemStack(trunk);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Dowry"));
        storage.applyComponentsFromItemStack(named);
        ItemStack drop = Block.getDrops(h.getBlockState(POS), h.getLevel(), h.absolutePos(POS), storage).getFirst();
        check(h, drop.has(DataComponents.CUSTOM_NAME), "the name is lost");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = COOKED + 40)
    public static void theStoveCooks(GameTestHelper h) {
        h.setBlock(POS, CTDFurniture.BRICK_STOVE.block());
        BrickStoveEntity stove = h.getBlockEntity(POS);
        check(h, h.getBlockState(POS).getLightEmission() == 0, "it shines when it is out");
        stove.setItem(0, new ItemStack(Items.BEEF));
        stove.setItem(1, new ItemStack(Items.COAL));
        h.runAfterDelay(COOKED, () -> {
            check(h, stove.getItem(2).is(Items.COOKED_BEEF), "the beef is raw");
            check(h, h.getBlockState(POS).getValue(BrickStoveBlock.LIT) && h.getBlockState(POS).getLightEmission() > 0, "it does not shine");
            h.succeed();
        });
    }

    /** The screen of the loom stays open in front of ours, and closes with it. */
    @GameTest(template = "empty")
    public static void theLoomWeaves(GameTestHelper h) {
        h.setBlock(POS, CTDFurniture.LOOM.block());
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atBottomCenterOf(h.absolutePos(POS.south())));
        use(h, POS, player);
        check(h, player.containerMenu instanceof LoomMenu && player.containerMenu.stillValid(player), "it does not open");
        h.setBlock(POS, Blocks.LOOM);
        check(h, !player.containerMenu.stillValid(player), "it stays open without its loom");
        player.discard();
        h.succeed();
    }

    /** Whoever hits them, by hand or with a click: they answer, and break no more than another block. */
    @GameTest(template = "empty")
    public static void blowsAreAnswered(GameTestHelper h) {
        int struck = 0;
        for (BlockDefinition<?> definition : CTDFurniture.all()) {
            if (!(definition.block() instanceof FurnitureBlock furniture && furniture.role() instanceof Struck)) {
                continue;
            }
            struck++;
            h.setBlock(POS, Blocks.AIR);
            h.setBlock(POS.above(2), Blocks.STONE);
            BlockPos at = isTall(furniture) ? POS : POS.above();
            check(h, place(h, furniture, at), definition.id() + " is not placed");
            check(h, h.getBlockEntity(at) instanceof StruckEntity, definition.id() + " cannot move");
            BlockPos hit = isTall(furniture) ? at.above() : at;
            Player player = h.makeMockPlayer(GameType.SURVIVAL);
            check(h, use(h, hit, player).consumesAction(), definition.id() + " does not answer a click");
            h.getBlockState(hit).attack(h.getLevel(), h.absolutePos(hit), player);
            check(h, h.getBlockState(at).triggerEvent(h.getLevel(), h.absolutePos(at), 1, 0), definition.id() + " does not tell the clients");
            h.setBlock(at, Blocks.AIR);
        }
        check(h, struck == 4, struck + " pieces answer blows");
        h.succeed();
    }

    /** Villagers find it as one of the game's, and it is whole or gone. */
    @GameTest(template = "empty")
    public static void bedsAreHomes(GameTestHelper h) {
        for (Block bed : List.of(CTDFurniture.FLOOR_MATTRESS.block(), CTDFurniture.MURIM.canopyBed.block(), CTDFurniture.RED_LACQUER.canopyBed.block())) {
            check(h, place(h, bed, POS), bed + " is not placed");
            BlockPos head = POS.north();
            check(h, h.getBlockState(head).is(bed) && h.getBlockState(head).getValue(BedBlock.PART) == BedPart.HEAD, bed + " has no head");
            check(h, h.getBlockState(head).is(BlockTags.BEDS), bed + " is not known as a bed");
            check(h, h.getLevel().getPoiManager().existsAtPosition(PoiTypes.HOME, h.absolutePos(head)), bed + " is no home");
            h.setBlock(POS, Blocks.AIR);
            h.assertBlockPresent(Blocks.AIR, head);
        }
        h.setBlock(POS.north().above(), Blocks.STONE);
        check(h, !place(h, CTDFurniture.MURIM.canopyBed.block(), POS) && place(h, CTDFurniture.FLOOR_MATTRESS.block(), POS), "the canopy goes through the ceiling");
        h.succeed();
    }

    /** Two players open what a village has filled: the first one there takes it all, or each has their own with a mod for that. */
    @GameTest(template = "empty")
    public static void lootIsForEachWithLootr(GameTestHelper h) {
        Block block = CTDFurniture.all().stream().map(BlockDefinition::block).filter(one -> one instanceof FurnitureBlock furniture && furniture.role() instanceof Storing).findFirst().orElseThrow();
        h.setBlock(POS, block);
        StorageEntity storage = h.getBlockEntity(POS);
        storage.setLootTable(BuiltInLootTables.VILLAGE_WEAPONSMITH, 7);
        boolean isForEach = ModList.get().isLoaded("lootr");
        CTDMod.LOGGER.info("VILLAGE loot for each: {}", isForEach);
        check(h, storage.isForEach() == isForEach, "who finds what: " + storage.isForEach());
        ServerPlayer first = h.makeMockServerPlayerInLevel();
        ServerPlayer second = h.makeMockServerPlayerInLevel();
        // Two of them can not have the same name
        second.setUUID(UUID.randomUUID());
        try {
            check(h, take(h, first) > 0, "nothing for the first");
            check(h, take(h, second) > 0 == isForEach, "the second finds the wrong things");
            check(h, take(h, first) == 0, "the first finds more");
            if (isForEach) {
                check(h, storage.getLootTable() != null && storage.isEmpty(), "the furniture was filled");
                var kept = storage.saveWithFullMetadata(h.getLevel().registryAccess());
                StorageEntity again = (StorageEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(storage.getBlockPos(), storage.getBlockState(), kept, h.getLevel().registryAccess());
                check(h, again.lootId().equals(storage.lootId()), "the furniture is not known again");
            }
        } finally {
            first.discard();
            second.discard();
        }
        h.succeed();
    }

    /** Opens it, takes everything and leaves: how many things there were. */
    private static int take(GameTestHelper h, ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(h.absolutePos(POS.above())));
        use(h, POS, player);
        check(h, player.containerMenu instanceof ChestMenu, "it does not open");
        Container things = ((ChestMenu) player.containerMenu).getContainer();
        int found = 0;
        for (int slot = 0; slot < things.getContainerSize(); slot++) {
            found += things.removeItemNoUpdate(slot).getCount();
        }
        player.closeContainer();
        return found;
    }
}
