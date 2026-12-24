package net.ctd.ctdmod.formation.concealment;

import org.jetbrains.annotations.Nullable;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Makes the sounds of a hidden zone go less far, for the friends outside and for the monsters. */
public final class MuffledSounds {
    private static final float NORMAL_DISTANCE = 16;

    private MuffledSounds() {
    }

    /** How far a sound goes for someone, 1 being the normal distance. */
    public static float reach(Level level, Vec3 sound, Vec3 listener) {
        float reach = 1;
        for (Concealment concealment : Concealments.in(level)) {
            HiddenZone zone = concealment.zone();
            if (zone.contains(sound) && !zone.contains(listener)) {
                reach = Math.min(reach, concealment.soundReach());
            }
        }
        return reach;
    }

    @Nullable
    static Packet<?> filter(ServerPlayer player, Packet<?> message) {
        if (message instanceof ClientboundSoundPacket sound) {
            Vec3 place = new Vec3(sound.getX(), sound.getY(), sound.getZ());
            float volume = volumeFor(player, place, sound.getVolume());
            return volume == sound.getVolume() ? message : volume <= 0 ? null
                    : new ClientboundSoundPacket(sound.getSound(), sound.getSource(), place.x, place.y, place.z, volume,
                            sound.getPitch(), sound.getSeed());
        }
        if (message instanceof ClientboundSoundEntityPacket sound) {
            Entity source = player.level().getEntity(sound.getId());
            float volume = source == null ? sound.getVolume()
                    : volumeFor(player, source.position(), sound.getVolume());
            return volume == sound.getVolume() ? message : volume <= 0 ? null
                    : new ClientboundSoundEntityPacket(sound.getSound(), sound.getSource(), source, volume,
                            sound.getPitch(), sound.getSeed());
        }
        return message;
    }

    /** The volume that makes a sound fade as if it was farther. */
    private static float volumeFor(ServerPlayer player, Vec3 sound, float volume) {
        float reach = reach(player.level(), sound, player.position());
        if (reach >= 1) {
            return volume;
        }
        double distance = player.getEyePosition().distanceTo(sound);
        double normalEnd = NORMAL_DISTANCE * Math.max(1, volume);
        double normal = Math.max(0, 1 - distance / normalEnd);
        double wanted = Math.max(0, 1 - distance / (normalEnd * reach));
        return normal == 0 ? 0 : (float) (volume * wanted / normal);
    }
}
