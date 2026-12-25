package net.ctd.ctdmod.formation.teleportation;

import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;

/**
 * A place a Teleportation formation can lead to, as the players see it in the list.
 *
 * @param frequency the one of its {@link SpatialLink}
 * @param name      given by the owner, or empty
 * @param problem   what keeps from going there, as far as it is known without loading the place
 */
public record Destination(UUID frequency, String name, GlobalPos place, Optional<Component> problem) {
    public static final StreamCodec<RegistryFriendlyByteBuf, Destination> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Destination::frequency,
            ByteBufCodecs.stringUtf8(SpatialLink.MAX_NAME_LENGTH), Destination::name,
            GlobalPos.STREAM_CODEC, Destination::place,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, Destination::problem,
            Destination::new);

    /** Where a link of a running formation leads. */
    public static Destination of(ActiveFormation formation, TeleportationEffect effect, SpatialLink link) {
        return new Destination(link.frequency(), link.name(), link.other(), findProblem(formation, effect, link));
    }

    private static Optional<Component> findProblem(ActiveFormation formation, TeleportationEffect effect,
            SpatialLink link) {
        GlobalPos here = GlobalPos.of(formation.level().dimension(), formation.shape().core());
        if (!SpatialLinks.of(formation).isUsable(link, effect.powerOf(formation).destinations())) {
            return Optional.of(SpatialLinker.message("level_too_low"));
        }
        ServerLevel level = formation.level().getServer().getLevel(link.other().dimension());
        if (link.isLost() || level == null) {
            return Optional.of(SpatialLinker.message("arrival_lost"));
        }
        if (!effect.reaches(formation, here, link.other())) {
            return Optional.of(TeleportationInsight.tooFar(formation, effect, here, link.other()));
        }
        if (SpatialRifts.isBusy(here) || SpatialRifts.isBusy(link.other())) {
            return Optional.of(SpatialLinker.message("busy"));
        }
        return level.isLoaded(link.other().pos()) ? problemOfArrival(level, link) : Optional.empty();
    }

    private static Optional<Component> problemOfArrival(ServerLevel level, SpatialLink link) {
        Optional<FormationRunner> arrival = FormationCenter.runnerAt(level, link.other().pos())
                .filter(formation -> formation.effect() instanceof TeleportationEffect);
        if (arrival.isEmpty()) {
            return Optional.of(SpatialLinker.message("arrival_lost"));
        }
        if (SpatialLinks.of(arrival.get()).find(link.frequency()).isEmpty()) {
            return Optional.of(SpatialLinker.message("arrival_relinked"));
        }
        return arrival.get().isActive() ? Optional.empty() : Optional.of(SpatialLinker.message("arrival_off"));
    }
}
