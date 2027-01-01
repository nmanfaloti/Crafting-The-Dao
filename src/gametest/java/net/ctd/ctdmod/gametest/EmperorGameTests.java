package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.CleaveFeat;
import net.ctd.ctdmod.combat.feat.PressFeat;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sword of the emperor, that of the Namgung: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class EmperorGameTests {
    private static final String EMPEROR = "sword/emperor";
    private static final float HEALTH = 1000;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 1.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:namgung_master_sword"))));
        MasteryGameTests.master(p, EMPEROR, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(EMPEROR), "the style is " + Fighter.of(p).style());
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
    public static void onlyTheNamgungTeachIt(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(EMPEROR::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(EMPEROR::equals), "only from the Namgung");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fourStraightBlows(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        check(h, f.rules().strikes().size() == 4, "four blows");
        for (StrikeProfile blow : f.rules().strikes()) {
            Husk near = post(h, p, 0, 2);
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, near.getHealth() < HEALTH, blow.movement() + " touches");
            near.discard();
        }
        h.succeed();
    }

    /** What falls from the sky goes on where the blade stops, straight ahead, and nowhere else. */
    @GameTest(template = "empty")
    public static void theHeavyBlowGoesOnStraightAhead(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile heavy = f.rules().heavy();
        check(h, heavy.feats().stream().anyMatch(CleaveFeat.class::isInstance), "it goes on");
        Husk far = post(h, p, 0, 6), aside = post(h, p, 3, 5.5);
        f.begin(StrikeAction.sudden(heavy));
        ticks(f, heavy.length());
        check(h, far.getHealth() < HEALTH, "far ahead");
        check(h, aside.getHealth() == HEALTH, "not aside");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void hisPresenceWeighsOnAllAround(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        var blow = f.rules().technique().orElseThrow().blow();
        PressFeat press = (PressFeat) blow.feats().stream().filter(PressFeat.class::isInstance).findFirst().orElseThrow();
        Husk before = post(h, p, 0, 4), aside = post(h, p, 3, 2);
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, blow.length());
        for (Husk husk : new Husk[] {before, aside}) {
            check(h, husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && husk.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == press.slows(), "it slows them");
            check(h, husk.getHealth() < HEALTH, "and hurts them a little");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSecretIsASingleCut(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        var blow = f.rules().secret().orElseThrow().blow();
        Husk near = post(h, p, 0, 2.5), far = post(h, p, 0, 6.5);
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, blow.from() - 2);
        check(h, near.getHealth() == HEALTH && far.getHealth() == HEALTH, "he is still in the sky");
        ticks(f, blow.length());
        check(h, near.getHealth() < HEALTH && far.getHealth() < HEALTH, "all that is ahead is cut");
        h.succeed();
    }
}
