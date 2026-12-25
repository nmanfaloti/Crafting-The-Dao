package net.ctd.ctdmod.client.combat;

import java.util.Map;
import java.util.HashMap;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Executions;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** What the player reads over their enemies: how firmly they stand, which one is locked, and which one can be executed. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class TargetHud {
    private static final double SEEN = 24;
    /** Over the head, higher than a name, in blocks. */
    private static final double ABOVE = 0.85;
    private static final double CHEST = 0.65;
    private static final int HALF = 24;
    private static final int HEIGHT = 2;
    private static final int LOCKED = 0xFFE8C860;
    private static final int OPEN = 0xFFFF3020;
    private static final int EDGE = 0xC0100C08;
    private static final int LOCK_SIZE = 2;
    private static final int OPEN_SIZE = 4;
    private static final float PULSE = 0.5f;

    /** From the world, around the camera, to the screen: as the last frame was drawn. */
    private static final Matrix4f SCREEN = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    private static final Map<Integer, Boolean> SEEN_NOW = new HashMap<>();
    private static int seenAt;

    private TargetHud() {
    }

    @SubscribeEvent
    static void onLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            SCREEN.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
            camera = event.getCamera().getPosition();
        }
    }

    public static void render(GuiGraphics graphics, int width, int height, LocalPlayer player) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        LivingEntity locked = LockOn.target();
        Fighter open = Executions.victim(Fighter.of(player));
        for (Entity entity : player.clientLevel.entitiesForRendering()) {
            if (entity == player || !(entity instanceof LivingEntity body) || !body.isAlive() || body.distanceTo(player) > SEEN) {
                continue;
            }
            Fighter fighter = Fighter.of(body);
            boolean worn = fighter != null && (body == locked || fighter.posture().value() < Posture.MAX);
            if (!worn && body != locked || !isSeen(player, body)) {
                continue;
            }
            Vec3 feet = body.getPosition(partialTick);
            if (worn) {
                Vector4f at = onScreen(feet.add(0, body.getBbHeight() + ABOVE, 0), width, height);
                if (at != null) {
                    float posture = fighter.posture().value();
                    PostureBar.draw(graphics, Math.round(at.x), Math.round(at.y), HALF, HEIGHT, posture / Posture.MAX, posture <= 0);
                }
            }
            boolean executable = open != null && open.body() == body;
            Vector4f chest = executable || body == locked ? onScreen(feet.add(0, body.getBbHeight() * CHEST, 0), width, height) : null;
            if (chest != null) {
                int grown = executable ? Math.round(Mth.sin((player.tickCount + partialTick) * PULSE)) : 0;
                diamond(graphics, Math.round(chest.x), Math.round(chest.y), (executable ? OPEN_SIZE : LOCK_SIZE) + grown, executable ? OPEN : LOCKED);
            }
        }
    }

    /** Walls are only looked for once a tick, not at each frame. */
    private static boolean isSeen(LocalPlayer player, LivingEntity body) {
        if (seenAt != player.tickCount) {
            seenAt = player.tickCount;
            SEEN_NOW.clear();
        }
        return SEEN_NOW.computeIfAbsent(body.getId(), id -> player.hasLineOfSight(body));
    }

    /** Where a place of the world is on the screen, or nothing if it is behind. */
    @Nullable
    private static Vector4f onScreen(Vec3 place, int width, int height) {
        Vec3 from = place.subtract(camera);
        Vector4f at = SCREEN.transform(new Vector4f((float) from.x, (float) from.y, (float) from.z, 1));
        return at.w <= 0 ? null : at.set((at.x / at.w + 1) / 2 * width, (1 - at.y / at.w) / 2 * height, 0, 1);
    }

    private static void diamond(GuiGraphics graphics, int x, int y, int size, int color) {
        for (int row = -size - 1; row <= size + 1; row++) {
            int half = size + 1 - Math.abs(row);
            graphics.fill(x - half, y + row, x + half + 1, y + row + 1, EDGE);
        }
        for (int row = -size; row <= size; row++) {
            int half = size - Math.abs(row);
            graphics.fill(x - half, y + row, x + half + 1, y + row + 1, color);
        }
    }
}
