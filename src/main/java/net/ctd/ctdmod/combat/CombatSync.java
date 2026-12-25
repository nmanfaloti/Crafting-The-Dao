package net.ctd.ctdmod.combat;

import net.ctd.ctdmod.network.WeaponTemperPayload;
import net.ctd.ctdmod.combat.Fighter.Shown;
import net.ctd.ctdmod.network.CombatCuePayload;
import net.ctd.ctdmod.network.OpeningPayload;
import net.ctd.ctdmod.network.PosturePayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tells the players around what a fighter does. */
public final class CombatSync {
    /** Farther than this, in blocks, nobody makes out a gesture. */
    private static final double SEEN = 64;

    private CombatSync() {
    }

    /** Sends what has changed since the last time. */
    public static void send(Fighter fighter) {
        LivingEntity body = fighter.body();
        for (Shown shown = fighter.nextShown(); shown != null; shown = fighter.nextShown()) {
            tell(body, new CombatCuePayload(body.getId(), shown.cue()), shown.forced());
        }
        if (fighter.hasNewPosture()) {
            tell(body, new PosturePayload(body.getId(), fighter.posture().value(), fighter.brokenTicks()), true);
        }
    }

    /** Someone has just earned this, and is told so. */
    static void open(Fighter fighter, Opening opening) {
        // what they do of it takes the time of both ways to come back
        fighter.openings().grant(opening, 2 * fighter.late());
        if (fighter.body() instanceof ServerPlayer player && player.connection != null && player.connection.hasChannel(OpeningPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new OpeningPayload(opening));
        }
    }

    /** Tells someone who has just come near what the others already know of a fighter. */
    static void meet(ServerPlayer watcher, Fighter fighter) {
        LivingEntity body = fighter.body();
        if (watcher.connection == null || !watcher.connection.hasChannel(PosturePayload.TYPE)) {
            return;
        }
        PacketDistributor.sendToPlayer(watcher, new PosturePayload(body.getId(), fighter.posture().value(), fighter.brokenTicks()));
        WeaponTemperPayload temper = WeaponTemper.payload(body);
        if (temper != null) {
            PacketDistributor.sendToPlayer(watcher, temper);
        }
    }

    private static void tell(LivingEntity body, CustomPacketPayload payload, boolean themselves) {
        for (ServerPlayer player : ((ServerLevel) body.level()).players()) {
            if ((themselves || player != body) && player.closerThan(body, SEEN) && player.connection != null && player.connection.hasChannel(payload.type())) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }
}
