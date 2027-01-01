package net.ctd.ctdmod.client.skill.art.paint;

import static net.ctd.ctdmod.client.skill.art.ArtLight.fade;
import static net.ctd.ctdmod.client.skill.art.ArtLight.ramp;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.UP;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.aside;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.burst;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.scatter;
import static net.ctd.ctdmod.client.skill.art.paint.Touches.up;

import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.skill.art.ArtLight;
import net.ctd.ctdmod.client.skill.art.ArtScene;
import net.ctd.ctdmod.client.vfx.GreatSwords;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the great swords of the Namgung do: fall, stay planted, topple, break. */
final class SkySwords {
    /** How deep one goes in the ground, as a share of its size. */
    static final float DEEP = 0.85f;
    private static final float BACK = 0.10f;
    private static final float LAID = 88 * Mth.DEG_TO_RAD;
    private static final float FALLS = 5;
    /** Ticks it takes to turn its edge, and how high it lies once it cut the ground, as a share of its size. */
    private static final float TURNS = 7;
    private static final float LIES = 0.30f;
    private static final float SHARDS = 9;

    private SkySwords() {
    }

    /** One that falls on its mark, for as long as it did not strike, and the light of its blow. @param from how high it appears, in blocks */
    static void falls(ArtScene scene, ArtLight light, Mark mark, float time, float size, float from) {
        float left = mark.at() - time;
        float shown = ramp(time, mark.from(), 5);
        float down = Mth.clamp(1 - left / FALLS, 0, 1);
        Vec3 point = up(mark.place(), from * (1 - down * down) - DEEP * size * down);
        light.greatSword(point, UP, mark.way(), size, scene.deep(), 0.8f, shown);
        if (down > 0) {
            light.line(Light.CUT, up(point, GreatSwords.HIGH * size), up(point, (GreatSwords.HIGH + 5) * size), 0.55f * size, scene.deep(), down, mark.index());
        }
    }

    /** One that stands where it fell. @param since ticks @param heat what is left of its Qi */
    static void stands(ArtScene scene, ArtLight light, Vec3 foot, Vec3 wide, float size, float since, float heat, float shown) {
        float shakes = 0.05f * fade(since, 0, 9) * Mth.sin(since * 2.6f);
        Vec3 grip = UP.add(wide.scale(shakes)).normalize();
        light.greatSword(foot.subtract(grip.scale(DEEP * size)), grip, wide, size, scene.deep(), Math.max(heat, fade(since, 0, 14)), shown);
    }

    /** One that topples along the way of its mark: it turns its edge to them, leans back a little, then all of it comes down, edge first. @param stood the way its guard went until then */
    static void topples(ArtScene scene, ArtLight light, Mark mark, Vec3 stood, float time, float size, float shown) {
        float told = ramp(time, mark.from(), mark.at() - mark.from() - FALLS);
        float down = Mth.clamp(1 - (mark.at() - time) / FALLS, 0, 1);
        float lean = -BACK * told * (1 - down) + LAID * down * down * down;
        Vec3 grip = UP.scale(Mth.cos(lean)).add(mark.way().scale(Mth.sin(lean)));
        // once it lies, it lies on the ground
        Vec3 point = mark.place().subtract(grip.scale(DEEP * size * (1 - down))).add(0, LIES * size * down, 0);
        Vec3 edge = mark.way().scale(Mth.cos(lean)).subtract(UP.scale(Mth.sin(lean)));
        Vec3 before = stood.dot(mark.way()) < 0 ? stood.reverse() : stood;
        light.greatSword(point, grip, before.lerp(edge, ramp(time, mark.from(), TURNS)), size, scene.deep(), 0.35f + 0.65f * told, shown);
        float since = time - mark.at();
        if (since >= 0) {
            float flash = fade(since, 0, 10);
            light.lying(Light.CUT, mark.place(), mark.way(), mark.length(), mark.size() * 1.6f, 0.08f, scene.bright(), flash, mark.index());
            light.lying(Light.RIFT, mark.place(), mark.way(), mark.length(), mark.size() * 1.3f, 0.04f, scene.deep(), shown, mark.index());
            for (int i = 1; i <= 3; i++) {
                burst(scene, light, mark.place().add(mark.way().scale(mark.length() * i / 3.4)), mark.size() * 1.5f, since, i);
            }
        }
    }

    /** One that breaks: its pieces fly away along what broke it. */
    static void breaks(ArtScene scene, ArtLight light, Vec3 foot, Vec3 way, float size, float since, int seed) {
        float shown = since < 0 ? 0 : 1 - ramp(since, 2, SHARDS);
        for (int i = 0; i < 7 && shown > 0.01f; i++) {
            float high = GreatSwords.HIGH * size * (i + 0.5f) / 7;
            float side = ((i * 37 + seed * 17) % 11 - 5) / 5f;
            Vec3 at = up(foot, high).add(way.scale((0.35 + 0.08 * i) * since)).add(aside(way).scale(0.22 * side * since)).add(0, 0.10 * since - 0.035 * since * since, 0);
            Vec3 lies = way.scale(Mth.sin(since * 0.5f + i)).add(0, Mth.cos(since * 0.5f + i), 0).scale(0.45 * size);
            light.line(Light.SHARD, at.subtract(lies), at.add(lies), 0.26f * size, i % 2 == 0 ? scene.bright() : scene.deep(), shown, seed + i);
        }
    }

    /** The sound and the dust of one that strikes the ground. */
    static void strikes(ArtScene scene, Vec3 at, float size) {
        scene.sound(at, SoundEvents.ANVIL_LAND, 0.5f + 0.4f * size, Math.max(0.5f, 1.1f - 0.25f * size));
        scene.sound(at, SoundEvents.TRIDENT_THUNDER.value(), 0.5f * size, Math.max(0.5f, 1.4f - 0.2f * size));
        scene.quake(at, 1.3f * size);
        scene.tremble(Math.min(1, 0.22f * size));
        scatter(scene, at, size, Math.round(8 + 5 * size), 0.35);
    }
}
