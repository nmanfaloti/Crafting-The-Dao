package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;
import static net.ctd.ctdmod.gametest.SkillGameTests.ALL;
import static net.ctd.ctdmod.gametest.SkillGameTests.near;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.*;

import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.skill.*;
import net.ctd.ctdmod.skill.effect.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

/** The five skills that belong to no sect and do more than strike. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FreeSkillGameTests {
    static final ResourceLocation DIAMOND = id("diamond_body"), PALM = id("healing_palm"), CLONE = id("shadow_clone"), SEAL = id("stillness_seal"), SOUL = id("soul_departure");
    /** Lanes that no other test uses. */
    static final int LANE = 12;

    static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("ctdmod", name); }

    static int levelOf(int realm) {
        int level = 1;
        while (CultivationTier.getTierIndexFromSublevel(level) < realm) level++;
        return level;
    }

    /** Someone of the realm the skill asks for, who has it in the first slot. */
    static ServerPlayer who(GameTestHelper h, int lane, ResourceLocation skill) {
        ServerPlayer p = onLane(h, LANE + lane, 0);
        qi(p, ALL, levelOf(skill(h, skill).realm()));
        SkillKnowledge.set(p, new PlayerSkills(Map.of(skill, 0), List.of(Optional.of(skill))));
        return p;
    }

    static Skill skill(GameTestHelper h, ResourceLocation id) { return Skills.get(h.getLevel().registryAccess(), id).orElseThrow(); }

    /** To the strike, then to the end of the gesture. */
    static void cast(GameTestHelper h, ServerPlayer p, ResourceLocation id) {
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        ticks(p, skill(h, id).gesture().length() + 1);
        check(h, !SkillCaster.of(p).isCasting(), "the gesture is over");
    }

    static void hurt(ServerPlayer p, float amount) {
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().magic(), amount);
    }

    static int uses(ServerPlayer p, ResourceLocation id) { return SkillKnowledge.of(p).uses(id); }

    @GameTest(template = "empty")
    public static void diamondHalvesBlows(GameTestHelper h) {
        ServerPlayer bare = who(h, 0, DIAMOND);
        float before = bare.getHealth();
        hurt(bare, 4);
        float whole = before - bare.getHealth();
        cast(h, bare, DIAMOND);
        check(h, bare.hasEffect(CTDMobEffects.HARDENED) && uses(bare, DIAMOND) == 0, "hard, but it has not served yet");
        before = bare.getHealth();
        hurt(bare, 4);
        float half = before - bare.getHealth();
        check(h, whole > 0 && near(half, whole / 2), "half of " + whole + ": " + half);
        hurt(bare, 1);
        check(h, uses(bare, DIAMOND) == 1, "it serves once: " + uses(bare, DIAMOND));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void palmHealsWhoIsLookedAt(GameTestHelper h) {
        ServerPlayer p = who(h, 1, PALM);
        Wolf wolf = mob(h, EntityType.WOLF, p, 0, 3);
        wolf.setHealth(1);
        wolf.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        p.setXRot(25);
        p.setHealth(4);
        cast(h, p, PALM);
        check(h, wolf.getHealth() > 7 && !wolf.hasEffect(MobEffects.POISON), "healed and cured: " + wolf.getHealth());
        check(h, near(p.getHealth(), 4) && uses(p, PALM) == 1, "nothing for the healer: " + p.getHealth());
        wolf.discard();
        // a monster is no patient
        Zombie zombie = zombie(h, p, 0, 3);
        zombie.setHealth(5);
        p.setXRot(0);
        cast(h, p, PALM);
        check(h, near(zombie.getHealth(), 5) && near(p.getHealth(), 9), "half on oneself: " + p.getHealth());
        p.setHealth(p.getMaxHealth());
        cast(h, p, PALM);
        check(h, uses(p, PALM) == 2, "nobody was hurt: it did not serve");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void cloneDrawsThenBursts(GameTestHelper h) {
        ServerPlayer p = who(h, 2, CLONE);
        Zombie zombie = zombie(h, p, 0, 2);
        zombie.setTarget(p);
        cast(h, p, CLONE);
        List<LightningImage> clones = images(p);
        check(h, clones.size() == 1 && zombie.getTarget() == clones.getFirst(), "it wants the double");
        LightningImage clone = clones.getFirst();
        check(h, uses(p, CLONE) == 1, "it served");
        check(h, !clone.hurt(p.damageSources().playerAttack(p), 50) && !clone.isRemoved(), "its author does nothing to it");
        zombie.setTarget(p);
        live(clones, 20);
        check(h, zombie.getTarget() == clone, "and again");
        clone.hurt(zombie.damageSources().mobAttack(zombie), 15);
        check(h, !clone.isRemoved() && near(zombie.getHealth(), zombie.getMaxHealth()), "it takes a blow");
        clone.hurt(zombie.damageSources().mobAttack(zombie), 15);
        check(h, clone.isRemoved() && zombie.getHealth() < zombie.getMaxHealth(), "it bursts: " + zombie.getHealth());
        check(h, zombie.getTarget() == p, "back to the real one");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void oneCloneAtATime(GameTestHelper h) {
        ServerPlayer p = who(h, 3, CLONE);
        cast(h, p, CLONE);
        cast(h, p, CLONE);
        check(h, images(p).size() == 1 && uses(p, CLONE) == 0, "one, that fooled nobody: " + images(p).size());
        live(images(p), 160);
        check(h, images(p).isEmpty(), "eight seconds");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sealHoldsButNotForEver(GameTestHelper h) {
        ServerPlayer p = who(h, 4, SEAL);
        Zombie zombie = zombie(h, p, 0, 6);
        cast(h, p, SEAL);
        check(h, Grip.isHeld(zombie) && !Grip.isStunned(zombie), "held, not stunned");
        check(h, uses(p, SEAL) == 1, "it served");
        zombie.removeAllEffects();
        cast(h, p, SEAL);
        check(h, !Grip.isHeld(zombie) && uses(p, SEAL) == 1, "not again so soon");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sealNeedsToSee(GameTestHelper h) {
        ServerPlayer p = who(h, 5, SEAL);
        Zombie zombie = zombie(h, p, 0, 6);
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) set(h, p.blockPosition().offset(x, y, 3), Blocks.STONE.defaultBlockState());
        cast(h, p, SEAL);
        check(h, !Grip.isHeld(zombie), "behind a wall");
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) set(h, p.blockPosition().offset(x, y, 3), Blocks.AIR.defaultBlockState());
        p.setYRot(90);
        p.setYHeadRot(90);
        cast(h, p, SEAL);
        check(h, !Grip.isHeld(zombie) && uses(p, SEAL) == 0, "beside them");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aWoundCallsTheSoulBack(GameTestHelper h) {
        ServerPlayer p = who(h, 6, SOUL);
        p.setOnGround(false);
        check(h, SkillCaster.of(p).refusal(0).equals(Optional.of(SkillCaster.Refusal.WEAPON)), "not in the air");
        p.setOnGround(true);
        SkillKnowledge.set(p, new PlayerSkills(Map.of(SOUL, 0, SEAL, 0), List.of(Optional.of(SOUL), Optional.of(SEAL))));
        qi(p, ALL, levelOf(13));
        cast(h, p, SOUL);
        check(h, SoulDeparture.isAway(p), "away");
        check(h, SkillCaster.of(p).refusal(1).equals(Optional.of(SkillCaster.Refusal.BUSY)), "nothing else meanwhile");
        hurt(p, 1);
        check(h, !SoulDeparture.isAway(p), "back at the first wound");
        check(h, SkillCaster.of(p).refusal(1).isEmpty(), "and free");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSameKeyCallsTheSoulBack(GameTestHelper h) {
        ServerPlayer p = who(h, 7, SOUL);
        cast(h, p, SOUL);
        float left = qi(p);
        check(h, SkillCaster.of(p).cast(0, 0) && near(left, qi(p)), "for nothing");
        ticks(p, 6);
        check(h, !SoulDeparture.isAway(p) && uses(p, SOUL) == 1, "back");
        h.succeed();
    }
}
