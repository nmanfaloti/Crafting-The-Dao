package net.ctd.ctdmod.client.forge.weapon;

import net.minecraft.resources.ResourceLocation;
import net.ctd.ctdmod.forge.trial.Heating;
import net.ctd.ctdmod.forge.ForgeFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.client.vfx.LateBuffers;
import net.ctd.ctdmod.client.flame.FlamePainter;
import net.ctd.ctdmod.CTDMod;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.systems.RenderSystem;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.ForgingScreen;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.forge.ForgeFxPayload;
import net.ctd.ctdmod.forge.ForgingGame;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeStationBlock;
import net.ctd.ctdmod.forge.ForgeStationEntity;
import net.ctd.ctdmod.forge.trial.Pouring;
import net.ctd.ctdmod.forge.trial.Quenching;
import net.ctd.ctdmod.forge.trial.Shaping;
import net.ctd.ctdmod.forge.trial.Trial;
import net.ctd.ctdmod.forge.trial.Veins;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What the world sees while a weapon is forged: a circle of light opens under the hearth, where the metals melt into one drop;
 * on the anvil it is poured in a mould of Qi, the piece glows under the hammer, then stands up among the five elements; it is plunged in the water, and is born. Everything is drawn
 * from the state of the station; it lives as long as someone forges there.
 */
public final class ForgeScene implements WorldEffect {
    private static final Map<BlockPos, ForgeScene> RUNNING = new HashMap<>();
    /** Top of the anvil, of the hearth, and of the water. */
    public static final float TOP = 13 / 16f;
    private static final float HEARTH = 1.1f;
    private static final float WATER = 11 / 16f;
    /** How deep the blade goes in the water, and how high it waits over it. */
    private static final float DIP = 0.62f;
    private static final float OVER_WATER = 0.98f;
    private static final float DIP_MILLIS = 260;
    private static final float SEAL = 2.3f;
    private static final int EMBER = 0xFF7A1E;
    private static final int FADE = 12;
    private static final int OPENING = 14;
    private static final float DROP_HEIGHT = 0.62f;
    private static final float POUR_HEIGHT = 0.52f;
    /** Burns when neither the place nor the smith has a better one. */
    private static final ResourceLocation ORDINARY = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "ordinary");
    private static final int EMBERS = 12;
    /** Ticks before the finished weapon breaks out of its crust. */
    public static final int REVEAL = 18;
    /** Length of the piece on the anvil, in blocks, and how much it leans towards the smith, in radians. */
    private static final float PIECE = 1.35f;
    private static final float LEAN = 0.6f;
    private static final int GOOD = 0xFFC24A;
    private static final int LURE = 0xD02020;
    private static final int NOW = 0xBFF4FF;
    private static final float RING = 0.075f;
    /** The circles are drawn nearer to the eye, so that neither the anvil nor the hammer hides them. */
    private static final float NEARER = 0.5f;

    private final ForgeStationEntity anvil;
    private final float top;
    /** The ground, seen from the top. */
    private final float ground;
    private final Vec3 origin;
    private final float yaw;
    private Stage stage;
    private int weapon;
    private int age;
    /** Since the current stage began. */
    private int since;
    private int leaving;
    /** Good gestures in the current stage. */
    private int done;
    private int struck = -100;
    private int color = EMBER;
    private float quality = 1;
    /** Colour of the fire that melts the metal. */
    private final int fire;
    /** How far the piece is turned over, 0 to 1, and when it was drawn last. */
    private float over;
    private long drawn;
    /** How deep the blade is in the water, 0 to 1. */
    private float dipped;
    private long dippedAt;
    /** Where the smith sees each place of the piece on their screen, 0 to 1. */
    private static Vector3f[] seen = {};

    private ForgeScene(ForgeStationEntity anvil) {
        this.anvil = anvil;
        this.top = top(anvil);
        this.ground = 0.03f - top;
        this.origin = Vec3.atBottomCenterOf(anvil.getBlockPos()).add(0, top, 0);
        this.yaw = anvil.getBlockState().getValue(ForgeStationBlock.FACING).toYRot();
        this.stage = anvil.stage();
        this.weapon = anvil.weapon();
        this.fire = anvil.flame().map(burning -> burning.flame().value().color()).orElse(EMBER);
    }

    /** Height of what is worked on at a station. */
    public static float top(ForgeStationEntity station) {
        return station.getBlockState().is(Forge.FORGE_HEARTH.get()) ? HEARTH : station.getBlockState().is(Forge.QUENCHING_TROUGH.get()) ? WATER : TOP;
    }

    /** Called while a station where someone forges is seen. */
    public static void watch(ForgeStationEntity anvil) {
        if (!RUNNING.containsKey(anvil.getBlockPos())) {
            ForgeScene scene = new ForgeScene(anvil);
            RUNNING.put(anvil.getBlockPos(), scene);
            WorldEffects.add(scene);
        }
    }

    /** A gesture of the smith. */
    public static void onFx(ForgeFxPayload payload) {
        ForgeScene scene = RUNNING.get(payload.pos());
        if (scene != null) {
            scene.color = payload.color();
            scene.struck = scene.age;
            scene.quality = payload.event() == ForgingGame.Event.DONE ? payload.danger() : scene.quality;
            scene.done += payload.event().ordinal() < 2 ? 1 : 0;
        }
    }

    /** Where the work floats in the scene closest to a place, null without any. */
    @Nullable
    public static Vec3 nearest(Vec3 to) {
        ForgeScene scene = closest(to);
        return scene == null ? null : scene.origin.add(0, scene.stage == Stage.POURING || scene.stage == Stage.QUENCHING ? 0.35 : scene.lies() ? 0.15 : scene.stage == Stage.OVER ? 1.15 : 0.75, 0);
    }

    @Nullable
    private static ForgeScene closest(Vec3 to) {
        return RUNNING.values().stream().min(Comparator.comparingDouble(scene -> scene.origin.distanceToSqr(to))).orElse(null);
    }

    /** Whether the piece lies on the anvil. */
    private boolean lies() {
        return stage == Stage.POURING || stage == Stage.SHAPING || stage == Stage.CHOICE;
    }

    /** How much narrower the smith sees, to be near the work. */
    public static float zoom(Vec3 eye) {
        ForgeScene scene = closest(eye);
        return scene == null ? 1 : scene.lies() && scene.stage != Stage.POURING ? 0.55f : 0.85f;   // the flame pours from above
    }

    /** Degrees between the work and the middle of the screen: nothing hides the finished weapon, and the water must be seen. */
    public static float under(Vec3 eye) {
        ForgeScene scene = closest(eye);
        return scene == null ? 20 : scene.stage == Stage.OVER ? 4 : scene.stage == Stage.QUENCHING ? 17 : 20 * zoom(eye);
    }

    /** From the middle of the anvil to a place of the piece (0 the handle, 1 the tip), in the same direction as on the board. */
    public static float across(float along) {
        return (along - 0.5f) * PIECE;
    }

    /** The same in the world, for a gesture; nothing while the piece does not lie on the anvil. */
    public static Vec3 along(ForgeFxPayload payload) {
        ForgeScene scene = RUNNING.get(payload.pos());
        return scene == null || !scene.lies() ? Vec3.ZERO : new Vec3(across(payload.along()), 0, 0).yRot(-scene.yaw * Mth.DEG_TO_RAD);
    }

    /** The place of the piece whose circle is under the mouse, or -1. Everything from 0 to 1. */
    public static int placeAt(double x, double y, double screenRatio) {
        int best = -1;
        double least = 0.06;
        for (int i = 0; i < seen.length; i++) {
            double far = seen[i] == null ? 1 : Math.hypot((seen[i].x - x) * screenRatio, seen[i].y - y);
            if (far < least) {
                least = far;
                best = i;
            }
        }
        return best;
    }

    /** The flame under the nearest work, or nothing. */
    public static Optional<Component> flame(Vec3 eye) {
        ForgeScene scene = closest(eye);
        return scene == null ? Optional.empty() : scene.anvil.flame().map(burning -> AlchemyFlame.displayName(burning.flame()));
    }

    /** The element of the nearest work, or nothing. */
    public static Optional<ForgeElement> element(Vec3 eye) {
        ForgeScene scene = closest(eye);
        return scene == null ? Optional.empty() : scene.anvil.element();
    }

    /** How many metals are melted already. */
    public static int melted(ForgeStationEntity anvil) {
        ForgeScene scene = RUNNING.get(anvil.getBlockPos());
        return scene == null || scene.stage != Stage.MELTING ? 0 : (int) (scene.melted() * anvil.contents().size() + 0.01f);
    }

    @Override
    public void tick() {
        age++;
        since++;
        if (anvil.isRemoved() || anvil.stage() == null) {
            leaving++;
        } else if (anvil.stage() != stage) {
            stage = anvil.stage();
            weapon = anvil.weapon();
            since = 0;
            done = 0;
        }
        if (isOver()) {
            RUNNING.remove(anvil.getBlockPos(), this);
        }
    }

    @Override
    public boolean isOver() {
        return leaving >= FADE || anvil.getLevel() == null;
    }

    @Override
    public Vec3 center() {
        return origin;
    }

    @Override
    public double reach() {
        return ForgeFxPayload.RADIUS;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float t = since + partialTick;
        float shown = Math.min(1, time / OPENING) * Math.max(0, 1 - (leaving + (leaving > 0 ? partialTick : 0)) / FADE);
        float pulse = Math.max(0, 1 - (time - struck) / 12);
        Matrix4f frame = new Matrix4f().translate(fx.local(origin)).rotateY(-yaw * Mth.DEG_TO_RAD);
        LightBrush b = new LightBrush(frame);
        seen = stage == Stage.SHAPING ? seen : new Vector3f[0];
        seal(b, time, shown, pulse);
        switch (stage) {
            case MELTING -> melt(b, fx, t, shown, pulse);
            case POURING -> pour(b, time, t, shown);
            case SHAPING -> rings(b, frame);
            case VEINS -> elements(b, time, t, shown, pulse);
            case QUENCHING -> quench(b, fx, time, shown);
            case OVER -> birth(b, frame, fx, t, shown);
            default -> { }
        }
        weapon(frame, time, t, shown, pulse);
        b.paint();
    }

    /** Opens under the anvil, brighter at each blow, with embers rising from its rim. */
    private void seal(LightBrush b, float time, float shown, float pulse) {
        float open = 1 - (1 - shown) * (1 - shown);
        b.ground(Light.SEAL, 0, ground, 0, SEAL * (0.5f + 0.5f * open), color, shown * (0.55f + 0.45f * pulse), 0);
        for (int i = 0; i < EMBERS; i++) {
            float way = Mth.frac(time / 60 + i * 0.382f);
            float angle = i * 2.4f + way * 0.8f;
            Vector3f at = LightBrush.v(Mth.cos(angle) * SEAL * 0.95f, ground + 1.9f * way, Mth.sin(angle) * SEAL * 0.95f);
            b.facing(Light.SPARK, at, 0.10f, 0, color, shown * Mth.sin(way * Mth.PI), i);
        }
    }

    /** How much of the metals has melted, 0 to 1; those who only watch guess it from the gestures. */
    private float melted() {
        Heating.View view = played(Heating.View.class);
        return view == null ? Math.min(1, done / 24f) : view.heat();
    }

    /** The metals melt in the flame, which {@link #burn} draws. */
    private void melt(LightBrush b, FxBrush fx, float t, float shown, float pulse) {
        fx.facing(Effect.SWIRL, origin.add(0, DROP_HEIGHT, 0), 1.9f, fire, 0.45f * shown, 3);
        float melted = melted();
        b.facing(Light.LIQUID, LightBrush.v(0, DROP_HEIGHT + 0.04f * Mth.sin(t * 0.12f), 0), 0.12f + 0.42f * melted + 0.05f * pulse, 0, fire, melted > 0 ? shown : 0, 0);
        b.facing(Light.STAR, LightBrush.v(0, DROP_HEIGHT, 0), 0.9f * pulse, t * 0.03f, fire, shown * pulse, 1);
    }

    /**
     * The flame of the smith over the anvil: it grows with each metal and with the heat, then leans over the mould and is spent as
     * the metal runs. Drawn as in the braziers.
     *
     * @param pose in the middle of the anvil, on the ground, not turned
     */
    public static void burn(ForgeStationEntity anvil, float partialTick, PoseStack pose) {
        ForgeScene scene = RUNNING.get(anvil.getBlockPos());
        if (scene == null || scene.stage != Stage.MELTING && scene.stage != Stage.POURING) {
            return;
        }
        float t = scene.since + partialTick;
        Vector3f foot = new Vector3f(0, scene.top - (scene.stage == Stage.MELTING ? 0.15f : 0), 0);
        float size;
        if (scene.stage == Stage.MELTING) {
            float beat = Math.max(0, 1 - (scene.age + partialTick - scene.struck) / 8);
            size = (0.42f + 0.28f * scene.melted() + 0.10f * beat) * Math.min(1, t / 16);
        } else {
            float fill = scene.poured(t);
            size = (0.44f - 0.24f * fill) * Mth.clamp((1 - fill) * 12, 0, 1);
            foot.add(across(fill) * Math.min(1, t / 14), POUR_HEIGHT - 0.2f * size, 0);
        }
        foot.rotateY(-scene.yaw * Mth.DEG_TO_RAD);
        AlchemyFlame flame = anvil.flame().map(burning -> burning.flame().value())
                .orElseGet(() -> anvil.getLevel().registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).get(ORDINARY));
        if (flame != null && size > 0.02f) {
            FlamePainter.burning(flame, FlamePainter.upright(pose, LateBuffers.get(), foot.x, foot.y, foot.z), size,
                    anvil.flame().map(ForgeFlame.Burning::power).orElse(1f), 1, anvil.getBlockPos().hashCode() & 0x7F);
        }
    }

    /** The five elements turn around the weapon; a thread of light joins those already awake. */
    private void elements(LightBrush b, float time, float t, float shown, float pulse) {
        ForgeElement[] all = ForgeElement.values();
        Veins.View view = played(Veins.View.class);
        int lit = view == null ? done : view.done();
        Vector3f[] places = new Vector3f[all.length];
        float far = 0.95f * Math.min(1, t / 14);
        for (int i = 0; i < all.length; i++) {
            float angle = time * 0.05f + i * Mth.TWO_PI / all.length;
            places[i] = LightBrush.v(far * Mth.cos(angle), 0.85f + 0.25f * Mth.sin(angle * 2 + time * 0.03f), far * Mth.sin(angle));
        }
        for (int i = 0; i < all.length; i++) {
            boolean awake = i < lit;
            b.facing(Light.STAR, places[i], awake ? 0.42f : 0.24f, time * 0.03f, all[i].color(), shown * (awake ? 1 : 0.55f), i);
            if (awake) {
                b.line(Light.CUT, places[i], LightBrush.v(0, 0.85f, 0), 0.10f, all[i].color(), 0.8f * shown, i);
                b.line(Light.CUT, places[i], places[(view != null && view.defeating() ? all[i].defeats() : all[i].feeds()).ordinal()], 0.08f, all[i].color(), 0.6f * shown, i);
            }
        }
        b.ground(Light.TAIJI, 0, 0.06f, 0, 0.55f, time * 0.06f, color, 0.8f * shown, 0);
        pillar(b, LightBrush.v(0, 1.0f, 0), 0.55f, 1.0f, color, (0.35f + 0.5f * pulse) * shown);
    }

    /** Rings run over the water where the blade goes in, drops are thrown up, and steam rises as long as it is hot. */
    private void quench(LightBrush b, FxBrush fx, float time, float shown) {
        Quenching.View bath = played(Quenching.View.class);
        int water = ForgeElement.WATER.color();
        float hot = bath == null ? 0.5f : Math.max(bath.edge(), bath.back());
        for (int i = 0; i < 3; i++) {
            float way = Mth.frac(time / 26 + i / 3f);
            b.ground(Light.SHOCK, 0, 0.02f + 0.004f * i, 0, 0.12f + 0.36f * way, water, 0.9f * dipped * shown * (1 - way), i);
        }
        b.ground(Light.STAR, 0, 0.03f, 0, 0.5f, EMBER, 0.8f * hot * (0.25f + 0.75f * dipped) * shown, 3);
        for (int i = 0; i < 16 * dipped * (0.3f + hot); i++) {
            float life = Mth.frac(time / 13 + i * 0.382f);
            float way = i * 2.4f;
            Vector3f at = LightBrush.v((0.1f + 0.4f * life) * Mth.cos(way), 0.9f * life * (1.1f - life) * (0.5f + hot), (0.1f + 0.4f * life) * Mth.sin(way));
            b.facing(Light.SPARK, at, 0.05f, 0, 0xCFF2FF, shown * (1 - life), i);
        }
        float steam = 0.15f + 0.85f * dipped * hot;
        for (int i = 0; i < 6; i++) {
            float way = Mth.frac(time / 40 + i / 6f);
            fx.facing(Effect.MIST, origin.add((0.15 + 0.4 * way) * Math.cos(i * 2.4), 0.1 + 1.4 * way, (0.15 + 0.4 * way) * Math.sin(i * 2.4)), 0.35f + 0.8f * way, 0xE6F1F6,
                    0.8f * steam * shown * Mth.sin(way * Mth.PI), i);
        }
    }

    /** Lying on the anvil, its flat side towards the smith. */
    private static Matrix4f lying(Matrix4f frame) {
        return new Matrix4f(frame).translate(0, 0.12f, 0).rotateX(-LEAN).rotateY(-Mth.HALF_PI).rotateX(-Mth.HALF_PI).scale(PIECE);
    }

    /** What the smith who plays here sees on their screen, null for the others. */
    @Nullable
    private <V extends Trial.View> V played(Class<V> kind) {
        return Minecraft.getInstance().screen instanceof ForgingScreen screen && this == closest(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition())
                && kind.isInstance(screen.trial()) ? kind.cast(screen.trial()) : null;
    }

    /** How much of the mould is full; those who only watch see it fill slowly. */
    private float poured(float t) {
        Pouring.View view = played(Pouring.View.class);
        return view == null ? Math.min(1, t / 240) : view.fill();
    }

    /** The metal runs from the flame in the mould, up to where the metal has come. */
    private void pour(LightBrush b, float time, float t, float shown) {
        Pouring.View view = played(Pouring.View.class);
        float fill = poured(t);
        float flow = view == null ? 0.5f : view.flow();
        float x = across(fill);
        Vector3f drop = LightBrush.v(x * Math.min(1, t / 14), POUR_HEIGHT, 0);
        if (flow > 0.04f) {
            Vector3f[] stream = new Vector3f[9];
            for (int i = 0; i < stream.length; i++) {
                float k = i / 8f;
                stream[i] = LightBrush.v(drop.x + 0.012f * Mth.sin(time * 0.9f + 5 * k), Mth.lerp(k * k, drop.y, 0.14f), 0);
            }
            float width = 0.02f + 0.10f * flow;
            b.ribbon(Light.PILLAR, stream, k -> width * (1.5f - 0.5f * k), fire, k -> shown, true, 1);
            b.ribbon(Light.PILLAR, stream, k -> 0.5f * width, 0xFFE9A0, k -> shown, true, 2);
            b.facing(Light.STAR, LightBrush.v(x, 0.16f, 0.02f), 0.16f + 0.35f * flow, time * 0.05f, 0xFFB050, shown, 3);
        }
        boolean over = view != null && view.over();
        for (int i = 0; i < (over ? 14 : 5); i++) {                               // what splashes, more when it runs over
            float life = Mth.frac(time / 11 + i * 0.382f);
            float way = i * 2.4f;
            float far = (over ? 0.55f : 0.22f) * life;
            Vector3f at = LightBrush.v(x + far * Mth.cos(way), 0.16f + (over ? 0.5f : 0.25f) * life * (1.2f - 1.6f * life), far * Mth.sin(way));
            b.facing(Light.SPARK, at, 0.05f, 0, over ? 0xFF4A20 : 0xFFC060, flow > 0.04f ? shown * (1 - life) : 0, i);
        }
    }

    /** Circles close on the metal, gold where a blow is wanted; the thin one is where they must be when the hammer falls. */
    private void rings(LightBrush b, Matrix4f frame) {
        Shaping.View view = played(Shaping.View.class);
        if (view == null) {
            seen = new Vector3f[0];
            return;
        }
        Matrix4f back = new Matrix4f(frame).invert();
        Matrix4f screen = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
        Matrix4f pose = lying(frame);
        int places = view.target().length;
        seen = new Vector3f[places];
        for (Shaping.Ring ring : view.rings()) {
            Vector3f at = pose.transformPosition(new Vector3f(0, (ring.place() + 0.5f) / places - 0.5f, 0));
            Vector3f on = screen.transformProject(new Vector3f(at));
            seen[ring.place()] = new Vector3f(0.5f + 0.5f * on.x, 0.5f - 0.5f * on.y, 0);
            Vector3f place = back.transformPosition(at.mul(NEARER));
            float left = ring.left() + 1 - ((ForgingScreen) Minecraft.getInstance().screen).sinceState();
            float born = Mth.clamp((view.life() - left) / 5, 0, 1);
            float gone = Mth.clamp(1 + left / 5, 0, 1);
            int rgb = view.guided() && !view.asks(ring.place()) ? LURE : Math.abs(left) <= view.perfect() + 0.5f ? NOW : GOOD;
            float strength = born * gone * (view.ready() ? 1 : 0.6f);
            float size = RING * NEARER;
            b.facing(Light.RING, place, size, 0, rgb, strength, 0);
            b.facing(Light.RING, place, size * (1 + 2.2f * Math.max(0, left) / view.life()), 0, rgb, strength, 0);
            if (rgb == NOW) {
                b.facing(Light.STAR, place, 2.2f * size, 0, rgb, 0.7f * strength, ring.place());
            }
        }
    }

    /** Light is drawn in, the crust breaks, and the weapon rises in the light of its rank; the better it is, the more there is to see. */
    private void birth(LightBrush b, Matrix4f frame, FxBrush fx, float t, float shown) {
        int rank = SpiritWeaponItem.rank(weapon).ordinal();
        Vector3f middle = LightBrush.v(0, 1.15f, 0);
        float charge = Mth.clamp(t / REVEAL, 0, 1);
        if (charge < 1) {
            for (int i = 0; i < 36; i++) {
                float k = Mth.frac(charge * 2 + i * 0.382f);
                float way = i * 2.4f + k;
                float far = 2.4f * (1 - k) * (1 - k);
                Vector3f at = LightBrush.v(far * Mth.cos(way), middle.y + (1 - k) * 1.3f * Mth.sin(i * 1.7f), far * Mth.sin(way));
                b.line(Light.SPARK, new Vector3f(at).lerp(middle, -0.12f), at, 0.03f, color, charge * k, i);
            }
            b.facing(Light.STAR, middle, 0.3f + 0.9f * charge * charge, 0, color, charge, 2);
            return;
        }
        t -= REVEAL;
        float burst = Math.max(0, 1 - t / 16);
        float rise = Math.min(1, t / 5);
        float worth = Mth.clamp((quality - 0.3f) / 0.6f, 0.25f, 1);
        pillar(b, LightBrush.v(0, 2.4f + 0.5f * rank, 0), 0.35f + 0.13f * rank, 2.5f + 0.5f * rank, color, shown * rise * worth);
        b.facing(Light.STAR, middle, 0.9f + 2 * burst, 0, color, shown * (0.35f + 0.65f * burst), 2);
        for (int i = 0; i < 2 + rank; i++) {
            float wave = Mth.clamp((t - 5 * i) / 20, 0, 1);
            b.ground(Light.SHOCK, 0, ground + 0.02f * i, 0, 0.4f + (3 + 0.6f * rank) * wave, color, shown * (1 - wave) * (wave > 0 ? 1 : 0), i);
        }
        LightArt.sparks(b, middle, 40 + 20 * rank, 3 + rank, t / 20, 1.3f, color, 7);
        if (rank >= 2) {
            b.ground(Light.SIGIL, 0, ground + 0.03f, 0, (1.8f + 0.4f * rank) * rise, t * 0.02f, color, 0.8f * shown, 3);
        }
        if (rank >= 3) {
            for (int i = 0; i < 6; i++) {
                float way = i * Mth.TWO_PI / 6 + t * 0.015f;
                Vector3f foot = LightBrush.v(2.4f * Mth.cos(way), ground, 2.4f * Mth.sin(way));
                b.line(Light.PILLAR, foot, new Vector3f(foot).add(0, 3.2f * Mth.clamp((t - 2 * i) / 8, 0, 1), 0), 0.16f, color, 0.8f * shown, i);
            }
        }
        if (quality >= ForgingGame.MASTERPIECE) {                                 // a masterpiece: petals of gold
            whirl(b, Light.PETAL, 0, 0, 1.7f, 2.6f, 34, t / 20, 0.09f, 0xFFD070, 0xFFF4D0, shown * rise);
        } else if (quality < 0.6f) {
            for (int i = 0; i < 4; i++) {
                float k = Mth.frac(t / 40 + i * 0.25f);
                fx.facing(Effect.MIST, origin.add(0.3 * Math.cos(i * 2.4), 0.5 + k, 0.3 * Math.sin(i * 2.4)), 0.4f + 0.4f * k, 0x2A2024, 0.6f * shown * Mth.sin(k * Mth.PI), i);
            }
        }
        fx.facing(Effect.RAYS, origin.add(0, 1.15, 0), 3.2f, color, 0.6f * shown * worth, 2);
    }

    /** Widths of the piece at nine places: it bulges where it still has to be struck. */
    private static Matrix4f widths(Shaping.View view) {
        float[] all = new float[16];
        java.util.Arrays.fill(all, 1);
        for (int i = 0; i < 9; i++) {
            int place = Math.min(view.target().length - 1, i * view.target().length / 9);
            all[i] = Mth.clamp(1 + 0.24f * (view.heights()[place] - view.target()[place]), 0.45f, 2.2f);
        }
        return new Matrix4f().set(all);
    }

    /** The blade goes down in the water, or up, and makes itself heard. */
    private void dipTo(boolean under) {
        long now = Util.getMillis();
        float before = dipped;
        dipped = Mth.approach(dipped, under ? 1 : 0, Math.min(100, now - dippedAt) / DIP_MILLIS);
        dippedAt = now;
        if (before < 0.3f != dipped < 0.3f) {
            WorldEffects.sound(origin, under ? SoundEvents.GENERIC_SPLASH : SoundEvents.BUCKET_FILL, 0.5f, under ? 1.2f : 1.4f);
            if (under) {
                WorldEffects.sound(origin, SoundEvents.FIRE_EXTINGUISH, 0.7f, 0.7f);
            }
        }
    }

    private void turnTo(float side) {
        long now = Util.getMillis();
        over = Mth.approach(over, side, Math.min(100, now - drawn) / 350f);
        drawn = now;
    }

    private void weapon(Matrix4f frame, float time, float t, float shown, float pulse) {
        float light = WeaponClient.light(origin.add(0, 0.5, 0));
        Matrix4f pose = new Matrix4f(frame);
        switch (stage) {
            case POURING -> {
                pose = lying(frame);
                WeaponMeshes.drawForged(weapon, pose, light, 1, poured(t));
                WeaponMeshes.drawMould(weapon, pose, color, 0.35f * shown);
            }
            case SHAPING, CHOICE -> {                          // it cools while it takes its shape
                Shaping.View view = played(Shaping.View.class);
                float heat = view == null ? 0.62f : 0.12f + 0.75f * view.heat();
                turnTo(view != null && view.back() ? 1 : 0);
                float lift = 0.25f * Mth.sin(over * Mth.PI);
                Matrix4f piece = lying(frame.translate(0, lift, 0, new Matrix4f())).rotateY(Mth.PI * over);
                WeaponMeshes.drawForged(weapon, piece, light, Math.min(1, heat + 0.3f * pulse), 1, view == null ? null : widths(view), view == null ? 0 : 0.022f * view.bend());
            }
            case VEINS -> {
                float up = Mth.clamp(t / 20, 0, 1);
                pose.translate(0, 0.1f + 0.85f * up * (2 - up) + 0.03f * Mth.sin(time * 0.1f), 0).rotateY(time * 0.05f).scale(1.45f);
                WeaponMeshes.drawForged(weapon, pose, light, 0.42f + 0.4f * pulse, 1);
            }
            case QUENCHING -> {
                Quenching.View bath = played(Quenching.View.class);
                turnTo(bath != null && bath.turned() ? 1 : 0);
                dipTo(bath == null ? Mth.sin(time * 0.1f) > 0 : bath.under());
                float ease = dipped * dipped * (3 - 2 * dipped);
                pose.translate(0, OVER_WATER - DIP * ease + 0.02f * Mth.sin(time * 0.15f), 0).rotateY(bath == null ? time * 0.03f : Mth.PI * over).rotateX(Mth.PI).scale(1.45f);
                WeaponMeshes.drawForged(weapon, pose, light, bath == null ? Math.max(0.08f, 0.75f - t / 260) : 0.08f + 0.67f * (bath.edge() + bath.back()) / 2, 1);
            }
            case OVER -> {
                float up = Mth.clamp(t / REVEAL, 0, 1);
                float after = Math.max(0, t - REVEAL);
                float shiver = 0.02f * up * (after > 0 ? 0 : 1) * Mth.sin(t * 5);
                float spin = 0.05f * t + 9 * (1 - (float) Math.exp(-after / 12));  // thrown round by the burst, then slower
                pose.translate(shiver, 0.75f + 0.4f * up * (2 - up), 0).rotateY(spin).scale(1.55f * Math.max(0.01f, shown));
                float heat = after > 0 ? Math.max(0, 1 - after / 14) : 0.1f + 0.9f * up;
                WeaponMeshes.drawForged(weapon, pose, 1, heat, 1);
            }
            default -> { }
        }
    }

    /** A column of light that stands. */
    private static void pillar(LightBrush b, Vector3f at, float halfWidth, float halfHeight, int rgb, float strength) {
        b.line(Light.PILLAR, new Vector3f(at).sub(0, halfHeight, 0), new Vector3f(at).add(0, halfHeight, 0), halfWidth, rgb, strength, 0);
    }

    /** Leaves, petals or embers carried round and up by the wind. */
    private static void whirl(LightBrush b, Light light, float x, float z, float radius, float height, int count, float t, float size, int rgb, int second, float strength) {
        for (int i = 0; i < count; i++) {
            float at = (t * Modele.alea(i, 0.25f, 0.5f) + Modele.alea(i + 60)) % 1;
            float w = i * 2.399f + t * Modele.alea(i + 20, 1.2f, 2.6f);
            float r = radius * Modele.alea(i + 40, 0.25f, 1) * (0.7f + 0.3f * at);
            Vector3f p = LightBrush.v(x + r * Mth.cos(w), 0.2 + height * at, z + r * Mth.sin(w));
            float s = size * Modele.alea(i + 5, 0.6f, 1.3f);
            Vector3f q = new Vector3f(p).add(s * Mth.cos(w + 1.9f + i), s * 0.8f * Mth.sin(t * 3 + i), s * Mth.sin(w + 1.9f + i));
            b.line(light, p, q, 0.42f * s, i % 3 == 0 ? second : rgb, strength * Mth.sin(at * Mth.PI), i);
        }
    }
}
