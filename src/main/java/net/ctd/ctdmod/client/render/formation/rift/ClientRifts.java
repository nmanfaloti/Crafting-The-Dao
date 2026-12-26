package net.ctd.ctdmod.client.render.formation.rift;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.ctd.ctdmod.network.RiftBlocksPayload;
import net.ctd.ctdmod.network.RiftEntityPayload;
import net.ctd.ctdmod.network.RiftPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/** The rifts around the player, by centre of their formation. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class ClientRifts {
    /** How far from the edge the shards float, in blocks. */
    private static final double SHARD_SPREAD = 0.25;
    private static final int TICKS_PER_SHARD = 3;
    private static final int SHARDS_PER_PASSAGE = 30;

    private static final Map<BlockPos, ClientRift> RIFTS = new HashMap<>();

    private ClientRifts() {
    }

    static Collection<ClientRift> all() {
        return Collections.unmodifiableCollection(RIFTS.values());
    }

    /** Applies a message of the server. */
    public static void handle(RiftPayload message) {
        BlockPos center = message.center();
        if (message.event() == RiftPayload.Event.OPEN) {
            // Where the other rift stands comes with its view
            ClientRift replaced = RIFTS.put(center, new ClientRift(RiftLook.of(message.style()),
                    new RiftPlane(center, message.facing()), new RiftPlane(center, message.otherFacing()),
                    message.age()));
            if (replaced != null) {
                replaced.close();
            }
            return;
        }
        ClientRift rift = RIFTS.get(center);
        if (rift == null) {
            return;
        }
        switch (message.event()) {
            case VIEW -> message.view().ifPresent(rift::setView);
            case CROSSED -> {
                rift.flash();
                for (int i = 0; i < SHARDS_PER_PASSAGE; i++) {
                    addShard(rift);
                }
            }
            case CLOSE -> rift.startClosing();
            default -> { }
        }
    }

    /** Applies changes of the blocks on the other side. */
    public static void handle(RiftBlocksPayload message) {
        ClientRift rift = RIFTS.get(message.center());
        if (rift != null) {
            rift.change(message.changes());
        }
    }

    /** Applies messages about who is on the other side. */
    public static void handle(RiftEntityPayload message) {
        ClientRift rift = RIFTS.get(message.center());
        if (rift != null && rift.world() != null) {
            message.messages().forEach(one -> RiftEntities.apply(rift.world(), one));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().isPaused()) {
            return;
        }
        RIFTS.values().removeIf(rift -> {
            if (rift.isGone()) {
                rift.close();
                return true;
            }
            return false;
        });
        RIFTS.values().forEach(rift -> rift.tick(level));
        if (level.getGameTime() % TICKS_PER_SHARD == 0) {
            RIFTS.values().forEach(ClientRifts::addShard);
        }
        if (RIFTS.isEmpty()) {
            RiftRenderer.freeMemory();
        }
    }

    /** Adds a shard floating along the edge of a rift. */
    private static void addShard(ClientRift rift) {
        RiftLook look = rift.look();
        Level level = Minecraft.getInstance().level;
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * 2 * Math.PI;
        double spread = 1 + random.nextDouble() * SHARD_SPREAD;
        Vec3 place = rift.plane().at(random.nextGaussian() * SHARD_SPREAD,
                Math.cos(angle) * spread * look.halfWidth() * rift.opening(),
                look.middle() + Math.sin(angle) * spread * look.halfHeight());
        level.addParticle(look.shard(), place.x, place.y, place.z, 0, 0.02, 0);
    }

    /** The rifts of a world go away with it, also when the player changes dimension. */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide() && !(event.getLevel() instanceof RiftWorld)) {
            RIFTS.values().forEach(ClientRift::close);
            RIFTS.clear();
            RiftRenderer.freeMemory();
        }
    }
}
