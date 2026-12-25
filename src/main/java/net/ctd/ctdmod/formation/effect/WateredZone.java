package net.ctd.ctdmod.formation.effect;

import net.ctd.ctdmod.formation.FormationShape;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.FarmlandWaterManager;
import net.neoforged.neoforge.common.ticket.SimpleTicket;

/** Tells the game that the farmland of a zone is watered. */
final class WateredZone extends SimpleTicket<Vec3> {
    private final FormationShape zone;

    private WateredZone(FormationShape zone) {
        this.zone = zone;
    }

    static WateredZone add(ServerLevel level, FormationShape zone) {
        ChunkPos center = new ChunkPos(zone.core());
        int reach = zone.blockReach();
        ChunkPos[] others = ChunkPos.rangeClosed(new ChunkPos(zone.core().offset(-reach, 0, -reach)),
                new ChunkPos(zone.core().offset(reach, 0, reach))).filter(chunk -> !chunk.equals(center))
                .toArray(ChunkPos[]::new);
        return FarmlandWaterManager.addCustomTicket(level, new WateredZone(zone), center, others);
    }

    @Override
    public boolean matches(Vec3 position) {
        return zone.contains(position);
    }
}
