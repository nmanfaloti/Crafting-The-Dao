package net.ctd.ctdmod.client.formation;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.fusion.DaoLotusPower;
import net.ctd.ctdmod.formation.fusion.MergedZones;
import net.ctd.ctdmod.network.FusionUsePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Picks the lotus of a {@link DaoLotusPower} in bloom when the player clicks on it: it is only a drawing. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class LotusPicker {
    /** The flower, then its stem, around the place where it grows. */
    private static final List<AABB> SHAPE =
            List.of(new AABB(-2.4, 1.5, -2.4, 2.4, 3.8, 2.4), new AABB(-0.3, 0, -0.3, 0.3, 1.5, 0.3));

    /** Its centres are farther than the lotus, by the size of a zone. */
    private static final int SEARCH_CHUNKS = 3;

    private LotusPicker() {
    }

    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!event.isUseItem() || player == null || player.isSpectator()) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        HitResult hit = minecraft.hitResult;
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            end = hit.getLocation(); // What is in front of it is used first
        }
        Vec3 last = end;
        formationsAround(player).filter(formation -> isRipe(formation) && isAimed(formation, eye, last)
                && FormationFriends.isFriend(formation, player)).findFirst().ifPresent(formation -> {
                    PacketDistributor.sendToServer(new FusionUsePayload(formation.core()));
                    event.setCanceled(true);
                });
    }

    /** Those whose lotus may be within reach. */
    private static Stream<FormationRunner> formationsAround(LocalPlayer player) {
        return ChunkPos.rangeClosed(player.chunkPosition(), SEARCH_CHUNKS)
                .map(chunk -> player.level().getChunkSource().getChunkNow(chunk.x, chunk.z)).filter(Objects::nonNull)
                .flatMap(chunk -> chunk.getBlockEntities().values().stream())
                .filter(FormationCenter.class::isInstance).map(center -> ((FormationCenter) center).runner());
    }

    private static boolean isRipe(FormationRunner formation) {
        return formation.fusion().isDrawer() && formation.fusion().value().filter(fusion ->
                fusion.power() instanceof DaoLotusPower lotus
                        && lotus.stageIn(formation.fusion().data()) == DaoLotusPower.STAGES).isPresent();
    }

    private static boolean isAimed(FormationRunner formation, Vec3 eye, Vec3 end) {
        return formation.fusion().other().map(other -> MergedZones.of(formation, other).middle())
                .filter(place -> SHAPE.stream().map(box -> box.move(place))
                        .anyMatch(box -> box.contains(eye) || box.clip(eye, end).isPresent())).isPresent();
    }
}
