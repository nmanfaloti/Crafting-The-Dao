package net.ctd.ctdmod.combat.foe.world;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.Odds;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Brings cultivators near the players, on the surface of the world. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CultivatorArrivals {
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "natural_ground"));
    /** Places tried before giving up until the next time. */
    private static final int TRIES = 12;
    /** How far from their elder a disciple comes, in blocks. */
    private static final int BESIDE = 2;

    private CultivatorArrivals() {
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        ArrivalRules rules = ArrivalRules.of(level.registryAccess());
        if (level.getGameTime() % rules.every() != 0 || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && level.random.nextFloat() < rules.chance() && hasRoom(player, rules)) {
                arrive(player);
            }
        }
    }

    /** Whether one more may come near this player. */
    public static boolean hasRoom(ServerPlayer player, ArrivalRules rules) {
        return player.serverLevel().getEntitiesOfClass(WanderingCultivator.class, player.getBoundingBox().inflate(rules.around()), one -> !one.isIdle()).size() < rules.most();
    }

    /** Someone comes near this player, alone or not, if there is a place for them. */
    public static Optional<WanderingCultivator> arrive(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        RandomSource random = level.random;
        ArrivalRules rules = ArrivalRules.of(level.registryAccess());
        BlockPos place = place(player, rules, random);
        if (place == null) {
            return Optional.empty();
        }
        Holder.Reference<CultivatorPath> path = path(level.registryAccess(), level.isDay(), random.nextFloat());
        DuelSkill skill = rules.skill(StyleKnowledge.of(player).best(), random.nextFloat()).better(path.value().better());
        WanderingCultivator one = set(level, place, path, skill, null);
        if (one != null && skill != DuelSkill.DISCIPLE && random.nextFloat() < path.value().companion()) {
            BlockPos beside = surface(level, place.getX() + BESIDE, place.getZ());
            set(level, isPlace(level, beside) ? beside : place, path, DuelSkill.DISCIPLE, one);
        }
        return Optional.ofNullable(one);
    }

    /** @param draw from 0 to 1, excluded */
    public static Holder.Reference<CultivatorPath> path(RegistryAccess registries, boolean isDay, float draw) {
        return Odds.pick(CultivatorPath.all(registries), path -> path.value().often(isDay), draw);
    }

    /** @param elder whom they follow, if anyone */
    @Nullable
    private static WanderingCultivator set(ServerLevel level, BlockPos place, Holder.Reference<CultivatorPath> path, DuelSkill skill, @Nullable WanderingCultivator elder) {
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(level);
        if (one != null) {
            one.moveTo(place, level.random.nextFloat() * 360, 0);
            one.beBorn(path, skill, level.random);
            one.dress(path.value(), level.random);
            one.visit(new Visit(level.getGameTime()));
            if (elder != null) {
                one.follow(elder);
            }
            level.addFreshEntity(one);
        }
        return one;
    }

    @Nullable
    private static BlockPos place(ServerPlayer player, ArrivalRules rules, RandomSource random) {
        for (int i = 0; i < TRIES; i++) {
            float way = random.nextFloat() * Mth.TWO_PI;
            float far = Mth.lerp(random.nextFloat(), rules.nearest(), rules.farthest());
            BlockPos pos = surface(player.serverLevel(), Mth.floor(player.getX() + Mth.cos(way) * far), Mth.floor(player.getZ() + Mth.sin(way) * far));
            if (isPlace(player.serverLevel(), pos)) {
                return pos;
            }
        }
        return null;
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    /** Natural ground under the sky, with room to stand, that no formation covers. */
    public static boolean isPlace(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getWorldBorder().isWithinBounds(pos) && level.getBlockState(pos.below()).is(GROUND) && level.getFluidState(pos).isEmpty()
                && level.noCollision(CTDEntities.WANDERING_CULTIVATOR.get().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)) && level.canSeeSky(pos)
                && FormationManager.at(level, pos.getCenter()).isEmpty();
    }
}
