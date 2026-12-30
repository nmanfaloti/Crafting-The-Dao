package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDGuardians;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.herb.WildHerbFeature;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.ctd.ctdmod.herb.guardian.HerbGuardian;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The beasts that guard strong herbs: whom they attack, and when they stop. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class GuardianGameTests {
    private static final BlockPos HERB = new BlockPos(5, 2, 5);

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static HerbGuardian guardian(FormationScene s, GuardianKind kind, BlockPos herb) {
        s.level.setBlockAndUpdate(herb.below(), Blocks.DIRT.defaultBlockState());
        s.level.setBlockAndUpdate(herb, CTDHerbs.GINSENG.plant().get().aged(500));
        HerbGuardian guardian = s.mob(CTDGuardians.type(kind), new BlockPos(6, 2, 6));
        guardian.setStage(HerbStage.MATURE);
        guardian.guard(herb);
        return guardian;
    }

    @GameTest(template = "empty")
    public static void theThiefIsHunted(GameTestHelper h) {
        FormationScene.play(h, "theft", s -> {
            BlockPos herb = s.at(HERB);
            HerbGuardian guardian = guardian(s, GuardianKind.WHITE_TIGER, herb);
            ServerPlayer thief = s.player("p", FormationLevel.NOVICE, new BlockPos(2, 2, 2));
            check(h, guardian.getTarget() == null && guardian.isPersistenceRequired(), "calm beside its herb");
            guardian.setTarget(thief);
            check(h, guardian.isWithinRestriction(herb.offset(12, 0, 0)), "it chases an enemy far from its herb");
            guardian.setTarget(null);
            check(h, !guardian.isWithinRestriction(herb.offset(12, 0, 0)), "then it comes back");
            CommonHooks.fireBlockBreak(s.level, thief.gameMode.getGameModeForPlayer(), thief, herb, s.level.getBlockState(herb));
            check(h, guardian.getTarget() == thief, "it hunts the thief");
            s.level.removeBlock(herb, false);
            guardian.setNoAi(false);
            guardian.tickCount = 19;
            for (int i = 0; i < 21; i++) {
                guardian.aiStep();
                guardian.tickCount++;
            }
            check(h, guardian.herb().isEmpty() && !guardian.isPersistenceRequired(), "without its herb, it can leave");
        });
    }

    @GameTest(template = "empty")
    public static void eachBeastHasItsBite(GameTestHelper h) {
        FormationScene.play(h, "bite", s -> {
            ServerPlayer p = s.player("p", FormationLevel.NOVICE, new BlockPos(3, 2, 3));
            for (GuardianKind kind : GuardianKind.values()) {
                HerbGuardian guardian = s.mob(CTDGuardians.type(kind), new BlockPos(5, 2, 5));
                guardian.setStage(HerbStage.ANCESTRAL);
                check(h, guardian.getHealth() == guardian.getMaxHealth() && guardian.getMaxHealth() == 140, kind + " is as strong as its herb");
                p.setHealth(p.getMaxHealth());
                p.invulnerableTime = 0;
                p.removeAllEffects();
                p.clearFire();
                check(h, guardian.doHurtTarget(p) && p.getHealth() < p.getMaxHealth(), kind + " bites");
                boolean marked = switch (kind) {
                    case JADE_SERPENT -> p.hasEffect(MobEffects.POISON);
                    case FROST_WOLF -> p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && p.getTicksFrozen() > 0;
                    case EMBER_LION -> p.isOnFire() && guardian.fireImmune();
                    default -> true;
                };
                check(h, marked, kind + " leaves its mark");
                guardian.discard();
            }
        });
    }

    /** Plays the whole of a great blow; the enemy moves by {@code flees} once it has begun, if there is one, and again after each bolt. */
    private static ServerPlayer blow(FormationScene s, GuardianKind kind, net.minecraft.world.phys.Vec3 flees) {
        ServerPlayer p = s.player(kind.name().substring(0, 4).toLowerCase() + (flees == null ? "a" : "b"), FormationLevel.NOVICE, new BlockPos(4, 2, 7));
        HerbGuardian guardian = s.mob(CTDGuardians.type(kind), new BlockPos(4, 2, 1));
        guardian.setStage(HerbStage.YOUNG);
        guardian.setTarget(p);
        guardian.power().begin(p);
        for (int i = 0; guardian.power().canContinueToUse(); i++) {
            if (flees != null && (i == 2 || kind == GuardianKind.THUNDER_QILIN && i % 12 == 2)) {
                p.setPos(p.position().add(flees));
            }
            guardian.power().tick();
        }
        guardian.discard();
        return p;
    }

    @GameTest(template = "empty")
    public static void theGreatBlowHits(GameTestHelper h) {
        FormationScene.play(h, "gb", s -> {
            for (GuardianKind kind : GuardianKind.values()) {
                ServerPlayer p = blow(s, kind, null);
                check(h, p.getHealth() < p.getMaxHealth(), kind + " hits who stays there: " + p.getHealth());
                boolean marked = switch (kind) {
                    case WHITE_TIGER -> p.getDeltaMovement().y > 0.3;
                    case JADE_SERPENT -> p.hasEffect(MobEffects.POISON);
                    case FROST_WOLF -> p.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 2;
                    case THUNDER_QILIN -> p.hasEffect(net.ctd.ctdmod.core.definition.CTDMobEffects.STUNNED);
                    case EMBER_LION -> p.isOnFire();
                };
                check(h, marked, kind + " leaves its mark");
                p.setPos(p.position().add(0, 60, 0));
            }
        });
    }

    @GameTest(template = "empty")
    public static void theGreatBlowCanBeAvoided(GameTestHelper h) {
        FormationScene.play(h, "ga", s -> {
            for (GuardianKind kind : GuardianKind.values()) {
                ServerPlayer p = blow(s, kind, switch (kind) {
                    case FROST_WOLF -> new net.minecraft.world.phys.Vec3(0, 1, 0);
                    case EMBER_LION -> new net.minecraft.world.phys.Vec3(1.3, 0, 0);
                    default -> new net.minecraft.world.phys.Vec3(4, 0, 0);
                });
                check(h, p.getHealth() == p.getMaxHealth(), kind + " misses who moves: " + p.getHealth());
                p.setPos(p.position().add(0, 60, 0));
            }
        });
    }

    /** The features as the world uses them: every herb has a beast, and only a strong one calls it. */
    @GameTest(template = "empty")
    public static void everyWildHerbHasItsGuardian(GameTestHelper h) {
        var features = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        CTDHerbs.wild().forEach(herb -> {
            var feature = features.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "wild_" + herb.plant().getId().getPath()));
            check(h, feature != null && feature.config() instanceof WildHerbFeature.Config config && config.guardian().filter(kind -> CTDGuardians.herbs(kind).contains(herb)).isPresent(), herb.plant().getId() + " has the guardian told in the manual");
        });
        BlockPos herb = h.absolutePos(HERB);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                h.getLevel().setBlockAndUpdate(herb.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            }
        }
        HerbGuardian.settle(h.getLevel(), herb, GuardianKind.FROST_WOLF, HerbStage.MATURE, h.getLevel().random);
        h.runAfterDelay(1, () -> {
            var settled = h.getLevel().getEntitiesOfClass(HerbGuardian.class, new net.minecraft.world.phys.AABB(herb).inflate(6));
            check(h, settled.size() == 1 && settled.getFirst().herb().filter(herb::equals).isPresent(), "one settles by the herb: " + settled);
            settled.forEach(HerbGuardian::discard);
            h.succeed();
        });
    }
}
