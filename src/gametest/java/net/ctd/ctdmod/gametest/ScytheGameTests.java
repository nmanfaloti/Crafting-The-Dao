package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.feat.Feat;
import net.ctd.ctdmod.combat.feat.PullFeat;
import net.ctd.ctdmod.combat.feat.ReapFeat;
import net.ctd.ctdmod.combat.feat.ThrowFeat;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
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
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The scythe and its harvest: see docs/specs/weapon-scythe.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class ScytheGameTests {
    private static final String HARVEST = "scythe/harvest";

    /** Someone who holds a scythe and knows the harvest, ready. */
    private static Fighter reaper(GameTestHelper h) {
        ServerPlayer p = player(h);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, scythe());
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(HARVEST));
        Fighter f = Fighter.of(p);
        ticks(f, 1);
        check(h, f.style().equals(HARVEST), "the harvest, not " + f.style());
        return f;
    }

    private static ItemStack scythe() { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:mortal_scythe"))); }

    /** An enemy that far ahead and aside, that does not walk. */
    private static Husk husk(GameTestHelper h, Fighter f, double ahead, double aside, float health) {
        Husk husk = EntityType.HUSK.create(h.getLevel());
        var way = f.ahead();
        husk.setPos(f.body().getX() + way.x * ahead - way.z * aside, f.body().getY(), f.body().getZ() + way.z * ahead + way.x * aside);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
        husk.setHealth(health);
        h.getLevel().addFreshEntity(husk);
        return husk;
    }

    private static <T extends Feat> T feat(java.util.List<Feat> feats, Class<T> kind) {
        return feats.stream().filter(kind::isInstance).map(kind::cast).findFirst().orElseThrow();
    }

    /** From the hand, as far as it goes, and back. */
    @GameTest(template = "empty")
    public static void aThrownWeaponGoesAndComesBack(GameTestHelper h) {
        check(h, ThrowFeat.along(0, 7, 7) == 0 && ThrowFeat.along(7, 7, 7) > 0.999f && ThrowFeat.along(14, 7, 7) < 0.001f, "out and back");
        check(h, ThrowFeat.along(5, 7, 7) - ThrowFeat.along(4, 7, 7) < ThrowFeat.along(1, 7, 7), "it slows down as it goes");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theThrownScytheCutsBothWays(GameTestHelper h) {
        Fighter f = reaper(h);
        Husk husk = husk(h, f, 3.5, 0, 1000);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        Husk aside = husk(h, f, 3.5, 3.4, 1000);
        aside.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        ThrowFeat thrown = feat(technique.blow().feats(), ThrowFeat.class);
        feat(technique.blow().feats(), ThrowFeat.class).release(f, net.ctd.ctdmod.combat.action.StrikeAction.sudden(technique.blow()));
        float[] middle = {0};
        h.runAfterDelay(thrown.out(), () -> {
            middle[0] = husk.getHealth();
            check(h, middle[0] < 1000, "on its way");
        });
        h.runAfterDelay(thrown.out() + thrown.back() + 2, () -> {
            check(h, husk.getHealth() < middle[0], "and on its way back");
            check(h, aside.getHealth() == 1000, "not who stands aside");
            check(h, !f.body().getMainHandItem().isEmpty(), "it never left the inventory");
            husk.discard();
            aside.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theHookPullsThemIn(GameTestHelper h) {
        Fighter f = reaper(h);
        Husk husk = husk(h, f, 3.4, 0, 1000), rooted = husk(h, f, 2.6, -2.6, 1000);
        rooted.setNoAi(true);
        rooted.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        double before = far(f, husk), still = far(f, rooted);
        var hook = f.rules().strikes().get(2);
        feat(hook.feats(), PullFeat.class).release(f, net.ctd.ctdmod.combat.action.StrikeAction.sudden(hook));
        h.runAfterDelay(10, () -> {
            check(h, far(f, husk) < before - 0.8, "nearer: " + far(f, husk) + " after " + before);
            check(h, far(f, husk) > 0.8, "but not on them: " + far(f, husk));
            check(h, Math.abs(far(f, rooted) - still) < 0.3, "nothing moves who cannot be moved: " + far(f, rooted) + " after " + still);
            husk.discard();
            rooted.discard();
            h.succeed();
        });
    }

    private static double far(Fighter f, Husk husk) { return husk.position().subtract(f.body().position()).horizontalDistance(); }

    @GameTest(template = "empty")
    public static void theLastHarvestFinishesTheDying(GameTestHelper h) {
        Fighter f = reaper(h);
        Husk dying = husk(h, f, 4, 2, 1000), strong = husk(h, f, 4, -2, 1000);
        ReapFeat reap = feat(f.rules().secret().orElseThrow().then().getFirst().feats(), ReapFeat.class);
        dying.setHealth(1000 * reap.under() + 1);
        check(h, f.press(CombatInput.SECRET), "called");
        ticks(f, reap.at() - 1);
        check(h, dying.isAlive() && dying.getHealth() < 1000 * reap.under() && strong.getHealth() < 1000, "both are cut");
        ticks(f, 1);
        check(h, !dying.isAlive(), "who was almost dead is dead");
        check(h, strong.isAlive() && strong.getHealth() > 500, "not the other one");
        strong.discard();
        h.succeed();
    }

    /** Who has not been touched by the reap is not finished by it. */
    @GameTest(template = "empty")
    public static void onlyWhoIsCutIsFinished(GameTestHelper h) {
        Fighter f = reaper(h);
        Husk husk = husk(h, f, 3, 0, 1000);
        husk.setHealth(1);
        var blow = f.rules().secret().orElseThrow().then().getFirst();
        feat(blow.feats(), ReapFeat.class).release(f, net.ctd.ctdmod.combat.action.StrikeAction.sudden(blow));
        check(h, husk.isAlive(), "still there");
        husk.discard();
        h.succeed();
    }

    /** Those who fight against players harvest too. */
    @GameTest(template = "empty")
    public static void aCultivatorHarvestsToo(GameTestHelper h) {
        WanderingCultivator foe = cultivator(h, 4.5, 6.5, DuelSkill.MASTER, HARVEST);
        foe.setItemInHand(InteractionHand.MAIN_HAND, scythe());
        foe.setNoAi(true);
        foe.setYRot(180);
        ServerPlayer p = player(h, 4.5, 3.0, 0, GameType.SURVIVAL);
        unprotected(p);
        Fighter f = Fighter.of(foe);
        ticks(f, 1);
        float health = p.getHealth();
        f.beginTechnique(f.rules().secret().orElseThrow(), 0);
        for (int t = 0; t < 45 && p.getHealth() == health; t++) ticks(f, 1);
        check(h, p.getHealth() < health, "the reap touches a player");
        foe.discard();
        h.succeed();
    }
}
