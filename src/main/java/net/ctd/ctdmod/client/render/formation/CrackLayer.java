package net.ctd.ctdmod.client.render.formation;

import net.ctd.ctdmod.client.render.formation.CirclePainter.End;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** The cracks going through the circle of a breached formation, always the same for the same one. */
final class CrackLayer {
    private static final RenderType LINES = CirclePainter.glow("blood_lines");
    private static final int CRACKS = 7;
    /** Blocks between two bends. */
    private static final float PIECE = 1.6f;
    /** How far a bend goes aside, in blocks. */
    private static final float BEND = 0.9f;
    /** Shares of the radius where a crack begins, at most, and ends, at least. */
    private static final float LATEST_START = 0.3f;
    private static final float EARLIEST_END = 0.75f;
    /** Chance of a branch at each bend. */
    private static final float BRANCH_CHANCE = 0.3f;

    private CrackLayer() {}

    static void draw(CirclePainter painter, int radius, BlockPos core) {
        RandomSource random = RandomSource.create(core.asLong());
        for (int i = 0; i < CRACKS; i++) {
            drawCrack(painter, radius, (i + random.nextFloat() * 0.7f) / CRACKS, random);
        }
    }

    private static void drawCrack(CirclePainter painter, int radius, float turn, RandomSource random) {
        float distance = radius * LATEST_START * random.nextFloat();
        float end = radius * Mth.lerp(random.nextFloat(), EARLIEST_END, 1);
        End from = bend(distance, turn, random);
        while (distance < end) {
            distance += PIECE * (0.6f + 0.8f * random.nextFloat());
            End to = bend(distance, turn, random);
            painter.line(LINES, 0, from, to, 1);
            if (random.nextFloat() < BRANCH_CHANCE) {
                painter.line(LINES, 1, to, bend(distance + PIECE, turn + 1.8f * random.nextFloat() / distance / 2,
                        random), 1);
            }
            from = to;
        }
    }

    private static End bend(float distance, float turn, RandomSource random) {
        float aside = BEND * (random.nextFloat() - 0.5f);
        return End.at(CirclePainter.x(distance, turn) - aside * CirclePainter.x(1, turn + 0.25f),
                CirclePainter.z(distance, turn) - aside * CirclePainter.z(1, turn + 0.25f), 0);
    }
}
