package net.ctd.ctdmod.skill.art;

import net.ctd.ctdmod.Config;
import net.ctd.ctdmod.combat.foe.boss.world.BossWorld;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.skill.art.score.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** What the great arts do to the ground, and all that they spare. The blocks they break leave nothing. */
public final class Scars {
    /** That of obsidian: what is as hard stays. */
    private static final float HARDEST = 1200;
    /** How far over the ground it also clears, in blocks. */
    private static final int OVER = 3;
    /** Share of the zone that breaks: its edge only shakes. */
    private static final double INNER = 0.8;

    private Scars() {
    }

    /** @param depth in its middle, in blocks */
    public static void carve(LivingEntity author, Zone zone, float depth) {
        if (!Config.ARTS_BREAK_BLOCKS.get() || BossWorld.is(author.level()) || !(author.level() instanceof ServerLevel level) || !(author instanceof Player) && !EventHooks.canEntityGrief(level, author)) {
            return;
        }
        AABB all = zone.bounds();
        for (int x = Mth.floor(all.minX); x <= Mth.floor(all.maxX); x++) {
            for (int z = Mth.floor(all.minZ); z <= Mth.floor(all.maxZ); z++) {
                double deep = depth * nearness(zone, x + 0.5, z + 0.5);
                double foot = foot(zone);
                for (int y = Mth.floor(foot) + OVER; deep > 0 && y >= Mth.floor(foot - deep); y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.isLoaded(pos) && breaks(level, author, pos)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    private static double foot(Zone zone) {
        return zone.bounds().minY + Zone.UNDER;
    }

    /** 1 in the middle of the zone, 0 at its edge and beyond: a hole has the shape of a bowl. */
    private static double nearness(Zone zone, double x, double z) {
        return switch (zone) {
            case Zone.Disc disc -> bowl(Mth.length(x - disc.centre().x, z - disc.centre().z) / (disc.radius() * INNER));
            case Zone.Strip strip -> {
                Vec3 off = new Vec3(x, 0, z).subtract(strip.from());
                double along = off.x * strip.way().x + off.z * strip.way().z;
                yield along < 0 || along > strip.length() ? 0 : bowl(Math.abs(off.x * strip.way().z - off.z * strip.way().x) / (strip.half() * INNER));
            }
            default -> 0;
        };
    }

    private static double bowl(double away) {
        return away >= 1 ? 0 : Math.sqrt(1 - away * away);
    }

    /** Neither what holds something, nor what is too hard, nor water, nor what belongs to someone else. */
    private static boolean breaks(ServerLevel level, LivingEntity author, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.hasBlockEntity() && state.getFluidState().isEmpty() && state.getDestroySpeed(level, pos) >= 0
                && state.getBlock().getExplosionResistance() < HARDEST && !FormationGuard.isProtected(level, pos)
                && FormationManager.at(level, pos.getCenter()).isEmpty() && (!(author instanceof Player player) || level.mayInteract(player, pos) && player.mayBuild());
    }
}
