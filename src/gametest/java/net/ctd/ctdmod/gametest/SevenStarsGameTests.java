package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.TalismanFeat;
import net.ctd.ctdmod.combat.feat.ThunderFeat;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StrikeProfile;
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

/** The sword of the seven stars, that of the Taoists: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SevenStarsGameTests {
    private static final String STARS = "sword/seven_stars";
    private static final float HEALTH = 1000;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 1.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:taoistes_master_sword"))));
        MasteryGameTests.master(p, STARS, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(STARS), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills nor moves. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double aside, double far) {
        Husk husk = mob(h, EntityType.HUSK, p, aside, far);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        husk.setHealth(HEALTH);
        return husk;
    }

    @GameTest(template = "empty")
    public static void onlyTheTaoistsTeachIt(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(STARS::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(STARS::equals), "only from the Taoists");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fiveBlowsAndTheLastCallsThunder(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        check(h, f.rules().strikes().size() == 5, "five blows");
        check(h, f.rules().strikes().getLast().feats().stream().anyMatch(ThunderFeat.class::isInstance), "the last one calls it");
        for (StrikeProfile blow : f.rules().strikes()) {
            Husk near = post(h, p, 0, 2);
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, near.getHealth() < HEALTH, blow.movement() + " touches");
            near.discard();
        }
        h.succeed();
    }

    /** Seven bolts at seven places: they take someone whom the blade does not reach, once. */
    @GameTest(template = "empty")
    public static void theHeavyBlowDrawsTheDipper(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile heavy = f.rules().heavy();
        ThunderFeat dipper = (ThunderFeat) heavy.feats().stream().filter(ThunderFeat.class::isInstance).findFirst().orElseThrow();
        check(h, dipper.bolts().size() == 7, "seven stars");
        Husk aside = post(h, p, -2.5, 5);
        f.begin(StrikeAction.sudden(heavy));
        ticks(f, heavy.length());
        h.runAfterDelay(dipper.bolts().getLast().after() + 4, () -> {
            check(h, aside.getHealth() < HEALTH, "it is struck");
            h.succeed();
        });
    }

    private static TalismanFeat paper(Fighter f) {
        return (TalismanFeat) f.rules().technique().orElseThrow().blow().feats().stream().filter(TalismanFeat.class::isInstance).findFirst().orElseThrow();
    }

    /** It waits for the next blow of whoever stuck it, and takes those around as well. */
    @GameTest(template = "empty")
    public static void theTalismanBurstsWithTheNextBlow(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk stuck = post(h, p, 0, 2), beside = post(h, p, 2.2, 3);
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, f.rules().technique().orElseThrow().blow().length());
        h.runAfterDelay(6, () -> {
            check(h, beside.getHealth() == HEALTH, "it waits");
            stuck.invulnerableTime = 0;
            StrikeProfile thrust = f.rules().strikes().get(2);
            f.begin(StrikeAction.sudden(thrust));
            ticks(f, thrust.length());
        });
        h.runAfterDelay(16, () -> {
            check(h, stuck.getHealth() < HEALTH && beside.getHealth() < HEALTH, "it bursts around them");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theTalismanBurstsByItselfInTheEnd(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk beside = post(h, p, 2.2, 3);
        post(h, p, 0, 2);
        int lasts = paper(f).lasts();
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, f.rules().technique().orElseThrow().blow().length());
        h.runAfterDelay(lasts - 10, () -> check(h, beside.getHealth() == HEALTH, "it waits"));
        h.runAfterDelay(lasts + 10, () -> {
            check(h, beside.getHealth() < HEALTH, "it bursts");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void sevenStepsSevenBolts(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        var blow = f.rules().secret().orElseThrow().blow();
        check(h, blow.feats().stream().filter(ThunderFeat.class::isInstance).count() == 7, "seven bolts");
        Husk husk = post(h, p, 0, 3);
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, blow.length());
        check(h, husk.getHealth() < HEALTH, "they fall on whoever is ahead");
        h.succeed();
    }
}
