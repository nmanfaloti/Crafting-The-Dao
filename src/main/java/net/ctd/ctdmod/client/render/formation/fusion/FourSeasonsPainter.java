package net.ctd.ctdmod.client.render.formation.fusion;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.ctd.ctdmod.client.render.formation.FormationRenderTypes;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.fusion.FourSeasonsPower;
import net.ctd.ctdmod.formation.fusion.MergedZones;
import net.ctd.ctdmod.formation.fusion.Season;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a {@link FourSeasonsPower}: the wheel of the seasons around the seal, the ground of both zones, and what flies
 * over it. The pictures come from {@code art/formations/seasons_textures.py}.
 */
final class FourSeasonsPainter implements FusionPainter<FourSeasonsPower> {
    /**
     * How a season looks.
     *
     * @param color      of the wheel
     * @param ground     light over the ground
     * @param groundness how strong it is
     * @param picture    how strong the picture of the ground is
     * @param flakes     how many things fly
     * @param speed      at which they go up or down, in blocks per second
     */
    private record Look(RenderType type, int color, int ground, float groundness, float picture, int flakes,
            float speed) {
        static Look of(Season season, int color, int ground, float groundness, float picture, int flakes,
                float speed) {
            return new Look(SceneCanvas.glow("season_" + season.id()), color, ground, groundness, picture, flakes,
                    speed);
        }
    }

    private static final Map<Season, Look> LOOKS = new EnumMap<>(Map.of(
            Season.SPRING, Look.of(Season.SPRING, 0xFFB2D0, 0x4E9A3C, 0.3f, 0.8f, 44, -0.6f),
            Season.SUMMER, Look.of(Season.SUMMER, 0xFFD660, 0xD09A30, 0.3f, 0.75f, 34, 0.4f),
            Season.AUTUMN, Look.of(Season.AUTUMN, 0xFF8A34, 0xB4571E, 0.36f, 0.95f, 46, -0.7f),
            Season.WINTER, Look.of(Season.WINTER, 0x96D6FF, 0xDCE8FA, 0.62f, 0.85f, 80, -0.9f)));
    private static final RenderType GROUND =
            FormationRenderTypes.glow(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    private static final RenderType ICE =
            FormationRenderTypes.glow(ResourceLocation.withDefaultNamespace("textures/block/ice.png"));
    private static final RenderType WAVE = SceneCanvas.glow("season_wave");
    private static final RenderType WHEEL = SceneCanvas.glow("season_wheel");
    private static final RenderType NAMES = SceneCanvas.glow("season_names");
    private static final RenderType FLAKES = SceneCanvas.glow("season_flakes");
    private static final RenderType GLOW = SceneCanvas.glow("dao_glow");
    private static final RenderType PEARL = SceneCanvas.glow("dao_pearl");
    /** For a season to come. */
    private static final int COMING_TICKS = 40;
    private static final float WHEEL_RADIUS = 2.75f;
    private static final float WHEEL_HEIGHT = 0.01f;
    /** Place of the names, clockwise from the top left. */
    private static final int[][] NAME_PLACES = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
    private static final float NAME_DISTANCE = 1.6f;
    // The ground is not drawn under the wheel
    private static final float CLEAR = 2.5f;
    private static final float CLEAR_FADE = 1.1f;
    /** Size of the pictures, for a circle of 1 in them. */
    private static final float PICTURE = 4 / 3.86f;
    private static final float WAVE_PICTURE = 4 / 3.75f;
    private static final float PICTURE_TURN = 0.13f;
    private static final int SLICES = 28;
    /** Edges of the rings the ground is cut in, for a radius of 1. */
    private static final float[] RINGS = {0, 0.5f, 0.72f, 0.88f, 1};
    private static final int FLAKE_COLUMNS = 8;
    private static final float FLAKE_BOTTOM = 0.3f;
    private static final float FLAKE_HEIGHT = 5;
    private static final float SUN_HEIGHT = 3.7f;
    private static final int GLOW_COLOR = 0xFFC85A;
    private static final int PEARL_COLOR = 0xFFE08C;
    private static final int ICE_FADE_TICKS = 6;
    private static final int ICE_FLAKES = 7;
    private static final RenderType SNOW =
            FormationRenderTypes.glow(ResourceLocation.withDefaultNamespace("textures/block/snow.png"));
    private static final float SNOW_HEIGHT = 0.02f;
    private static final float SNOW_ALPHA = 0.85f;
    private static final int HEAT_COLOR = 0xFF9A3C;
    private static final float HEAT_RADIUS = 1.3f;
    /** From the middle of a furnace. */
    private static final float MOUTH = 0.75f;
    private static final RenderType WHEAT =
            FormationRenderTypes.glow(ResourceLocation.withDefaultNamespace("textures/item/wheat.png"));
    private static final int WHEAT_TICKS = 40;
    private static final int SHEAVES = 9;
    /** From the first sheaf to the last one, in ticks. */
    private static final float WHEAT_DELAY = 14;
    private static final float WHEAT_SPREAD = 2.5f;
    private static final float WHEAT_RISE = 2.2f;
    private static final float WHEAT_SIZE = 0.32f;

    private final SeasonMachines machines = new SeasonMachines();

    @Override
    public int ticks(FourSeasonsPower power, int act) {
        return act == FourSeasonsPower.ACT_HARVEST ? WHEAT_TICKS
                : power.frozenSeconds() * SharedConstants.TICKS_PER_SECOND;
    }

    @Override
    public AABB bounds(FourSeasonsPower power, Vec3 place, FusionPair pair) {
        return new AABB(place, pair.zones().middle()).inflate(3);
    }

    @Override
    public int sealColor(FourSeasonsPower power, FusionPair pair, int usual) {
        return FourSeasonsPower.nowIn(pair.first().fusion().data()).map(now -> LOOKS.get(now.season()).color())
                .orElse(usual);
    }

    @Override
    public void drawSteady(FourSeasonsPower power, SceneCanvas canvas, float shown) {
        FourSeasonsPower.Now now = FourSeasonsPower.nowIn(canvas.pair().first().fusion().data()).orElse(null);
        if (now == null) {
            return;
        }
        float age = canvas.pair().first().level().getGameTime() - now.since() + Mth.frac(canvas.age());
        float alpha = shown * Mth.clamp(age / COMING_TICKS, 0, 1);
        Look look = LOOKS.get(now.season());
        MergedZones zones = canvas.pair().zones();
        drawGround(canvas, zones.first(), look, PICTURE_TURN, alpha);
        drawGround(canvas, zones.second(), look, -PICTURE_TURN, alpha);
        if (now.season() == Season.SPRING) {
            float wave = FourSeasonsPower.waveReach(power.waveAge(age));
            if (wave >= 0 && wave <= 1) {
                drawWave(canvas, zones.first(), wave, shown);
                drawWave(canvas, zones.second(), wave, shown);
            }
        }
        drawWheel(canvas, now.season(), look.color(), shown);
        if (now.season() == Season.SUMMER) {
            drawSun(canvas, alpha);
            drawHeat(canvas, machines.in(canvas.pair(), power.maxMachines()), alpha);
        }
        if (now.season() == Season.WINTER) {
            drawSnow(canvas, machines.in(canvas.pair(), power.maxMachines()), alpha);
        }
        drawFlakes(canvas, zones, now.season(), look, age, alpha);
    }

    // GROUND

    private static void drawGround(SceneCanvas canvas, FormationShape zone, Look look, float turn, float alpha) {
        Vector3f middle = canvas.at(MergedZones.centerOf(zone));
        float reach = (float) zone.reach();
        drawDisc(canvas, GROUND, middle, reach, 0, look.ground(), look.groundness() * alpha);
        drawDisc(canvas, look.type(), middle, reach * PICTURE, turn, SceneCanvas.WHITE, look.picture() * alpha);
    }

    /** A round picture lying flat, which fades near the wheel. */
    private static void drawDisc(SceneCanvas canvas, RenderType type, Vector3f middle, float radius, float turn,
            int color, float alpha) {
        VertexConsumer buffer = canvas.buffers().getBuffer(type);
        for (int slice = 0; slice < SLICES; slice++) {
            float from = Mth.TWO_PI * slice / SLICES;
            float to = Mth.TWO_PI * (slice + 1) / SLICES;
            float cosFrom = Mth.cos(from);
            float sinFrom = Mth.sin(from);
            float cosTo = Mth.cos(to);
            float sinTo = Mth.sin(to);
            for (int ring = 0; ring + 1 < RINGS.length; ring++) {
                discPoint(canvas, buffer, middle, radius, RINGS[ring] * cosFrom, RINGS[ring] * sinFrom, turn, color,
                        alpha);
                discPoint(canvas, buffer, middle, radius, RINGS[ring] * cosTo, RINGS[ring] * sinTo, turn, color,
                        alpha);
                discPoint(canvas, buffer, middle, radius, RINGS[ring + 1] * cosTo, RINGS[ring + 1] * sinTo, turn,
                        color, alpha);
                discPoint(canvas, buffer, middle, radius, RINGS[ring + 1] * cosFrom, RINGS[ring + 1] * sinFrom, turn,
                        color, alpha);
            }
        }
    }

    /** @param x from the middle, 1 being the edge. The same for {@code z} */
    private static void discPoint(SceneCanvas canvas, VertexConsumer buffer, Vector3f middle, float radius, float x,
            float z, float turn, int color, float alpha) {
        float placeX = middle.x + radius * x;
        float placeZ = middle.z + radius * z;
        float cos = Mth.cos(turn);
        float sin = Mth.sin(turn);
        float clear = Mth.clamp((Mth.sqrt(placeX * placeX + placeZ * placeZ) - CLEAR) / CLEAR_FADE, 0, 1);
        canvas.point(buffer, placeX, middle.y, placeZ, 0.5f + (x * cos + z * sin) / 2, 0.5f + (z * cos - x * sin) / 2,
                color, alpha * clear);
    }

    private static void drawWave(SceneCanvas canvas, FormationShape zone, float reach, float shown) {
        drawDisc(canvas, WAVE, canvas.at(MergedZones.centerOf(zone)).add(0, WHEEL_HEIGHT, 0),
                (float) zone.reach() * reach * WAVE_PICTURE, 0, SceneCanvas.WHITE,
                shown * Math.min(1, 4 * (1 - reach)));
    }

    // MIDDLE

    private static void drawWheel(SceneCanvas canvas, Season season, int color, float shown) {
        canvas.flat(WHEEL, WHEEL_HEIGHT, WHEEL_RADIUS, 0, color, 0.85f * shown);
        for (int i = 0; i < NAME_PLACES.length; i++) {
            boolean isNow = i == season.ordinal();
            float radius = isNow ? 0.95f : 0.55f;
            float x = NAME_PLACES[i][0] * NAME_DISTANCE;
            float z = NAME_PLACES[i][1] * NAME_DISTANCE;
            float u = (float) i / NAME_PLACES.length;
            canvas.picture(NAMES, new Vector3f(x - radius, WHEEL_HEIGHT * 2, z - radius),
                    new Vector3f(x + radius, WHEEL_HEIGHT * 2, z - radius),
                    new Vector3f(x + radius, WHEEL_HEIGHT * 2, z + radius),
                    new Vector3f(x - radius, WHEEL_HEIGHT * 2, z + radius), u, 0, u + 1f / NAME_PLACES.length, 1,
                    SceneCanvas.WHITE, (isNow ? 1 : 0.3f) * shown);
        }
    }

    private static void drawSun(SceneCanvas canvas, float alpha) {
        Vector3f place = new Vector3f(0, SUN_HEIGHT + 0.1f * Mth.sin(canvas.age() / 25), 0);
        canvas.facing(GLOW, place, 2.5f, GLOW_COLOR, 0.8f * alpha);
        canvas.facing(LOOKS.get(Season.SUMMER).type(), place, 1.7f, SceneCanvas.WHITE, alpha);
        canvas.facing(PEARL, place, 2.3f, PEARL_COLOR, alpha);
    }

    // MACHINES

    /** In front of the mouth of those that work. */
    private static void drawHeat(SceneCanvas canvas, List<BlockPos> machines, float alpha) {
        Level level = canvas.pair().first().level();
        for (BlockPos pos : machines) {
            BlockState machine = level.getBlockState(pos);
            if (machine.getOptionalValue(BlockStateProperties.LIT).orElse(false)) {
                Vec3 mouth = pos.getCenter().add(machine.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING)
                        .map(way -> Vec3.atLowerCornerOf(way.getNormal()).scale(MOUTH)).orElse(Vec3.ZERO));
                float pulse = 0.85f + 0.15f * Mth.sin(canvas.age() / 6 + pos.hashCode());
                canvas.facing(GLOW, canvas.at(mouth).add(0, -MOUTH / 3, 0), HEAT_RADIUS * pulse, HEAT_COLOR, alpha);
            }
        }
    }

    /** Over those with a flat top. */
    private static void drawSnow(SceneCanvas canvas, List<BlockPos> machines, float alpha) {
        Level level = canvas.pair().first().level();
        for (BlockPos pos : machines) {
            if (level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)
                    && level.getBlockState(pos.above()).isAir()) {
                Vector3f low = canvas.at(Vec3.atLowerCornerOf(pos.above())).add(0, SNOW_HEIGHT, 0);
                canvas.picture(SNOW, low, low.add(1, 0, 0, new Vector3f()), low.add(1, 0, 1, new Vector3f()),
                        low.add(0, 0, 1, new Vector3f()), 0, 0, 1, 1, SceneCanvas.WHITE, SNOW_ALPHA * alpha);
            }
        }
    }

    // AIR

    /** Petals, sparks, leaves and snow. Each one has its own place and goes the same way again and again. */
    private static void drawFlakes(SceneCanvas canvas, MergedZones zones, Season season, Look look, float age,
            float alpha) {
        List<FormationShape> both = List.of(zones.first(), zones.second());
        float v = (float) season.ordinal() / Season.values().length;
        float seconds = age / SharedConstants.TICKS_PER_SECOND;
        for (int i = 0; i < look.flakes(); i++) {
            FormationShape zone = both.get(i % 2);
            float life = Mth.positiveModulo(canvas.chance(i) + seconds * look.speed() / FLAKE_HEIGHT, 1);
            float turn = Mth.TWO_PI * canvas.chance(i + 100);
            float far = (float) zone.reach() * Mth.sqrt(canvas.chance(i + 200));
            float sway = 0.4f * Mth.sin(seconds * 1.3f + i);
            Vector3f place = canvas.at(MergedZones.centerOf(zone)).add(far * Mth.cos(turn) + sway,
                    FLAKE_BOTTOM + FLAKE_HEIGHT * life, far * Mth.sin(turn) + sway * 0.6f);
            float u = (float) (i % FLAKE_COLUMNS) / FLAKE_COLUMNS;
            canvas.facing(FLAKES, place, Mth.lerp(canvas.chance(i + 300), 0.17f, 0.28f), u, v,
                    u + 1f / FLAKE_COLUMNS, v + 1f / Season.values().length, SceneCanvas.WHITE,
                    alpha * Math.min(1, 6 * Math.min(life, 1 - life)));
        }
    }

    @Override
    public void draw(FourSeasonsPower power, SceneCanvas canvas) {
        if (canvas.act().kind() == FourSeasonsPower.ACT_HARVEST) {
            drawHarvest(canvas);
        } else {
            drawFrozen(canvas);
        }
    }

    /** Sheaves rise from the field and fly to the seal. */
    private static void drawHarvest(SceneCanvas canvas) {
        Vector3f seal = canvas.at(canvas.pair().zones().middle());
        for (int i = 0; i < SHEAVES; i++) {
            float start = WHEAT_DELAY * i / SHEAVES;
            float way = canvas.part(start, start + WHEAT_TICKS - WHEAT_DELAY);
            if (way <= 0 || way >= 1) {
                continue;
            }
            Vector3f place = new Vector3f(WHEAT_SPREAD * (2 * canvas.chance(i) - 1), 0,
                    WHEAT_SPREAD * (2 * canvas.chance(i + 20) - 1)).lerp(seal, way * way);
            place.y += WHEAT_RISE * Mth.sin(way * Mth.PI);
            canvas.facing(WHEAT, place, WHEAT_SIZE, SceneCanvas.WHITE, Math.min(1, 5 * Math.min(way, 1 - way)));
        }
    }

    // ICE

    /** The ice around a frozen enemy. */
    private static void drawFrozen(SceneCanvas canvas) {
        Entity enemy = canvas.pair().first().level().getEntity(canvas.act().subject());
        if (enemy == null || !enemy.isAlive()) {
            return;
        }
        float alpha = canvas.part(0, ICE_FADE_TICKS) * canvas.fade(ICE_FADE_TICKS);
        AABB body = enemy.getBoundingBox().inflate(0.25, 0, 0.25).expandTowards(0, 0.2, 0);
        Vector3f low = canvas.at(body.getMinPosition());
        Vector3f high = canvas.at(body.getMaxPosition());
        drawIce(canvas, low, high, 0.62f * alpha);
        float v = (float) Season.WINTER.ordinal() / Season.values().length;
        Vector3f middle = canvas.at(enemy.position());
        float around = enemy.getBbWidth() / 2 + 0.7f;
        for (int i = 0; i < ICE_FLAKES; i++) {
            float turn = Mth.TWO_PI * i / ICE_FLAKES + canvas.age() / 30;
            canvas.facing(FLAKES, new Vector3f(middle.x + around * Mth.cos(turn),
                            middle.y + enemy.getBbHeight() * (i + 0.5f) / ICE_FLAKES,
                            middle.z + around * Mth.sin(turn)),
                    0.25f, (float) i / FLAKE_COLUMNS, v, (i + 1f) / FLAKE_COLUMNS, 1, SceneCanvas.WHITE, alpha);
        }
    }

    private static void drawIce(SceneCanvas canvas, Vector3f low, Vector3f high, float alpha) {
        float tall = high.y - low.y; // The picture is as large as a block
        drawSide(canvas, low.x, low.z, high.x, low.z, low.y, high.y, tall, alpha);
        drawSide(canvas, high.x, low.z, high.x, high.z, low.y, high.y, tall, alpha);
        drawSide(canvas, high.x, high.z, low.x, high.z, low.y, high.y, tall, alpha);
        drawSide(canvas, low.x, high.z, low.x, low.z, low.y, high.y, tall, alpha);
        canvas.picture(ICE, new Vector3f(low.x, high.y, low.z), new Vector3f(high.x, high.y, low.z),
                new Vector3f(high.x, high.y, high.z), new Vector3f(low.x, high.y, high.z), 0, 0, 1, 1,
                SceneCanvas.WHITE, alpha);
    }

    private static void drawSide(SceneCanvas canvas, float x0, float z0, float x1, float z1, float bottom, float top,
            float tall, float alpha) {
        canvas.picture(ICE, new Vector3f(x0, top, z0), new Vector3f(x1, top, z1), new Vector3f(x1, bottom, z1),
                new Vector3f(x0, bottom, z0), 0, 0, 1, tall, SceneCanvas.WHITE, alpha);
    }
}
