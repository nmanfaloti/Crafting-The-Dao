package net.ctd.ctdmod.gametest;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.cuisine.Dish;
import net.ctd.ctdmod.cuisine.Quality;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.SeasonSettings;
import net.ctd.ctdmod.season.SkyCalendar;
import net.ctd.ctdmod.season.beast.AzureDragon;
import net.ctd.ctdmod.season.beast.DivineBeast.Mode;
import net.ctd.ctdmod.season.beast.BeastFight.Step;
import net.ctd.ctdmod.season.beast.DragonFight;
import net.ctd.ctdmod.season.beast.BeastOffering;
import net.ctd.ctdmod.season.beast.BeastVisits;
import net.ctd.ctdmod.season.beast.SpringBud;
import net.ctd.ctdmod.season.beast.Trail;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Azure Dragon: when it comes, what it takes, how it fights and how it leaves. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class AzureDragonGameTests {
    private static final long SEASON = SeasonSettings.DAYS * (long) Level.TICKS_PER_DAY;
    private static final int LONG = 400;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static AzureDragon dragon(FormationScene s) {
        return s.mob(CTDDivineBeasts.AZURE_DRAGON.get(), new BlockPos(4, 6, 0));
    }

    private static int found(FormationScene s, AzureDragon dragon, Item item) {
        return s.level.getEntitiesOfClass(ItemEntity.class, dragon.getBoundingBox().inflate(30), found -> found.getItem().is(item)).stream().mapToInt(found -> {
            int count = found.getItem().getCount();
            found.discard();
            return count;
        }).sum();
    }

    private static ItemStack dish(Quality quality) {
        return CTDCuisine.dish(Dish.TIGER_ROAST).of(quality);
    }

    @GameTest(template = "empty")
    public static void itComesOnceEachSpring(GameTestHelper h) {
        RandomSource random = RandomSource.create(7);
        SkyCalendar calendar = SkyCalendar.NEW;
        BeastVisits.Year year = BeastVisits.turned(BeastVisits.Year.NEW, Season.SPRING, calendar, 0, random);
        check(h, year.when().isPresent() && !year.came(), "the moment is drawn when spring begins");
        long when = (long) Math.ceil(year.when().get() * SEASON);
        check(h, !BeastVisits.isDue(year, Season.SPRING, calendar, 0) && !BeastVisits.isDue(year, Season.SPRING, calendar, when - 2), "not before it");
        check(h, BeastVisits.isDue(year, Season.SPRING, calendar, when + 1), "then it comes");
        BeastVisits.Year came = new BeastVisits.Year(year.when(), true, year.visit());
        check(h, BeastVisits.turned(came, Season.SPRING, calendar, SEASON - 1, random) == came && !BeastVisits.isDue(came, Season.SPRING, calendar, SEASON - 1), "only once");
        BeastVisits.Year summer = BeastVisits.turned(came, Season.SPRING, calendar, SEASON, random);
        check(h, !summer.came() && summer.when().isEmpty() && !BeastVisits.isDue(summer, Season.SPRING, calendar, SEASON), "never in summer");
        check(h, BeastVisits.turned(summer, Season.SPRING, calendar, 4 * SEASON, random).when().isPresent(), "again the next year");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itsBodyFollowsItsHead(GameTestHelper h) {
        Trail trail = new Trail(20);
        Vec3 before = new Vec3(0, 50, 0);
        for (int i = 0; i < 200; i++) {
            double angle = i * 0.05;
            Vec3 now = new Vec3(10 * Math.sin(angle), 50, 10 - 10 * Math.cos(angle));
            trail.follow(before, now, new Vec3(1, 0, 0));
            before = now;
        }
        List<Vec3> body = trail.places(before, 1, 1, 18);
        check(h, body.size() == 18, "all its links");
        for (int i = 0; i < 18; i++) {
            double far = body.get(i).distanceTo(i == 0 ? before : body.get(i - 1));
            check(h, far > 0.9 && far < 1.01, "each at its place: " + far);
            check(h, Math.abs(body.get(i).distanceTo(new Vec3(0, 50, 10)) - 10) < 0.2, "where the head went");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itKnowsAWorthyOffering(GameTestHelper h) {
        check(h, BeastOffering.isWorthy(dish(Quality.HEAVENLY), Season.SPRING, 0), "a heavenly dish");
        check(h, !BeastOffering.isWorthy(dish(Quality.GOOD), Season.SPRING, 0), "not a good one");
        check(h, BeastOffering.isWorthy(CTDHerbs.SHADOW_MUSHROOM.item().get().ofYears(HerbStage.ANCESTRAL.years()), Season.SPRING, 0), "an ancestral herb of Wood");
        check(h, !BeastOffering.isWorthy(CTDHerbs.SHADOW_MUSHROOM.item().get().ofYears(HerbStage.MATURE.years()), Season.SPRING, 0), "not a younger one");
        check(h, !BeastOffering.isWorthy(CTDHerbs.MILLENNIAL_GINGER.item().get().ofYears(HerbStage.ANCESTRAL.years()), Season.SPRING, 0), "not one of Fire");
        check(h, !BeastOffering.isWorthy(ItemStack.EMPTY, Season.SPRING, 0), "not an empty hand");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itBlessesWhoGives(GameTestHelper h) {
        FormationScene.play(h, "azbless", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 6));
            AzureDragon dragon = dragon(s);
            p.setItemInHand(InteractionHand.MAIN_HAND, dish(Quality.GOOD));
            dragon.interact(p, InteractionHand.MAIN_HAND);
            check(h, dragon.mode() == Mode.ROAMS && p.getMainHandItem().getCount() == 1, "it leaves what is not worthy of it");
            p.setItemInHand(InteractionHand.MAIN_HAND, dish(Quality.HEAVENLY));
            float before = p.getMaxHealth();
            dragon.getParts()[2].interact(p, InteractionHand.MAIN_HAND);
            check(h, dragon.mode() == Mode.BLESSES && p.getMainHandItem().isEmpty(), "it takes the dish, whatever part of it is touched");
            check(h, p.hasEffect(CTDMobEffects.AZURE_BLESSING) && p.getMaxHealth() == before + 8, "four more hearts");
            check(h, found(s, dragon, CTDDivineBeasts.AZURE_ESSENCE.get()) == 1, "an essence");
            check(h, !dragon.hurt(p.damageSources().playerAttack(p), 10), "nobody strikes it any more");
            for (int i = 0; i < LONG && dragon.mode() == Mode.BLESSES; i++) {
                dragon.part();
            }
            check(h, dragon.mode() == Mode.LEAVES && found(s, dragon, CTDDivineBeasts.AZURE_ESSENCE.get()) == 0, "then it leaves, and gives nothing more");
        });
    }

    @GameTest(template = "empty")
    public static void beatenItBows(GameTestHelper h) {
        FormationScene.play(h, "azbow", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 6));
            AzureDragon dragon = dragon(s);
            check(h, !dragon.hurt(s.level.damageSources().cactus(), 5) && dragon.mode() == Mode.ROAMS, "things do not hurt it");
            check(h, dragon.getParts()[3].hurt(p.damageSources().playerAttack(p), 5) && dragon.getHealth() < dragon.getMaxHealth(), "its body can be struck");
            check(h, dragon.mode() == Mode.FIGHTS && dragon.getTarget() == p, "it fights who strikes it");
            p.setItemInHand(InteractionHand.MAIN_HAND, dish(Quality.HEAVENLY));
            dragon.interact(p, InteractionHand.MAIN_HAND);
            check(h, dragon.mode() == Mode.FIGHTS && !p.getMainHandItem().isEmpty(), "too late for offerings");
            dragon.invulnerableTime = 0;
            dragon.hurt(p.damageSources().playerAttack(p), 10_000);
            check(h, dragon.isAlive() && dragon.mode() == Mode.BOWS && dragon.fight() == null, "it does not die: it bows");
            for (int i = 0; i < LONG && dragon.mode() == Mode.BOWS; i++) {
                dragon.part();
            }
            check(h, dragon.mode() == Mode.LEAVES, "then it leaves");
            check(h, found(s, dragon, CTDDivineBeasts.AZURE_ESSENCE.get()) == 2 && found(s, dragon, CTDItems.SPIRIT_CRYSTAL.get()) == 6, "and leaves its essences and crystals");
        });
    }

    /** Plays an art; the player steps aside each time they are told where it falls, if they are quick. */
    private static float artAgainst(FormationScene s, Step art, String who, boolean isQuick) {
        ServerPlayer p = s.player(who, FormationLevel.NOVICE, new BlockPos(4, 2, 7));
        AzureDragon dragon = dragon(s);
        dragon.fight(p);
        dragon.fight().begin(art, p);
        float hurt = 0;
        for (int i = 0; i < LONG && dragon.fight().step() == art; i++) {
            if (isQuick && i % 16 == 10 && (art == Step.ROOTS || i == 10)) {
                p.setPos(p.position().add(i % 32 == 10 ? 7 : -7, 0, 0));
            }
            dragon.fight().tick();
            hurt += p.getMaxHealth() - p.getHealth();
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
        }
        boolean isOver = dragon.fight().step() == Step.REST;
        dragon.discard();
        p.setPos(p.position().add(0, 60, 0));
        return isOver ? hurt : -1;
    }

    @GameTest(template = "empty")
    public static void itsArtsHit(GameTestHelper h) {
        FormationScene.play(h, "azart", s -> {
            for (Step art : List.of(Step.DIVE, Step.ROOTS, Step.BREATH)) {
                float still = artAgainst(s, art, art.name().toLowerCase() + "s", false);
                check(h, still > 0, art + " hits who does not move, then it rests: " + still);
            }
            check(h, artAgainst(s, Step.DIVE, "diveq", true) == 0, "one can step out of the way of its dive");
            check(h, artAgainst(s, Step.ROOTS, "rootsq", true) == 0, "and out of its roots");
        });
    }

    @GameTest(template = "empty")
    public static void itsLotusesHealIt(GameTestHelper h) {
        FormationScene.play(h, "azbud", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 4));
            AzureDragon dragon = dragon(s);
            dragon.fight(p);
            dragon.setHealth(dragon.getMaxHealth() * 0.6f);
            float low = dragon.getHealth();
            dragon.fight().tick();
            List<SpringBud> buds = s.level.getEntitiesOfClass(SpringBud.class, p.getBoundingBox().inflate(20));
            check(h, ((DragonFight) dragon.fight()).planted() == 1 && buds.size() == 3, "three lotuses at two thirds of its strength: " + buds.size());
            for (int i = 0; i < 40; i++) {
                dragon.fight().tick();
            }
            check(h, dragon.getHealth() > low, "they heal it");
            check(h, ((DragonFight) dragon.fight()).planted() == 1, "it plants them once");
            p.removeAllEffects();                                   // the roots stunned them: they could not strike
            buds.forEach(bud -> bud.hurt(p.damageSources().playerAttack(p), 20));
            check(h, buds.stream().noneMatch(SpringBud::isAlive), "a good blow cuts one");
            float cut = dragon.getHealth();
            for (int i = 0; i < 40; i++) {
                dragon.fight().tick();
            }
            check(h, dragon.getHealth() <= cut, "then it heals no more");
            dragon.discard();
        });
    }
}
