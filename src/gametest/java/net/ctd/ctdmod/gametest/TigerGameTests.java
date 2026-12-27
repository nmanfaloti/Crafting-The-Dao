package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The tiger that comes down from the mountain, the sabre of the Peng: see docs/specs/sects-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class TigerGameTests {
    private static final String TIGER = "sabre/tiger";
    /** Ticks for the ground to be split to its end. */
    private static final int RUNS = 14;

    private static ServerPlayer armed(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:peng_master_sabre"))));
        MasteryGameTests.master(p, TIGER, MasteryLevel.MASTER);
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(TIGER), "the style is " + Fighter.of(p).style());
        return p;
    }

    /** One that nothing kills nor moves, at this distance ahead and this far over the ground. */
    private static Husk post(GameTestHelper h, ServerPlayer p, double far, double high) {
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, 1, 2, 1);
        husk.setPos(p.position().add(Fighter.of(p).heading(0).scale(far)).add(0, high, 0));
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        return husk;
    }

    /** Someone at one end of a floor of stone, who looks at the other: the tests are closed boxes, nine blocks long. */
    private static ServerPlayer atOneEnd(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        ServerPlayer p = armed(h);
        Vec3 end = h.absoluteVec(new Vec3(4.5, 2, 0.6));
        p.moveTo(end.x, end.y, end.z, p.getYRot(), 0);
        return p;
    }

    /** The last of the light blows, whose cleft runs by itself: the world has to go on. */
    private static void split(GameTestHelper h, ServerPlayer p) {
        StrikeProfile last = Fighter.of(p).rules().strikes().getLast();
        Fighter.of(p).begin(StrikeAction.sudden(last));
        ticks(Fighter.of(p), last.length());
    }

    @GameTest(template = "empty")
    public static void theSabreHasItsOwnFight(GameTestHelper h) {
        for (String rank : new String[] {"disciple", "expert", "master"}) {
            ItemStack sabre = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:peng_" + rank + "_sabre")));
            check(h, CombatStyles.of(sabre).filter("sabre"::equals).isPresent(), "a sabre is not a sword: " + CombatStyles.of(sabre));
        }
        var registries = h.getLevel().registryAccess();
        check(h, CombatStyles.learnable(registries).anyMatch(TIGER::equals), "it can be learned");
        check(h, CombatStyles.common(registries).noneMatch(TIGER::equals), "only from the Peng");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBlowOfTheTigerReaches(GameTestHelper h) {
        ServerPlayer p = armed(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 2.4, 0);
        check(h, f.rules().strikes().size() == 3, "three heavy blows");
        for (StrikeProfile blow : f.rules().strikes()) {
            float before = husk.getHealth();
            husk.invulnerableTime = 0;
            f.begin(StrikeAction.sudden(blow));
            ticks(f, blow.length());
            check(h, husk.getHealth() < before, blow.movement() + " touches");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theLastBlowSplitsTheGroundAhead(GameTestHelper h) {
        ServerPlayer p = atOneEnd(h);
        Husk husk = post(h, p, 6.5, 0), beside = post(h, p, 6.5, 0);
        beside.setPos(beside.position().add(Fighter.of(p).heading(90).scale(2.5)));
        split(h, p);
        h.runAfterDelay(RUNS, () -> {
            check(h, husk.getHealth() < 1000, "the cleft reaches them");
            check(h, beside.getHealth() == 1000, "it is narrow");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aJumpGoesOverTheCleft(GameTestHelper h) {
        ServerPlayer p = atOneEnd(h);
        Husk husk = post(h, p, 6.5, 1.0);
        split(h, p);
        h.runAfterDelay(RUNS, () -> {
            check(h, husk.getHealth() == 1000, "nothing under their feet");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aWallStopsTheCleft(GameTestHelper h) {
        ServerPlayer p = atOneEnd(h);
        for (int x = 3; x < 6; x++) for (int y = 2; y < 5; y++) h.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        Husk husk = post(h, p, 6.5, 0);
        split(h, p);
        h.runAfterDelay(RUNS, () -> {
            check(h, husk.getHealth() == 1000, "they are behind the wall");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void threeGashesThenTheGround(GameTestHelper h) {
        ServerPlayer p = atOneEnd(h);
        Fighter f = Fighter.of(p);
        Husk husk = post(h, p, 3.4, 0);
        TechniqueProfile secret = f.rules().secret().orElseThrow();
        check(h, f.press(CombatInput.SECRET), "it starts");
        int cuts = 0;
        for (int t = 0; t < secret.blow().length(); t++) {
            float health = husk.getHealth();
            ticks(f, 1);
            cuts += husk.getHealth() < health ? 1 : 0;
        }
        check(h, cuts == 3, "three gashes, not " + cuts);
        Husk far = post(h, p, 7, 0);
        check(h, far.distanceTo(p) > secret.then().getLast().reach(), "out of reach of the blade");
        h.runAfterDelay(RUNS, () -> {
            check(h, far.getHealth() < 1000, "the ground goes on");
            h.succeed();
        });
    }
}
