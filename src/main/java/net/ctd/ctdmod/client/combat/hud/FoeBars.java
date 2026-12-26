package net.ctd.ctdmod.client.combat.hud;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.combat.LockOn;
import net.ctd.ctdmod.client.hud.LifeBar;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.widget.UiBlade;
import net.ctd.ctdmod.combat.Executions;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Posture;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.foe.TrainingDummy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;

/** What the player reads over their enemies: their life, how firmly they stand, which one is locked, and which one can be executed. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class FoeBars {
    private static final double SEEN = 24;
    /** Over the head, higher than a name, in blocks. */
    private static final double ABOVE = 0.85;
    private static final double CHEST = 0.65;
    private static final int HALF = 24;
    private static final int HEIGHT = 2;
    private static final int LOCKED_HALF = 40;
    private static final int LIFE_HEIGHT = 3;
    private static final int LOCKED_LIFE_HEIGHT = 4;
    /** Between life, posture and name. */
    private static final int GAP = 3;
    private static final int NAME_HEIGHT = 11;
    private static final int VEIL_X = 16;
    private static final int VEIL_Y = 7;
    private static final int NAME = 0xFFFFC4A8;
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
    private static final Map<LivingEntity, UiBlade> LIVES = new WeakHashMap<>();

    private FoeBars() {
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
            boolean living = showsLife(body, locked);
            if (!worn && !living && body != locked || !isSeen(player, body)) {
                continue;
            }
            Vec3 feet = body.getPosition(partialTick);
            Vector4f at = worn || living ? onScreen(feet.add(0, body.getBbHeight() + ABOVE, 0), width, height) : null;
            if (at != null) {
                over(graphics, body, worn ? fighter : null, living, body == locked, at);
            }
            boolean executable = open != null && open.body() == body;
            Vector4f chest = executable || body == locked ? onScreen(feet.add(0, body.getBbHeight() * CHEST, 0), width, height) : null;
            if (chest != null) {
                int grown = executable ? Math.round(Mth.sin((player.tickCount + partialTick) * PULSE)) : 0;
                diamond(graphics, Math.round(chest.x), Math.round(chest.y), (executable ? OPEN_SIZE : LOCK_SIZE) + grown, executable ? OPEN : LOCKED);
            }
        }
    }

    /** Those the player fights. A boss has its own bar at the top of the screen, and the dummy never dies. */
    private static boolean showsLife(LivingEntity body, @Nullable LivingEntity locked) {
        return ClientConfig.COMBAT_HUD.get() && (body == locked || FightWatch.isFoe(body)) && !(body instanceof TrainingDummy) && !body.getType().is(Tags.EntityTypes.BOSSES)
                && (body instanceof CombatFoe || body instanceof Enemy || body instanceof Player || body instanceof NeutralMob);
    }

    private static void over(GuiGraphics graphics, LivingEntity body, @Nullable Fighter worn, boolean living, boolean locked, Vector4f at) {
        int half = locked ? LOCKED_HALF : HALF;
        int y = Math.round(at.y);
        if (living) {
            int high = locked ? LOCKED_LIFE_HEIGHT : LIFE_HEIGHT;
            // The game already writes the name of a player
            boolean named = locked && !(body instanceof Player);
            int top = y - GAP - high;
            if (locked) {
                int up = named ? NAME_HEIGHT : 0;
                UiSkin.voile(graphics, Math.round(at.x) - half - VEIL_X, top - up - VEIL_Y, 2 * (half + VEIL_X), high + GAP + HEIGHT + up + 2 * VEIL_Y, 1);
            }
            LIVES.computeIfAbsent(body, now -> new UiBlade()).draw(graphics, new UiBlade.Place(at.x - half, at.y - GAP - high, 2 * half, high, false), body.getHealth() / body.getMaxHealth(), LifeBar.LIFE, 1);
            if (named) {
                var font = Minecraft.getInstance().font;
                var name = UiSkin.titre(body.getDisplayName());
                graphics.drawString(font, name.getVisualOrderText(), at.x - font.width(name) / 2f, at.y - GAP - high - NAME_HEIGHT, NAME, true);
            }
        }
        if (worn != null) {
            float posture = worn.posture().value();
            PostureBar.draw(graphics, Math.round(at.x), y, living ? half * 3 / 4 : half, HEIGHT, posture / Posture.MAX, posture <= 0, 1);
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
