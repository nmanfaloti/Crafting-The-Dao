package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.boon.Reply;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The eighteen hands of the arhat, the gauntlets of Shaolin: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class ArhatGameTests {
    private static final String ARHAT = "gauntlets/arhat";
    private static final float HURTS = 6;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:shaolin_master_gauntlets"))));
        MasteryGameTests.master(p, ARHAT, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(ARHAT), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills nor moves, at this distance ahead. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double far) {
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, 1, 2, 1);
        husk.setPos(p.position().add(Fighter.of(p).heading(0).scale(far)));
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        return husk;
    }

    /** They have asked for their technique, and stand behind their palm. */
    private static Fighter waiting(GameTestHelper h, ServerPlayer p) {
        Fighter f = Fighter.of(p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        check(h, technique.needsBlow(), "it waits for a blow");
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, technique.blow().from() + 1);
        check(h, f.boon() instanceof Reply, "they wait");
        return f;
    }

    private static boolean strikes(Husk husk, ServerPlayer p) {
        p.invulnerableTime = 0;
        return p.hurt(p.damageSources().mobAttack(husk), HURTS);
    }

    @GameTest(template = "empty")
    public static void onlyShaolinTeachesTheEighteenHands(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(ARHAT::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(ARHAT::equals), "only from Shaolin");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBlowOfTheArhatReaches(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        check(h, f.rules().strikes().size() == 6, "six blows");
        for (StrikeProfile blow : f.rules().strikes()) {
            float before = husk.getHealth();
            husk.invulnerableTime = 0;
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, husk.getHealth() < before, blow.movement() + " touches");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aBlowOnThePalmIsGivenBack(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Husk husk = post(h, p, 2);
        Fighter f = waiting(h, p);
        float health = p.getHealth(), posture = f.posture().value();
        check(h, !strikes(husk, p), "it goes nowhere");
        check(h, p.getHealth() == health && f.posture().value() == posture, "they feel nothing");
        ticks(f, 1);
        check(h, f.boon() == null, "once only");
        ticks(f, 8);
        check(h, husk.getHealth() < 1000, "and it comes back");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void thePalmThatNobodyStrikesDoesNothing(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Husk husk = post(h, p, 2);
        Fighter f = waiting(h, p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        ticks(f, technique.blow().length());
        check(h, f.boon() == null && husk.getHealth() == 1000, "nothing came, nothing goes");
        check(h, f.tired(technique) > 0, "and it has to rest");
        float health = p.getHealth();
        strikes(husk, p);
        check(h, p.getHealth() < health, "it is over");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eighteenHandsStrike(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        check(h, f.press(CombatInput.SECRET), "it starts");
        int hands = 0;
        for (int t = 0; t < f.rules().secret().orElseThrow().blow().length(); t++) {
            float health = husk.getHealth();
            ticks(f, 1);
            hands += husk.getHealth() < health ? 1 : 0;
        }
        check(h, hands == 18, "eighteen hands, not " + hands);
        h.succeed();
    }
}
