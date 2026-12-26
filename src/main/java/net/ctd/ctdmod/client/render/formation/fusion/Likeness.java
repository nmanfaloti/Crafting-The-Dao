package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.fusion.EntityLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;

import java.util.Optional;

/** A body that is not in the world, only drawn: it looks like someone, see {@link EntityLook}. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class Likeness {
    /** After this many ticks a dead body lies on the ground. */
    private static final int LYING_TICKS = 20;
    private static boolean drawing;

    private final LivingEntity body;
    private float walked;

    private Likeness(LivingEntity body) {
        this.body = body;
    }

    /** Empty if the game cannot make such a body. */
    static Optional<Likeness> of(ClientLevel level, CompoundTag look) {
        Entity body = EntityLook.playerOf(look).<Entity>map(profile -> new RemotePlayer(level, profile))
                .orElseGet(() -> EntityType.loadEntityRecursive(look, level, loaded -> loaded));
        return body instanceof LivingEntity living ? Optional.of(new Likeness(living)) : Optional.empty();
    }

    /** Whether a body that is not in the world is drawn now. */
    static boolean isDrawing() {
        return drawing;
    }

    /** How it stands, all in degrees. */
    void turn(Vec3 place, float bodyYaw, float headYaw, float pitch, int ticks) {
        body.setPos(place);
        body.setOldPosAndRot();
        body.yBodyRot = bodyYaw;
        body.yBodyRotO = bodyYaw;
        body.yHeadRot = headYaw;
        body.yHeadRotO = headYaw;
        body.setYRot(headYaw);
        body.yRotO = headYaw;
        body.setXRot(pitch);
        body.xRotO = pitch;
        body.tickCount = ticks;
    }

    /**
     * How its legs are.
     *
     * @param distance walked since the start
     * @param speed    from 0 to 1
     */
    void walk(float distance, float speed, float partialTick) {
        float reached = distance + speed * (1 - partialTick); // The game takes away what is still to come
        float step = reached - walked;
        walked = reached;
        body.walkAnimation.setSpeed(step);
        body.walkAnimation.update(step, 1);
        body.walkAnimation.setSpeed(speed);
    }

    void hit(float progress) {
        body.attackAnim = progress;
        body.oAttackAnim = progress;
    }

    void draw(PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick) {
        body.deathTime = 0;
        render(poseStack, buffers, light, partialTick);
    }

    /** The same while it lies down or stands up: from 0 when it lies to 1 when it stands. */
    void drawRising(PoseStack poseStack, MultiBufferSource buffers, int light, float risen) {
        float dead = (1 - risen) * LYING_TICKS;
        body.deathTime = Mth.floor(dead) + 1;
        render(poseStack, buffers, light, Mth.frac(dead));
    }

    private void render(PoseStack poseStack, MultiBufferSource buffers, int light, float partialTick) {
        drawing = true;
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body).render(body, body.getYRot(),
                partialTick, poseStack, buffers, light);
        drawing = false;
    }

    /** It is nobody. */
    @SubscribeEvent
    static void onName(RenderNameTagEvent event) {
        if (drawing) {
            event.setCanRender(TriState.FALSE);
        }
    }
}
