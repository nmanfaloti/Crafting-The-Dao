package net.ctd.ctdmod.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.gametest.MurimFolkGameTests.Hamlet;
import net.ctd.ctdmod.village.murim.event.Calendar;
import net.ctd.ctdmod.village.murim.event.Chronicle;
import net.ctd.ctdmod.village.murim.event.Gratitude;
import net.ctd.ctdmod.village.murim.event.Stores;
import net.ctd.ctdmod.village.murim.event.VillageEvent;
import net.ctd.ctdmod.village.murim.event.raid.Raid;
import net.ctd.ctdmod.village.murim.event.raid.RaidRules;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What happens in the villages of the murim: see docs/specs/villages-de-sectes.md, part 10. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class MurimEventGameTests {
    private static final ResourceLocation BANDITS = id("bandits");
    private static final ResourceLocation DEMONIC = id("demonic_raid");
    private static final int DUSK = 12100;

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, name);
    }

    private static void check(GameTestHelper h, boolean isRight, String otherwise) {
        if (!isRight) {
            h.fail(otherwise);
        }
    }

    private static void hamlet(GameTestHelper h, Consumer<Hamlet> then) {
        Hamlet.build(h, at -> List.of(Hamlet.placed("dojo", 1, at), Hamlet.placed("inn", 0, at.south(40))), then);
    }

    private static Raid raid(Hamlet hamlet) {
        return (Raid) hamlet.village().chronicle().now().orElseThrow();
    }

    private static ServerPlayer player(GameTestHelper h, Hamlet hamlet) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(hamlet.box().getCenter().above(40).getBottomCenter());
        player.setNoGravity(true);
        return player;
    }

    private static void leave(GameTestHelper h, ServerPlayer player) {
        h.getLevel().getServer().getPlayerList().remove(player);
    }

    /** An event each 5 to 10 days, an attack for two feasts, never the same twice, and only those the village is big enough for. */
    @GameTest(template = "empty")
    public static void theCalendarKeepsItsPace(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        Calendar calendar = VillageLife.of(registries).calendar();
        RandomSource random = RandomSource.create(7);
        int draws = 6000;
        for (String size : List.of("small", "large")) {
            Optional<ResourceLocation> last = Optional.empty();
            long day = 0;
            int attacks = 0;
            for (int i = 0; i < draws; i++) {
                Calendar.Plan plan = calendar.draw(registries, Optional.of(size), last, day, random);
                long rest = plan.at() / Level.TICKS_PER_DAY - day;
                check(h, rest >= 5 && rest <= 10, "A rest of " + rest + " days");
                if (plan.event().isPresent()) {
                    check(h, !plan.event().equals(last), "Twice in a row: " + last);
                    VillageEvent event = VillageEvent.of(registries, plan.event().get()).orElseThrow();
                    check(h, event.suits(size), plan.event().get() + " in a " + size + " village");
                    int hour = (int) (plan.at() % Level.TICKS_PER_DAY);
                    check(h, hour == event.timing().from(), "It begins at " + hour);
                    attacks += event.timing().kind().equals("attack") ? 1 : 0;
                }
                last = plan.event();
                day = plan.at() / Level.TICKS_PER_DAY;
            }
            float share = attacks / (float) draws;
            check(h, size.equals("small") ? share > 0.2 && share < 0.34 : share > 0.3 && share < 0.37, "Attacks in a " + size + " village: " + share);
        }
        h.succeed();
    }

    /** No more than so many, more of them against more players; and a village is held by its disciples. */
    @GameTest(template = "empty", batch = "murim_event_rules")
    public static void theBandFitsTheVillage(GameTestHelper h) {
        hamlet(h, hamlet -> {
            RaidRules rules = (RaidRules) VillageEvent.of(h.getLevel().registryAccess(), BANDITS).orElseThrow();
            check(h, rules.band().count("small", 1) == 2 && rules.band().count("medium", 2) == 14 && rules.band().count("large", 6) == 21, "The band is not that big");
            Village village = hamlet.village();
            float full = rules.holds(village, 1);
            village.members(hamlet.level()).stream().skip(1).forEach(WanderingCultivator::discard);
            float few = rules.holds(village, 1);
            check(h, Math.abs(full - 2 / 3f) < 0.02 && few < full / 2 && rules.holds(village, 0) == 1, "It holds " + full + " then " + few);
            check(h, !village.chronicle().begin(hamlet.level(), village, DEMONIC), "They come to a small village");
            Difficulty before = hamlet.level().getDifficulty();
            hamlet.level().getServer().setDifficulty(Difficulty.PEACEFUL, true);
            boolean comes = village.chronicle().begin(hamlet.level(), village, BANDITS);
            hamlet.level().getServer().setDifficulty(before, true);
            check(h, !comes, "They come to a peaceful world");
            hamlet.clear();
            h.succeed();
        });
    }

    /** They only take what nobody opened, and it falls with them, once. Nobody stays after the end. */
    @GameTest(template = "empty", batch = "murim_event_plunder", timeoutTicks = 900)
    public static void whatTheyTookIsFoundOnThem(GameTestHelper h) {
        hamlet(h, hamlet -> {
            ServerLevel level = hamlet.level();
            Village village = hamlet.village();
            level.setDayTime(DUSK);
            village.members(level).forEach(WanderingCultivator::discard);
            BlockPos at = village.houses().getLast().box().getCenter();
            level.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
            ChestBlockEntity mine = (ChestBlockEntity) level.getBlockEntity(at);
            mine.setItem(0, new ItemStack(Items.DIAMOND, 7));
            int chests = Stores.untouched(level, village).size();
            check(h, chests >= 1, "There is nothing to take");
            check(h, village.chronicle().begin(level, village, BANDITS), "Nobody comes");
            Raid raid = raid(hamlet);
            check(h, raid.band(level).size() == 3, "They are " + raid.band(level).size());
            MurimFolkGameTests.every(h, 20, 780, () -> village.chronicle().look(level, village, VillageLife.of(level.registryAccess())));
            MurimFolkGameTests.after(h, 700, () -> {
                check(h, raid.looted() > 0 && Stores.untouched(level, village).size() == chests - raid.looted(), "They took " + raid.looted() + " of " + chests + ": " + raid.band(level).stream().map(WanderingCultivator::blockPosition).toList());
                check(h, mine.getItem(0).getCount() == 7, "They took what is mine");
                List<WanderingCultivator> band = raid.band(level);
                List<ItemStack> stolen = new ArrayList<>();
                band.forEach(one -> stolen.addAll(one.getData(CTDAttachments.RAIDER).stolen()));
                check(h, !stolen.isEmpty(), "They carry nothing");
                AABB around = AABB.of(hamlet.box()).inflate(60);
                band.forEach(one -> {
                    one.hurt(level.damageSources().genericKill(), 10000);
                    check(h, one.getData(CTDAttachments.RAIDER).stolen().isEmpty(), "They still have it");
                });
                for (ItemStack each : stolen) {
                    int left = level.getEntitiesOfClass(ItemEntity.class, around).stream().map(ItemEntity::getItem).filter(stack -> ItemStack.isSameItemSameComponents(stack, each)).mapToInt(ItemStack::getCount).sum();
                    int taken = stolen.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, each)).mapToInt(ItemStack::getCount).sum();
                    check(h, left >= taken, "Of " + taken + " " + each + " only " + left + " are left");
                }
                MurimFolkGameTests.after(h, 60, () -> {
                    check(h, village.chronicle().now().isEmpty() && raid.band(level).isEmpty(), "It is not over");
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    hamlet.clear();
                    h.succeed();
                });
            });
        });
    }

    /** It goes on after a restart; only those who helped are thanked, and only once. */
    @GameTest(template = "empty", batch = "murim_event_thanks", timeoutTicks = 400)
    public static void thoseWhoHelpedAreThanked(GameTestHelper h) {
        hamlet(h, hamlet -> {
            ServerLevel level = hamlet.level();
            Village village = hamlet.village();
            level.setDayTime(DUSK);
            ServerPlayer hero = player(h, hamlet);
            ServerPlayer other = player(h, hamlet);
            check(h, village.chronicle().begin(level, village, BANDITS), "Nobody comes");
            Raid raid = raid(hamlet);
            List<WanderingCultivator> band = raid.band(level);
            check(h, band.size() == 5, "Against two players they are " + band.size());
            band.getFirst().hurt(level.damageSources().playerAttack(hero), 1);

            var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            Chronicle again = Chronicle.CODEC.parse(ops, Chronicle.CODEC.encodeStart(ops, village.chronicle()).getOrThrow()).getOrThrow();
            check(h, again.now().map(Raid.class::cast).filter(kept -> kept.band(level).size() == 5).isPresent(), "It is forgotten");

            band.forEach(one -> one.hurt(level.damageSources().genericKill(), 10000));
            VillageLife life = VillageLife.of(level.registryAccess());
            for (Chronicle each : List.of(again, village.chronicle())) {
                each.look(level, village, life);
                each.look(level, village, life);
            }
            check(h, village.chronicle().now().isEmpty(), "It is not over");
            check(h, village.chronicle().news(level).contains(RaidRules.SAVED), "Nobody talks of it");
            check(h, village.chronicle().isFriend(hero) && !village.chronicle().isFriend(other) && village.chronicle().gift(other).isEmpty(), "The wrong one is thanked");
            check(h, Gratitude.price(village, hero, 8) == 6 && Gratitude.price(village, hero, 1) == 1 && Gratitude.price(village, other, 8) == 8, "The prices are wrong");
            List<ItemStack> gift = village.chronicle().give(hero);
            check(h, gift.size() == 2 && gift.getFirst().getCount() == 5, "They are given " + gift);
            check(h, village.chronicle().give(hero).isEmpty(), "They are given it twice");
            level.setDayTime(level.getDayTime() + 4 * Level.TICKS_PER_DAY);
            check(h, Gratitude.price(village, hero, 8) == 8 && village.chronicle().isFriend(hero), "It lasts too long, or not enough");
            leave(h, hero);
            leave(h, other);
            hamlet.clear();
            h.succeed();
        });
    }

    /** What nobody saw leaves its traces once, and nothing if it is long ago. Whoever goes away in the middle finds nobody. */
    @GameTest(template = "empty", batch = "murim_event_traces", timeoutTicks = 800)
    public static void whatNobodySawLeavesTraces(GameTestHelper h) {
        hamlet(h, hamlet -> {
            ServerLevel level = hamlet.level();
            Village village = hamlet.village();
            VillageLife life = VillageLife.of(level.registryAccess());
            Chronicle chronicle = village.chronicle();
            int people = village.residents(level).size();
            int chests = Stores.untouched(level, village).size();
            chronicle.look(level, village, life);
            for (int i = 0; i < 200 && chronicle.next().get().event().isEmpty(); i++) {
                level.setDayTime(chronicle.next().get().at() + 1);
                chronicle.look(level, village, life);
            }
            check(h, chronicle.next().get().event().equals(Optional.of(BANDITS)), "They never come");
            check(h, chronicle.news(level).isEmpty() && village.residents(level).size() == people, "Something happened before");
            level.setDayTime(chronicle.next().get().at() - 1000);
            check(h, chronicle.news(level).equals(List.of("prowlers")), "Nobody tells of the prowlers");
            level.setDayTime(chronicle.next().get().at() + Level.TICKS_PER_DAY);
            chronicle.look(level, village, life);
            check(h, chronicle.now().isEmpty() && chronicle.news(level).size() == 1, "Nothing is told of it");
            boolean isLost = chronicle.news(level).contains(RaidRules.PLUNDERED);
            chronicle.look(level, village, life);
            int left = village.residents(level).size();
            int full = Stores.untouched(level, village).size();
            check(h, left >= people - Math.max(1, people / 4) && full == chests - (isLost ? Math.min(3, chests) : 0), "Lost: " + isLost + ", " + left + " of " + people + ", " + full + " of " + chests);
            chronicle.look(level, village, life);
            check(h, chronicle.aftermath().isEmpty() && village.residents(level).size() == left && Stores.untouched(level, village).size() == full, "It happens twice");

            level.setDayTime(level.getDayTime() - level.getDayTime() % Level.TICKS_PER_DAY + DUSK);
            check(h, chronicle.begin(level, village, BANDITS), "Nobody comes");
            Raid raid = raid(hamlet);
            List<WanderingCultivator> band = raid.band(level);
            MurimFolkGameTests.after(h, life.calendar().away() + 20, () -> {
                chronicle.look(level, village, life);
                check(h, chronicle.now().isEmpty() && raid.band(level).isEmpty() && band.stream().noneMatch(WanderingCultivator::isAlive), "Some are still there");
                check(h, !chronicle.news(level).isEmpty(), "Nothing is told of its end");
                hamlet.clear();
                h.succeed();
            });
        });
    }
}
