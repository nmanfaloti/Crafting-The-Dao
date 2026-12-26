package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.PoseStack;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.fusion.BlackStarPower;
import net.ctd.ctdmod.formation.fusion.BloodArmyPower;
import net.ctd.ctdmod.formation.fusion.ColossusPower;
import net.ctd.ctdmod.formation.fusion.DaoLotusPower;
import net.ctd.ctdmod.formation.fusion.FormationFusion;
import net.ctd.ctdmod.formation.fusion.FourSeasonsPower;
import net.ctd.ctdmod.formation.fusion.FusionPower;
import net.ctd.ctdmod.formation.fusion.GuardianPhoenixPower;
import net.ctd.ctdmod.formation.fusion.JudgementSwordPower;
import net.ctd.ctdmod.formation.fusion.SwordStormPower;
import net.ctd.ctdmod.formation.fusion.ThousandFacesPower;
import net.ctd.ctdmod.network.FusionScenePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Draws the powers of merged formations that act now. The server only tells when they do something. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class FusionScenes {
    private static final Map<Class<? extends FusionPower>, FusionPainter<?>> PAINTERS = Map.of(
            JudgementSwordPower.class, new JudgementSwordPainter(),
            BlackStarPower.class, new BlackStarPainter(),
            SwordStormPower.class, new SwordStormPainter(),
            GuardianPhoenixPower.class, new GuardianPhoenixPainter(),
            ColossusPower.class, new ColossusPainter(),
            ThousandFacesPower.class, new ThousandFacesPainter(),
            BloodArmyPower.class, new BloodArmyPainter(),
            DaoLotusPower.class, new DaoLotusPainter(),
            FourSeasonsPower.class, new FourSeasonsPainter());
    private static final double VIEW_DISTANCE = 128;
    /** By the centre of the formation that tells about them. */
    private static final Map<BlockPos, FusionScene<?>> SCENES = new HashMap<>();

    private FusionScenes() {
    }

    public static void handle(FusionScenePayload payload, Level level) {
        FusionScene<?> scene = SCENES.get(payload.core());
        if (payload.act() == FusionScenePayload.END) {
            if (scene != null) {
                scene.stop(level.getGameTime());
            }
            return;
        }
        FormationFusion fusion = level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_FUSION)
                .get(payload.fusion());
        if (fusion == null || !PAINTERS.containsKey(fusion.power().getClass())) {
            return;
        }
        if (scene == null || !scene.isOf(level, fusion.power())) {
            scene = FusionPair.at(level, payload.core()).map(pair -> sceneOf(level, pair, fusion.power()))
                    .orElse(null);
            if (scene == null) {
                return; // Too far to know them
            }
            SCENES.put(payload.core(), scene);
        }
        scene.begin(payload.act(), payload.place(), payload.subject(), level.getGameTime());
    }

    private static <P extends FusionPower> FusionScene<P> sceneOf(Level level, FusionPair pair, P power) {
        return new FusionScene<>(level, pair, power, painterOf(power));
    }

    @SuppressWarnings("unchecked") // Each is listed with its own kind of power
    private static <P extends FusionPower> FusionPainter<P> painterOf(P power) {
        return (FusionPainter<P>) PAINTERS.get(power.getClass());
    }

    /** The merged formations whose power of a kind acts over an entity now. */
    static Optional<FusionPair> over(Entity entity, Class<? extends FusionPower> kind) {
        if (SCENES.isEmpty()) {
            return Optional.empty();
        }
        long time = entity.level().getGameTime();
        return SCENES.values().stream().filter(scene -> scene.covers(kind, entity.position(), time)).findFirst()
                .map(FusionScene::pair);
    }

    /** Colour of the seal of a fusion now, see {@link FusionPainter#sealColor}. */
    public static <P extends FusionPower> int sealColor(FusionPair pair, P power, int usual) {
        FusionPainter<P> painter = painterOf(power);
        return painter == null ? usual : painter.sealColor(power, pair, usual);
    }

    /**
     * Draws what is always there while two formations are merged.
     *
     * @param middle of the seal, from where the pose is
     * @param age    ticks since they merged
     * @param shown  from 0 to 1
     */
    public static <P extends FusionPower> void drawSteady(FusionPair pair, P power, PoseStack poseStack,
            MultiBufferSource buffers, Vec3 middle, float age, float shown) {
        FusionPainter<P> painter = painterOf(power);
        if (painter == null) {
            return;
        }
        Vec3 place = pair.zones().middle();
        poseStack.pushPose();
        poseStack.translate(middle.x, middle.y, middle.z);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        painter.drawSteady(power, new SceneCanvas(poseStack, buffers, camera.subtract(place).toVector3f(), age,
                pair.first().core().asLong(), pair, FusionAct.steady(place), null), shown);
        poseStack.popPose();
    }

    /** Before the holes, which bend what is drawn here. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || SCENES.isEmpty()) {
            return;
        }
        Level level = event.getCamera().getEntity().level();
        SCENES.values().removeIf(scene -> scene.isOver(level));
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (FusionScene<?> scene : SCENES.values()) {
            scene.draw(event.getPoseStack(), buffers, camera, event.getFrustum(), VIEW_DISTANCE,
                    event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
        buffers.endLastBatch();
    }
}
