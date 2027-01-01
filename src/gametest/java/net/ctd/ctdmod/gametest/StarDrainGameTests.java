package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.CombatGameTests.mob;
import static net.ctd.ctdmod.gametest.FreeSkillGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;
import static net.ctd.ctdmod.gametest.SealingFingerGameTests.facing;
import static net.ctd.ctdmod.gametest.SkillGameTests.ALL;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.skill.*;
import net.ctd.ctdmod.skill.effect.StarDrain;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

/** The hand that draws and drinks. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class StarDrainGameTests {
    static final ResourceLocation DRAIN = id("star_drain");
    /** They have the lanes for themselves. */
    private static final String BATCH = "star_drain";
    /** Ticks before the hand is open, those it can stay so, and the share of the reserve it drinks in one. */
    private static final int STRIKE = 4, LIMIT = 60;
    private static final float SIP = 0.03f / 20;

    private static ServerPlayer open(GameTestHelper h, int lane) { return who(h, lane, DRAIN); }

    private static void hold(GameTestHelper h, ServerPlayer p, int held) {
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        ticks(p, STRIKE + held);
    }

    private static boolean about(float a, float b) { return Math.abs(a - b) < ALL * SIP * 1.5f; }

    @GameTest(template = "empty", batch = BATCH)
    public static void itDrawsWhoIsFar(GameTestHelper h) {
        ServerPlayer p = open(h, 0);
        Zombie zombie = zombie(h, p, 0, 6);
        hold(h, p, 5);
        check(h, StarDrain.holds(zombie) && zombie.getDeltaMovement().z < -0.1, "towards the hand: " + zombie.getDeltaMovement());
        check(h, zombie.getDeltaMovement().z > -0.3, "not too fast: " + zombie.getDeltaMovement());
        SkillCaster.of(p).letGo();
        ticks(p, 20);
        check(h, !StarDrain.holds(zombie) && uses(p, DRAIN) == 1, "let go, it served");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whatIsDrunkGoesFromOneReserveToTheOther(GameTestHelper h) {
        ServerPlayer p = open(h, 1);
        ServerPlayer other = facing(h, p, 1.5);
        qi(other, ALL, levelOf(9));
        qi(p, ALL / 2, levelOf(5));
        check(h, SkillCaster.of(p).cast(0, 0), "cast");
        float mine = ReserveQi.valeur(p);
        float theirs = ReserveQi.valeur(other);
        ticks(p, STRIKE + 21);
        float won = ReserveQi.valeur(p) - mine;
        check(h, won > 0 && Math.abs(won - (theirs - ReserveQi.valeur(other))) < 0.01f, "nothing is lost: " + won);
        check(h, Math.abs(won / ReserveQi.max(p) - 0.03f) < 2 * SIP, "three hundredths a second: " + won / ReserveQi.max(p));
        SkillCaster.of(p).letGo();
        ticks(p, 20);
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aReserveNeverOverflows(GameTestHelper h) {
        ServerPlayer p = open(h, 2);
        ServerPlayer other = facing(h, p, 1.5);
        qi(other, ALL, levelOf(9));
        hold(h, p, 0);
        qi(p, ALL * 0.99f, levelOf(5));
        int level = p.getData(CTDAttachments.CULTIVATION).level();
        float before = p.getData(CTDAttachments.CULTIVATION).qi();
        ticks(p, 21);
        check(h, qi(p) == ALL, "full, no more: " + qi(p));
        check(h, p.getData(CTDAttachments.CULTIVATION).level() == level && p.getData(CTDAttachments.CULTIVATION).qi() == before, "their cultivation does not move");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void drinkingTooMuchHurts(GameTestHelper h) {
        ServerPlayer p = open(h, 3);
        ServerPlayer other = facing(h, p, 1.5);
        qi(other, ALL, levelOf(9));
        float before = p.getHealth();
        hold(h, p, 38);
        check(h, p.getHealth() == before && StarDrain.holds(other), "nothing for nearly two seconds");
        ticks(p, 6);
        check(h, p.getHealth() < before && !StarDrain.holds(other), "then it comes out: " + p.getHealth());
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aCreatureLosesItsLifeInstead(GameTestHelper h) {
        ServerPlayer p = open(h, 4);
        Zombie zombie = zombie(h, p, 0, 1.5);
        qi(p, ALL / 2, levelOf(5));
        hold(h, p, 20);
        check(h, zombie.getHealth() < zombie.getMaxHealth(), "half a heart a second: " + zombie.getHealth());
        check(h, about(qi(p), ALL / 2), "and it gives back what the cast cost: " + qi(p));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aCreatureIsDrunkFromAfarButGivesLittle(GameTestHelper h) {
        ServerPlayer p = open(h, 7);
        Zombie zombie = zombie(h, p, 0, 6);
        qi(p, ALL / 2, levelOf(5));
        check(h, SkillCaster.of(p).cast(0, 0), "cast");
        float before = qi(p);
        ticks(p, STRIKE + 20);
        check(h, zombie.distanceTo(p) > 5 && zombie.getHealth() < zombie.getMaxHealth(), "from where it is: " + zombie.distanceTo(p));
        check(h, about(qi(p) - before, ALL * 0.03f), "three hundredths a second: " + (qi(p) - before));
        ticks(p, 18);
        check(h, StarDrain.holds(zombie) && Math.abs(qi(p) - before - ALL * 0.05f) < 0.05f, "five hundredths, no more: " + (qi(p) - before));
        SkillCaster.of(p).letGo();
        ticks(p, 20);
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aMasterDrinksMoreInTheSameTime(GameTestHelper h) {
        ServerPlayer p = open(h, 9);
        SkillKnowledge.set(p, new PlayerSkills(Map.of(DRAIN, 350), List.of(Optional.of(DRAIN))));
        check(h, SkillKnowledge.rank(p, DRAIN, skill(h, DRAIN)) == 5, "the last rank");
        Zombie zombie = zombie(h, p, 0, 6);
        zombie.setHealth(zombie.getMaxHealth());
        qi(p, ALL / 2, levelOf(5));
        check(h, SkillCaster.of(p).cast(0, 0), "cast");
        float before = qi(p);
        float life = p.getHealth();
        ticks(p, STRIKE + 20);
        check(h, Math.abs(qi(p) - before - ALL * 0.07f) < ALL * 0.07f / 20 * 1.5f, "seven hundredths a second: " + (qi(p) - before));
        ticks(p, 18);
        check(h, StarDrain.holds(zombie) && p.getHealth() == life && Math.abs(qi(p) - before - ALL * 0.13f) < 0.05f, "thirteen from a monster: " + (qi(p) - before));
        ticks(p, 6);
        check(h, !StarDrain.holds(zombie) && p.getHealth() < life, "too much after two seconds, as ever: " + p.getHealth());
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aCultivatorIsDrunkAsAPlayer(GameTestHelper h) {
        ServerPlayer p = open(h, 8);
        WanderingCultivator other = mob(h, CTDEntities.WANDERING_CULTIVATOR.get(), p, 0, 4);
        qi(p, ALL / 2, levelOf(5));
        check(h, SkillCaster.of(p).cast(0, 0), "cast");
        float before = qi(p);
        ticks(p, STRIKE + 38);
        check(h, StarDrain.holds(other) && other.getHealth() == other.getMaxHealth(), "their Qi, not their life: " + other.getHealth());
        check(h, about(qi(p) - before, ALL * 0.057f), "over what a monster gives: " + (qi(p) - before));
        SkillCaster.of(p).letGo();
        ticks(p, 20);
        other.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBlowOrAWallClosesTheHand(GameTestHelper h) {
        ServerPlayer p = open(h, 5);
        Zombie zombie = zombie(h, p, 0, 5);
        hold(h, p, 3);
        p.hurt(p.damageSources().mobAttack(zombie), 1);
        ticks(p, 1);
        check(h, !StarDrain.holds(zombie), "a blow");
        ticks(p, 30);
        p.setHealth(p.getMaxHealth());
        hold(h, p, 3);
        check(h, StarDrain.holds(zombie), "again");
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) set(h, p.blockPosition().offset(x, y, 2), Blocks.STONE.defaultBlockState());
        ticks(p, 1);
        check(h, !StarDrain.holds(zombie), "a wall");
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) set(h, p.blockPosition().offset(x, y, 2), Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerResistsTheNextHand(GameTestHelper h) {
        ServerPlayer p = open(h, 6);
        ServerPlayer other = facing(h, p, 5);
        hold(h, p, 3);
        check(h, StarDrain.holds(other), "held");
        SkillCaster.of(p).letGo();
        ticks(p, 20);
        hold(h, p, 3);
        check(h, !StarDrain.holds(other), "not again so soon");
        ticks(p, LIMIT + 20);
        check(h, !SkillCaster.of(p).isCasting() && uses(p, DRAIN) == 1, "the hand closes by itself, and held nobody");
        h.succeed();
    }
}
