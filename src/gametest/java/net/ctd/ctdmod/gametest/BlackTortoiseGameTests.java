package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.function.BiConsumer;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.season.beast.BeastFight.Step;
import net.ctd.ctdmod.season.beast.BlackTortoise;
import net.ctd.ctdmod.season.beast.DivineBeast.Mode;
import net.ctd.ctdmod.season.beast.TortoiseFight;
import net.ctd.ctdmod.season.beast.TortoiseSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Black Tortoise: what is its own; what all the divine beasts share is in {@link AzureDragonGameTests}. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class BlackTortoiseGameTests {
    private static final int LONG = 500;
    private static final double ON_TOP = TortoiseSettings.STANDS + BlackTortoise.height(0);

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static BlackTortoise tortoise(FormationScene s) {
        return s.mob(CTDDivineBeasts.BLACK_TORTOISE.get(), new BlockPos(4, 6, -6));
    }

    private static float struck(BlackTortoise tortoise, Entity part, ServerPlayer p) {
        float before = tortoise.getHealth();
        tortoise.invulnerableTime = 0;
        part.hurt(p.damageSources().playerAttack(p), 60);
        return before - tortoise.getHealth();
    }

    @GameTest(template = "empty")
    public static void itsWaterBlesses(GameTestHelper h) {
        FormationScene.play(h, "btbless", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 8));
            BlackTortoise tortoise = tortoise(s);
            float before = p.getMaxHealth();
            p.setItemInHand(InteractionHand.MAIN_HAND, CTDHerbs.SPIRIT_DEW_GRASS.item().get().ofYears(HerbStage.ANCESTRAL.years()));
            tortoise.interact(p, InteractionHand.MAIN_HAND);
            check(h, tortoise.mode() == Mode.BLESSES && p.hasEffect(CTDMobEffects.BLACK_BLESSING), "it takes an ancestral herb of Water");
            check(h, p.getMaxHealth() == before + 10, "and gives more life");
            List<ItemEntity> left = s.level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), item -> item.getItem().is(CTDDivineBeasts.BLACK_ESSENCE.get()));
            check(h, left.size() == 1, "and its essence");
            left.forEach(ItemEntity::discard);
            tortoise.discard();
        });
    }

    @GameTest(template = "empty")
    public static void onlyItsSerpentCanBeHurt(GameTestHelper h) {
        FormationScene.play(h, "btserpent", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 8));
            BlackTortoise tortoise = tortoise(s);
            tortoise.fight(p);
            Entity serpent = tortoise.getParts()[0];
            Entity shell = tortoise.getParts()[tortoise.getParts().length - 1];
            check(h, !tortoise.carries(p), "they are on the ground");
            float hard = struck(tortoise, shell, p);
            float afar = struck(tortoise, serpent, p);
            p.setPos(tortoise.position().add(2.5, ON_TOP, 0));
            check(h, tortoise.carries(p), "they are on its back");
            float near = struck(tortoise, serpent, p);
            check(h, near > afar * 2 && afar > hard * 2 && hard > 0, "its serpent is hurt by who climbed: " + hard + " " + afar + " " + near);
            check(h, struck(tortoise, shell, p) < near / 4, "its shell never is");
            check(h, BlackTortoise.height(0) == 4 && BlackTortoise.height(6.8) == 1 && BlackTortoise.height(6.5) == 1.5 && BlackTortoise.height(8) == 0, "it goes up in steps");
            tortoise.goAway();
            check(h, !tortoise.carries(p), "it does not take them to the sky");
            tortoise.discard();
        });
    }

    /** Where who stands at the place of {@link #art} has their feet. */
    private static double floor(GameTestHelper h) {
        return h.absolutePos(new BlockPos(4, 2, 7)).getY();
    }

    /** Plays an art to its end. @param moves what who it is meant for does at each tick @return how much they were hurt */
    private static float art(FormationScene s, Step art, String who, Vec3 off, BiConsumer<BlackTortoise, ServerPlayer> moves) {
        ServerPlayer p = s.player(who, FormationLevel.NOVICE, new BlockPos(4, 2, 7));
        BlackTortoise tortoise = tortoise(s);
        tortoise.setPos(p.position().subtract(off));
        tortoise.fight(p);
        TortoiseFight fight = (TortoiseFight) tortoise.fight();
        fight.begin(art, p);
        float hurt = 0;
        for (int i = 0; i < LONG && fight.step() == art; i++) {
            moves.accept(tortoise, p);
            fight.tick();
            hurt += p.getMaxHealth() - p.getHealth();
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
        }
        for (int i = 0; i < 40; i++) {                                                      // the tide goes on for a while
            fight.tick();
        }
        tortoise.goAway();
        tortoise.discard();
        p.setPos(p.position().add(0, 90, 0));
        return hurt;
    }

    @GameTest(template = "empty")
    public static void itsArtsHit(GameTestHelper h) {
        FormationScene.play(h, "btart", s -> {
            Vec3 near = new Vec3(0, 0, 11);
            check(h, art(s, Step.STOMP, "stomp", near, (tortoise, p) -> { }) > 0, "ice comes out under them");
            check(h, art(s, Step.SWEEP, "sweep", near, (tortoise, p) -> { }) > 0, "the breath meets them");
            check(h, art(s, Step.SWEEP, "jump", near, (tortoise, p) -> p.setPos(p.getX(), floor(h) + 0.8, p.getZ())) == 0, "one can jump over it");
            check(h, art(s, Step.TIDE, "tide", near, (tortoise, p) -> { }) > 0, "the wave takes them");
            check(h, art(s, Step.TIDE, "top", new Vec3(2.5, 0, 0), (tortoise, p) -> p.setPos(tortoise.position().add(2.5, ON_TOP, 0))) == 0, "not who is on its back");
        });
    }

    @GameTest(template = "empty")
    public static void itLiesDownThenShakesThemOff(GameTestHelper h) {
        FormationScene.play(h, "btshake", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(4, 2, 7));
            BlackTortoise tortoise = tortoise(s);
            tortoise.fight(p);
            TortoiseFight fight = (TortoiseFight) tortoise.fight();
            fight.begin(Step.STOMP, p);
            for (int i = 0; i < LONG && fight.step() == Step.STOMP; i++) {
                fight.tick();
                p.setHealth(p.getMaxHealth());
            }
            check(h, fight.step() == Step.STUNNED && tortoise.isLying(), "it lies there after it struck the ground");
            boolean isBitten = false;
            boolean isShaken = false;
            for (int i = 0; i < LONG && !isShaken; i++) {
                p.setPos(tortoise.position().add(2.5, ON_TOP, 0));
                p.setDeltaMovement(Vec3.ZERO);
                fight.tick();
                isBitten |= p.getHealth() < p.getMaxHealth() && fight.step() != Step.SHAKE;
                p.setHealth(p.getMaxHealth());
                p.invulnerableTime = 0;
                isShaken = fight.step() == Step.SHAKE && p.getDeltaMovement().horizontalDistance() > 1;
            }
            check(h, isBitten, "its serpent bites who stands there");
            check(h, isShaken, "in the end it throws them off");
            tortoise.goAway();
            tortoise.discard();
        });
    }

    @GameTest(template = "empty")
    public static void waterFreezesUnderIt(GameTestHelper h) {
        FormationScene.play(h, "btice", s -> {
            BlackTortoise tortoise = tortoise(s);
            BlockPos water = tortoise.blockPosition().offset(2, -5, 1);
            s.level.setBlockAndUpdate(water.below(), Blocks.STONE.defaultBlockState());
            s.level.setBlock(water, Blocks.WATER.defaultBlockState(), 2);
            tortoise.passes();
            check(h, s.level.getBlockState(water).is(Blocks.FROSTED_ICE), "it walks on ice");
            s.level.setBlockAndUpdate(water, Blocks.AIR.defaultBlockState());
            s.level.setBlockAndUpdate(water.below(), Blocks.AIR.defaultBlockState());
            tortoise.discard();
        });
    }
}
