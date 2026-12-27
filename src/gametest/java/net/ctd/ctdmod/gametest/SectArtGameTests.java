package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import java.util.List;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Opening;
import net.ctd.ctdmod.combat.foe.ArtMind;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillCaster.Refusal;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.ArtAction;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.Ward;
import net.ctd.ctdmod.skill.art.shape.CrescentShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The arts of Qi of the sects: see docs/specs/sect-arts-mont-hua.md. Nothing here is drawn at random. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SectArtGameTests {
    private static final ResourceLocation CRESCENT = ResourceLocation.parse("ctdmod:petal_crescent");
    /** Short enough to stay where a test may go. */
    private static final CrescentShape SHORT = new CrescentShape(3, 5, 0.9f, 1, 0, 0);
    /** Ticks the short one takes, and more. */
    private static final int FLIES = 12;

    private static Skill skill(GameTestHelper h) { return Skills.get(h.getLevel().registryAccess(), CRESCENT).orElseThrow(); }

    private static QiArt art(GameTestHelper h, Ward ward) {
        QiArt known = (QiArt) skill(h).effect();
        return new QiArt(ward, known.damage(), known.posture(), known.growth(), known.players(), known.color(), known.look(), known.ail(), SHORT);
    }

    /** At the edge of a floor, looking along it. */
    private static ServerPlayer author(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        return player(h, 4.5, 1.5, 0, GameType.SURVIVAL);
    }

    private static WanderingCultivator member(GameTestHelper h, LivingEntity from, double z, String rank) {
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        Sect.enlist(one, h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).getHolderOrThrow(Sect.key(ResourceLocation.parse("ctdmod:mont_hua"))), rank);
        one.moveTo(from.getX(), from.getY(), from.getZ() + z, 180, 0);
        one.setYHeadRot(180);
        one.setNoAi(true);
        one.setOnGround(true);
        h.getLevel().addFreshEntity(one);
        ticks(Fighter.of(one), 1);
        return one;
    }

    private static boolean hurt(LivingEntity one) { return one.getHealth() < one.getMaxHealth(); }

    @GameTest(template = "empty")
    public static void theCrescentGoesThroughAllThoseInItsWay(GameTestHelper h) {
        ServerPlayer p = author(h);
        Husk first = mob(h, EntityType.HUSK, p, 0, 1.5), second = mob(h, EntityType.HUSK, p, 1.2, 4), aside = mob(h, EntityType.HUSK, p, -3, 3), far = mob(h, EntityType.HUSK, p, 0, 6.5);
        int[] served = {0};
        art(h, Ward.WEAPON).unleash(p, 1, () -> served[0]++);
        check(h, hurt(first) && !hurt(second), "it takes time to go");
        float once = first.getHealth();
        h.runAfterDelay(FLIES, () -> {
            check(h, hurt(second), "it goes on");
            check(h, first.getHealth() == once, "each once");
            check(h, !hurt(aside) && !hurt(far) && !hurt(p), "nobody beside it, nor beyond its range");
            check(h, served[0] == 1, "it serves once, not " + served[0]);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aWallStopsIt(GameTestHelper h) {
        ServerPlayer p = author(h);
        for (int x = 2; x < 7; x++) for (int y = 2; y < 5; y++) h.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
        Husk behind = mob(h, EntityType.HUSK, p, 0, 4.3);
        art(h, Ward.WEAPON).unleash(p, 1, () -> { });
        h.runAfterDelay(FLIES, () -> {
            check(h, !hurt(behind), "the wall hides them");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void itClimbsAStep(GameTestHelper h) {
        ServerPlayer p = author(h);
        for (int x = 2; x < 7; x++) for (int z = 4; z < 9; z++) h.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
        Husk above = mob(h, EntityType.HUSK, p, 0, 4);
        above.setPos(above.getX(), above.getY() + 1, above.getZ());
        art(h, Ward.WEAPON).unleash(p, 1, () -> { });
        h.runAfterDelay(FLIES, () -> {
            check(h, hurt(above), "one block is no wall");
            h.succeed();
        });
    }

    /** What it takes from someone who does this. */
    private static float against(GameTestHelper h, Ward ward, boolean guards, int since) {
        ServerPlayer p = author(h);
        WanderingCultivator foe = member(h, p, 1.5, "disciple");
        Fighter him = Fighter.of(foe);
        if (guards) {
            him.press(CombatInput.GUARD);
            ticks(him, since);
        }
        art(h, ward).unleash(p, 1, () -> { });
        float lost = foe.getMaxHealth() - foe.getHealth();
        check(h, him.openings().has(Opening.COUNTER) == (guards && since == 1 && ward != Ward.DODGE), "a deflection opens a counter");
        foe.discard();
        p.discard();
        return lost;
    }

    @GameTest(template = "empty")
    public static void aWeaponSavesFromTheLowestArtsOnly(GameTestHelper h) {
        float whole = against(h, Ward.WEAPON, false, 0), guarded = against(h, Ward.WEAPON, true, 10);
        check(h, whole > 0 && guarded < whole, "a guard takes most of it: " + guarded + " of " + whole);
        check(h, against(h, Ward.WEAPON, true, 1) == 0, "deflected");
        check(h, Math.abs(against(h, Ward.DODGE, true, 10) - whole) < 0.01, "no guard holds the others");
        check(h, Math.abs(against(h, Ward.DODGE, true, 1) - whole) < 0.01, "nor does a deflection");
        check(h, Math.abs(against(h, Ward.GUARD, true, 10) - whole / 2) < 0.01, "a guard halves those between");
        check(h, Math.abs(against(h, Ward.GUARD, true, 1) - whole / 2) < 0.01, "and so does a deflection");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aMemberSparesTheirSect(GameTestHelper h) {
        ServerPlayer p = author(h);
        unprotected(p);
        WanderingCultivator caster = member(h, p, 6, "disciple"), friend = member(h, p, 4.6, "disciple");
        caster.setTarget(p);
        art(h, Ward.WEAPON).unleash(caster, 1, () -> { });
        p.setHealth(p.getMaxHealth());
        art(h, Ward.WEAPON).unleash(member(h, p, 1.5, "disciple"), 1, () -> { });
        check(h, !hurt(friend), "a friend in the way");
        check(h, !hurt(p), "someone they do not fight");
        WanderingCultivator near = member(h, p, 1.4, "disciple");
        near.setTarget(p);
        art(h, Ward.WEAPON).unleash(near, 1, () -> { });
        check(h, hurt(p), "the one they fight");
        h.getLevel().getEntitiesOfClass(WanderingCultivator.class, p.getBoundingBox().inflate(10)).forEach(LivingEntity::discard);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whoeverIsBrokenLosesTheirArt(GameTestHelper h) {
        ServerPlayer p = author(h);
        Skill skill = skill(h);
        for (boolean broken : new boolean[] {false, true}) {
            Husk husk = mob(h, EntityType.HUSK, p, 0, 0);
            WanderingCultivator one = member(h, p, 1.5, "disciple");
            one.setTarget(husk);
            Fighter him = Fighter.of(one);
            him.begin(new ArtAction(skill.gesture(), (QiArt) skill.effect()));
            ticks(him, skill.gesture().strike() - 1);
            check(h, !hurt(husk), "not before the hand strikes");
            if (broken) {
                him.breakFor(20);
            }
            ticks(him, 1);
            check(h, hurt(husk) != broken, broken ? "it is lost" : "it leaves");
            one.discard();
            husk.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theyCastFromAfarAndRest(GameTestHelper h) {
        ServerPlayer p = author(h);
        WanderingCultivator one = member(h, p, 5, "disciple");
        Fighter him = Fighter.of(one);
        ArtMind mind = new ArtMind(one, () -> List.of(skill(h)));
        check(h, !mind.cast(him, p, DuelSkill.DISCIPLE), "not at first sight");
        int first = 0;
        for (; !mind.cast(him, p, DuelSkill.DISCIPLE) && first < 1000; first++) mind.tick(DuelSkill.DISCIPLE);
        check(h, first > 20 && first < 240 && him.action() instanceof ArtAction, "the first one comes sooner: " + first);
        int rest = 0;
        for (; !mind.cast(him, p, DuelSkill.DISCIPLE) && rest < 1000; rest++) mind.tick(DuelSkill.DISCIPLE);
        check(h, rest == 240, "twelve seconds between two: " + rest);
        for (int i = 0; i < 240; i++) mind.tick(DuelSkill.DISCIPLE);
        one.setPos(p.getX(), p.getY(), p.getZ() + 2);
        check(h, !mind.cast(him, p, DuelSkill.DISCIPLE), "near, the weapon is enough");
        one.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theSectKeepsItsArt(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        check(h, Skills.all(registries).contains(CRESCENT) && !Skills.common(registries).contains(CRESCENT), "not in any chest");
        check(h, Skills.common(registries).contains(SkillGameTests.FIST), "the others are");
        Sect sect = registries.registryOrThrow(CTDRegistries.SECT).getOrThrow(Sect.key(ResourceLocation.parse("ctdmod:mont_hua")));
        sect.members().entrySet().stream().filter(one -> one.getValue().leader().isEmpty()).forEach(one -> {
            String rank = one.getKey();
            Sect.Member member = one.getValue();
            Sect.Art art = member.arts().stream().filter(known -> known.skill().equals(CRESCENT)).findFirst().orElseThrow();
            boolean leaves = !rank.equals("master");
            check(h, art.isLeft(0.049f) == leaves && !art.isLeft(0.05f), "manual of the " + rank);
        });
        Sect.all(registries).forEach(one -> one.value().members().values().forEach(member -> member.arts().forEach(art ->
                check(h, Skills.get(registries, art.skill()).filter(skill -> skill.effect() instanceof QiArt).isPresent(), "no such art: " + art.skill()))));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aPlayerCastsIt(GameTestHelper h) {
        ServerPlayer p = author(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 1.5);
        SkillKnowledge.set(p, PlayerSkills.NONE.with(CRESCENT));
        SkillCaster caster = SkillCaster.of(p);
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(10000, 10000, SkillGameTests.REFINING));
        check(h, caster.refusal(0).filter(Refusal.REALM::equals).isPresent(), "not before the third realm");
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(10000, 10000, SkillGameTests.GATHERING));
        Fighter.of(p).tick(true);
        check(h, caster.cast(0, 0), "cast: " + caster.refusal(0));
        SkillGameTests.ticks(caster, skill(h).gesture().strike());
        check(h, hurt(husk), "it reaches them");
        h.succeed();
    }
}
