package net.ctd.ctdmod.client.skill.art;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.forge.weapon.QuakeShock;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.ArtAimPayload;
import net.ctd.ctdmod.network.ArtHitPayload;
import net.ctd.ctdmod.network.ArtLostPayload;
import net.ctd.ctdmod.network.ArtPayload;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.ctd.ctdmod.skill.art.score.Beat;
import net.ctd.ctdmod.skill.art.score.Mark;
import net.ctd.ctdmod.skill.art.score.Score;
import net.ctd.ctdmod.skill.art.score.Track;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** An art of Qi under way, as the clients see it. What all arts share is here; the rest is up to its {@link ArtPainter}. */
public final class ArtScene implements WorldEffect {
    private static final double REACH = 128;
    private static final float SHAKEN = 9;
    private static final float SHAKE_PER_STRENGTH = 0.22f;

    /** Those under way, by their number: the oldest is forgotten first. */
    private static final int KNOWN = 128;
    private static final Map<Integer, ArtScene> SCENES = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, ArtScene> eldest) {
            return size() > KNOWN || eldest.getValue().isOver();
        }
    };

    private final Level level;
    private final ArtPayload told;
    private Score score;
    private final ArtPainter painter;
    private final Petals petals;
    @Nullable
    private final Entity author;
    private float shaken;
    private int shakenAt = -100;
    private int age = -1;

    private ArtScene(Level level, ArtPayload told, ArtPainter painter) {
        this.level = level;
        this.told = told;
        this.painter = painter;
        score = new Score(level, told.origin(), told.heading(), told.place(), told.seed());
        told.shape().write(score);
        petals = new Petals(told.color(), painter.motes());
        author = level.getEntity(told.author());
    }

    public static void open(Level level, ArtPayload told) {
        ArtPainters.of(told.look()).ifPresent(painter -> {
            ArtScene scene = new ArtScene(level, told, painter);
            SCENES.put(told.id(), scene);
            WorldEffects.add(scene);
        });
    }

    /** One of its strikes knows whom it is for. */
    public static void aim(ArtAimPayload told) {
        ArtScene scene = SCENES.get(told.art());
        if (scene != null) {
            scene.score.find(told.which(), told.prey());
            scene.score = scene.score.again(scene.told.shape());
        }
    }

    /** Someone broke a part of it. */
    public static void lose(ArtLostPayload told) {
        ArtScene scene = SCENES.get(told.art());
        if (scene != null) {
            scene.score.lose(told.part(), told.at());
            scene.score = scene.score.again(scene.told.shape());
            scene.painter.lost(scene, told.part());
        }
    }

    /** Someone was reached. */
    public static void hit(ArtHitPayload told) {
        WorldEffects.add(new ArtHit(told.where(), told.color()));
    }

    // ------------------------------------------------------------------ what a painter asks

    public Level level() {
        return level;
    }

    public ArtColor color() {
        return told.color();
    }

    public int deep() {
        return told.color().deep();
    }

    public int bright() {
        return told.color().bright();
    }

    public Vec3 origin() {
        return told.origin();
    }

    public Vec3 heading() {
        return told.heading();
    }

    /** To the right of where its author looked. */
    public Vec3 aside() {
        return score.heading(90);
    }

    public Vec3 place() {
        return told.place();
    }

    public List<Mark> marks() {
        return score.marks();
    }

    public List<Mark> marks(int step) {
        return score.marks().stream().filter(mark -> mark.step() == step).toList();
    }

    public List<Track> tracks() {
        return score.tracks();
    }

    public Petals petals() {
        return petals;
    }

    /** Whether nobody knows yet where it will be. */
    public boolean isVague(Mark mark) {
        return score.isVague(mark);
    }

    /** Ticks until it is over. */
    public int length() {
        return score.length();
    }

    /** Its author, if they are still seen. */
    @Nullable
    public LivingEntity body() {
        return author instanceof LivingEntity body && !author.isRemoved() ? body : null;
    }

    /** Where its author is now, or was. */
    public Vec3 author() {
        return author == null || author.isRemoved() ? told.origin() : author.position();
    }

    public void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        WorldEffects.sound(at, sound, volume, pitch);
    }

    /** The view trembles. @param strength 0 to 1 */
    public void tremble(float strength) {
        shaken = Math.max(shaken * Math.max(0, 1 - (age - shakenAt) / SHAKEN), strength);
        shakenAt = age;
    }

    /** The ground cracks and throws pieces of itself. */
    public void quake(Vec3 at, float size) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.2, at.z);
        if (!level.getBlockState(under).isAir()) {
            WorldEffects.add(new QuakeShock(level, at, under, size, bright(), deep()));
        }
    }

    /** What tells everyone where a pillar will strike: a thin circle, and another that closes on its middle. */
    public void announce(ArtLight light, Mark mark, float time) {
        if (time < mark.from() || time > mark.at() + 2 || mark.at() == mark.from() || score.isVague(mark)) {
            return;
        }
        float come = (time - mark.from()) / (mark.at() - mark.from());
        float shown = ArtLight.ramp(time, mark.from(), 4) * (1 - ArtLight.ramp(time, mark.at(), 2));
        light.ring(mark.place(), mark.size(), 0.07f, bright(), shown);
        light.ring(mark.place(), mark.size() * (1.02f - Math.min(1, come)), 0.05f, deep(), 0.8f * shown);
        light.ground(Light.GROUND, mark.place(), mark.size(), 0, deep(), 0.75f * shown * come, mark.index());
    }

    /** The same for what lies between two circles: its length is how far the inner one goes. */
    public void announceRing(ArtLight light, Mark mark, float time) {
        if (time < mark.from() || time > mark.at() + 2 || mark.at() == mark.from() || score.isVague(mark)) {
            return;
        }
        float come = Math.min(1, (time - mark.from()) / (mark.at() - mark.from()));
        float shown = ArtLight.ramp(time, mark.from(), 4) * (1 - ArtLight.ramp(time, mark.at(), 2));
        Vec3 over = mark.place().add(0, 0.06, 0);
        light.ring(over, mark.size(), 0.10f, bright(), shown);
        if (mark.length() > 0) {
            light.ring(over, mark.length(), 0.10f, bright(), shown);
        }
        light.round(Light.NIGHT, over, 0.02f, up -> Mth.lerp(up, mark.length(), mark.size()), deep(), 0.55f * shown * come, mark.index());
        light.round(Light.FIREWALL, over, 0.02f, up -> Mth.lerp(up, mark.length(), mark.size()), deep(), shown * come, mark.index());
    }

    /** The same for a stroke: its two edges, and light that fills it from its start. */
    public void announceStrip(ArtLight light, Mark mark, float time) {
        if (time < mark.from() || time > mark.at() + 2 || mark.at() == mark.from() || score.isVague(mark)) {
            return;
        }
        float come = Math.min(1, (time - mark.from()) / (mark.at() - mark.from()));
        float shown = ArtLight.ramp(time, mark.from(), 4) * (1 - ArtLight.ramp(time, mark.at(), 2));
        Vec3 aside = mark.way().cross(new Vec3(0, 1, 0)).scale(mark.size());
        Vec3 up = new Vec3(0, 0.08, 0);
        Vec3 to = mark.place().add(mark.way().scale(mark.length()));
        light.line(Light.CUT, mark.place().add(aside).add(up), to.add(aside).add(up), 0.08f, bright(), shown, 1);
        light.line(Light.CUT, mark.place().subtract(aside).add(up), to.subtract(aside).add(up), 0.08f, bright(), shown, 2);
        light.lying(Light.VEIL, mark.place(), mark.way(), mark.length() * come, mark.size(), 0, deep(), 0.40f * shown, 3);
    }

    // ------------------------------------------------------------------ as an effect

    @Override
    public void tick() {
        age++;
        petals.tick();
        for (Beat beat : score.beats()) {
            if (beat.at() == age && beat.scar() > 0) {
                tremble(SHAKE_PER_STRENGTH * (1 + beat.scar()));
            }
        }
        if (age == 0) {
            sound(told.origin(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
        }
        painter.tick(this, age);
    }

    @Override
    public boolean isOver() {
        return age > score.length() + painter.stays() && petals.isEmpty();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        ArtLight light = new ArtLight(fx);
        float time = Math.max(0, age + partialTick);
        painter.paint(this, light, time);
        petals.draw(fx, light.brush, partialTick);
        light.finish();
    }

    @Override
    public float shake(float partialTick) {
        return shaken * Math.max(0, 1 - (age + partialTick - shakenAt) / SHAKEN);
    }

    @Override
    public float gloom(float partialTick) {
        return painter.gloom(this, Math.max(0, age + partialTick));
    }

    @Override
    public Vec3 center() {
        return told.place().lerp(told.origin(), 0.5);
    }

    @Override
    public double reach() {
        return REACH;
    }

    /** The burst of light on someone who was reached. */
    private record ArtHit(Vec3 at, ArtColor color, int[] age) implements WorldEffect {
        private static final float LASTS = 7;

        private ArtHit(Vec3 at, ArtColor color) {
            this(at, color, new int[1]);
        }

        @Override
        public void tick() {
            if (age[0]++ == 0) {
                WorldEffects.sound(at, SoundEvents.PLAYER_ATTACK_CRIT, 1, 0.9f);
            }
        }

        @Override
        public boolean isOver() {
            return age[0] > LASTS;
        }

        @Override
        public void render(FxBrush fx, float partialTick) {
            float left = Math.max(0, 1 - (age[0] + partialTick) / LASTS);
            LightBrush light = new LightBrush(new Matrix4f());
            light.facing(Light.STAR, fx.local(at), 1.5f, 0.6f, color.bright(), left, 3);
            light.facing(Light.SHOCK, fx.local(at), 0.4f + 1.4f * (1 - left), 0, color.deep(), left, 4);
            light.paint();
        }

        @Override
        public Vec3 center() {
            return at;
        }

        @Override
        public double reach() {
            return 64;
        }
    }
}
