package net.ctd.ctdmod.client.cultivation.flight;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Everyone seen on a flying artifact: how far they are in the pose of a rider, and how fast they go. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class Riders {
    /** Ticks to take the pose of a rider, or to leave it. */
    private static final float SETTLE = 5;
    /** The speed that is shown follows the true one, this much of the way at each tick. */
    private static final float FOLLOW = 0.25f;
    private static final float SECOND = 20;

    /** Someone who rides, or has just done. */
    private static final class Rider {
        private final Player player;
        private float settled;
        private float settledBefore;
        private float speed;
        private float speedBefore;

        private Rider(Player player) {
            this.player = player;
        }

        private void tick() {
            boolean isOn = ArtifactFlight.isRiding(player);
            settledBefore = settled;
            settled = Mth.clamp(settled + (isOn && !CombatAnimator.casts(player) ? 1 : -1) / SETTLE, 0, 1);
            speedBefore = speed;
            speed += ((float) player.position().distanceTo(new Vec3(player.xo, player.yo, player.zo)) * SECOND - speed) * FOLLOW;
            if (isOn) {
                // the body stays along what carries them, the head is free
                player.yBodyRot = player.getVehicle().getYRot();
            }
        }
    }

    private static final Map<Integer, Rider> ALL = new HashMap<>();

    private Riders() {
    }

    /** 0 to 1. */
    public static float settled(Player player, float partialTick) {
        Rider rider = of(player);
        return rider == null ? 0 : (float) Mth.smoothstep(Mth.lerp(partialTick, rider.settledBefore, rider.settled));
    }

    /** In blocks per second. */
    public static float speed(Player player, float partialTick) {
        Rider rider = of(player);
        return rider == null ? 0 : Mth.lerp(partialTick, rider.speedBefore, rider.speed);
    }

    @Nullable
    private static Rider of(Player player) {
        Rider rider = ALL.isEmpty() ? null : ALL.get(player.getId());
        return rider == null || rider.player != player ? null : rider;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            ALL.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        for (Player player : minecraft.level.players()) {
            if (ArtifactFlight.isRiding(player) && of(player) == null) {
                ALL.put(player.getId(), new Rider(player));
            }
        }
        ALL.values().forEach(Rider::tick);
        ALL.values().removeIf(rider -> rider.player.isRemoved() || rider.player.level() != minecraft.level || rider.settled == 0 && !ArtifactFlight.isRiding(rider.player));
    }
}
