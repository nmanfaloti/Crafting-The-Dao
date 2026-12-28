package net.ctd.ctdmod.herb;

import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.HerbEffectPayload;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Shows those around what happens to herbs, and what herbs do. */
public final class HerbEffects {
    private static final double SEEN = 40;

    private HerbEffects() {
    }

    /** Over a block. @param from where it comes from, for what comes from somewhere */
    public static void show(Level level, Kind kind, BlockPos pos, Vec3 from, int rgb) {
        tell(level, new HerbEffectPayload(kind, HerbEffectPayload.NOBODY, Vec3.atBottomCenterOf(pos), from, rgb));
    }

    public static void show(Level level, Kind kind, BlockPos pos, int rgb) {
        show(level, kind, pos, Vec3.atBottomCenterOf(pos), rgb);
    }

    /** On a body. */
    public static void show(Kind kind, LivingEntity body, int rgb) {
        tell(body.level(), new HerbEffectPayload(kind, body.getId(), body.position(), body.position(), rgb));
    }

    private static void tell(Level level, HerbEffectPayload told) {
        if (level instanceof ServerLevel server) {
            CTDNetworking.sendNear(server, told.at(), SEEN, told);
        }
    }

    /** An herb grew by a century: only a new stage shows. */
    static void grown(Level level, BlockPos pos, int before, int now, int rgb) {
        HerbStage stage = HerbStage.of(now);
        if (stage != HerbStage.of(before)) {
            show(level, stage == HerbStage.ANCESTRAL ? Kind.ANCESTRAL : Kind.GROWN, pos, rgb);
        }
    }
}
