package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.ore.SpiritCrystal;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.trading.MerchantOffer;
import java.util.Optional;
import java.util.function.Consumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.Quality;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.Seasons;
import net.ctd.ctdmod.season.SkyCalendar;
import net.ctd.ctdmod.village.Deal;
import net.ctd.ctdmod.village.HerbStallBlock;
import net.ctd.ctdmod.village.HerbStallEntity;
import net.ctd.ctdmod.village.HerbalistVillager;
import net.ctd.ctdmod.village.StallSettings;
import net.ctd.ctdmod.village.VillageHouses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The herbalist of the villages: the field, the stall and the trades. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class HerbalistGameTests {
    private static final int MORNING = 1000;
    private static final BlockPos STALL = new BlockPos(4, 2, 1);

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static void during(ServerLevel level, Season season, Consumer<ServerLevel> test) {
        SkyCalendar before = Seasons.calendar(level);
        try {
            Seasons.set(level, season);
            test.accept(level);
        } finally {
            Seasons.set(level.getServer(), before);
        }
    }

    /** With a floor and the stall, whose herbalist stands next to it. */
    private static Villager herbalist(GameTestHelper h, int learned) {
        ServerLevel level = h.getLevel();
        level.setDayTime(MORNING);
        BlockPos.betweenClosed(0, 1, 0, 8, 1, 8).forEach(ground -> h.setBlock(ground, Blocks.DIRT));
        h.setBlock(STALL, CTDBlocks.HERB_STALL.block());
        Villager villager = h.spawn(EntityType.VILLAGER, new BlockPos(4, 2, 2));
        villager.setVillagerData(villager.getVillagerData().setProfession(HerbalistVillager.HERBALIST.get()).setLevel(learned));
        villager.setVillagerXp(1);
        villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), h.absolutePos(STALL)));
        villager.refreshBrain(level);
        return villager;
    }

    private static void lay(GameTestHelper h, ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos stall = h.absolutePos(STALL);
        h.getLevel().getBlockState(stall).useItemOn(stack, h.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(stall), Direction.UP, stall, false));
    }

    private static int crystals(ServerPlayer player) {
        return player.getInventory().countItem(CTDItems.SPIRIT_CRYSTAL.get());
    }

    @GameTest(template = "empty")
    public static void pricesFollowAgeSeasonAndQuality(GameTestHelper h) {
        var ginger = CTDHerbs.MILLENNIAL_GINGER.item().get();
        check(h, Deal.of(ginger.ofYears(100), Season.SUMMER, 0).equals(Optional.of(new Deal(4, 1))), "young: four for one");
        check(h, Deal.of(ginger.ofYears(500), Season.SUMMER, 0).equals(Optional.of(new Deal(1, 2))), "mature");
        check(h, Deal.of(ginger.ofYears(500), Season.WINTER, 0).equals(Optional.of(new Deal(1, 4))), "twice out of season");
        check(h, Deal.of(CTDHerbs.GINSENG.item().get().ofYears(500), Season.WINTER, 0).equals(Optional.of(new Deal(1, 2))), "the Earth has no season");
        ItemStack soiled = ginger.ofYears(500);
        HerbAge.set(soiled, HerbAge.kept(500, false));
        check(h, Deal.of(soiled, Season.SUMMER, 0).equals(Optional.of(new Deal(1, 1))), "soiled: half");
        int good = Deal.of(CTDCuisine.dish(Dish.JADE_CONGEE).of(Quality.GOOD), Season.SUMMER, 0).orElseThrow().crystals();
        int heavenly = Deal.of(CTDCuisine.dish(Dish.JADE_CONGEE).of(Quality.HEAVENLY), Season.SUMMER, 0).orElseThrow().crystals();
        check(h, heavenly >= 5 * good, "a heavenly dish is worth far more");
        check(h, Deal.of(CTDCuisine.dish(Dish.JADE_CONGEE).of(Quality.BURNT), Season.SUMMER, 0).isEmpty(), "nobody buys a burnt dish");
        check(h, Deal.of(new ItemStack(Blocks.DIRT), Season.SUMMER, 0).isEmpty(), "nor dirt");
        h.succeed();
    }

    /** Else one could buy and sell all day long. */
    @GameTest(template = "empty")
    public static void nothingSellsForMoreThanItCosts(GameTestHelper h) {
        Villager villager = herbalist(h, 5);
        for (Season season : Season.values()) {
            during(h.getLevel(), season, level -> {
                talk(h, villager);
                check(h, villager.getOffers().size() == 10, "ten goods in " + season + ": " + villager.getOffers().size());
                for (var offer : villager.getOffers()) {
                    check(h, offer.getItemCostA().item().value() == CTDItems.SPIRIT_CRYSTAL.get(), "paid in crystals");
                    ItemStack sold = offer.getResult();
                    for (Season later : Season.values()) {
                        Deal.of(sold, later, HerbAge.today(level)).ifPresent(deal ->
                                check(h, (float) deal.crystals() / deal.count() * sold.getCount() < offer.getItemCostA().count(), sold + " bought in " + season + " and sold in " + later));
                    }
                }
            });
        }
        h.succeed();
    }

    /** Also once the offers have been saved: what they ask for is read again. */
    @GameTest(template = "empty")
    public static void betterCrystalsAreNotWasted(GameTestHelper h) {
        Villager villager = herbalist(h, 1);
        talk(h, villager);
        var saved = MerchantOffer.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), villager.getOffers().getFirst()).getOrThrow();
        MerchantOffer offer = MerchantOffer.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), saved).getOrThrow();
        SpiritCrystal crystal = (SpiritCrystal) CTDItems.SPIRIT_CRYSTAL.get();
        for (ItemGrade grade : ItemGrade.values()) {
            check(h, offer.satisfiedBy(crystal.ofGrade(grade).copyWithCount(64), ItemStack.EMPTY) == (grade == ItemGrade.MORTAL), "pays with a crystal of grade " + grade);
        }
        h.succeed();
    }

    private static void talk(GameTestHelper h, Villager villager) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.interactOn(villager, InteractionHand.MAIN_HAND);
        player.closeContainer();
        villager.setTradingPlayer(null);
        player.discard();
    }

    @GameTest(template = "empty")
    public static void goodsFollowTheSeason(GameTestHelper h) {
        Villager villager = herbalist(h, 1);
        during(h.getLevel(), Season.SUMMER, level -> {
            talk(h, villager);
            check(h, CTDHerbs.MILLENNIAL_GINGER.seeds().is(villager.getOffers().getFirst().getResult()), "ginger in summer");
            villager.getOffers().getFirst().increaseUses();
            talk(h, villager);
            check(h, villager.getOffers().getFirst().getUses() == 1, "the same goods all day long");
            Seasons.set(level, Season.WINTER);
            talk(h, villager);
            check(h, CTDHerbs.SPIRIT_DEW_GRASS.seeds().is(villager.getOffers().getFirst().getResult()), "dew grass in winter");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theStallBuysUntilThePurseIsEmpty(GameTestHelper h) {
        Villager villager = herbalist(h, 1);
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        during(h.getLevel(), Season.SUMMER, level -> {
            lay(h, player, CTDHerbs.GINSENG.item().get().ofYears(100).copyWithCount(3));
            check(h, crystals(player) == 0 && player.getMainHandItem().getCount() == 3, "three young ones are not enough");
            lay(h, player, CTDHerbs.GINSENG.item().get().ofYears(100).copyWithCount(5));
            check(h, crystals(player) == 1 && player.getMainHandItem().getCount() == 1, "four of them make a crystal");
            HerbStallEntity stall = (HerbStallEntity) level.getBlockEntity(h.absolutePos(STALL));
            check(h, stall.purse() == StallSettings.PURSE - 1, "out of the purse");
            for (int i = 0; i < 20; i++) {
                lay(h, player, CTDHerbs.GINSENG.item().get().ofYears(1000));
            }
            check(h, stall.purse() == 0 && player.getMainHandItem().getCount() == 1, "then nothing more today");
            int earned = crystals(player);
            check(h, earned >= StallSettings.PURSE && earned < StallSettings.PURSE + 6, "earned " + earned);
            villager.discard();
        });
        h.runAfterDelay(1, () -> {
            h.setBlock(STALL, Blocks.AIR);
            h.setBlock(STALL, CTDBlocks.HERB_STALL.block());
            int before = crystals(player);
            lay(h, player, CTDHerbs.GINSENG.item().get().ofYears(1000));
            check(h, crystals(player) == before, "nobody is there to buy");
            h.succeed();
        });
    }

    /** What is ripe is cut, then sown again; the herb of the player next to it stays. */
    @GameTest(template = "empty", timeoutTicks = 1800, batch = "herbalist_field")
    public static void theHerbalistTendsTheField(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        herbalist(h, 1);
        BlockPos ripe = new BlockPos(3, 2, 5);
        BlockPos bare = new BlockPos(5, 2, 5);
        BlockPos mine = new BlockPos(4, 2, 6);
        for (BlockPos plot : new BlockPos[] {ripe, bare, mine}) {
            h.setBlock(plot.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        }
        BlockState old = CTDHerbs.GINSENG.plant().get().aged(1000);
        h.setBlock(ripe, CTDHerbs.GINSENG.plant().get().aged(300));
        var stall = level.getBlockEntity(h.absolutePos(STALL));
        var tag = stall.saveWithoutMetadata(level.registryAccess());
        tag.putBoolean("Claim", true);
        stall.loadWithComponents(tag, level.registryAccess());
        h.runAfterDelay(45, () -> h.setBlock(mine, old));
        h.succeedWhen(() -> {
            level.setDayTime(MORNING + 1500);
            h.assertTrue(h.getBlockState(bare).getBlock() instanceof HerbBlock, "nothing sown");
            h.assertTrue(h.getBlockState(ripe).getBlock() instanceof HerbBlock && HerbBlock.years(h.getBlockState(ripe)) < 300, "not cut and sown again");
            h.assertTrue(h.getBlockState(mine) == old, "that one was mine");
        });
    }

    /** A village may stand over a hollow. */
    @GameTest(template = "empty", batch = "herbalist_channel")
    public static void theChannelKeepsItsWater(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(0, 8, 0));
        level.getStructureManager().get(VillageHouses.field("plains")).orElseThrow().placeInWorld(level, at, at, new StructurePlaceSettings(), level.random, 2);
        int water = 0;
        for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(11, 0, 8))) {
            if (!level.getFluidState(pos).isEmpty()) {
                water++;
                level.scheduleTick(pos.immutable(), level.getFluidState(pos).getType(), 1);
            }
        }
        check(h, water == 6, water + " blocks of water");
        h.runAfterDelay(40, () -> {
            boolean isDry = BlockPos.betweenClosedStream(at.offset(-1, -3, -1), at.offset(12, -1, 9)).allMatch(pos -> level.getFluidState(pos).isEmpty());
            BlockPos.betweenClosed(at.offset(-6, -8, -6), at.offset(17, 5, 14)).forEach(pos -> {
                if (pos.getY() >= at.getY() || !level.getFluidState(pos).isEmpty()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            });
            check(h, isDry, "it leaks");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void fieldsAreComplete(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(0, 1, 0));
        for (String style : VillageHouses.STYLES) {
            level.getStructureManager().get(VillageHouses.field(style)).orElseThrow().placeInWorld(level, at, at, new StructurePlaceSettings(), level.random, 2);
            int herbs = 0;
            for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(11, 5, 8))) {
                BlockState state = level.getBlockState(pos);
                check(h, state.isAir() || state.canSurvive(level, pos), style + ": floating " + state + " at " + pos.subtract(at));
                herbs += state.getBlock() instanceof HerbBlock ? 1 : 0;
            }
            check(h, herbs == 20, style + ": " + herbs + " herbs");
            check(h, level.getBlockEntity(at.offset(1, 1, 2)) instanceof HerbStallEntity stall && stall.saveWithoutMetadata(level.registryAccess()).getBoolean("Claim"), style + ": the stall claims them");
        }
        BlockPos.betweenClosed(at, at.offset(11, 5, 8)).forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void villagesHaveFields(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var generator = level.getChunkSource().getGenerator();
        for (String style : VillageHouses.STYLES) {
            Structure village = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.withDefaultNamespace("village_" + style));
            int with = 0;
            for (int i = 0; i < 40; i++) {
                StructureStart start = village.generate(level.registryAccess(), generator, generator.getBiomeSource(), level.getChunkSource().randomState(),
                        level.getStructureManager(), 1000L + i, new ChunkPos(i * 40, 500), 0, level, biome -> true);
                with += start.getPieces().stream().anyMatch(piece -> piece instanceof PoolElementStructurePiece part && part.getElement().toString().contains("herb_field")) ? 1 : 0;
            }
            CTDMod.LOGGER.info("HERB FIELDS {} {}/40", style, with);
            check(h, with > 0, style + " never");
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theStallShowsTheSeason(GameTestHelper h) {
        h.setBlock(STALL, CTDBlocks.HERB_STALL.block().defaultBlockState().setValue(HerbStallBlock.SEASON,
                Seasons.season(h.getLevel()).orElseThrow().next()));
        h.succeedWhen(() -> h.assertTrue(h.getBlockState(STALL).getValue(HerbStallBlock.SEASON) == Seasons.season(h.getLevel()).orElseThrow(), "not yet"));
    }
}
