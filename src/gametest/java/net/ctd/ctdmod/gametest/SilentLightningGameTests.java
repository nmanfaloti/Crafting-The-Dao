package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.HangFeat;
import net.ctd.ctdmod.combat.feat.SealFeat;
import net.ctd.ctdmod.combat.feat.SealedCuts;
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

/** The silent lightning, that of Dongying: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SilentLightningGameTests {
    private static final String SILENT = "katana/silent";
    private static final float HEALTH = 1000;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = SectArtScoreGameTests.author(h, 1.5);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:dongying_master_katana"))));
        MasteryGameTests.master(p, SILENT, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(SILENT), "the style is " + Fighter.of(p).style());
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
    public static void onlyDongyingTeachesIt(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(SILENT::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(SILENT::equals), "only from Dongying");
        h.succeed();
    }

    /** Each blow leaves a cut on whom it touches. */
    @GameTest(template = "empty")
    public static void fourDrawnBlowsLeaveFourCuts(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        check(h, f.rules().strikes().size() == 4, "four blows");
        Husk near = post(h, p, 0, 2);
        int count = 0;
        for (StrikeProfile blow : f.rules().strikes()) {
            near.invulnerableTime = 0;
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, SealedCuts.on(p, near) == ++count, blow.movement() + " leaves one: " + SealedCuts.on(p, near));
        }
        h.succeed();
    }

    /** Whoever is cut only learns it later. */
    @GameTest(template = "empty")
    public static void aCutOpensByItselfInTheEnd(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile blow = f.rules().strikes().getFirst();
        int lasts = blow.feats().stream().filter(SealFeat.class::isInstance).map(SealFeat.class::cast).findFirst().orElseThrow().lasts();
        Husk near = post(h, p, 0, 2);
        f.begin(StrikeAction.sudden(blow));
        ticks(f, blow.length());
        float after = near.getHealth();
        h.runAfterDelay(lasts - 6, () -> check(h, near.getHealth() == after && SealedCuts.on(p, near) == 1, "it waits"));
        h.runAfterDelay(lasts + 6, () -> {
            check(h, near.getHealth() < after && SealedCuts.on(p, near) == 0, "it opens");
            h.succeed();
        });
    }

    /** The charged blow leaves its cuts in the air: whoever the blade did not reach is struck all the same, once they open. */
    @GameTest(template = "empty")
    public static void theChargedBlowHangsInTheAir(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        StrikeProfile heavy = f.rules().heavy();
        HangFeat hangs = heavy.feats().stream().filter(HangFeat.class::isInstance).map(HangFeat.class::cast).findFirst().orElseThrow();
        Husk far = post(h, p, 0, 6);
        f.begin(StrikeAction.sudden(heavy));
        ticks(f, heavy.length());
        check(h, far.getHealth() == HEALTH, "the blade does not go that far");
        h.runAfterDelay(hangs.waits() - 4, () -> check(h, far.getHealth() == HEALTH, "they wait"));
        h.runAfterDelay(hangs.waits() + 4, () -> {
            check(h, far.getHealth() < HEALTH, "they open");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theClickOpensThemAll(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk near = post(h, p, 0, 2);
        for (StrikeProfile blow : f.rules().strikes()) {
            near.invulnerableTime = 0;
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
        }
        // beyond the reach of the click itself: only what waits on them hurts them
        near.setPos(near.position().add(f.ahead().scale(9)));
        float before = near.getHealth();
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, f.rules().secret().orElseThrow().blow().length());
        check(h, near.getHealth() < before && SealedCuts.on(p, near) == 0, "all of them are open");
        h.succeed();
    }

    /** They are on the other side before the cut opens. */
    @GameTest(template = "empty")
    public static void theTechniqueGoesThroughThem(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk near = post(h, p, 0, 3);
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, f.rules().technique().orElseThrow().blow().length() + 4);
        check(h, near.getHealth() < HEALTH, "they are cut");
        h.succeed();
    }
}
