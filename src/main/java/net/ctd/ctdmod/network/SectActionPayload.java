package net.ctd.ctdmod.network;

import java.util.Optional;
import java.util.Set;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.sect.SectRegistry;
import net.ctd.ctdmod.formation.sect.SectViewers;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Client to server: a button of the list of the formations of the player. */
public record SectActionPayload(GlobalPos core, FormationAction action) implements CustomPacketPayload {
    public static final Type<SectActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "sect_action"));

    public static final StreamCodec<ByteBuf, SectActionPayload> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, SectActionPayload::core,
            FormationAction.STREAM_CODEC, SectActionPayload::action,
            SectActionPayload::new);

    /** What can be asked from afar. */
    private static final Set<FormationAction> ALLOWED = Set.of(FormationAction.TOGGLE, FormationAction.ALERTS,
            FormationAction.ORDER);

    void handle(Player sender) {
        if (sender instanceof ServerPlayer player && ALLOWED.contains(action)) {
            Optional<FormationRunner> formation = SectRegistry.find(player, core);
            Optional<Component> told = formation.flatMap(runner -> action.run(runner, player));
            SectViewers.sendList(player, told.or(() -> formation
                    .filter(runner -> action == FormationAction.TOGGLE && !runner.isActive())
                    .flatMap(FormationRunner::problem)));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
