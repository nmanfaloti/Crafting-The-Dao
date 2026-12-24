package net.ctd.ctdmod.client.render.formation;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.extermination.ExterminationEffect;
import net.ctd.ctdmod.formation.extermination.GateSword;
import net.ctd.ctdmod.formation.extermination.SwordGate;
import net.ctd.ctdmod.formation.extermination.SwordState;
import net.ctd.ctdmod.formation.rune.effect.HideSwordsEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the giant swords over the gates of an Extermination of Immortals, each in its colour. A sword that is knocked
 * down falls to the ground and goes away. The picture comes from {@code art/formations/extermination_textures.py}.
 */
final class GiantSwordLayer {
    private static final RenderType SWORD = CirclePainter.glow("giant_sword");
    /** In the order of {@link SwordGate}. */
    private static final int[] COLORS = {0xFF5A4A, 0x5AE0B4, 0xFFD25A, 0xB478FF};
    /** Hidden swords come out over this many blocks. */
    private static final float HIDING_FADE = 1;
    private static final float SWAY = 0.15f;
    private static final int SWAY_TICKS = 80;
    /** Ticks to fall, and to rise again. */
    private static final float MOVE_TICKS = 20;
    private static final float WIDTH = GateSword.LENGTH / 4;
    static final float TOP = GateSword.HEIGHT + GateSword.LENGTH + SWAY;

    private GiantSwordLayer() {}

    /** @param shown from 0 to 1 */
    static void draw(CirclePainter painter, BlockEntity center, int radius, float shown) {
        if (!(center instanceof FormationCenter formation)) {
            return;
        }
        FormationRunner runner = formation.runner();
        if (!runner.isActive() || !(runner.effect() instanceof ExterminationEffect)) {
            return;
        }
        for (SwordGate gate : SwordGate.ALL) {
            float standing = standing(gate.stateOf(runner), painter);
            float alpha = standing * CirclePainter.part(shown, 0.6f, 1);
            if (alpha > 0) {
                float turn = gate.ordinal() / 4f - 0.25f; // The first one to the north
                float sway = SWAY * Mth.sin((painter.time() % SWAY_TICKS + painter.partialTick()) / SWAY_TICKS
                        * Mth.TWO_PI + gate.ordinal());
                float x = CirclePainter.x(radius, turn);
                float z = CirclePainter.z(radius, turn);
                drawSword(painter, x, GateSword.HEIGHT * standing + sway * standing, z, COLORS[gate.ordinal()],
                        alpha * seen(runner, Vec3.atBottomCenterOf(center.getBlockPos()).add(x, 0, z)));
            }
        }
    }

    /** How well the player of this client sees a sword, from 0 to 1. Runes may hide it from strangers far from it. */
    private static float seen(FormationRunner runner, Vec3 sword) {
        Player player = Minecraft.getInstance().player;
        double distance = player.position().subtract(sword).horizontalDistance();
        return runner.runes().effects(HideSwordsEffect.class).findFirst()
                .filter(hiding -> FormationFriends.isStranger(runner, player))
                .map(hiding -> (float) Mth.clamp((hiding.effect().blocks() - distance) / HIDING_FADE, 0, 1)).orElse(1f);
    }

    /** 1 for a sword that stands, 0 for one that is down. */
    private static float standing(SwordState state, CirclePainter painter) {
        float time = painter.partialTick();
        if (state.isStanding(painter.time())) {
            return state.returnAt() == 0 ? 1
                    : Math.min(1, (painter.time() - state.returnAt() + time) / MOVE_TICKS);
        }
        return Math.max(0, 1 - (painter.time() - state.fellAt() + time) / MOVE_TICKS);
    }

    /** Two crossed pictures, the point of the blade down. */
    private static void drawSword(CirclePainter painter, float x, float y, float z, int color, float alpha) {
        drawSide(painter, x, y, z, WIDTH / 2, 0, color, alpha);
        drawSide(painter, x, y, z, 0, WIDTH / 2, color, alpha);
    }

    private static void drawSide(CirclePainter painter, float x, float y, float z, float sideX, float sideZ,
            int color, float alpha) {
        VertexConsumer buffer = painter.buffers().getBuffer(SWORD);
        float top = y + GateSword.LENGTH;
        painter.point(buffer, x - sideX, y, z - sideZ, 0, 0, color, alpha);
        painter.point(buffer, x + sideX, y, z + sideZ, 1, 0, color, alpha);
        painter.point(buffer, x + sideX, top, z + sideZ, 1, 1, color, alpha);
        painter.point(buffer, x - sideX, top, z - sideZ, 0, 1, color, alpha);
    }
}
