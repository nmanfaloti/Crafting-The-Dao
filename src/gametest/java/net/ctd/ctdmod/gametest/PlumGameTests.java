package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.boon.Blossoms;
import net.ctd.ctdmod.combat.boon.BlossomsProfile;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The twenty-four swords of the plum blossom: see docs/specs/mont-hua-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class PlumGameTests {
    private static final String PLUM = "sword/plum";

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:mortal_sword"))));
        MasteryGameTests.master(p, PLUM, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(PLUM), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills nor moves, at this distance ahead. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double far) {
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, 1, 2, 1);
        husk.setPos(p.position().add(Fighter.of(p).heading(0).scale(far)));
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        return husk;
    }

    @GameTest(template = "empty")
    public static void everyBlowOfThePlumReaches(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2.4);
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
    public static void theBranchBendsThenStings(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2.4);
        TechniqueProfile bends = f.rules().technique().orElseThrow();
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, 1);
        Vec3 ahead = p.getEyePosition().add(f.heading(0)), behind = p.getEyePosition().subtract(f.heading(0));
        check(h, Defence.judge(f, new Incoming(husk, ahead, Signal.NONE, 5, true, false)) == Defence.Outcome.DEFLECTED, "what comes from ahead is turned aside");
        check(h, Defence.judge(f, new Incoming(husk, behind, Signal.NONE, 5, true, false)) == Defence.Outcome.RECEIVED, "not from behind");
        int stings = 0;
        for (int t = 1; t < bends.blow().length(); t++) {
            float before = husk.getHealth();
            ticks(f, 1);
            stings += husk.getHealth() < before ? 1 : 0;
        }
        check(h, stings == 3, "three stings, not " + stings);
        check(h, !f.turns(), "the sword turns nothing aside any more");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void thePlumTreeBloomsFromFiveSides(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2.4);
        Vec3 before = p.position();
        TechniqueProfile secret = f.rules().secret().orElseThrow();
        BlossomsProfile told = (BlossomsProfile) secret.boon().orElseThrow();
        check(h, f.press(CombatInput.SECRET), "it starts");
        int cuts = 0;
        for (int t = 0; t < secret.blow().length(); t++) {
            float health = husk.getHealth();
            ticks(f, 1);
            cuts += husk.getHealth() < health ? 1 : 0;
            if (f.boon() instanceof Blossoms && f.boon().left() > 0) check(h, f.isUntouched(), "nothing touches petals");
        }
        check(h, cuts == 5, "five blows, not " + cuts);
        check(h, f.boon() == null && !f.isUntouched(), "they are back, " + told.ticks() + " ticks later");
        check(h, p.position().subtract(husk.position()).dot(before.subtract(husk.position())) < 0, "behind whom they struck, not " + p.position().subtract(before) + " for one at " + husk.position().subtract(before));
        h.succeed();
    }

    /** Only Mount Hua teaches it. */
    @GameTest(template = "empty")
    public static void nobodyFindsThePlumByChance(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(PLUM::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(PLUM::equals), "but it is not found");
        check(h, CombatStyles.common(registries).anyMatch("sword/swallow"::equals), "the classical ones are");
        h.succeed();
    }
}
