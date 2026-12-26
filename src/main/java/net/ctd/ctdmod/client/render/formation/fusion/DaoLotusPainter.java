package net.ctd.ctdmod.client.render.formation.fusion;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.client.render.formation.FormationRenderTypes;
import net.ctd.ctdmod.client.render.formation.FormationVertices;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.ctd.ctdmod.formation.fusion.DaoLotusPower;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a {@link DaoLotusPower}: the lotus over the seal, the Qi of those who meditate, and what it gives. The pictures
 * come from {@code art/formations/seasons_textures.py}.
 */
final class DaoLotusPainter implements FusionPainter<DaoLotusPower> {
    private static final ResourceLocation PICTURE = FormationVertices.formationTexture(
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "dao_lotus"));
    private static final RenderType LOTUS = FormationRenderTypes.cut(PICTURE);
    private static final RenderType EDGES = FormationRenderTypes.softEdges(PICTURE);
    private static final RenderType WATER = SceneCanvas.glow("dao_water");
    private static final RenderType GLOW = SceneCanvas.glow("dao_glow");
    private static final RenderType PEARL = SceneCanvas.glow("dao_pearl");
    private static final int JADE = 0x78FFD6;
    private static final int LILAC = 0xB0A0FF;
    private static final int GOLD = 0xFFCE60;
    private static final int WARM = 0xFFE2AA;
    private static final float WATER_RADIUS = 3.6f;
    private static final int WATER_TURN_TICKS = 1200;
    /** Radius of the light around its heart at each stage. */
    private static final float[] GLOWS = {1.2f, 0.9f, 1.8f, 2.2f, 1.7f};
    private static final int BLOOM = DaoLotusPower.STAGES;
    private static final int PETAL_MOTES = 16;
    private static final int MOTE_TICKS = 60;
    /** From each player who meditates to the lotus. */
    private static final int QI_MOTES = 9;
    private static final int QI_TICKS = 80;
    private static final float QI_HEIGHT = 1.2f;
    private static final int GROWN_TICKS = 30;
    /** For a new stage to reach its size. */
    private static final float GROW_TICKS = 60;
    private static final float NEW_SIZE = 0.6f;
    /** Beyond, it has fewer details. */
    private static final float DETAIL_DISTANCE = 24;
    private static final int PICKED_TICKS = 40;
    private static final int GIVEN_MOTES = 20;

    @Override
    public int ticks(DaoLotusPower power, int act) {
        return act == DaoLotusPower.ACT_PICKED ? PICKED_TICKS : GROWN_TICKS;
    }

    @Override
    public AABB bounds(DaoLotusPower power, Vec3 place, FusionPair pair) {
        return pair.zones().bounds().minmax(new AABB(place, place).inflate(WATER_RADIUS * 2));
    }

    @Override
    public void drawSteady(DaoLotusPower power, SceneCanvas canvas, float shown) {
        int stage = power.stageIn(canvas.pair().first().fusion().data());
        float distance = canvas.poseStack().last().pose().getTranslation(new Vector3f()).length();
        boolean isFar = distance > DETAIL_DISTANCE;
        LotusModel lotus = LotusModel.of(stage, isFar);
        float size = shown * sizeOf(canvas);
        canvas.flat(WATER, 0.01f, WATER_RADIUS, Mth.TWO_PI * canvas.age() / WATER_TURN_TICKS, SceneCanvas.WHITE,
                0.8f * shown);
        canvas.poseStack().pushPose();
        canvas.poseStack().scale(size, size * (1 + 0.012f * Mth.sin(canvas.age() / 30)), size);
        Meshes.loadSmooth(PICTURE);
        lotus.draw(canvas.poseStack().last(), canvas.buffers().getBuffer(LOTUS));
        if (!isFar) {
            lotus.draw(canvas.poseStack().last(), canvas.buffers().getBuffer(EDGES));
        }
        canvas.poseStack().popPose();
        Vector3f heart = new Vector3f(0, lotus.heart() * size, 0);
        canvas.facing(GLOW, heart, GLOWS[stage - 1], stage == 1 ? JADE : stage < BLOOM ? SceneCanvas.WHITE : WARM,
                (stage == 1 ? 0.8f : 0.35f) * shown);
        if (stage == 1 || stage == BLOOM) {
            canvas.facing(PEARL, heart, 0.85f + 0.05f * Mth.sin(canvas.age() / 8),
                    stage == 1 ? SceneCanvas.WHITE : WARM, shown);
        }
        if (stage == BLOOM) {
            drawPollen(canvas, shown);
        } else {
            drawQi(canvas, heart, shown);
        }
    }

    /** A new stage begins smaller, near the size of the one before. */
    private static float sizeOf(SceneCanvas canvas) {
        FusionPair pair = canvas.pair();
        float age = pair.first().level().getGameTime() + Mth.frac(canvas.age())
                - DaoLotusPower.stageStartIn(pair.first().fusion().data());
        float left = 1 - Mth.clamp(age / GROW_TICKS, 0, 1);
        return 1 - (1 - NEW_SIZE) * left * left * left;
    }

    /** Golden motes going up from the open flower. */
    private static void drawPollen(SceneCanvas canvas, float shown) {
        for (int i = 0; i < PETAL_MOTES; i++) {
            float life = Mth.frac(canvas.age() / MOTE_TICKS + (float) i / PETAL_MOTES);
            float turn = Mth.TWO_PI * canvas.chance(i);
            float far = Mth.lerp(canvas.chance(i + 50), 0.6f, 2.9f);
            canvas.facing(PEARL, new Vector3f(far * Mth.cos(turn), 2.6f + 2.4f * life, far * Mth.sin(turn)), 0.1f,
                    GOLD, 0.8f * Mth.sin(Mth.PI * life) * shown);
        }
    }

    /** The Qi that goes from those who meditate to its heart. */
    private static void drawQi(SceneCanvas canvas, Vector3f heart, float shown) {
        FusionPair pair = canvas.pair();
        for (Player player : pair.first().level().players()) {
            float seated = MeditationClient.assise(player);
            if (seated > 0 && pair.zones().contains(player.position())) {
                int color = pair.zones().first().contains(player.position()) ? JADE : LILAC;
                Vector3f from = canvas.at(player.position()).add(0, QI_HEIGHT, 0);
                for (int i = 0; i < QI_MOTES; i++) {
                    float way = Mth.frac(canvas.age() / QI_TICKS + (float) i / QI_MOTES);
                    drawMote(canvas, from, heart, way, 0.9f, i, color, seated * shown);
                }
            }
        }
    }

    /** @param way from 0 to 1, going up over the straight line */
    private static void drawMote(SceneCanvas canvas, Vector3f from, Vector3f to, float way, float arch, int index,
            int color, float alpha) {
        float around = 0.15f * Mth.sin(Mth.PI * way);
        Vector3f place = from.lerp(to, way, new Vector3f()).add((canvas.chance(index) - 0.5f) * around * 2,
                arch * Mth.sin(Mth.PI * way) + (canvas.chance(index + 100) - 0.5f) * around,
                (canvas.chance(index + 200) - 0.5f) * around * 2);
        canvas.facing(PEARL, place, 0.17f, color, alpha * Math.min(1, 5 * Math.min(way, 1 - way)));
    }

    // ACTS

    @Override
    public void draw(DaoLotusPower power, SceneCanvas canvas) {
        if (canvas.act().kind() == DaoLotusPower.ACT_PICKED) {
            drawGift(canvas);
            return;
        }
        float progress = canvas.age() / GROWN_TICKS;
        canvas.flat(WATER, 0.05f, WATER_RADIUS * (0.3f + 1.5f * progress), 0, SceneCanvas.WHITE, 1 - progress);
    }

    /** Its Qi goes to a friend. */
    private static void drawGift(SceneCanvas canvas) {
        Entity friend = canvas.pair().first().level().getEntity(canvas.act().subject());
        if (friend == null) {
            return;
        }
        Vector3f to = canvas.at(friend.position()).add(0, friend.getBbHeight() / 2, 0);
        Vector3f heart = new Vector3f(0, LotusModel.of(BLOOM, false).heart(), 0);
        for (int i = 0; i < GIVEN_MOTES; i++) {
            float start = (float) i / GIVEN_MOTES * PICKED_TICKS / 2;
            float way = canvas.part(start, start + PICKED_TICKS / 2f);
            if (way > 0 && way < 1) {
                drawMote(canvas, heart, to, way, 1.2f, i, GOLD, 1);
            }
        }
        canvas.facing(GLOW, to, 1.6f, WARM, 0.6f * canvas.part(PICKED_TICKS / 2f, PICKED_TICKS * 0.7f)
                * canvas.fade(PICKED_TICKS / 4f));
    }
}
