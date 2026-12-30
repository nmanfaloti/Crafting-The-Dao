package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.function.Consumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDSeasons;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.SeasonSettings;
import net.ctd.ctdmod.season.Seasons;
import net.ctd.ctdmod.season.SkyCalendar;
import net.ctd.ctdmod.season.StarRain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The seasons, and the rain of stars. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class SeasonGameTests {
    private static final long SEASON = SeasonSettings.DAYS * (long) Level.TICKS_PER_DAY;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    /** Within one tick, and leaves the calendar as it was: the other tests share the world. */
    private static void keeping(ServerLevel level, Consumer<ServerLevel> test) {
        SkyCalendar before = Seasons.calendar(level);
        try {
            test.accept(level);
        } finally {
            Seasons.set(level.getServer(), before);
        }
    }

    @GameTest(template = "empty")
    public static void theYearGoesRound(GameTestHelper h) {
        SkyCalendar calendar = SkyCalendar.NEW;
        for (Season season : Season.values()) {
            long start = season.ordinal() * SEASON;
            check(h, calendar.season(start) == season && calendar.season(start + SEASON - 1) == season, "all along " + season);
            check(h, calendar.turning(start) == 0 && calendar.turning(start + SEASON / 2) == 0, "steady at first");
            check(h, calendar.turning(start + SEASON - 1) == 0.75f, "then it turns: " + calendar.turning(start + SEASON - 1));
        }
        check(h, calendar.season(4 * SEASON) == Season.SPRING, "a new year");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aSeasonCanBeChosen(GameTestHelper h) {
        keeping(h.getLevel(), level -> {
            for (Season season : new Season[] {Season.WINTER, Season.SUMMER, Season.SPRING, Season.AUTUMN}) {
                Seasons.set(level, season);
                check(h, Seasons.season(level).orElseThrow() == season && Seasons.calendar(level).turning(level.getGameTime()) == 0, "it is " + season);
            }
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void herbsFeelTheirSeason(GameTestHelper h) {
        BlockPos herb = h.absolutePos(new BlockPos(4, 2, 4));
        h.setBlock(new BlockPos(4, 2, 4), CTDHerbs.GINSENG.plant().get().defaultBlockState());
        keeping(h.getLevel(), level -> {
            for (int y = 1; y < 8; y++) {
                level.setBlockAndUpdate(herb.above(y), Blocks.AIR.defaultBlockState());
            }
            Seasons.set(level, Season.SPRING);
            check(h, Seasons.speed(level, herb, ForgeElement.WOOD) == 1.5f && Seasons.speed(level, herb, ForgeElement.FIRE) == 1, "wood in spring");
            Seasons.set(level, Season.WINTER);
            check(h, Seasons.speed(level, herb, ForgeElement.WATER) == 1.5f && Seasons.speed(level, herb, ForgeElement.EARTH) == 0.6f, "water in winter");
            level.setBlockAndUpdate(herb.above(3), Blocks.GLASS.defaultBlockState());
            check(h, Seasons.speed(level, herb, ForgeElement.EARTH) == 1, "no winter under glass");
        });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aShardIsACentury(GameTestHelper h) {
        FormationScene.play(h, "shard", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            BlockPos at = s.at(new BlockPos(4, 1, 4));
            HerbBlock herb = (HerbBlock) CTDHerbs.GINSENG.plant().get();
            s.level.setBlockAndUpdate(at.below(), CTDBlocks.SPIRIT_SOIL.block().defaultBlockState());
            s.level.setBlockAndUpdate(at, herb.aged(900));
            use(s, p, at, CTDSeasons.STAR_SHARD.stack(2));
            check(h, years(s, at) == 1000 && p.getMainHandItem().getCount() == 1, "a hundred years more: " + years(s, at));
            use(s, p, at, p.getMainHandItem());
            check(h, p.getMainHandItem().getCount() == 1, "it is not wasted on an ancestral herb");
            s.level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            s.level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        });
    }

    private static int years(FormationScene s, BlockPos at) {
        BlockState state = s.level.getBlockState(at);
        return state.getBlock() instanceof HerbBlock ? HerbBlock.years(state) : -1;
    }

    private static void use(FormationScene s, ServerPlayer p, BlockPos at, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.gameMode.useItemOn(p, s.level, held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    @GameTest(template = "empty")
    public static void qiComesFasterUnderTheStars(GameTestHelper h) {
        FormationScene.play(h, "stars", s -> keeping(s.level, level -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            Seasons.set(level.getServer(), SkyCalendar.NEW);
            float usual = NeoForge.EVENT_BUS.post(new MeditationGainEvent(p, 10)).getGain();
            StarRain.start(level);
            float more = NeoForge.EVENT_BUS.post(new MeditationGainEvent(p, 10)).getGain();
            check(h, more == 2 * usual, "twice as much: " + usual + ", " + more);
            BlockPos roof = p.blockPosition().above(4);
            level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
            float under = NeoForge.EVENT_BUS.post(new MeditationGainEvent(p, 10)).getGain();
            level.setBlockAndUpdate(roof, Blocks.AIR.defaultBlockState());
            check(h, under == usual, "not under a roof: " + under);
        }));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aStarLeavesAShard(GameTestHelper h) {
        BlockPos near = h.absolutePos(new BlockPos(4, 2, 4));
        // Always the same place, with the chunks around the tests loaded
        StarRain.fall(h.getLevel(), near, RandomSource.create(5));
        AABB around = new AABB(near).inflate(48, 400, 48);
        h.succeedWhen(() -> {
            List<ItemEntity> shards = h.getLevel().getEntitiesOfClass(ItemEntity.class, around, item -> item.getItem().is(CTDSeasons.STAR_SHARD.get()));
            check(h, !shards.isEmpty(), "no shard yet");
            shards.forEach(ItemEntity::discard);
        });
    }
}
