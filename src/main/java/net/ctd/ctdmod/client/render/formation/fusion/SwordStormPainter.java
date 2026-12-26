package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.ZoneForm;
import net.ctd.ctdmod.formation.extermination.ExterminationEffect;
import net.ctd.ctdmod.formation.fusion.LastingScene;
import net.ctd.ctdmod.formation.fusion.MergedZones;
import net.ctd.ctdmod.formation.fusion.SwordStormPower;
import net.ctd.ctdmod.formation.fusion.SwordWall;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a {@link SwordStormPower}: swords flying in a circle around both zones, and the fallen sword in each opening.
 * The pictures come from {@code art/formations/storm_textures.py}.
 */
final class SwordStormPainter implements FusionPainter<SwordStormPower> {
    private static final RenderType WALL = SceneCanvas.glow("sword_wall");
    private static final RenderType FALLEN = SceneCanvas.glow("giant_sword");
    private static final int SILVER = 0xCEE2FF;
    private static final int BLOOD = 0xFF5C54;
    /** Blocks over which one colour becomes the other. */
    private static final float BLEND = 7;
    /** In the order of the gates. */
    private static final int[] FALLEN_COLORS = {0xFF5A4A, 0x5AE0B4, 0xFFD25A, 0xB478FF};
    private static final int SEGMENTS = 48;
    /** Blocks covered by the picture. */
    private static final float LENGTH = 8;
    private static final int LAYERS = 2;
    private static final float LAYER_GAP = 0.45f;
    /** Ticks for a layer to move by a whole picture. */
    private static final int[] LAYER_TICKS = {28, 44};
    private static final int GROW_TICKS = 15;
    private static final int FADE_TICKS = 10;

    @Override
    public int ticks(SwordStormPower power, int act) {
        return LastingScene.TICKS;
    }

    @Override
    public boolean isRenewed() {
        return true;
    }

    @Override
    public int fadeTicks() {
        return FADE_TICKS;
    }

    @Override
    public AABB bounds(SwordStormPower power, Vec3 place, FusionPair pair) {
        return pair.zones().bounds().inflate(LAYER_GAP);
    }

    @Override
    public void draw(SwordStormPower power, SceneCanvas canvas) {
        FusionPair pair = canvas.pair();
        MergedZones zones = pair.zones();
        SwordWall wall = SwordWall.of(pair.first(), pair.second(), zones, power);
        float grown = canvas.part(0, GROW_TICKS);
        float alpha = grown * canvas.fade(FADE_TICKS);
        boolean redFirst = pair.first().effect() instanceof ExterminationEffect;
        Vec3 toRed = (redFirst ? zones.first() : zones.second()).core().getCenter()
                .subtract((redFirst ? zones.second() : zones.first()).core().getCenter()).normalize();
        drawAround(canvas, wall, zones.first(), toRed, power.height() * grown, alpha);
        drawAround(canvas, wall, zones.second(), toRed, power.height() * grown, alpha);
        for (SwordWall.Opening opening : wall.openings()) {
            if (opening.gate() != null) {
                drawFallen(canvas, opening, alpha);
            }
        }
    }

    private static void drawAround(SceneCanvas canvas, SwordWall wall, FormationShape zone, Vec3 toRed, float height,
            float alpha) {
        VertexConsumer buffer = canvas.buffers().getBuffer(WALL);
        Vec3 center = MergedZones.centerOf(zone);
        Vector3f middle = canvas.at(center);
        float reach = (float) zone.reach();
        float around = zone.form() == ZoneForm.ROUND ? Mth.TWO_PI * reach : 8 * reach;
        float pictures = Math.max(1, Math.round(around / LENGTH)); // The end meets the start
        float x0 = 0;
        float z0 = 0;
        float share0 = 0;
        int color0 = 0;
        float far = 0;
        for (int i = 0; i <= SEGMENTS; i++) {
            float turn = Mth.TWO_PI * i / SEGMENTS;
            float x = Mth.cos(turn);
            float z = Mth.sin(turn);
            float scale = reach / (float) zone.form().distance(x, z);
            x *= scale;
            z *= scale;
            float share = alpha * wall.thickness(zone, center.add(x, 0, z));
            float side = (float) ((middle.x + x) * toRed.x + (middle.z + z) * toRed.z);
            int color = FastColor.ARGB32.lerp(Mth.clamp(0.5f + side / BLEND, 0, 1), SILVER, BLOOD);
            if (i > 0) {
                float next = far + Mth.sqrt(Mth.square(x - x0) + Mth.square(z - z0));
                if (share0 > 0 || share > 0) {
                    for (int layer = 0; layer < LAYERS; layer++) {
                        float inner = 1 - layer * LAYER_GAP / reach;
                        // The swords fly with their point first
                        float shift = canvas.age() / LAYER_TICKS[layer] + layer * 0.37f;
                        float u0 = -far / around * pictures + shift;
                        float u1 = -next / around * pictures + shift;
                        canvas.point(buffer, middle.x + x0 * inner, middle.y + height, middle.z + z0 * inner, u0, 0,
                                color0, share0);
                        canvas.point(buffer, middle.x + x0 * inner, middle.y, middle.z + z0 * inner, u0, 1, color0,
                                share0);
                        canvas.point(buffer, middle.x + x * inner, middle.y, middle.z + z * inner, u1, 1, color, share);
                        canvas.point(buffer, middle.x + x * inner, middle.y + height, middle.z + z * inner, u1, 0,
                                color, share);
                    }
                }
                far = next;
            }
            x0 = x;
            z0 = z;
            share0 = share;
            color0 = color;
        }
    }

    /** It lies across the opening, its point outside. */
    private static void drawFallen(SceneCanvas canvas, SwordWall.Opening opening, float alpha) {
        Vector3f place = canvas.at(opening.place()).add(0, 0.12f, 0);
        float turn = (opening.gate().ordinal() - 1) * Mth.HALF_PI; // The first one is to the north
        Vector3f way = new Vector3f(Mth.cos(turn), 0, Mth.sin(turn));
        Vector3f side = new Vector3f(-way.z, 0, way.x).mul(0.65f);
        Vector3f tip = way.mul(2.6f, new Vector3f()).add(place);
        Vector3f hilt = way.mul(-2.6f, new Vector3f()).add(place).add(0, 0.3f, 0);
        canvas.picture(FALLEN, tip.sub(side, new Vector3f()), tip.add(side, new Vector3f()),
                hilt.add(side, new Vector3f()), hilt.sub(side, new Vector3f()), 0, 0, 1, 1,
                FALLEN_COLORS[opening.gate().ordinal()], alpha);
    }
}
