package net.ctd.ctdmod.client.skill;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.SoulDeparturePayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The eyes of a player whose soul left their body. The soul is only here: it is not in the world, nobody else knows where it is, and walls
 * stop it. The body stays where it was: the game tells the server nothing of a player one does not look through.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SoulFlight {
    /** Blocks each tick, and how fast it gets there. */
    private static final double SPEED = 0.42;
    private static final double SPRINT = 0.8;
    private static final double START = 0.25;
    private static final int SECOND = 20;
    /** Nearer than this to the eyes of the body, in blocks, the soul would see the inside of the head. */
    private static final double INSIDE = 0.9;

    /** @param body whose soul it is @param yaw where it looked when it was left */
    private record Flight(LocalPlayer body, Allay soul, float range, float yaw, float pitch, CameraType view) {
    }

    @Nullable
    private static Flight flight;
    private static int left;
    /** What the keys ask for: to the left, up, ahead. */
    private static Vec3 wanted = Vec3.ZERO;

    private SoulFlight() {
    }

    public static boolean isAway() {
        return flight != null;
    }

    public static void told(SoulDeparturePayload told) {
        comeBack();
        LocalPlayer player = Minecraft.getInstance().player;
        if (told.ticks() > 0 && player != null) {
            leave(player, told);
        }
    }

    private static void leave(LocalPlayer player, SoulDeparturePayload told) {
        Minecraft minecraft = Minecraft.getInstance();
        Allay soul = new Allay(EntityType.ALLAY, player.level());
        soul.setNoGravity(true);
        soul.setPos(player.getX(), player.getEyeY() - soul.getEyeHeight(), player.getZ());
        soul.setOldPosAndRot();
        flight = new Flight(player, soul, told.range(), player.getYRot(), player.getXRot(), minecraft.options.getCameraType());
        left = told.ticks();
        wanted = Vec3.ZERO;
        player.setData(CTDAttachments.SOUL_AWAY, told.ticks());
        minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        minecraft.setCameraEntity(soul);
        WorldEffects.sound(player.position(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.7f, 0.6f);
    }

    private static void comeBack() {
        Flight over = flight;
        if (over == null) {
            return;
        }
        flight = null;
        Minecraft minecraft = Minecraft.getInstance();
        over.body.removeData(CTDAttachments.SOUL_AWAY);
        minecraft.options.setCameraType(over.view);
        if (minecraft.player == over.body) {
            over.body.setYRot(over.yaw);
            over.body.setXRot(over.pitch);
            over.body.yRotO = over.yaw;
            over.body.xRotO = over.pitch;
            over.body.setYHeadRot(over.yaw);
            WorldEffects.sound(over.body.position(), SoundEvents.ALLAY_ITEM_TAKEN, 0.7f, 0.6f);
            over.body.displayClientMessage(Component.translatable("message.ctdmod.soul_back"), true);
        }
        if (minecraft.player != null) {
            minecraft.setCameraEntity(minecraft.player);
        }
    }

    /** The keys that walk lead the soul, not the body. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onMove(MovementInputUpdateEvent event) {
        if (flight == null) {
            return;
        }
        Input input = event.getInput();
        wanted = new Vec3(way(input.left, input.right), way(input.jumping, input.shiftKeyDown), way(input.up, input.down));
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    private static int way(boolean one, boolean other) {
        return (one ? 1 : 0) - (other ? 1 : 0);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (flight == null || minecraft.isPaused()) {
            return;
        }
        // dead, or somewhere else: the server had no time to say so
        if (minecraft.player != flight.body || !flight.body.isAlive() || flight.body.level() != flight.soul.level() || --left < -SECOND) {
            comeBack();
            return;
        }
        fly(flight, minecraft.options.keySprint.isDown() ? SPRINT : SPEED);
        if (left >= 0 && left % SECOND == 0) {
            minecraft.player.displayClientMessage(Component.translatable("message.ctdmod.soul_away", left / SECOND), true);
        }
    }

    private static void fly(Flight now, double speed) {
        Allay soul = now.soul;
        soul.setOldPosAndRot();
        Vec3 ahead = Vec3.directionFromRotation(now.body.getXRot(), now.body.getYRot());
        Vec3 aside = Vec3.directionFromRotation(0, now.body.getYRot() - 90);
        Vec3 way = ahead.scale(wanted.z).add(aside.scale(wanted.x)).add(0, wanted.y, 0);
        Vec3 aim = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(speed);
        Vec3 pace = soul.getDeltaMovement().lerp(aim, START);
        Vec3 from = now.body.getEyePosition();
        Vec3 there = soul.position().add(pace).subtract(from);
        if (there.length() > now.range) {
            pace = from.add(there.normalize().scale(now.range)).subtract(soul.position());
        }
        soul.setDeltaMovement(pace);
        soul.move(MoverType.SELF, pace);
    }

    /** At each frame: the soul itself only moves at each tick. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onLook(ViewportEvent.ComputeCameraAngles event) {
        if (flight != null) {
            event.setYaw(flight.body.getYRot());
            event.setPitch(flight.body.getXRot());
        }
    }

    /** It has no hands. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (flight != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    static void onHand(RenderHandEvent event) {
        if (flight != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onBody(RenderPlayerEvent.Pre event) {
        if (flight != null && event.getEntity() == flight.body
                && Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().closerThan(flight.body.getEyePosition(), INSIDE)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onQuit(ClientPlayerNetworkEvent.LoggingOut event) {
        comeBack();
    }
}
