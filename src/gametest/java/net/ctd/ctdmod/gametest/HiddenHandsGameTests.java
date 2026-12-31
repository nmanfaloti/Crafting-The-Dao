package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.boon.Smoked;
import net.ctd.ctdmod.combat.feat.LotusFeat;
import net.ctd.ctdmod.combat.feat.SnareFeat;
import net.ctd.ctdmod.combat.feat.VolleyFeat;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The thousand hidden hands, the daggers of the Tang: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class HiddenHandsGameTests {
    private static final String HANDS = "daggers/hidden_hands";
    private static final float HEALTH = 1000;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 1.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:tang_master_daggers"))));
        MasteryGameTests.master(p, HANDS, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(HANDS), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills nor moves, at this distance ahead. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double aside, double far) {
        Husk husk = mob(h, EntityType.HUSK, p, aside, far);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        husk.setHealth(HEALTH);
        return husk;
    }

    private static VolleyFeat volley(StrikeProfile blow) {
        return (VolleyFeat) blow.feats().stream().filter(VolleyFeat.class::isInstance).findFirst().orElseThrow();
    }

    @GameTest(template = "empty")
    public static void onlyTheTangTeachIt(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(HANDS::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(HANDS::equals), "only from the Tang");
        h.succeed();
    }

    /** The first ones touch at arm's length, those that throw also reach much farther. */
    @GameTest(template = "empty")
    public static void sixBlowsAndTwoOfThemFly(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        check(h, f.rules().strikes().size() == 6, "six blows");
        check(h, f.rules().strikes().stream().filter(blow -> !blow.sweeps()).count() == 2, "two of them only throw");
        Husk near = post(h, p, 0, 2);
        for (StrikeProfile blow : f.rules().strikes()) {
            if (blow.sweeps()) {
                float before = near.getHealth();
                near.invulnerableTime = 0;
                f.begin(StrikeAction.sudden(blow));
                ticks(f, blow.length());
                check(h, near.getHealth() < before, blow.movement() + " touches");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void thrownBladesReachThoseAheadOnly(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile flick = f.rules().strikes().get(2);
        Husk far = post(h, p, 0, 6), aside = post(h, p, 3, 2);
        f.begin(StrikeAction.sudden(flick));
        ticks(f, flick.length());
        h.runAfterDelay(volley(flick).out() + 2, () -> {
            check(h, far.getHealth() < HEALTH, "it is touched from afar");
            check(h, aside.getHealth() == HEALTH, "and nobody aside");
            h.succeed();
        });
    }

    /** Once as they go, once as they come back, whatever the number of blades. */
    @GameTest(template = "empty")
    public static void theThreadsBringThemBackThroughTheEnemy(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        TechniqueProfile secret = f.rules().secret().orElseThrow();
        VolleyFeat twelve = volley(secret.blow());
        check(h, twelve.count() == 12 && twelve.back() > 0, "twelve blades and their threads");
        Husk husk = post(h, p, 0, 4);
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, secret.blow().length());
        float[] once = {0};
        h.runAfterDelay(twelve.out() + twelve.stays(), () -> {
            once[0] = HEALTH - husk.getHealth();
            check(h, once[0] > 0, "they go through it");
        });
        h.runAfterDelay(twelve.out() + twelve.stays() + twelve.back() + 2, () -> {
            float all = HEALTH - husk.getHealth();
            check(h, all > 1.5f * once[0] && all < 2.5f * once[0], "then again: " + once[0] + " then " + all);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aWallStopsTheBlades(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk hidden = post(h, p, 0, 5);
        BlockPos wall = BlockPos.containing(p.position().add(f.heading(0).scale(3)));
        for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) h.getLevel().setBlockAndUpdate(wall.offset(x, y, 0), Blocks.STONE.defaultBlockState());
        StrikeProfile flick = f.rules().strikes().get(2);
        f.begin(StrikeAction.sudden(flick));
        ticks(f, flick.length());
        h.runAfterDelay(volley(flick).out() + 2, () -> {
            check(h, hidden.getHealth() == HEALTH, "it is behind a wall");
            h.succeed();
        });
    }

    /** They go back in their smoke, and the first who comes where they stood is caught. */
    @GameTest(template = "empty")
    public static void whoeverFollowsThemWalksIntoTheNest(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        SnareFeat snare = (SnareFeat) technique.blow().feats().stream().filter(SnareFeat.class::isInstance).findFirst().orElseThrow();
        var stood = p.position();
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, technique.blow().from());
        check(h, f.boon() instanceof Smoked && f.isUntouched(), "nothing touches them in their smoke");
        ticks(f, technique.blow().length());
        check(h, f.boon() == null, "it lifts");
        Husk jumps = post(h, p, 0, 4), walks = post(h, p, 0, 4);
        jumps.setNoGravity(true);
        jumps.setPos(stood.add(0, 1.2, 0));
        h.runAfterDelay(snare.arms() + 3, () -> {
            check(h, jumps.getHealth() == HEALTH, "one jumps over it");
            walks.setPos(stood);
        });
        h.runAfterDelay(snare.arms() + 6, () -> {
            check(h, walks.getHealth() < HEALTH, "it closes");
            check(h, walks.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and holds them");
            float left = walks.getHealth();
            walks.invulnerableTime = 0;
            h.runAfterDelay(3, () -> {
                check(h, walks.getHealth() > left - 2, "once");
                h.succeed();
            });
        });
    }

    /** All around, twice: as it opens and as it shuts, when it brings them nearer. */
    @GameTest(template = "empty")
    public static void theLotusTakesEveryoneAround(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile heavy = f.rules().heavy();
        LotusFeat lotus = (LotusFeat) heavy.feats().stream().filter(LotusFeat.class::isInstance).findFirst().orElseThrow();
        check(h, lotus.at() + lotus.hangs() < heavy.next(), "it shuts after the gesture");
        Husk far = post(h, p, 0, 5), side = post(h, p, 3, 1);
        f.begin(StrikeAction.sudden(heavy));
        ticks(f, heavy.length());
        float once = HEALTH - far.getHealth();
        check(h, once > 0 && side.getHealth() < HEALTH, "it opens on them: " + once);
        h.runAfterDelay(lotus.hangs() + 2, () -> {
            check(h, HEALTH - far.getHealth() > 1.5 * once && far.getDeltaMovement().z * (p.getZ() - far.getZ()) >= 0, "it shuts on them: " + (HEALTH - far.getHealth()));
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theGesturesFollowWhatFlies(GameTestHelper h) {
        Fighter f = Fighter.of(armed(h));
        for (StrikeProfile blow : new StrikeProfile[] {f.rules().secret().orElseThrow().blow(), f.rules().strikes().getLast()}) {
            VolleyFeat volley = volley(blow);
            check(h, volley.at() + volley.out() + volley.stays() + volley.back() <= blow.length(), blow.movement() + " ends before its blades are back");
        }
        h.succeed();
    }
}
