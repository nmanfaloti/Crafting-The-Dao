package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.Zone;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/**
 * Tells the owner when an enemy player comes, see {@link OwnerAlert}.
 *
 * @param blocks how close to the zone they are noticed, 0 for only inside
 */
public record AlertVisitorsEffect(float blocks) implements RuneEffect {
    private static final String MESSAGE = "message.ctdmod.formation.alert.";
    public static final MapCodec<AlertVisitorsEffect> CODEC = Codec.floatRange(0, Float.MAX_VALUE).fieldOf("blocks")
            .xmap(AlertVisitorsEffect::new, AlertVisitorsEffect::blocks);

    @Override
    public MapCodec<AlertVisitorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return blocks > 0 ? RuneEffect.line("alert_visitors.near", RuneEffect.number(blocks * strength))
                : RuneEffect.line("alert_visitors");
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        double distance = blocks * strength * formation.efficiency();
        Zone zone = formation.formation().effect().zoneOf(formation);
        for (ServerPlayer player : level.players()) {
            boolean here = zone.contains(player.position())
                    || distance > 0 && zone.isNear(new AABB(player.position(), player.position()), distance);
            if (here
                    && FormationFriends.isEnemy(formation, player)
                    && Cooldowns.startOnEntry(formation, player, "noticed", 0)) {
                OwnerAlert.tell(formation, player, MESSAGE + (blocks > 0 ? "near" : "entered"));
            }
        }
    }
}
