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

    /** The features as the world uses them: every herb has a beast, and only a strong one calls it. */
    @GameTest(template = "empty")
    public static void everyWildHerbHasItsGuardian(GameTestHelper h) {
        var features = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        CTDHerbs.all().forEach(herb -> {
            var feature = features.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "wild_" + herb.plant().getId().getPath()));
            check(h, feature != null && feature.config() instanceof WildHerbFeature.Config config && config.guardian().isPresent(), herb.plant().getId() + " has a guardian");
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
