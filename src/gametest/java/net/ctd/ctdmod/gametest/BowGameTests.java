package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Opening;
import net.ctd.ctdmod.combat.Posture;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.LeapAction;
import net.ctd.ctdmod.combat.action.TechniqueAction;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The bow: see docs/specs/weapon-bow.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class BowGameTests {
    private static final String MOON = "bow/moon";
    /** Ticks for an arrow to cross the room. */
    private static final int CROSSES = 6;

    private static ServerPlayer archer(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForgeWeapons.MORTAL_BOW.get()));
        ticks(Fighter.of(p), 1);
        return p;
    }

    private static Husk husk(GameTestHelper h, LivingEntity from, double x, double z) {
        Husk husk = mob(h, EntityType.HUSK, from, x, z);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        husk.setHealth(400);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        return husk;
    }

    private static boolean hurt(LivingEntity body) { return body.getHealth() < body.getMaxHealth(); }

    private static void shoot(Fighter f) {
        click(f);
        ticks(f, f.rules().strikes().getFirst().from());
    }

    @GameTest(template = "empty")
    public static void anArrowCrossesTheRoomAndHurtsOnce(GameTestHelper h) {
        ServerPlayer p = archer(h);
        Husk husk = husk(h, p, 0, 6);
        shoot(Fighter.of(p));
        check(h, !hurt(husk), "it takes time to get there");
        h.runAfterDelay(CROSSES, () -> {
            float health = husk.getHealth();
            check(h, hurt(husk), "it touches from afar");
            ticks(Fighter.of(p), 20);
            check(h, husk.getHealth() == health, "once");
            husk.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theBowItselfTouchesNobodyWhenItShoots(GameTestHelper h) {
        ServerPlayer p = archer(h);
        Husk husk = husk(h, p, 1.6, 1);
        shoot(Fighter.of(p));
        ticks(Fighter.of(p), 10);
        h.runAfterDelay(CROSSES, () -> {
            check(h, !hurt(husk), "only what is on the way of the arrow is touched");
            husk.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aWallStopsAnArrow(GameTestHelper h) {
        ServerPlayer p = archer(h);
        Husk husk = husk(h, p, 0, 6);
        for (int y = 2; y < 5; y++) h.setBlock(new BlockPos(4, y, 5), Blocks.STONE);
        shoot(Fighter.of(p));
        h.runAfterDelay(CROSSES, () -> {
            check(h, !hurt(husk), "the wall took it");
            husk.discard();
            h.succeed();
        });
    }

    /** An enemy who guards or deflects an arrow is not hurt; and who shot it, far away, does not lose their footing. */
    private static void against(GameTestHelper h, boolean deflects) {
        ServerPlayer p = archer(h);
        WanderingCultivator foe = cultivator(h, 4.5, 4.5, DuelSkill.MASTER, "sword");
        foe.setNoAi(true);
        foe.setYRot(180);
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        ticks(him, 1);
        him.press(CombatInput.GUARD);
        ticks(him, deflects ? 1 : 10);
        f.posture().set(50);
        shoot(f);
        check(h, !hurt(foe), "no wound");
        check(h, f.posture().value() >= 50, "the archer stands: " + f.posture().value());
        check(h, him.openings().has(Opening.COUNTER) == deflects, "a deflection opens a counter");
        check(h, him.posture().value() < Posture.MAX == !deflects, "a guard costs posture: " + him.posture().value());
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anArrowIsGuarded(GameTestHelper h) { against(h, false); }

    @GameTest(template = "empty")
    public static void aDeflectedArrowDoesNotShakeTheArcher(GameTestHelper h) {
        against(h, true);
    }

    @GameTest(template = "empty")
    public static void aGreatShotGrowsAsItIsHeld(GameTestHelper h) {
        ServerPlayer p = archer(h);
        Husk husk = husk(h, p, 0, 3);
        Fighter f = Fighter.of(p);
        int from = f.rules().heavy().from();
        f.press(CombatInput.HEAVY);
        f.press(CombatInput.RELEASE);
        ticks(f, from + 30);
        float quick = husk.getMaxHealth() - husk.getHealth();
        husk.setHealth(husk.getMaxHealth());
        husk.invulnerableTime = 0;
        f.press(CombatInput.HEAVY);
        ticks(f, from + f.rules().heavy().gather().orElseThrow().full());
        check(h, husk.getHealth() == husk.getMaxHealth(), "it does not go by itself");
        f.press(CombatInput.RELEASE);
        ticks(f, 3);
        h.runAfterDelay(CROSSES, () -> {
            float held = husk.getMaxHealth() - husk.getHealth();
            check(h, quick > 0 && held > quick * 3, "held " + held + ", quick " + quick);
            husk.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theGreatMoonShotGoesThrough(GameTestHelper h) {
        ServerPlayer p = archer(h);
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(MOON));
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        Husk near = husk(h, p, 0, 3), far = husk(h, p, 0, 6);
        f.press(CombatInput.HEAVY);
        f.press(CombatInput.RELEASE);
        ticks(f, 20);
        h.runAfterDelay(CROSSES, () -> {
            check(h, hurt(near) && hurt(far), "both: " + near.getHealth() + ", " + far.getHealth());
            near.discard();
            far.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theTechniqueRainsFromTheSky(GameTestHelper h) {
        ServerPlayer p = archer(h);
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(MOON));
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        Husk husk = husk(h, p, 0, 4);
        check(h, f.press(CombatInput.TECHNIQUE) && f.action() instanceof LeapAction, "it leaves the ground");
        ticks(f, 10);
        check(h, f.isUntouched(), "nobody reaches them up there");
        ticks(f, 80);
        h.runAfterDelay(CROSSES, () -> {
            check(h, hurt(husk), "arrows fell on it");
            check(h, f.action() == null, "and they are back");
            husk.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void theSecretFallsLongAfter(GameTestHelper h) {
        ServerPlayer p = archer(h);
        MasteryGameTests.master(p, MOON, MasteryLevel.MASTER);
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        Husk under = husk(h, p, 0, 4), aside = husk(h, p, 3.5, 4);
        check(h, f.press(CombatInput.SECRET) && f.action() instanceof TechniqueAction, "it begins");
        ticks(f, 60);
        check(h, f.action() == null, "they are free long before it falls");
        h.runAfterDelay(25, () -> check(h, !hurt(under) && !hurt(aside), "silence"));
        h.runAfterDelay(44, () -> check(h, hurt(under) && !hurt(aside), "the column"));
        h.runAfterDelay(70, () -> {
            check(h, hurt(aside) && aside.getHealth() > under.getHealth(), "then the rain: " + aside.getHealth() + ", " + under.getHealth());
            under.discard();
            aside.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aCultivatorShootsToo(GameTestHelper h) {
        WanderingCultivator foe = cultivator(h, 4.5, 1.5, DuelSkill.MASTER, "bow");
        foe.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForgeWeapons.MORTAL_BOW.get()));            // none of them carries one yet
        foe.setNoAi(true);
        ServerPlayer p = player(h, 6.5, 7.5, 180, GameType.SURVIVAL);
        unprotected(p);
        foe.setTarget(p);
        Fighter him = Fighter.of(foe);
        ticks(him, 1);
        him.begin(blow(him, Signal.NONE));
        ticks(him, him.rules().strikes().getFirst().from());
        h.runAfterDelay(CROSSES, () -> {
            check(h, hurt(p), "at whom they fight, not where they look: " + him.style() + ", " + him.action() + ", " + foe.getTarget());
            foe.discard();
            h.succeed();
        });
    }
}
