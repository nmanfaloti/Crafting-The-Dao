package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.feat.PalmFeat;
import net.ctd.ctdmod.combat.feat.StepFeat;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The spear of the family, that of the Yang: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FamilyGameTests {
    private static final String FAMILY = "spear/family";

    private static ServerPlayer armed(GameTestHelper h) {
        // at the edge of the place: what goes far has to stay within it
        ServerPlayer p = player(h, 4.5, 0.5, 0, GameType.SURVIVAL);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:yang_master_spear"))));
        MasteryGameTests.master(p, FAMILY, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(FAMILY), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills nor moves, at this distance ahead. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double far) {
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, 1, 2, 1);
        husk.setPos(p.position().add(Fighter.of(p).heading(0).scale(far)));
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        return husk;
    }

    @GameTest(template = "empty")
    public static void onlyTheYangTeachTheirSpear(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(FAMILY::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(FAMILY::equals), "only from the Yang");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itsFiveBlowsReachFar(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 3.4);
        check(h, f.rules().strikes().size() == 5, "five blows");
        for (StrikeProfile blow : f.rules().strikes()) {
            float before = husk.getHealth();
            husk.invulnerableTime = 0;
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, husk.getHealth() < before, blow.movement() + " touches from afar");
        }
        h.succeed();
    }

    /** They turn their back and go away: whoever runs after them meets the point. */
    @GameTest(template = "empty")
    public static void theFalseRetreatEndsInAThrust(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        TechniqueProfile technique = f.rules().technique().orElseThrow();
        Vec3 ahead = f.heading(0);
        Husk runs = post(h, p, 2);
        check(h, f.press(CombatInput.TECHNIQUE), "it starts");
        ticks(f, technique.blow().from() - 1);
        check(h, runs.getHealth() == 1000, "nothing touches them while he goes away");
        // their own game moves a player, not the server: only what the movement asks for can be read here
        check(h, technique.blow().feats().stream().anyMatch(feat -> feat instanceof StepFeat step && step.at() < technique.blow().from() && f.heading(step.angle()).dot(ahead) < -0.99), "he goes away");
        check(h, f.heading(0).dot(ahead) > 0.99, "but never loses sight of them");
        ticks(f, technique.blow().length() - technique.blow().from());
        h.runAfterDelay(PalmFeat.GOES + 1, () -> {
            check(h, runs.getHealth() < 1000, "then he turns, and it goes through them");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void sevenThrustsInABreath(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2.6), far = post(h, p, 7);
        check(h, f.press(CombatInput.SECRET), "it starts");
        int thrusts = 0;
        for (int t = 0; t < f.rules().secret().orElseThrow().blow().length(); t++) {
            float health = husk.getHealth();
            ticks(f, 1);
            thrusts += husk.getHealth() < health ? 1 : 0;
        }
        check(h, thrusts == 7, "seven thrusts, not " + thrusts);
        h.runAfterDelay(PalmFeat.GOES + 1, () -> {
            check(h, far.getHealth() < 1000, "and the last goes on far beyond");
            h.succeed();
        });
    }
}
