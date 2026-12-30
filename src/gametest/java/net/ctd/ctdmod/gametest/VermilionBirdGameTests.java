package net.ctd.ctdmod.gametest;

import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.SeasonSettings;
import net.ctd.ctdmod.season.SkyCalendar;
import net.ctd.ctdmod.season.beast.BeastFight.Step;
import net.ctd.ctdmod.season.beast.BeastVisits;
import net.ctd.ctdmod.season.beast.BirdFight;
import net.ctd.ctdmod.season.beast.DivineBeast.Mode;
import net.ctd.ctdmod.season.beast.VermilionBird;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Vermilion Bird: what is its own; what all the divine beasts share is in {@link AzureDragonGameTests}. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class VermilionBirdGameTests {
    private static final long SEASON = SeasonSettings.DAYS * (long) Level.TICKS_PER_DAY;
    private static final int LONG = 500;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static VermilionBird bird(FormationScene s) {
        return s.mob(CTDDivineBeasts.VERMILION_BIRD.get(), new BlockPos(4, 6, 0));
    }

    /** Strikes it at the end of its strength. */
    private static void fell(VermilionBird bird, ServerPlayer p) {
        bird.invulnerableTime = 0;
        bird.hurt(p.damageSources().playerAttack(p), 10_000);
    }

    @GameTest(template = "empty")
    public static void theBirdComesInSummer(GameTestHelper h) {
        RandomSource random = RandomSource.create(3);
        SkyCalendar calendar = SkyCalendar.NEW;
        BeastVisits.Year spring = BeastVisits.turned(BeastVisits.Year.NEW, Season.SUMMER, calendar, 0, random);
        check(h, spring.when().isEmpty(), "not in spring");
        BeastVisits.Year summer = BeastVisits.turned(spring, Season.SUMMER, calendar, SEASON, random);
        long when = SEASON + (long) Math.ceil(summer.when().orElseThrow() * SEASON);
        check(h, !BeastVisits.isDue(summer, Season.SUMMER, calendar, when - 2) && BeastVisits.isDue(summer, Season.SUMMER, calendar, when + 1), "once, in summer");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itsFireBlesses(GameTestHelper h) {
        FormationScene.play(h, "vbbless", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 6));
            VermilionBird bird = bird(s);
            ItemStack wood = CTDHerbs.SHADOW_MUSHROOM.item().get().ofYears(HerbStage.ANCESTRAL.years());
            p.setItemInHand(InteractionHand.MAIN_HAND, wood);
            bird.interact(p, InteractionHand.MAIN_HAND);
            check(h, bird.mode() == Mode.ROAMS, "it does not want a herb of Wood");
            p.setItemInHand(InteractionHand.MAIN_HAND, CTDHerbs.MILLENNIAL_GINGER.item().get().ofYears(HerbStage.ANCESTRAL.years()));
            bird.interact(p, InteractionHand.MAIN_HAND);
            check(h, bird.mode() == Mode.BLESSES && p.hasEffect(CTDMobEffects.VERMILION_BLESSING), "one of Fire, it does");
            List<ItemEntity> left = s.level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), item -> item.getItem().is(CTDDivineBeasts.VERMILION_ESSENCE.get()));
            check(h, left.size() == 1, "its essence");
            left.forEach(ItemEntity::discard);
            p.invulnerableTime = 0;
            check(h, !p.hurt(p.damageSources().lava(), 4), "fire does nothing any more");
            Zombie zombie = s.mob(EntityType.ZOMBIE, new BlockPos(6, 2, 6));
            zombie.hurt(p.damageSources().playerAttack(p), 2);
            check(h, zombie.isOnFire(), "their blows set aflame");
            zombie.discard();
            bird.discard();
        });
    }

    @GameTest(template = "empty")
    public static void itFallsAsAnEggFirst(GameTestHelper h) {
        FormationScene.play(h, "vbegg", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 6));
            VermilionBird bird = bird(s);
            bird.fight(p);
            fell(bird, p);
            check(h, bird.isEgg() && bird.mode() == Mode.FIGHTS && bird.fight().step() == Step.EGG, "beaten, it is an egg");
            check(h, bird.getHealth() > 1 && bird.getHealth() < bird.getMaxHealth() / 4, "that can be broken");
            fell(bird, p);
            check(h, !bird.isEgg() && bird.mode() == Mode.BOWS, "broken in time, it bows");
            bird.discard();
        });
    }

    @GameTest(template = "empty")
    public static void itIsBornAgain(GameTestHelper h) {
        FormationScene.play(h, "vbborn", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 6));
            VermilionBird bird = bird(s);
            bird.fight(p);
            float before = Float.MAX_VALUE;
            for (int time = 1; time <= 2; time++) {
                fell(bird, p);
                for (int i = 0; i < LONG && bird.isEgg(); i++) {
                    bird.fight().tick();
                    p.setHealth(p.getMaxHealth());
                }
                check(h, !bird.isEgg() && ((BirdFight) bird.fight()).reborn() == time, "nobody broke it: it is born again");
                check(h, bird.getHealth() > bird.getMaxHealth() * 0.3f && bird.getHealth() < before, "with less strength each time");
                before = bird.getHealth();
            }
            bird.discard();
        });
    }

    /** Plays an art against someone who stands still, or who stays in the air. */
    private static float artAgainst(FormationScene s, Step art, String who, boolean isInTheAir) {
        ServerPlayer p = s.player(who, FormationLevel.NOVICE, new BlockPos(4, 2, 7));
        VermilionBird bird = bird(s);
        bird.fight(p);
        bird.fight().begin(art, p);
        float hurt = 0;
        for (int i = 0; i < LONG && (bird.fight().step() == art || i < 140); i++) {
            if (isInTheAir && i == 30) {
                p.setPos(p.position().add(0, 1.2, 0));
            }
            bird.fight().tick();
            hurt += p.getMaxHealth() - p.getHealth();
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
        }
        bird.discard();
        p.setPos(p.position().add(0, 60, 0));
        return hurt;
    }

    @GameTest(template = "empty")
    public static void itsFireHits(GameTestHelper h) {
        FormationScene.play(h, "vbart", s -> {
            for (Step art : List.of(Step.DIVE, Step.FEATHERS, Step.WAVES)) {
                float hurt = artAgainst(s, art, art.name().toLowerCase(), false);
                check(h, hurt > 0, art + " hits who does not move: " + hurt);
            }
        });
    }

    @GameTest(template = "empty")
    public static void fieldsRipenUnderIt(GameTestHelper h) {
        FormationScene.play(h, "vbfield", s -> {
            VermilionBird bird = bird(s);
            BlockPos field = bird.blockPosition().offset(2, -4, 1);
            BlockPos fire = field.offset(-3, 0, 0);
            s.level.setBlockAndUpdate(field.below(), Blocks.FARMLAND.defaultBlockState());
            s.level.setBlockAndUpdate(field, Blocks.WHEAT.defaultBlockState());
            s.level.setBlockAndUpdate(fire.below(), Blocks.STONE.defaultBlockState());
            s.level.setBlockAndUpdate(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
            for (int i = 0; i < 60; i++) {
                bird.passes();
            }
            check(h, s.level.getBlockState(field).getBlock() instanceof CropBlock crop && crop.isMaxAge(s.level.getBlockState(field)), "the wheat is ripe");
            check(h, s.level.getBlockState(fire).getValue(CampfireBlock.LIT), "the fire burns again");
            for (BlockPos at : List.of(field, fire, field.below(), fire.below())) {
                s.level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            }
            bird.discard();
        });
    }
}
