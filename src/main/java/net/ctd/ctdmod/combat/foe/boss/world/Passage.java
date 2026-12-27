package net.ctd.ctdmod.combat.foe.boss.world;

import java.util.List;
import java.util.function.BiConsumer;

import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.PetalVeilPayload;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Takes a fight to the world of a head of a sect, and everyone back from there. On the server only. */
public final class Passage {
    /** How far from the middle those who fight come out, in blocks. */
    private static final double AROUND = 9;

    private Passage() {
    }

    /** Petals, or what there is in that world, begin to fall before the eyes of these. */
    public static void veil(List<ServerPlayer> players, int ticks, ResourceKey<Level> world) {
        players.stream().filter(player -> player.connection != null && player.connection.hasChannel(PetalVeilPayload.TYPE)).forEach(player -> PacketDistributor.sendToPlayer(player, new PetalVeilPayload(ticks, world)));
    }

    /**
     * All of them at once: the one it belongs to in the middle, the others around, facing them.
     *
     * @param settle tells the one it belongs to, who is another entity there, that they are in exile
     */
    public static void enter(LivingEntity lord, BossWorld world, List<ServerPlayer> others, BiConsumer<Entity, Exile> settle) {
        ServerLevel there = ((ServerLevel) lord.level()).getServer().getLevel(world.dimension());
        if (there == null || others.isEmpty()) {
            return;
        }
        Exile exile = new Exile(Origin.of(lord), Places.take(there, world.place()));
        for (int i = 0; i < others.size(); i++) {
            ServerPlayer player = others.get(i);
            Vec3 way = new Vec3(0, 0, 1).yRot((float) (Math.PI * 2 * i / others.size()));
            player.stopRiding();
            player.setData(CTDAttachments.BOSS_WORLD_VISIT, Origin.of(player));
            player.changeDimension(new DimensionTransition(there, exile.middle().add(way.scale(AROUND)), Vec3.ZERO, yaw(way.reverse()), 0, DimensionTransition.DO_NOTHING));
            player.resetFallDistance();
        }
        Entity moved = lord.changeDimension(new DimensionTransition(there, exile.middle(), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
        if (moved == null) {
            Places.free(there, exile.place());
        } else {
            settle.accept(moved, exile);
        }
    }

    private static float yaw(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    /** The one it belongs to goes back to where they were. Tells who they are now, or nothing if they could not. */
    @Nullable
    public static Entity leave(LivingEntity lord, Exile exile) {
        ServerLevel there = (ServerLevel) lord.level();
        DimensionTransition back = exile.origin().back(there.getServer());
        Places.free(there, exile.place());
        return back == null ? null : lord.changeDimension(back);
    }

    /** They are back in the game: a fight they left does not wait for them. */
    public static void welcome(ServerPlayer player) {
        if (!player.hasData(CTDAttachments.BOSS_WORLD_VISIT)) {
            return;
        }
        if (BossWorld.is(player.level())) {
            home(player);
        } else {
            player.removeData(CTDAttachments.BOSS_WORLD_VISIT);
        }
    }

    /** Where they were, or where they would live again if nobody knows. */
    static void home(ServerPlayer player) {
        Origin origin = player.getExistingData(CTDAttachments.BOSS_WORLD_VISIT).orElse(null);
        DimensionTransition back = origin == null ? null : origin.back(player.server);
        player.stopRiding();
        player.changeDimension(back != null ? back : player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING));
        player.resetFallDistance();
        player.removeData(CTDAttachments.BOSS_WORLD_VISIT);
    }
}
