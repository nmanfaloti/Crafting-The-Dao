package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.RiposteAction;
import net.ctd.ctdmod.combat.action.StillnessAction;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The katana and its learned style: see docs/specs/weapon-katana.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class KatanaGameTests {
    private static final String STYLE = "katana/lightning";

    /** A player with a katana and its style, who can be hurt. */
    private static ServerPlayer swordsman(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 4.5, 0, GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("ctdmod", "mortal_katana"))));
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(STYLE));
        unprotected(p);
        ticks(Fighter.of(p), 1);
        return p;
    }

    /** A cultivator that decides nothing and looks at them. */
    private static WanderingCultivator foe(GameTestHelper h, double z) {
        WanderingCultivator foe = cultivator(h, 4.5, z, DuelSkill.MASTER, "sword");
        foe.setNoAi(true);
        foe.setYRot(180);
        Fighter.of(foe).tick(true);
        return foe;
    }

    /** They have sheathed and wait. */
    private static StillnessAction waits(GameTestHelper h, Fighter f) {
        TechniqueProfile secret = f.rules().secret().orElseThrow();
        check(h, f.press(CombatInput.SECRET) && f.action() instanceof StillnessAction, "it starts");
        ticks(f, secret.blow().from() + 1);
        StillnessAction still = (StillnessAction) f.action();
        check(h, still.isWaiting(), "sheathed");
        return still;
    }

    @GameTest(template = "empty")
    public static void woundsOfThePassOpenAtTheClick(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 6.5);
        Fighter f = Fighter.of(p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        float health = foe.getHealth();
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, technique.blow().to() + technique.delay() - 1);
        check(h, foe.getHealth() == health, "nothing is seen yet");
        ticks(f, 2);
        check(h, foe.getHealth() < health, "the guard clicks: it opens");
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void stillnessAnswersEvenAGoldenBlow(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 6.5);
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        waits(h, f);
        him.press(CombatInput.GUARD);
        him.begin(blow(him, Signal.GOLD));
        float mine = p.getHealth(), his = foe.getHealth();
        ticks(him, him.rules().strikes().getFirst().to());
        check(h, p.getHealth() == mine, "stopped");
        check(h, f.action() instanceof RiposteAction riposte && riposte.attacker() == foe, "and answered, not " + f.action());
        ticks(f, 3);
        check(h, foe.getHealth() < his, "it cuts");
        check(h, f.action() instanceof RiposteAction, "the pose is held");
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void stillnessIsOpenBeforeAndAfter(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 6.5);
        Fighter f = Fighter.of(p);
        StrikeProfile blow = f.rules().secret().orElseThrow().blow();
        f.press(CombatInput.SECRET);
        ticks(f, blow.from() - 1);
        check(h, !((StillnessAction) f.action()).isWaiting(), "still sheathing");
        ticks(f, blow.to() + 1 - f.action().age());
        check(h, f.action() instanceof StillnessAction still && !still.isWaiting(), "no more");
        float health = p.getHealth();
        p.hurt(p.damageSources().mobAttack(foe), 2);
        check(h, p.getHealth() < health && !(f.action() instanceof RiposteAction), "touched");
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nobodyComesAndItIsLost(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 6.5);
        Fighter f = Fighter.of(p);
        TechniqueProfile secret = f.rules().secret().orElseThrow();
        float health = foe.getHealth();
        waits(h, f);
        ticks(f, secret.blow().length());
        check(h, !(f.action() instanceof StillnessAction) && f.tired(secret) > 0, "over, and it rests");
        check(h, foe.getHealth() == health, "without a blow");
        foe.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void stillnessCutsArrows(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator near = foe(h, 7.5), far = foe(h, 14.5);
        Fighter f = Fighter.of(p);
        waits(h, f);
        float health = p.getHealth();
        Arrow arrow = arrow(h, far, p);
        check(h, EventHooks.onProjectileImpact(arrow, new EntityHitResult(p)) && arrow.isRemoved(), "cut in two");
        check(h, f.action() instanceof StillnessAction, "too far to be answered");
        Arrow other = arrow(h, near, p);
        check(h, EventHooks.onProjectileImpact(other, new EntityHitResult(p)) && other.isRemoved(), "the other too");
        check(h, f.action() instanceof RiposteAction && p.getHealth() == health, "and this one is answered");
        near.discard();
        far.discard();
        h.succeed();
    }

    private static Arrow arrow(GameTestHelper h, WanderingCultivator archer, ServerPlayer p) {
        Arrow arrow = new Arrow(h.getLevel(), archer, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
        arrow.setPos(p.getX(), p.getEyeY() - 0.2, p.getZ() + 1);
        arrow.setDeltaMovement(0, 0, -1.5);
        return arrow;
    }

    @GameTest(template = "empty")
    public static void stillnessDoesNotStopTheWorld(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 6.5);
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        StillnessAction still = waits(h, f);
        var sources = p.damageSources();
        for (var source : java.util.List.of(sources.explosion(null, foe), sources.onFire(), sources.fall())) {
            float health = p.getHealth();
            p.invulnerableTime = 0;
            p.hurt(source, 2);
            check(h, p.getHealth() < health, source.getMsgId() + " hurts");
        }
        StrikeAction tremor = StrikeAction.sudden(him.rules().heavy()).asTremor();
        float health = p.getHealth();
        p.invulnerableTime = 0;
        net.ctd.ctdmod.combat.Blows.cut(him, tremor, p);
        check(h, p.getHealth() < health && !(f.action() instanceof RiposteAction), "nor the ground, " + still);
        foe.discard();
        h.succeed();
    }

    /** The author of the wounds may already be doing something else. */
    @GameTest(template = "empty")
    public static void lateWoundsOpenWhateverHappens(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 6.7);
        Fighter f = Fighter.of(p);
        StrikeProfile blow = f.rules().strikes().getLast();
        check(h, blow.feats().size() == 1, "the last blow has late wounds");
        float health = foe.getHealth();
        f.begin(new StrikeAction(blow, Signal.NONE, (who, held) -> false, 1, 0));
        ticks(f, blow.feats().getFirst().at());
        float once = foe.getHealth();
        check(h, once < health, "the blade touches");
        f.beginTechnique(f.rules().secret().orElseThrow(), 0);
        ticks(f, 6);
        check(h, foe.getHealth() == once, "nothing more yet");
        ticks(f, 4);
        check(h, foe.getHealth() < once, "it opens");
        float twice = foe.getHealth();
        ticks(f, 20);
        check(h, foe.getHealth() == twice, "once");
        foe.discard();
        h.succeed();
    }
}
