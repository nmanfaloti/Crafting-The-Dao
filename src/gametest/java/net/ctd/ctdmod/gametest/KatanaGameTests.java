package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.GuardAction;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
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

    /** What the moon takes from someone 4 blocks away, held for so many ticks. */
    private static float moon(GameTestHelper h, int held) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 8.5);
        Fighter f = Fighter.of(p);
        TechniqueProfile secret = f.rules().secret().orElseThrow();
        float health = foe.getHealth();
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, secret.blow().from() + held);
        check(h, foe.getHealth() == health, "it waits as long as it is held");
        f.press(CombatInput.LOOSE);
        ticks(f, secret.blow().to());
        float taken = health - foe.getHealth();
        check(h, f.tired(secret) > 0, "and rests");
        foe.discard();
        p.discard();
        return taken;
    }

    @GameTest(template = "empty")
    public static void theMoonHasToBeGathered(GameTestHelper h) {
        int full = secret(h).blow().gather().orElseThrow().full();
        float quick = moon(h, 0), half = moon(h, full / 2), whole = moon(h, full);
        check(h, quick > 0 && half > 1.5f * quick && whole > 1.3f * half, quick + ", " + half + ", " + whole);
        h.succeed();
    }

    private static TechniqueProfile secret(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        TechniqueProfile secret = Fighter.of(p).rules().secret().orElseThrow();
        p.discard();
        return secret;
    }

    @GameTest(template = "empty")
    public static void theMoonFallsByItselfAtLast(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = foe(h, 6.5);
        Fighter f = Fighter.of(p);
        StrikeProfile blow = f.rules().secret().orElseThrow().blow();
        float health = foe.getHealth();
        f.press(CombatInput.SECRET);
        ticks(f, blow.to() + blow.gather().orElseThrow().most() + 1);
        check(h, foe.getHealth() < health, "it fell");
        foe.discard();
        h.succeed();
    }

    /** Nobody holds a button for them: they strike once it is whole. */
    @GameTest(template = "empty")
    public static void aCultivatorGathersTheWholeMoon(GameTestHelper h) {
        ServerPlayer p = swordsman(h);
        WanderingCultivator foe = cultivator(h, 4.5, 6.5, DuelSkill.MASTER, STYLE);
        foe.setNoAi(true);
        foe.setYRot(180);
        Fighter him = Fighter.of(foe);
        him.tick(true);
        TechniqueProfile secret = him.rules().secret().orElseThrow();
        him.beginTechnique(secret, 0);
        ticks(him, secret.blow().from() + secret.blow().gather().orElseThrow().full() - 2);
        check(h, him.action() instanceof StrikeAction strike && strike.age() < secret.blow().from(), "still gathering");
        ticks(him, 4);
        check(h, him.action() instanceof StrikeAction strike && strike.age() >= secret.blow().from(), "it goes");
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
        f.begin(new GuardAction());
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
