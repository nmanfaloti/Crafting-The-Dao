package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.BlackFires;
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

/** The demon of the heavens, that of the cult: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class DemonOfTheHeavensGameTests {
    private static final String DEMON = "sword/demon";
    private static final float HEALTH = 1000;
    /** Ticks after which the burst of the secret is over for sure. */
    private static final int BURSTS = 15;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 1.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:demon_celeste_master_sword"))));
        MasteryGameTests.master(p, DEMON, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(DEMON), "the style is " + Fighter.of(p).style());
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
    public static void onlyTheHeavenlyDemonTeachesIt(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(DEMON::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(DEMON::equals), "only from the cult");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theLastBlowsLeaveFire(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        check(h, f.rules().strikes().size() == 5, "five blows");
        int before = 0;
        for (int i = 0; i < 5; i++) {
            StrikeProfile blow = f.rules().strikes().get(i);
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, BlackFires.of(p) > before == i >= 2, blow.movement() + ": " + BlackFires.of(p));
            before = BlackFires.of(p);
        }
        check(h, before <= BlackFires.MOST, "too many");
        h.succeed();
    }

    /** Whoever stays in it burns, then it goes out. */
    @GameTest(template = "empty")
    public static void theFireBurnsThenGoesOut(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile blow = f.rules().strikes().get(3);
        f.begin(StrikeAction.sudden(blow));
        ticks(f, blow.length());
        check(h, BlackFires.of(p) == 1, "one fire");
        Husk near = post(h, p, 0, 3.2);
        h.runAfterDelay(25, () -> check(h, near.getHealth() < HEALTH, "it burns them"));
        h.runAfterDelay(80, () -> {
            check(h, BlackFires.of(p) == 0, "it still burns");
            h.succeed();
        });
    }

    /** Whoever never lit any may call it too: only the burst comes. */
    @GameTest(template = "empty")
    public static void theSecretNeedsNoFire(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk near = post(h, p, 0, 2);
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, f.rules().secret().orElseThrow().blow().length() + 4);
        check(h, BlackFires.of(p) == 0, "nothing was lit");
        // the burst goes by the clock of the world, not by that of the fighter
        h.runAfterDelay(BURSTS, () -> {
            check(h, near.getHealth() < HEALTH, "it bursts");
            h.succeed();
        });
    }

    /** The fire goes through whoever stands between it and the blade. */
    @GameTest(template = "empty")
    public static void theSecretCallsTheFireBack(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile heavy = f.rules().strikes().get(4);
        f.begin(StrikeAction.sudden(heavy));
        ticks(f, heavy.length());
        check(h, BlackFires.of(p) > 0, "there is some");
        Husk between = post(h, p, 0, 2);
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, 18);
        check(h, BlackFires.of(p) == 0, "all of it is back");
        check(h, between.getHealth() < HEALTH, "it went through them");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theTechniqueLeavesATrail(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, f.rules().technique().orElseThrow().blow().length() + 4);
        check(h, BlackFires.of(p) == 5, "five fires: " + BlackFires.of(p));
        h.succeed();
    }
}
