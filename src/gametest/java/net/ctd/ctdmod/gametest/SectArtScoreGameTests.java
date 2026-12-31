package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.boss.LeaderFight;
import net.ctd.ctdmod.combat.foe.boss.Leadership;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.art.ArtAction;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.ctd.ctdmod.skill.art.ArtShape;
import net.ctd.ctdmod.skill.art.QiArt;
import net.ctd.ctdmod.skill.art.Scars;
import net.ctd.ctdmod.skill.art.Ward;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.ScoreShape;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.ctd.ctdmod.skill.art.shape.Aim;
import net.ctd.ctdmod.skill.art.shape.BlastShape;
import net.ctd.ctdmod.skill.art.shape.Blow;
import net.ctd.ctdmod.skill.art.shape.ChainShape;
import net.ctd.ctdmod.skill.art.shape.FieldShape;
import net.ctd.ctdmod.skill.art.shape.GivenBackShape;
import net.ctd.ctdmod.skill.art.shape.LineShape;
import net.ctd.ctdmod.skill.art.shape.RollerShape;
import net.ctd.ctdmod.skill.art.shape.Timing;
import net.ctd.ctdmod.skill.art.shape.BellShape;
import net.ctd.ctdmod.skill.art.shape.WaveShape;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The arts of Qi that are written down as they leave: see docs/specs/sect-arts.md. Nothing here is drawn at random. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SectArtScoreGameTests {
    private static final Blow NONE = new Blow(0, 0, 0);
    private static final float DAMAGE = 5;

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    static ServerPlayer author(GameTestHelper h, double z) {
        floor(h);
        return player(h, 4.5, z, 0, GameType.SURVIVAL);
    }

    private static void unleash(LivingEntity author, ArtShape shape) {
        new QiArt(Ward.DODGE, DAMAGE, 0, 0, 1, new ArtColor(0, 0), "", Optional.empty(), shape).unleash(author, 1, () -> { });
    }

    private static boolean hurt(LivingEntity one) { return one.getHealth() < one.getMaxHealth(); }

    private static void eachArt(GameTestHelper h, Consumer<Skill> check) {
        Skills.all(h.getLevel().registryAccess()).stream().map(id -> Skills.get(h.getLevel().registryAccess(), id).orElseThrow()).filter(skill -> skill.effect() instanceof QiArt).forEach(check);
    }

    @GameTest(template = "empty")
    public static void everyRankOfEverySectHasItsArts(GameTestHelper h) {
        Sect.all(h.getLevel().registryAccess()).forEach(sect -> sect.value().members().forEach((rank, member) -> {
            int due = member.leader().isPresent() ? 0 : rank.equals("disciple") ? 1 : rank.equals("expert") ? 2 : 3;
            check(h, member.arts().size() == due, sect.getRegisteredName() + " " + rank + ": " + member.arts().size());
        }));
        int[] count = {0};
        eachArt(h, skill -> {
            count[0]++;
            check(h, skill.sect().isPresent() && skill.gesture().strike() < skill.gesture().length(), "an art without a sect or an end");
        });
        check(h, count[0] == 57, "three by sect, two for the elder, four for the head of Mount Hua and three for those of the Peng, of Shaolin, of Wudang, of the Yang, of the Tang, of the Taoists and of the Namgung: " + count[0]);
        h.succeed();
    }

    /** The server strikes and the clients draw: they must agree without a word. */
    @GameTest(template = "empty")
    public static void bothSidesWriteTheSame(GameTestHelper h) {
        floor(h);
        StreamCodec<ByteBuf, ArtShape> told = ByteBufCodecs.fromCodec(ArtShape.CODEC);
        Vec3 from = h.absoluteVec(new Vec3(4.5, 2, 1)), to = h.absoluteVec(new Vec3(4.5, 2, 6));
        eachArt(h, skill -> {
            ArtShape shape = ((QiArt) skill.effect()).shape();
            if (shape instanceof ScoreShape one) {
                ByteBuf wire = Unpooled.buffer();
                told.encode(wire, one);
                Score here = new Score(h.getLevel(), from, new Vec3(0, 0, 1), to, 42), there = new Score(h.getLevel(), from, new Vec3(0, 0, 1), to, 42);
                one.write(here);
                ((ScoreShape) told.decode(wire)).write(there);
                check(h, here.beats().equals(there.beats()) && here.marks().equals(there.marks()) && here.tracks().equals(there.tracks()), one + " is not the same on both sides");
                check(h, (one instanceof BellShape || one instanceof GivenBackShape || here.beats().stream().anyMatch(beat -> beat.share() > 0)) && here.length() < 300, one + " strikes nobody, or never ends");
                check(h, !here.marks().isEmpty() || !here.tracks().isEmpty(), one + " cannot be seen");
            }
        });
        h.succeed();
    }

    /** Whoever stays where they are is struck by every art, those near its author included. */
    @GameTest(template = "empty")
    public static void whoeverStaysIsStruck(GameTestHelper h) {
        floor(h);
        Vec3 from = h.absoluteVec(new Vec3(4.5, 2, 1)), aimed = h.absoluteVec(new Vec3(4.5, 2, 6)), there = h.absoluteVec(new Vec3(6.5, 2, 5));
        AABB body = AABB.ofSize(there.add(0, 0.9, 0), 0.6, 1.8, 0.6);
        eachArt(h, skill -> {
            // what rolls comes from farther than the floor of a test goes
            if (((QiArt) skill.effect()).shape() instanceof ScoreShape shape && !(shape instanceof RollerShape)) {
                Score score = new Score(h.getLevel(), from, new Vec3(0, 0, 1), aimed, 42);
                shape.write(score);
                if (!score.calls().isEmpty()) {
                    score.calls().forEach(call -> score.find(call.which(), there));
                    Score known = score.again(shape);
                    check(h, known.calls().equals(score.calls()), shape + " looks for others once it is written again");
                    check(h, known.marks().stream().noneMatch(known::isVague), shape + " still waits");
                    check(h, known.beats().stream().anyMatch(beat -> beat.share() > 0 && beat.zone().touches(body)), shape + " misses who does not move");
                }
            }
        });
        h.succeed();
    }

    /** What falls where someone was leaves them the time to run out of it. */
    @GameTest(template = "empty")
    public static void whoeverRunsIsSpared(GameTestHelper h) {
        eachArt(h, skill -> {
            QiArt art = (QiArt) skill.effect();
            if (art.ward() != Ward.WEAPON) {
                spares(h, art.shape());
            }
        });
        h.succeed();
    }

    private static void spares(GameTestHelper h, ArtShape shape) {
        double run = 0.28, body = 0.3;                          // blocks per tick, blocks
        switch (shape) {
            case ChainShape chain -> chain.steps().forEach(step -> spares(h, step.shape()));
            case BlastShape blast when blast.aim() == Aim.TARGET -> {
                check(h, blast.timing().delay() + blast.timing().gap() * (blast.count() - 1) >= blast.timing().warn() * Math.max(1, blast.finale()) && blast.timing().delay() >= (blast.count() > 1 ? 1 : blast.finale()) * blast.timing().warn(), "told too late: " + blast);
                check(h, blast.radius() + body <= run * blast.timing().warn() && blast.radius() * blast.finale() + body <= run * blast.timing().warn() * Math.max(1, blast.finale()), "nobody can leave it: " + blast);
            }
            case LineShape line when line.pattern() != LineShape.Pattern.SWEEP -> check(h, line.width() / 2 + body <= run * Math.min(line.timing().delay(), line.timing().warn()) || line.timing().gap() > 0 && line.width() / 2 + body <= run * line.timing().warn(), "nobody can leave it: " + line);
            default -> { }
        }
    }

    @GameTest(template = "empty")
    public static void aStrikeFallsWhereTheyWentSince(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        Husk aimed = mob(h, EntityType.HUSK, p, -2, 5);
        aimed.setTarget(p);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, aimed.getEyePosition());
        unleash(p, new BlastShape(BlastShape.Pattern.ONE, Aim.TARGET, 9, 1, 1, 4, 0, new Timing(20, 0, 8), 1, false, NONE));
        h.runAfterDelay(6, () -> aimed.teleportTo(aimed.getX() + 4, aimed.getY(), aimed.getZ()));
        h.runAfterDelay(26, () -> {
            check(h, hurt(aimed), "it follows them until it is announced");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aBlastIsAnnouncedThenStrikesWhereItWasSaid(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        Husk aimed = mob(h, EntityType.HUSK, p, 0, 5), aside = mob(h, EntityType.HUSK, p, 3.4, 5);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, aimed.getEyePosition());
        unleash(p, new BlastShape(BlastShape.Pattern.ONE, Aim.TARGET, 8, 1, 1.5f, 4, 0, new Timing(8, 0, 8), 1, false, NONE));
        h.runAfterDelay(6, () -> check(h, !hurt(aimed), "there is time to leave"));
        h.runAfterDelay(14, () -> {
            check(h, hurt(aimed) && !hurt(aside) && !hurt(p), "it strikes there only");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aLineGoesThroughAll(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        Husk near = mob(h, EntityType.HUSK, p, 0, 2), far = mob(h, EntityType.HUSK, p, 0.5, 6), aside = mob(h, EntityType.HUSK, p, 2.5, 4);
        unleash(p, new LineShape(LineShape.Pattern.AHEAD, 7, 1, 7, 1.5f, 3, 0, new Timing(1, 0, 1), false, NONE));
        h.runAfterDelay(6, () -> {
            check(h, hurt(near) && hurt(far) && !hurt(aside), "all those on it, and only them");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aWaveSparesWhoJumpsAndWhoHides(GameTestHelper h) {
        ServerPlayer p = author(h, 4.5);
        for (int y = 2; y < 5; y++) for (int z = 3; z < 7; z++) h.setBlock(new BlockPos(6, y, z), Blocks.STONE);
        Husk stands = mob(h, EntityType.HUSK, p, 0, 3), hides = mob(h, EntityType.HUSK, p, 3.4, 0), jumps = mob(h, EntityType.HUSK, p, 0, -3);
        jumps.setNoGravity(true);
        jumps.setPos(jumps.getX(), jumps.getY() + 2.2, jumps.getZ());
        unleash(p, new WaveShape(1, 4, 1, 1.2f, true, new Timing(0, 0, 0), NONE));
        h.runAfterDelay(8, () -> {
            check(h, hurt(stands), "it reaches those in the open");
            check(h, !hurt(hides), "a wall stops it");
            check(h, !hurt(jumps), "and it is low");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aFieldDrawsInAndBursts(GameTestHelper h) {
        ServerPlayer p = author(h, 4.5);
        Husk caught = mob(h, EntityType.HUSK, p, 0, 3);
        // it wants nothing, but lets itself be moved
        caught.setNoAi(false);
        caught.goalSelector.removeAllGoals(goal -> true);
        caught.targetSelector.removeAllGoals(goal -> true);
        double before = caught.distanceTo(p);
        unleash(p, new FieldShape(Aim.AUTHOR, 4, 4, 3, 16, 10, 0.12f, 3, new Timing(0, 0, 0), NONE));
        h.runAfterDelay(12, () -> check(h, caught.distanceTo(p) < before - 0.4 && caught.getMaxHealth() - caught.getHealth() < 3 * DAMAGE, "it draws, and hurts little: " + before + " " + caught.distanceTo(p)));
        h.runAfterDelay(20, () -> {
            check(h, caught.getMaxHealth() - caught.getHealth() > 3 * DAMAGE - 1 || !caught.isAlive(), "then lets go at once");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aRollerStrikesEachAsItPasses(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        Husk near = mob(h, EntityType.HUSK, p, 0, 2), far = mob(h, EntityType.HUSK, p, 0, 6);
        unleash(p, new RollerShape(RollerShape.Pattern.FAN, 7, 1, 2, 1, 3, 0.5f, 0, 0, 0, 0, new Timing(0, 0, 0), NONE));
        h.runAfterDelay(5, () -> check(h, hurt(near) && !hurt(far), "it takes time"));
        h.runAfterDelay(18, () -> {
            check(h, hurt(far), "it goes on");
            check(h, near.getMaxHealth() - near.getHealth() <= DAMAGE, "each once");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aTigerTurnsBackOnceOnWhomItMissed(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        Husk prey = mob(h, EntityType.HUSK, p, 2.5, 2.5);
        prey.setTarget(p);
        unleash(p, new RollerShape(RollerShape.Pattern.FAN, 5, 1, 1.4f, 1, 3, 1, 0, 0, 6, 0, new Timing(2, 0, 0), NONE));
        h.runAfterDelay(8, () -> check(h, !hurt(prey), "it went by"));
        h.runAfterDelay(26, () -> {
            check(h, hurt(prey), "then it came back");
            check(h, prey.getMaxHealth() - prey.getHealth() <= DAMAGE, "and took them once");
            h.succeed();
        });
    }

    /** The same fight, that never leaves for another world. */
    static LeaderFight here(WanderingCultivator one) {
        Leadership all = one.leads().orElseThrow().rules();
        return new LeaderFight(one, new Leadership(all.vigor(), all.arena(), all.phases(), all.ultimate(), all.turn(), all.held(), all.leaves(), all.experience(), Optional.empty(), all.bar()), null);
    }

    static WanderingCultivator head(GameTestHelper h) { return head(h, "mont_hua"); }

    static WanderingCultivator head(GameTestHelper h, String sect) {
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        Sect.enlist(one, h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SECT).getHolderOrThrow(Sect.key(ResourceLocation.parse("ctdmod:" + sect))), "leader");
        Vec3 at = h.absoluteVec(new Vec3(4.5, 2, 6.5));
        one.moveTo(at.x, at.y, at.z, 180, 0);
        one.goalSelector.removeAllGoals(goal -> true);
        one.targetSelector.removeAllGoals(goal -> true);
        h.getLevel().addFreshEntity(one);
        one.tick();
        return one;
    }

    @GameTest(template = "empty")
    public static void theHeadOfASectFightsInThreePhases(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        WanderingCultivator one = head(h);
        LeaderFight fight = here(one);
        // more if others of the tests are near
        check(h, fight.rules().vigor().health() == 400 && one.getMaxHealth() >= 400 && fight.phase() == 0 && fight.arts().size() == 2 && fight.rest() == 110, "they start with little: " + one.getMaxHealth());
        one.setHealth(0.66f * one.getMaxHealth());
        fight.tick();
        check(h, fight.phase() == 0 && !fight.isUntouched(), "not yet");
        one.setHealth(0.65f * one.getMaxHealth());
        fight.tick();
        check(h, fight.phase() == 1 && fight.isUntouched(), "a new phase, and nothing hurts them meanwhile");
        check(h, fight.arts().size() == 4 && fight.rest() == 90, "they keep the arts of the first");
        for (int i = 0; i < 60; i++) fight.tick();
        check(h, !fight.isUntouched(), "that ends");
        one.setHealth(0.2f * one.getMaxHealth());
        fight.tick();
        check(h, fight.phase() == 2 && fight.arts().size() == 6, "the last one");
        one.setHealth(0.9f * one.getMaxHealth());
        fight.tick();
        check(h, fight.phase() == 2, "no phase comes back");
        one.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theirGreatestArtLeavesThemOpen(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        WanderingCultivator one = head(h);
        LeaderFight fight = here(one);
        Leadership.Ultimate ultimate = fight.rules().ultimate();
        p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        one.setHealth(0.2f * one.getMaxHealth());
        for (int i = 0; i <= 60; i++) fight.tick();
        one.setTarget(p);
        one.setOnGround(true);
        int waited = 0;
        // trials come in between
        for (; !(Fighter.of(one).action() instanceof ArtAction) && waited < 4000 && fight.phase() == 2; waited++) {
            one.setOnGround(true);
            p.setHealth(p.getMaxHealth());                                   // the trials would kill them
            fight.tick();
            if (!(Fighter.of(one).action() instanceof ArtAction)) Fighter.of(one).tick(true);
        }
        check(h, waited <= 2 * ultimate.every() && Fighter.of(one).action() instanceof ArtAction, "it comes: " + waited);
        for (int i = 0; i < ultimate.falls(); i++) {
            check(h, !Fighter.of(one).isBroken(), "not open before it has fallen");
            fight.tick();
        }
        check(h, Fighter.of(one).isBroken() && !fight.isStill(), "then they are open");
        one.discard();
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void withNobodyLeftTheyStartAgain(GameTestHelper h) {
        floor(h);
        Leadership rules = head(h).leads().orElseThrow().rules();
        check(h, rules.phaseAt(1) == 0 && rules.phaseAt(0.65f) == 1 && rules.phaseAt(0.31f) == 1 && rules.phaseAt(0) == 2, "phases by health");
        WanderingCultivator one = head(h);
        // over all the other tests, at the first height where none of their players is near
        double apart = 2 * rules.arena().radius();
        do {
            one.setPos(one.getX(), one.getY() + apart, one.getZ());
        } while (h.getLevel().players().stream().anyMatch(other -> other.position().closerThan(one.position(), apart)));
        LeaderFight fight = new LeaderFight(one, rules, null);
        one.setHealth(100);
        for (int i = 0; i < rules.arena().forgets() / 2; i++) fight.tick();
        check(h, one.getHealth() == 100, "not at once");
        for (int i = 0; i < rules.arena().forgets(); i++) fight.tick();
        check(h, one.getHealth() == 400 && fight.phase() == 0, "as if nobody had come: " + one.getHealth() + ", removed " + one.isRemoved() + ", watched by " + fight.watchers().size());
        one.discard();
        h.getLevel().getEntitiesOfClass(WanderingCultivator.class, h.getBounds()).forEach(LivingEntity::discard);
        h.succeed();
    }

    /** All in one tick: the rule of the world is given back before anyone else looks at it. */
    @GameTest(template = "empty")
    public static void theGroundBreaksButNotWhatMatters(GameTestHelper h) {
        ServerPlayer p = author(h, 1.5);
        BlockPos plain = new BlockPos(4, 1, 4), hard = new BlockPos(5, 1, 4), kept = new BlockPos(4, 1, 5), edge = new BlockPos(8, 1, 8);
        h.setBlock(hard, Blocks.OBSIDIAN);
        h.setBlock(kept, Blocks.CHEST);
        Zone zone = new Zone.Disc(h.absoluteVec(new Vec3(4.9, 2, 4.9)), 3, 3);
        Husk foe = mob(h, EntityType.HUSK, p, 0, 0);
        GameRules.BooleanValue rule = h.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean before = rule.get();
        rule.set(false, h.getLevel().getServer());
        Scars.carve(foe, zone, 1);
        boolean spared = h.getBlockState(plain).is(Blocks.STONE);
        rule.set(true, h.getLevel().getServer());
        Scars.carve(foe, zone, 1);
        rule.set(before, h.getLevel().getServer());
        check(h, spared, "the rule of the world is above them");
        check(h, h.getBlockState(plain).isAir(), "the ground breaks");
        check(h, h.getBlockState(hard).is(Blocks.OBSIDIAN) && h.getBlockState(kept).is(Blocks.CHEST) && h.getBlockState(edge).is(Blocks.STONE), "what is hard, what holds things and what is farther stay");
        h.succeed();
    }

    /** Only those of the masters do. */
    @GameTest(template = "empty")
    public static void onlyTheGreatestArtsBreakBlocks(GameTestHelper h) {
        floor(h);
        Vec3 from = h.absoluteVec(new Vec3(4.5, 2, 1));
        eachArt(h, skill -> {
            if (skill.effect() instanceof QiArt art && art.shape() instanceof ScoreShape shape) {
                Score score = new Score(h.getLevel(), from, new Vec3(0, 0, 1), from.add(0, 0, 4), 7);
                shape.write(score);
                check(h, art.ward() == Ward.DODGE || score.beats().stream().allMatch(beat -> beat.scar() == 0), "a lesser art breaks the ground: " + shape);
            }
        });
        check(h, List.of(Ward.values()).size() == 3, "three ways to defend oneself");
        h.succeed();
    }
}
