package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.boon.Shadows;
import net.ctd.ctdmod.combat.boon.ShadowsProfile;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The daggers and their hundred claws: see docs/specs/weapon-daggers.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class DaggersGameTests {
    private static final String CLAWS = "daggers/claws";

    private static ItemStack daggers() { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:mortal_daggers"))); }

    /** A player who knows the claws, their daggers in hand. */
    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, daggers());
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(CLAWS));
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(CLAWS), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** A cultivator that decides nothing, with the same. */
    private static WanderingCultivator armedFoe(GameTestHelper h) {
        WanderingCultivator foe = cultivator(h, 4.5, 6.5, DuelSkill.MASTER, CLAWS);
        foe.setNoAi(true);
        foe.setItemInHand(InteractionHand.MAIN_HAND, daggers());
        return foe;
    }

    /** One that nothing kills nor moves, at this distance ahead. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double far) {
        Husk husk = mob(h, EntityType.HUSK, p, 0, far);
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        return husk;
    }

    private static Shadows calls(GameTestHelper h, Fighter f) {
        TechniqueProfile secret = f.rules().secret().orElseThrow();
        check(h, f.press(CombatInput.SECRET), "it starts");
        ticks(f, secret.blow().length() + 1);
        check(h, f.boon() instanceof Shadows, "the blows leave shadows");
        return (Shadows) f.boon();
    }

    private static void strike(Fighter f, int which) {
        StrikeProfile blow = f.rules().strikes().get(which);
        f.begin(StrikeAction.sudden(blow));
        ticks(f, blow.length());
    }

    @GameTest(template = "empty")
    public static void bothHandsHoldADagger(GameTestHelper h) {
        for (String style : new String[] {"daggers", CLAWS}) {
            for (String name : new String[] {"stance", "guard", "strike_1", "strike_5", "heavy", "broken", "dodge_left", "chase"}) {
                var json = movement(h, style, name);
                int frames = json.getAsJsonArray("hips").size();
                check(h, json.getAsJsonObject("bones").has("weapon_l") && json.getAsJsonObject("bones").getAsJsonArray("weapon_l").size() == frames, style + "/" + name + " tells the left one");
            }
        }
        check(h, !movement(h, "sword", "stance").getAsJsonObject("bones").has("weapon_l"), "a sword is alone");
        h.succeed();
    }

    /** Planted, still, then torn out: one blow, two wounds. */
    @GameTest(template = "empty")
    public static void plantedBladesAreTornOut(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        StrikeProfile last = f.rules().strikes().getLast();
        int out = last.feats().getFirst().at();
        f.begin(StrikeAction.sudden(last));
        ticks(f, last.to());
        float planted = husk.getHealth();
        check(h, planted < 1000, "they go in");
        ticks(f, out - last.to() - 1);
        check(h, husk.getHealth() == planted, "nothing while they are planted");
        husk.invulnerableTime = 0;
        ticks(f, 1);
        check(h, husk.getHealth() < planted, "and out");
        h.succeed();
    }

    /** The heavy blow of the claws ends behind the one it cuts. */
    @GameTest(template = "empty")
    public static void theHeavyBlowSlidesBehind(GameTestHelper h) {
        WanderingCultivator foe = armedFoe(h);
        Fighter f = Fighter.of(foe);
        ticks(f, 1);
        StrikeProfile heavy = f.rules().heavy();
        f.begin(StrikeAction.sudden(heavy));
        double gone = 0, aside = 0, most = 0;
        for (int i = 0; i < heavy.length(); i++) {
            ticks(f, 1);
            int since = f.action() == null ? -1 : f.action().age() - heavy.from();
            if (since >= 0 && since < 4) {
                gone += foe.getDeltaMovement().dot(f.ahead());
                aside += foe.getDeltaMovement().dot(new net.minecraft.world.phys.Vec3(-f.ahead().z, 0, f.ahead().x));
                most = Math.max(most, aside);
            } else if (since == 4) {
                check(h, foe.getDeltaMovement().horizontalDistance() < 1e-3, "then it stops");
            }
        }
        check(h, gone > 4 && gone < 5, "past whoever stands two blocks ahead: " + gone);
        check(h, most > 0.5 && Math.abs(aside) < 1e-3, "around them, and back on the line: " + most + ", " + aside);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theTechniqueCutsSixTimes(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        int wounds = 0;
        for (int i = 0; i < technique.blow().length(); i++) {
            float before = husk.getHealth();
            ticks(f, 1);
            wounds += husk.getHealth() < before ? 1 : 0;
        }
        check(h, wounds == 6, "five cuts and the fall, not " + wounds);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eachBlowLeavesAShadow(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2);
        Shadows shadows = calls(h, f);
        int first = shadows.charge();
        strike(f, 0);
        check(h, shadows.charge() == first + 1, "one more, not " + shadows.charge());
        husk.setPos(husk.getX(), husk.getY(), husk.getZ() + 20);
        strike(f, 0);
        check(h, shadows.charge() == first + 1, "none for a blow in the air");
        husk.setPos(husk.getX(), husk.getY(), husk.getZ() - 20);
        for (int i = 0; i < 9 && f.boon() == shadows && shadows.left() > 20; i++) strike(f, 1);
        check(h, shadows.charge() <= 7, "never more than seven: " + shadows.charge());
        h.succeed();
    }

    /** Asked again, they all strike at once, and hurt as much as they are many. */
    @GameTest(template = "empty")
    public static void theShadowsStrikeTogether(GameTestHelper h) {
        float few = fall(h, 1), many = fall(h, 5);
        check(h, few > 0 && many > 2 * few, "one does " + few + ", five do " + many);
        h.succeed();
    }

    private static float fall(GameTestHelper h, int count) {
        ServerPlayer p = armed(h);
        unprotected(p);
        Fighter f = Fighter.of(p);
        ShadowsProfile told = (ShadowsProfile) f.rules().secret().orElseThrow().boon().orElseThrow();
        f.grant(told.begin());
        Husk husk = post(h, p, 2);
        for (int i = 0; i < count; i++) f.boon().landed(f, blow(f, Signal.NONE), husk);
        check(h, f.press(CombatInput.SECRET), "sent");
        float before = husk.getHealth();
        int strikes = 0;
        float last = before;
        for (int i = 0; i < told.finale().blow().length() + 2; i++) {
            ticks(f, 1);
            strikes += husk.getHealth() < last ? 1 : 0;
            last = husk.getHealth();
            check(h, strikes == 0 || i >= told.finale().strike() - 1, "not before the gesture");
        }
        check(h, strikes == 1, "at the same instant, not " + strikes);
        check(h, f.boon() == null, "and nothing is left");
        husk.discard();
        return before - last;
    }

    /** They leave by themselves when the time is over; with nobody left around, nothing happens. */
    @GameTest(template = "empty")
    public static void theShadowsDoNotWaitForEver(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        ShadowsProfile told = (ShadowsProfile) f.rules().secret().orElseThrow().boon().orElseThrow();
        f.grant(told.begin());
        ticks(f, told.ticks() + 2);
        check(h, f.boon() == null && f.action() == null, "none was left: no gesture");
        f.grant(told.begin());
        Husk husk = post(h, p, 2);
        f.boon().landed(f, blow(f, Signal.NONE), husk);
        ticks(f, told.ticks() + told.finale().strike() + 2);
        check(h, husk.getHealth() < 1000, "it struck by itself");
        h.succeed();
    }

    /** A cultivator leaves some too, and announces the end. */
    @GameTest(template = "empty")
    public static void aCultivatorHasShadowsToo(GameTestHelper h) {
        WanderingCultivator foe = armedFoe(h);
        Fighter f = Fighter.of(foe);
        ServerPlayer p = player(h);
        unprotected(p);
        foe.setTarget(p);
        ticks(f, 1);
        ShadowsProfile told = (ShadowsProfile) f.rules().secret().orElseThrow().boon().orElseThrow();
        f.grant(told.begin());
        LivingEntity prey = p;
        for (int i = 0; i < 3; i++) f.boon().landed(f, blow(f, Signal.NONE), prey);
        check(h, f.press(CombatInput.SECRET), "sent");
        ticks(f, told.finale().strike());
        check(h, p.getHealth() == p.getMaxHealth(), "it is seen to come");
        ticks(f, told.finale().blow().length());
        check(h, p.getHealth() < p.getMaxHealth(), "and falls");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theGesturesFollowTheirMovements(GameTestHelper h) {
        Fighter f = Fighter.of(armed(h));
        ShadowsProfile told = (ShadowsProfile) f.rules().secret().orElseThrow().boon().orElseThrow();
        var finale = movement(h, CLAWS, told.finale().blow().movement());
        check(h, Math.abs(finale.get("cut_to").getAsFloat() * 20 - told.finale().strike()) <= 1, "the shadows strike when the blades close");
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        var swings = movement(h, CLAWS, technique.blow().movement()).getAsJsonArray("swings");
        check(h, swings.size() == technique.then().size(), "as many cuts as are seen");
        for (int i = 0; i < swings.size(); i++) {
            check(h, Math.abs(swings.get(i).getAsJsonObject().get("from").getAsFloat() * 20 - technique.then().get(i).from()) <= 1, "cut " + i);
        }
        StrikeProfile last = f.rules().strikes().getLast();
        var tear = movement(h, CLAWS, last.movement()).getAsJsonArray("swings").get(0).getAsJsonObject();
        int at = last.feats().getFirst().at();
        check(h, at >= tear.get("from").getAsFloat() * 20 && at <= tear.get("to").getAsFloat() * 20 + 1, "torn out when it is seen");
        h.succeed();
    }
}
