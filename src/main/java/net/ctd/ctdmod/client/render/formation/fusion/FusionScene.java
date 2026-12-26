package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.formation.fusion.FusionPower;
import net.ctd.ctdmod.network.FusionScenePayload;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** What the power of two merged formations does now. */
final class FusionScene<P extends FusionPower> {
    private final Level level;
    private final FusionPair pair;
    private final P power;
    private final FusionPainter<P> painter;
    private final List<FusionAct> acts = new ArrayList<>();

    FusionScene(Level level, FusionPair pair, P power, FusionPainter<P> painter) {
        this.level = level;
        this.pair = pair;
        this.power = power;
        this.painter = painter;
    }

    /** Whether a power of this kind acts over a place. */
    boolean covers(Class<? extends FusionPower> kind, Vec3 place, long time) {
        return kind.isInstance(power) && pair.zones().contains(place)
                && latest(FusionScenePayload.START, time).isPresent();
    }

    FusionPair pair() {
        return pair;
    }

    boolean isOf(Level other, FusionPower otherPower) {
        return level == other && power.equals(otherPower);
    }

    void begin(int kind, Vec3 place, int subject, long time) {
        long end = time + painter.ticks(power, kind);
        if (kind == FusionScenePayload.START) {
            Optional<FusionAct> running = latest(kind, time);
            acts.removeIf(act -> act.kind() == kind);
            if (painter.isRenewed() && running.isPresent()) {
                acts.add(running.get().until(end));
                return;
            }
        }
        acts.add(new FusionAct(kind, place, subject, painter.bounds(power, place, pair), time, end));
    }

    /** It stops before its end. */
    void stop(long time) {
        acts.replaceAll(act -> act.until(Math.min(act.end(), time + painter.fadeTicks())));
    }

    /** Also forgets the acts that are over. */
    boolean isOver(Level now) {
        long time = now.getGameTime();
        acts.removeIf(act -> time >= act.end() || time < act.start());
        return now != level || acts.isEmpty();
    }

    /** The last act of a kind that is not over. */
    Optional<FusionAct> latest(int kind, long time) {
        return acts.stream().filter(act -> act.kind() == kind && time < act.end()).reduce((before, act) -> act);
    }

    void draw(PoseStack poseStack, MultiBufferSource buffers, Vec3 camera, Frustum frustum, double viewDistance,
            float partialTick) {
        for (FusionAct act : acts) {
            if (act.place().closerThan(camera, viewDistance) && frustum.isVisible(act.bounds())) {
                Vec3 eye = camera.subtract(act.place());
                poseStack.pushPose();
                poseStack.translate(-eye.x, -eye.y, -eye.z);
                painter.draw(power, new SceneCanvas(poseStack, buffers, eye.toVector3f(),
                        level.getGameTime() - act.start() + partialTick,
                        act.start() + pair.first().core().asLong(), pair, act, this));
                poseStack.popPose();
            }
        }
    }
}
