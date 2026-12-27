package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.shape.CrossingShape;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The arts of Mount Hua that move the one who casts them: see docs/specs/mont-hua-v2.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class PetalCrossingGameTests {
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void petalsGoThroughAndCutAfter(GameTestHelper h) {
        Skill skill = Skills.get(h.getLevel().registryAccess(), ResourceLocation.parse("ctdmod:petal_crossing")).orElseThrow();
        QiArt art = (QiArt) skill.effect();
        CrossingShape shape = (CrossingShape) art.shape();
        ServerPlayer p = player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
        p.setNoGravity(true);
        Vec3 before = p.position();
        Husk husk = h.spawnWithNoFreeWill(EntityType.HUSK, 1, 2, 1);
        husk.setNoAi(true);
        husk.setPos(before.add(0, 0, 3));
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        husk.setHealth(1000);
        int there = shape.leaves() + shape.takes();
        art.unleash(p, 1, () -> { });
        // nobody plays them: their time does not pass by itself
        h.onEachTick(() -> Fighter.of(p).tick(true));
        h.runAfterDelay(there, () -> {
            check(h, p.position().subtract(husk.position()).dot(before.subtract(husk.position())) < 0, "behind them, not " + p.position().subtract(before));
            check(h, husk.getHealth() == 1000, "the cut is not open yet");
        });
        h.runAfterDelay(there + shape.opens() + 1, () -> {
            check(h, husk.getHealth() < 1000, "it opens after");
            check(h, !Fighter.of(p).isUntouched(), "they can be touched again");
            h.succeed();
        });
    }
}
