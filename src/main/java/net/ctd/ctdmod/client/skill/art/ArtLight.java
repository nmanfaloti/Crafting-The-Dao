package net.ctd.ctdmod.client.skill.art;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.ctd.ctdmod.client.vfx.Spirit;
import net.ctd.ctdmod.skill.art.ArtColor;
import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;
import net.ctd.ctdmod.client.vfx.DragonBody;
import net.ctd.ctdmod.client.vfx.GoldenHand;
import net.ctd.ctdmod.client.vfx.GreatSwords;
import net.ctd.ctdmod.client.vfx.IronBrush;
import net.ctd.ctdmod.client.vfx.Hologram;
import net.ctd.ctdmod.client.vfx.TigerBody;
import net.ctd.ctdmod.client.vfx.WarPikes;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimation;
import net.ctd.ctdmod.client.combat.anim.CombatAnimations;
import net.ctd.ctdmod.combat.Fighter;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Paints the light of an art at places of the world, in blocks. */
public final class ArtLight {
    /** Parts of a circle. */
    private static final int AROUND = 40;
    /** Turns that a thin ring makes: the light is thin at both ends, that lie on each other. */
    private static final float TURNS = 1.25f;
    private static final float LIFT = 0.05f;
    private static final int KNOTS = 7;
    /** From there on the lighter model is enough, in blocks. */
    private static final float FAR = 28;
    /** The same for the trees, that are many, and the height of their model. */
    private static final float LIGHTER = 13;
    private static final float PLUM_HIGH = 8;
    /** Width of the model of a paw. */
    private static final float PAW_WIDE = 1.2f;
    /** Height of someone, in blocks. */
    public static final float BODY_HIGH = 1.875f;

    private final FxBrush fx;
    final LightBrush brush = new LightBrush(new Matrix4f());
    /** For those that paint with ink: it hides what is behind, so it comes before the light. */
    @Nullable
    private InkBrush ink;
    private final IronBrush iron = new IronBrush();
    private final List<Runnable> images = new ArrayList<>();

    ArtLight(FxBrush fx) {
        this.fx = fx;
    }

    /** 0 before a moment, 1 after it, in the given time. */
    public static float ramp(float t, float from, float length) {
        float k = Mth.clamp((t - from) / length, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** 1 at a moment, then fading away; 0 before. */
    public static float fade(float t, float from, float length) {
        return t < from ? 0 : Mth.clamp(1 - (t - from) / length, 0, 1);
    }

    /** Shown from a moment to another, coming and leaving in the given time. */
    public static float during(float t, float from, float until, float length) {
        return ramp(t, from, length) * (1 - ramp(t, until - length, length));
    }

    private Vector3f local(Vec3 at) {
        return fx.local(at);
    }

    // ------------------------------------------------------------------ on the ground

    public void ground(Light light, Vec3 at, float size, float turn, int rgb, float strength, int seed) {
        Vector3f p = local(at);
        brush.ground(light, p.x, p.y + LIFT, p.z, size, turn, rgb, strength, seed);
    }

    /** Lying from a place, along a way. @param up over the ground, in blocks */
    public void lying(Light light, Vec3 from, Vec3 way, float length, float half, float up, int rgb, float strength, int seed) {
        Vector3f along = way.toVector3f().mul(length / 2);
        Vector3f across = new Vector3f(way.toVector3f()).cross(0, 1, 0).mul(half);
        brush.quad(light, local(from).add(along).add(0, up + LIFT, 0), across, along, rgb, strength, seed);
    }

    /** As thin as a thread. */
    public void ring(Vec3 at, float radius, float wide, int rgb, float strength) {
        if (strength < 0.01f) {
            return;
        }
        Vector3f middle = local(at).add(0, LIFT, 0);
        Vector3f[] edge = new Vector3f[AROUND + 1];
        for (int i = 0; i <= AROUND; i++) {
            float angle = Mth.TWO_PI * TURNS * i / AROUND;
            edge[i] = new Vector3f(middle).add(radius * Mth.cos(angle), 0, radius * Mth.sin(angle));
        }
        brush.ribbon(Light.CUT, edge, along -> wide, rgb, along -> strength, true, 0);
    }

    // ------------------------------------------------------------------ bodies
    /**
     * An image of someone, made of light, in a movement of their style. It is painted once all the light is.
     *
     * @param wind how far they are in getting ready for the blow, 0 to 1
     * @param cut  how far in the blow itself, 0 to 1
     * @param high in blocks
     */
    public void hologram(@Nullable LivingEntity body, String movement, float wind, float cut, Vec3 feet, Vec3 way, float high, int rgb, float shown) {
        CombatAnimation told = body == null || Fighter.of(body) == null || shown <= 0 ? null : CombatAnimations.get(Fighter.of(body).style() + "/" + movement);
        if (told == null) {
            return;
        }
        BodyPose pose = new BodyPose();
        told.sample(cut > 0 ? Mth.lerp(cut, told.cutFrom(), told.cutTo()) : wind * told.cutFrom(), pose);
        Matrix4f place = new Matrix4f().translation(local(feet)).rotateY((float) Math.atan2(-way.x, -way.z)).scale(high / BODY_HIGH);
        images.add(() -> {
            PoseStack stack = fx.pose();
            stack.pushPose();
            stack.mulPose(place);
            Hologram.draw(body, pose, stack, rgb, shown);
            stack.popPose();
        });
    }

    public InkBrush ink() {
        if (ink == null) {
            ink = new InkBrush(fx);
        }
        return ink;
    }

    /** Where it is all seen from. */
    public Vec3 eye() {
        return fx.camera();
    }

    /** All that was painted, then the images. */
    void finish() {
        iron.paint();
        if (ink != null) {
            ink.paint();
        }
        brush.paint();
        images.forEach(Runnable::run);
    }

    /** A tiger of Qi on the ground, looking along a way. Painted at once, under all the light. @param size how many times that of its model */
    public void tiger(Vec3 feet, Vec3 way, float size, TigerBody.Gait gait, int rgb, int eyes, float shown, int seed) {
        PoseStack stack = fx.pose();
        stack.pushPose();
        Vector3f foot = local(feet);
        stack.mulPose(new Matrix4f().translation(foot).rotateY((float) Math.atan2(-way.z, way.x)).rotateZ((float) Math.asin(Mth.clamp(way.y, -1, 1))).scale(size));
        TigerBody.render(stack, fx.buffers(), gait, foot.lengthSquared() > FAR * FAR, rgb, eyes, shown, seed);
        stack.popPose();
        if (fx.buffers() instanceof MultiBufferSource.BufferSource now) {
            now.endBatch();
        }
    }

    /**
     * The paw of a giant tiger, painted at once, under all the light.
     *
     * @param sole  the middle of what it stands on
     * @param raise how far its claws are lifted, in radians
     * @param wide  in blocks
     */
    public void paw(Vec3 sole, Vec3 way, float raise, float wide, int rgb, float shown) {
        Vector3f at = local(sole);
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.mulPose(new Matrix4f().translation(at).rotateY((float) Math.atan2(-way.z, way.x)).rotateZ(raise).scale(wide / PAW_WIDE));
        Spirit.render(Spirit.Shape.PAW, at.lengthSquared() > FAR * FAR, Spirit.Matter.FUR, stack, fx.buffers(), rgb, shown);
        stack.popPose();
        if (fx.buffers() instanceof MultiBufferSource.BufferSource now) {
            now.endBatch();
        }
    }

    /** An open hand of gold, painted at once, under all the light. See {@link GoldenHand#paint}. */
    public void hand(Vec3 at, Vec3 way, Vec3 fingers, float half, boolean right, int rgb, float shown) {
        if (shown > 0.01f) {
            GoldenHand.paint(fx, local(at), way.toVector3f(), fingers.toVector3f(), half, right, rgb, shown);
        }
    }

    /** The same with its fingers apart. */
    public void spreadHand(Vec3 at, Vec3 way, Vec3 fingers, float half, boolean right, int rgb, float shown) {
        if (shown > 0.01f) {
            GoldenHand.spread(fx, local(at), way.toVector3f(), fingers.toVector3f(), half, right, rgb, shown);
        }
    }

    /**
     * Spears of the Yang, painted at once, under all the light.
     *
     * @param foot  the origin of the model: see {@link WarPikes.Model}
     * @param along where the points look, of length 1
     * @param ahead what is before the model, as far as it is square to them
     * @param heat  how much the blades burn, 0 to 1
     */
    public void pikes(WarPikes.Model model, Vec3 foot, Vec3 along, Vec3 ahead, float size, int rgb, float heat, float shown) {
        if (shown > 0.01f) {
            Vector3f up = along.toVector3f();
            Vector3f front = ahead.toVector3f();
            front.fma(-front.dot(up), up).normalize();
            WarPikes.paint(fx, model, local(foot), up, front, size, rgb, heat, shown);
        }
    }

    /**
     * A great sword of the Namgung, painted at once, under all the light.
     *
     * @param point where its point is
     * @param grip  the way from its point to its grip, of length 1
     * @param wide  the way its guard goes, as far as it is square to them
     * @param heat  how much of its Qi runs over the blade, 0 to 1
     */
    public void greatSword(Vec3 point, Vec3 grip, Vec3 wide, float size, int rgb, float heat, float shown) {
        if (shown > 0.01f) {
            Vector3f up = grip.toVector3f();
            Vector3f across = wide.toVector3f();
            across.fma(-across.dot(up), up).normalize();
            GreatSwords.paint(fx, local(point), up, across, size, rgb, heat, shown);
        }
    }

    /**
     * A dragon of red lacquer and gold whose body follows a path, painted at once, under all the light.
     *
     * @param path  from the distance behind its snout, in blocks
     * @param thick share of its thickness that is left, from the same distance
     */
    public void dragon(Function<Float, Vec3> path, FloatUnaryOperator thick, float size, int rgb, int glow, float shown, int seed) {
        if (shown > 0.01f) {
            boolean far = local(path.apply(0f)).lengthSquared() > FAR * FAR;
            DragonBody.render(fx.pose(), fx.buffers(), behind -> local(path.apply(behind)), null, size, thick, far, Spirit.Matter.LACQUER, rgb, glow, Math.min(1, shown), seed);
            if (fx.buffers() instanceof MultiBufferSource.BufferSource now) {
                now.endBatch();
            }
        }
    }

    /** The eyes of a tiger that is not seen, slit by slit. @param open 0 to 1 */
    public void eyes(Vec3 feet, Vec3 way, float size, float open, int rgb, float shown) {
        Vec3 side = way.cross(new Vec3(0, 1, 0));
        Vec3 brow = feet.add(way.scale(TigerBody.JAWS * size)).add(0, TigerBody.HIGH * size, 0);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 in = brow.add(side.scale(s * 0.09 * size));
            Vec3 out = brow.add(side.scale(s * 0.34 * size)).add(0, 0.10 * size, 0);
            line(Light.PETAL, in, out, 0.13f * size * open, rgb, shown, 1);
            line(Light.CUT, in, out, 0.20f * size * open, 0xFFFFFF, 0.8f * shown, 2);
            facing(Light.STAR, in.lerp(out, 0.5), 0.42f * size * open, 0, rgb, 0.55f * shown, 3);
        }
    }

    /** A stalk of bamboo, painted at once, under all the light. @param lean in radians, 0 when it stands */
    public void stalk(Vec3 foot, Vec3 way, float lean, int high, float thick) {
        Vector3f at = local(foot);
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.mulPose(new Matrix4f().translation(at).rotateY((float) Math.atan2(-way.z, way.x)).rotateZ(-lean).scale(thick, 1, thick));
        for (int y = 0; y < high; y++) {
            int under = high - 1 - y;
            BlockState state = Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, 1)
                    .setValue(BambooStalkBlock.LEAVES, under < 3 ? BambooLeaves.LARGE : under < 6 ? BambooLeaves.SMALL : BambooLeaves.NONE);
            stack.pushPose();
            stack.translate(-0.5f, y, -0.5f);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, stack, fx.buffers(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            stack.popPose();
        }
        stack.popPose();
        if (fx.buffers() instanceof MultiBufferSource.BufferSource now) {
            now.endBatch();
        }
    }

    /** A plum tree in bloom, painted at once, under all the light. @param high in blocks @param open how far its flowers are, 0 to 1 */
    public void plum(Vec3 foot, float turn, float high, float open, ArtColor color, float shown, float time) {
        Vector3f at = local(foot);
        boolean far = at.lengthSquared() > LIGHTER * LIGHTER;
        PoseStack stack = fx.pose();
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        stack.mulPose(Axis.YP.rotation(turn));
        stack.scale(high / PLUM_HIGH, high / PLUM_HIGH, high / PLUM_HIGH);
        Spirit.render(Spirit.Shape.PLUM, far, Spirit.Matter.BARK, stack, fx.buffers(), color.deep(), shown);
        Spirit.render(Spirit.Shape.BLOSSOMS, far, Spirit.Matter.BLOOM, stack, fx.buffers(), color.deep(), open * shown, (point, normal) -> {
            float gust = Mth.sin(time * 0.08f + point.x * 0.6f + point.z * 0.4f + turn);
            point.add(0.06f * gust, 0.04f * Mth.sin(time * 0.13f + point.x * 2), 0.05f * gust);
        });
        stack.popPose();
        if (fx.buffers() instanceof MultiBufferSource.BufferSource now) {
            now.endBatch();
        }
    }

    /** Something solid from a place to another, under all the light. @param half its thickness at its start, and {@code end} at its end */
    public void bar(IronBrush.Matter matter, Vec3 from, Vec3 to, float half, float end, int sides, int rgb, float shown) {
        iron.bar(matter, local(from), local(to), half, end, sides, rgb, shown);
    }

    /** A solid sheet between two edges, from its root to its tip. */
    public void leaf(IronBrush.Matter matter, Vec3[] left, Vec3[] right, int rgb, float shown) {
        Vector3f[] a = new Vector3f[left.length];
        Vector3f[] b = new Vector3f[right.length];
        for (int i = 0; i < left.length; i++) {
            a[i] = local(left[i]);
            b[i] = local(right[i]);
        }
        iron.sheet(matter, a, b, rgb, shown);
    }

    /** A line of light through places, turned to the viewer. @param whole whether its ends are thin */
    public void path(Light light, Vec3[] places, float half, int rgb, float strength, boolean whole, int seed) {
        if (strength >= 0.01f) {
            Vector3f[] line = new Vector3f[places.length];
            for (int i = 0; i < places.length; i++) {
                line[i] = local(places[i]);
            }
            brush.ribbon(light, line, along -> half, rgb, along -> strength, whole, seed);
        }
    }

    // ------------------------------------------------------------------ in the air

    public void facing(Light light, Vec3 at, float size, float turn, int rgb, float strength, int seed) {
        brush.facing(light, local(at), size, turn, rgb, strength, seed);
    }

    /** Standing on a place, square to a way: the bottom of the light is on the ground. */
    public void standing(Light light, Vec3 foot, Vec3 way, float half, float high, int rgb, float strength, int seed) {
        Vector3f across = way.toVector3f().cross(0, 1, 0).mul(half);
        brush.quad(light, local(foot).add(0, high / 2, 0), across, new Vector3f(0, high / 2, 0), rgb, strength, seed);
    }

    /** Standing on a place, turned to the viewer. */
    public void upright(Light light, Vec3 foot, float half, float high, int rgb, float strength, int seed) {
        Vector3f p = local(foot);
        Vector3f across = new Vector3f(p.z, 0, -p.x);
        if (across.lengthSquared() > 1e-4f) {
            brush.quad(light, p.add(0, high / 2, 0), across.normalize(half), new Vector3f(0, high / 2, 0), rgb, strength, seed);
        }
    }

    /** In any plane. @param u from its middle to its right edge @param v to its top */
    public void quad(Light light, Vec3 at, Vec3 u, Vec3 v, int rgb, float strength, int seed) {
        brush.quad(light, local(at), u.toVector3f(), v.toVector3f(), rgb, strength, seed);
    }

    public void line(Light light, Vec3 from, Vec3 to, float half, int rgb, float strength, int seed) {
        brush.line(light, local(from), local(to), half, rgb, strength, seed);
    }

    public void pillar(Vec3 foot, float high, float half, int rgb, float strength) {
        line(Light.PILLAR, foot, foot.add(0, high, 0), half, rgb, strength, 1);
    }

    /** Lightning. @param crooked how far it strays, in blocks */
    public void bolt(Vec3 from, Vec3 to, float half, float crooked, int rgb, float strength, int seed) {
        if (strength < 0.01f) {
            return;
        }
        Vector3f a = local(from);
        Vector3f b = local(to);
        Vector3f[] knots = new Vector3f[KNOTS + 1];
        for (int i = 0; i <= KNOTS; i++) {
            float k = (float) i / KNOTS;
            float stray = i == 0 || i == KNOTS ? 0 : crooked;
            knots[i] = new Vector3f(a).lerp(b, k).add(stray * Mth.sin(seed * 3.1f + i * 5.3f), stray * 0.3f * Mth.sin(seed + i * 2.9f), stray * Mth.cos(seed * 1.7f + i * 4.1f));
        }
        brush.ribbon(Light.BOLT, knots, along -> half, rgb, along -> strength, false, seed);
        brush.ribbon(Light.CUT, knots, along -> half * 0.35f, 0xFFFFFF, along -> strength, true, seed);
    }

    /** A wall round a vertical axis: see {@link LightBrush#round}. */
    public void round(Light light, Vec3 foot, float high, LightBrush.Along radius, int rgb, float strength, int seed) {
        brush.round(light, local(foot), high, radius, up -> new Vector3f(), rgb, strength, seed);
    }

    public void leaning(Light light, Vec3 foot, float high, LightBrush.Along radius, java.util.function.Function<Float, Vector3f> lean, int rgb, float strength, int seed) {
        brush.round(light, local(foot), high, radius, lean, rgb, strength, seed);
    }

    /**
     * An arc drawn by an edge around a place.
     *
     * @param u where the angle 0 is @param v where that of a quarter turn is @param from and to in radians, the brightest at the end
     */
    public void sweep(Vec3 centre, Vec3 u, Vec3 v, float inner, float outer, float from, float to, int rgb, float strength, int seed) {
        brush.sweep(local(centre), u.toVector3f(), v.toVector3f(), inner, outer, from, to, rgb, strength, seed);
    }

    /** A whole sheet between two edges, the brightest at the last points. */
    public void sheet(Light light, Vec3[] inner, Vec3[] outer, int rgb, float strength, int seed) {
        Vector3f[] a = new Vector3f[inner.length];
        Vector3f[] b = new Vector3f[outer.length];
        for (int i = 0; i < inner.length; i++) {
            a[i] = local(inner[i]);
            b[i] = local(outer[i]);
        }
        brush.trail(light, a, b, rgb, strength, seed);
    }
}
