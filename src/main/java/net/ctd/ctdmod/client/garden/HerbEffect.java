package net.ctd.ctdmod.client.garden;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.BodyLight;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.herb.Constitution;
import net.ctd.ctdmod.network.HerbEffectPayload;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The light of herbs: when they grow, are cut or cross, when they drink the Qi of the earth, and when a body takes theirs. */
public final class HerbEffect implements WorldEffect {
    private static final int GOLD = 0xFFC94A;
    private static final int PALE_GOLD = 0xFFF0B8;
    private static final int JADE = 0x4FE3AE;
    private static final int PALE_JADE = 0xD2FFF0;
    /** Just over the ground. */
    private static final float LIFT = 0.06f;
    private static final int POINTS = 28;

    private final HerbEffectPayload told;
    private final Kind kind;
    private final ClientLevel level;
    @Nullable
    private final LivingEntity body;
    private final int seed;
    private int age;

    private HerbEffect(HerbEffectPayload told, ClientLevel level) {
        this.told = told;
        this.level = level;
        kind = told.kind();
        body = level.getEntity(told.body()) instanceof LivingEntity living ? living : null;
        seed = level.random.nextInt(200);
    }

    public static void play(HerbEffectPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            HerbEffect effect = new HerbEffect(told, level);
            WorldEffects.add(effect);
            effect.sounds();
        }
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        WorldEffects.sound(told.at(), sound, volume, pitch);
    }

    private void sounds() {
        switch (kind) {
            case GROWN -> sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 1.4f);
            case ANCESTRAL -> {
                sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 0.8f);
                sound(SoundEvents.BELL_RESONATE, 0.5f, 1.5f);
            }
            case TREE -> {
                sound(SoundEvents.CHERRY_LEAVES_PLACE, 1.6f, 0.6f);
                sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 0.7f);
            }
            case CUT -> sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, 1.5f);
            case SOILED -> sound(SoundEvents.FIRE_EXTINGUISH, 0.35f, 0.6f);
            case FLOW -> sound(SoundEvents.SOUL_ESCAPE.value(), 0.5f, 1.4f);
            case FILLED -> sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 1.1f);
            case CROSSED -> {
                sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.3f);
                sound(SoundEvents.BEE_POLLINATE, 0.8f, 0.8f);
            }
            case DRUNK -> sound(SoundEvents.BEACON_AMBIENT, 0.8f, 1.7f);
            case LAID -> sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.9f);
            case VENOM -> sound(SoundEvents.SLIME_ATTACK, 0.6f, 1.4f);
            case AWAKENED -> {
                sound(SoundEvents.BEACON_ACTIVATE, 1.4f, 0.7f);
                sound(SoundEvents.WARDEN_HEARTBEAT, 1.6f, 0.8f);
            }
        }
    }

    @Override
    public void tick() {
        age++;
        if (kind == Kind.AWAKENED && age == BURSTS) {
            sound(told.rgb() == Constitution.LIGHTNING.color() ? SoundEvents.LIGHTNING_BOLT_IMPACT
                    : told.rgb() == Constitution.INDESTRUCTIBLE.color() ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.PLAYER_HURT_FREEZE, 1.4f, 0.8f);
            sound(SoundEvents.PLAYER_LEVELUP, 0.9f, 0.7f);
        }
        if (kind == Kind.TREE && age < 60) {
            for (int i = 0; i < 4; i++) {
                float angle = age * 0.35f + i * Mth.HALF_PI;
                double far = 1.2 + 2.6 * age / 60;
                level.addParticle(ParticleTypes.CHERRY_LEAVES, told.at().x + Mth.cos(angle) * far, told.at().y + 1 + 9.0 * age / 60, told.at().z + Mth.sin(angle) * far, 0, 0, 0);
            }
        }
        if (kind == Kind.CROSSED && age == MEETS) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.7f);
        }
    }

    @Override
    public boolean isOver() {
        return age >= kind.ticks() || Minecraft.getInstance().level != level || body != null && body.isRemoved();
    }

    @Override
    public Vec3 center() {
        return body == null ? told.at() : body.position();
    }

    @Override
    public double reach() {
        return 40;
    }

    @Override
    public float shake(float partialTick) {
        float since = age + partialTick - BURSTS;
        return kind == Kind.AWAKENED && since >= 0 ? 0.35f * Mth.clamp(1 - since / 12, 0, 1) : 0;
    }

    // DRAWN

    /** From 0 to 1 over these ticks. */
    private static float over(float now, float from, float ticks) {
        return Mth.clamp((now - from) / ticks, 0, 1);
    }

    /** Fast, then slower and slower. */
    private static float eased(float part) {
        return 1 - (1 - part) * (1 - part) * (1 - part);
    }

    private static int mixed(int one, int other, float part) {
        return FastColor.ARGB32.lerp(part, one, other) & 0xFFFFFF;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        Vec3 at = body == null ? told.at() : body.getPosition(partialTick);
        switch (kind) {
            case GROWN -> grown(brush, at, now);
            case ANCESTRAL -> ancestral(brush, at, now);
            case TREE -> tree(brush, at, now);
            case CUT -> cut(brush, at, now);
            case SOILED -> soiled(brush, at, now);
            case FLOW -> flow(brush, at, now);
            case FILLED -> filled(brush, at, now);
            case CROSSED -> crossed(brush, at, now);
            case DRUNK -> drunk(brush, at, now, partialTick);
            case LAID -> laid(brush, at, now, partialTick);
            case VENOM -> venom(brush, at, now);
            case AWAKENED -> awakened(brush, at, now, partialTick);
        }
    }

    /**
     * A thread of Qi that climbs around something.
     *
     * @param head how far up its head is, 0 to 1; it leaves the {@code tail} behind it
     */
    private void climb(FxBrush brush, Vec3 foot, float turn, float turns, float radius, float narrows, float high, float head, float tail, float width, int rgb, float strength) {
        List<Vec3> path = new ArrayList<>(POINTS + 1);
        for (int i = 0; i <= POINTS; i++) {
            float up = Mth.clamp(head - tail * (1 - (float) i / POINTS), 0, 1);
            float angle = turn + turns * Mth.TWO_PI * up;
            float far = radius * (1 - narrows * up);
            path.add(foot.add(Mth.cos(angle) * far, LIFT + high * up, Mth.sin(angle) * far));
        }
        brush.ribbon(Effect.RIBBON, path, along -> width * Mth.sin(Mth.PI * (0.08f + 0.86f * along)), rgb, along -> strength * along, seed);
    }

    private void grown(FxBrush brush, Vec3 at, float now) {
        float head = over(now, 0, 22) * 1.5f;
        float left = 1 - over(now, 18, 12);
        for (int i = 0; i < 3; i++) {
            climb(brush, at, Mth.TWO_PI * i / 3, 1.5f, 0.85f, 0.6f, 1.7f, head, 0.75f, 0.13f, i > 0 ? told.rgb() : PALE_JADE, 0.95f * left);
        }
        float wide = eased(over(now, 0, 16));
        brush.flat(Effect.WAVE, at.add(0, LIFT, 0), 0.3f + 1.1f * wide, told.rgb(), 1 - wide, seed);
        brush.flat(Effect.SWIRL, at.add(0, LIFT, 0), 0.9f, told.rgb(), 0.9f * left * over(now, 0, 4), seed);
        brush.facing(Effect.GLOW, at.add(0, 0.6, 0), 1.1f, told.rgb(), 0.7f * Mth.sin(Mth.PI * over(now, 0, 30)), seed);
        brush.facing(Effect.SPARKS, at.add(0, 0.7, 0), 0.8f, PALE_JADE, 0.8f * Mth.sin(Mth.PI * over(now, 6, 24)), seed + 1);
    }

    /** A thousand years: a pillar of gold, whose foot spreads over the ground. */
    private void ancestral(FxBrush brush, Vec3 at, float now) {
        float opens = eased(over(now, 0, 14));
        float left = 1 - over(now, 40, 30);
        brush.beam(at, 7 * opens, 0.34f * left + 0.04f, GOLD, 0.85f * left, seed);
        brush.beam(at, 5 * opens, 0.13f * left, PALE_GOLD, left, seed + 1);
        for (int i = 0; i < 3; i++) {
            climb(brush, at, Mth.TWO_PI * i / 3, 1.8f, 1.0f, 0.75f, 2.6f, over(now, 2 + 3 * i, 38) * 1.5f, 0.5f, 0.09f, i == 0 ? told.rgb() : GOLD, left);
        }
        for (int i = 0; i < 2; i++) {
            float wide = eased(over(now, 7 * i, 24));
            brush.flat(Effect.WAVE, at.add(0, LIFT, 0), 0.3f + (2.4f - 0.7f * i) * wide, i == 0 ? GOLD : told.rgb(), 1 - wide, seed + i);
        }
        brush.flat(Effect.THREADS, at.add(0, LIFT, 0), 1.5f * opens, GOLD, 0.8f * left, seed);
        brush.facing(Effect.RAYS, at.add(0, 0.7, 0), 1.5f * opens, PALE_GOLD, 0.55f * left, seed);
        brush.facing(Effect.SPARKS, at.add(0, 1.2, 0), 1.7f, GOLD, 0.9f * Mth.sin(Mth.PI * over(now, 6, 64)), seed + 2);
    }

    /** Streams of Qi climb along the new trunk, as high as the tree. */
    private void tree(FxBrush brush, Vec3 at, float now) {
        float left = 1 - over(now, 55, 25);
        for (int i = 0; i < 4; i++) {
            climb(brush, at, Mth.HALF_PI * i, 1.7f, 1.3f, -1.4f, 9, over(now, 3 * i, 50) * 1.5f, 0.55f, 0.2f, i % 2 == 0 ? told.rgb() : PALE_JADE, left);
        }
        for (int i = 0; i < 2; i++) {
            float wide = eased(over(now, 9 * i, 30));
            brush.flat(Effect.WAVE, at.add(0, LIFT, 0), 0.5f + (5 - 1.6f * i) * wide, i == 0 ? told.rgb() : JADE, 1 - wide, seed + i);
        }
        brush.flat(Effect.THREADS, at.add(0, LIFT, 0), 2.6f * eased(over(now, 0, 20)), JADE, 0.8f * left, seed);
        brush.facing(Effect.GLOW, at.add(0, 6, 0), 4, told.rgb(), 0.45f * Mth.sin(Mth.PI * over(now, 14, 60)), seed);
    }

    /** A crescent of jade, across the way the player looks. */
    private void cut(FxBrush brush, Vec3 at, float now) {
        Vec3 middle = at.add(0, 0.45, 0);
        Vec3 way = middle.subtract(told.from()).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-way.z, 0, way.x);
        float head = eased(over(now, 0, 6));
        float tail = over(now, 6, 10);
        float left = 1 - over(now, 8, 8);
        for (int k = 0; k < 2; k++) {
            float size = 1.15f - 0.16f * k;
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float t = Mth.lerp((float) i / POINTS, tail * head, head);
                float angle = Mth.PI * (0.05f + 0.9f * t);
                path.add(middle.add(side.scale(-Mth.cos(angle) * size)).add(way.scale(0.45 - Mth.sin(angle) * size)).add(0, 0.28 * (0.5 - t), 0));
            }
            float width = k == 0 ? 0.3f : 0.1f;
            brush.ribbon(Effect.RIBBON, path, along -> width * Mth.sin(Mth.PI * (0.03f + 0.94f * along)), k == 0 ? JADE : 0xFFFFFF, along -> (0.4f + 0.6f * along) * left, seed + k);
        }
        brush.facing(Effect.SPARKS, middle, 1.1f, PALE_JADE, left, seed);
        brush.facing(Effect.GLOW, middle, 0.8f, JADE, 0.6f * left, seed);
        petals(brush, middle, over(now, 1, 15), told.rgb());
    }

    /** Grains of its Qi that fly off and fall. */
    private void petals(FxBrush brush, Vec3 from, float part, int rgb) {
        if (part <= 0 || part >= 1) {
            return;
        }
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < 9; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float far = (0.35f + 0.6f * random.nextFloat()) * eased(part);
            float high = (0.5f + 0.5f * random.nextFloat()) * part - 1.1f * part * part;
            brush.facing(Effect.GLOW, from.add(Mth.cos(angle) * far, high, Mth.sin(angle) * far), 0.15f, i % 2 == 0 ? rgb : PALE_JADE, 1 - part, seed + i);
        }
    }

    /** Its Qi goes off in a dirty smoke. */
    private void soiled(FxBrush brush, Vec3 at, float now) {
        for (int i = 0; i < 6; i++) {
            float part = over(now, 1.8f * i, 20);
            float angle = seed + 2.4f * i;
            Vec3 puff = at.add(Mth.cos(angle) * 0.22 * (1 + part), 0.3 + 0.9 * part, Mth.sin(angle) * 0.22 * (1 + part));
            brush.facing(Effect.MIST, puff, 0.45f + 0.5f * part, i % 2 == 0 ? 0xB4C03C : 0x9A7038, Mth.sin(Mth.PI * part), seed + i);
        }
        float part = over(now, 0, 26);
        climb(brush, at, seed, 0.8f, 0.2f, -1.2f, 1.3f, part * 1.4f, 0.5f, 0.06f, mixed(told.rgb(), 0x6B7030, part), 0.7f * (1 - part));
    }

    /** Streams that leave the vein, crawl over the ground and dive into the soil. */
    private void flow(FxBrush brush, Vec3 at, float now) {
        Vec3 from = told.from();
        Vec3 way = at.subtract(from);
        Vec3 side = new Vec3(-way.z, 0, way.x).normalize();
        float arch = 0.35f + 0.09f * (float) way.length();
        for (int k = 0; k < 3; k++) {
            float head = over(now, 3 * k, 30) * 1.5f;
            float sways = (k - 1) * 0.35f;
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float t = Mth.clamp(head - 0.5f * (1 - (float) i / POINTS), 0, 1);
                float open = Mth.sin(Mth.PI * t);
                path.add(from.add(way.scale(t)).add(0, arch * open + 0.08, 0).add(side.scale(open * (sways + 0.18 * Mth.sin(9 * t + k * 2 + now * 0.12f)))));
            }
            float left = 1 - over(now, 32, 12);
            brush.ribbon(Effect.RIBBON, path, along -> 0.09f * Mth.sin(Mth.PI * (0.06f + 0.88f * along)), k == 1 ? PALE_JADE : JADE, along -> along * left, seed + k);
        }
        brush.facing(Effect.SWIRL, from, 0.7f, JADE, 0.7f * (1 - over(now, 10, 20)), seed);
        float come = over(now, 18, 26);
        brush.flat(Effect.SWIRL, at.add(0, LIFT, 0), 0.75f, JADE, Mth.sin(Mth.PI * come), seed);
        brush.flat(Effect.WAVE, at.add(0, LIFT, 0), 0.2f + 0.7f * come, PALE_JADE, come > 0 ? 1 - come : 0, seed);
    }

    private void filled(FxBrush brush, Vec3 at, float now) {
        float opens = eased(over(now, 0, 12));
        float left = 1 - over(now, 14, 20);
        Vec3 ground = at.add(0, LIFT, 0);
        brush.flat(Effect.THREADS, ground, 0.9f * opens, JADE, left, seed);
        brush.flat(Effect.SWIRL, ground, 0.8f * opens, PALE_JADE, 0.7f * left, seed + 1);
        brush.flat(Effect.WAVE, ground, 0.2f + opens, JADE, 1 - opens, seed);
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < 6; i++) {                                                       // the crystal, in splinters that sink
            float angle = random.nextFloat() * Mth.TWO_PI;
            float part = over(now, i, 14);
            float far = 0.42f * (1 - part);
            brush.facing(Effect.GLOW, at.add(Mth.cos(angle) * far, 0.75 * (1 - part * part), Mth.sin(angle) * far), 0.12f, PALE_JADE, part < 1 ? 1 : 0, seed + i);
        }
    }

    /** When the two threads meet. */
    private static final int MEETS = 26;

    /** A thread comes from the herb, another from the bee above; both twist around the place, where a flower of light opens. */
    private void crossed(FxBrush brush, Vec3 at, float now) {
        Vec3 heart = at.add(0, 0.4, 0);
        for (int k = 0; k < 2; k++) {
            Vec3 start = k == 0 ? told.from().add(0, 0.5, 0) : heart.add(0.4, 1.9, 0.2);
            float head = over(now, 0, MEETS) * 1.25f;
            float side = k == 0 ? 0 : Mth.PI;
            List<Vec3> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float t = Mth.clamp(head - 0.6f * (1 - (float) i / POINTS), 0, 1);
                float angle = side + 7 * t;
                float far = 0.42f * Mth.sin(Mth.PI * t);
                path.add(start.lerp(heart, t).add(Mth.cos(angle) * far, 0.7 * Mth.sin(Mth.PI * t), Mth.sin(angle) * far));
            }
            float left = 1 - over(now, MEETS, 10);
            brush.ribbon(Effect.RIBBON, path, along -> 0.1f * Mth.sin(Mth.PI * (0.06f + 0.88f * along)), k == 0 ? GOLD : told.rgb(), along -> along * left, seed + k);
        }
        float open = eased(over(now, MEETS - 2, 16));
        float left = 1 - over(now, 46, 18);
        if (open > 0) {
            brush.facing(Effect.GLOW, heart, 0.9f * open, told.rgb(), 0.6f * left, seed);
            brush.facing(Effect.RAYS, heart, 1.2f * open, PALE_GOLD, 0.7f * left, seed);
            brush.flat(Effect.PURITY, at.add(0, LIFT, 0), 0.95f * open, told.rgb(), 0.9f * left, seed);
            brush.flat(Effect.WAVE, at.add(0, LIFT, 0), 0.2f + 1.6f * open, GOLD, 1 - open, seed);
            brush.facing(Effect.SPARKS, heart, 1.1f, PALE_GOLD, left, seed + 2);
            climb(brush, at, 0, 1.2f, 0.5f, 0.6f, 1.2f, over(now, MEETS, 24) * 1.5f, 0.5f, 0.06f, told.rgb(), left);
        }
    }

    // ON A BODY

    /** Whether it is the player's own body, seen from inside: what turns around it must be farther off, to pass before the eyes. */
    private boolean fromInside() {
        return body == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    private float high() {
        return body == null ? 1.8f : fromInside() ? body.getEyeHeight() : body.getBbHeight();
    }

    /** How far from its middle things turn around it. */
    private float around() {
        return fromInside() ? 1.35f : 0.32f + 0.78f * (body == null ? 0.6f : body.getBbWidth());
    }

    private void drunk(FxBrush brush, Vec3 at, float now, float partialTick) {
        float left = 1 - over(now, 40, 16);
        if (body != null) {
            BodyLight.on(body, partialTick, told.rgb(), over(now, 4, 24), 0.9f * left * over(now, 2, 6));
        }
        float far = around();
        for (int i = 0; i < 3; i++) {
            climb(brush, at, Mth.TWO_PI * i / 3, 1.5f, far, 0.25f, high() * 1.05f, over(now, 3 * i, 34) * 1.5f, 0.5f, 0.06f, i == 1 ? 0xFFFFFF : told.rgb(), 0.85f * left);
        }
        if (!fromInside()) {
            brush.facing(Effect.GLOW, at.add(0, high() * 0.62, 0), 0.55f, told.rgb(), 0.5f * Mth.sin(Mth.PI * over(now, 0, 34)), seed);
            brush.facing(Effect.SPARKS, at.add(0, high() * 0.8, 0), 1.0f, told.rgb(), 0.8f * Mth.sin(Mth.PI * over(now, 12, 44)), seed);
        }
        brush.flat(Effect.SWIRL, at.add(0, LIFT, 0), 0.8f, told.rgb(), 0.6f * left * over(now, 0, 8), seed);
    }

    /** Falls from the hand onto the wound: the light comes down, then closes in a ring. */
    private void laid(FxBrush brush, Vec3 at, float now, float partialTick) {
        float left = 1 - over(now, 24, 16);
        if (body != null) {
            BodyLight.on(body, partialTick, told.rgb(), 1, 0.75f * Mth.sin(Mth.PI * over(now, 0, 36)));
        }
        float falls = eased(over(now, 0, 22));
        float far = around();
        for (int k = 0; k < 2; k++) {
            List<Vec3> ring = new ArrayList<>(POINTS + 1);
            float up = Mth.lerp(falls, high(), fromInside() ? 0.55f : 0.12f) + 0.22f * k;
            for (int i = 0; i <= POINTS; i++) {
                float angle = Mth.TWO_PI * i / POINTS + now * 0.12f;
                ring.add(at.add(Mth.cos(angle) * far, up, Mth.sin(angle) * far));
            }
            float width = k == 0 ? 0.08f : 0.04f;
            brush.ribbon(Effect.RIBBON, ring, along -> width, k == 0 ? told.rgb() : 0xFFFFFF, along -> 0.8f * left, seed + k);
        }
        float wide = eased(over(now, 16, 18));
        brush.flat(Effect.WAVE, at.add(0, LIFT, 0), far * (0.6f + 1.2f * wide), told.rgb(), wide > 0 ? 1 - wide : 0, seed);
        if (!fromInside()) {
            brush.facing(Effect.SPARKS, at.add(0, high() * 0.6, 0), 0.9f, told.rgb(), 0.8f * left, seed);
        }
    }

    /** Drops thrown up from the wound, and what stays of them for a moment. */
    private void venom(FxBrush brush, Vec3 at, float now) {
        Vec3 wound = at.add(0, high() * 0.65, 0);
        float part = over(now, 0, kind.ticks());
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < 12; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float quick = 0.5f + 0.6f * random.nextFloat();
            List<Vec3> path = new ArrayList<>(9);
            for (int j = 0; j <= 8; j++) {
                float t = Math.max(0, part - 0.22f * (1 - j / 8f));
                float far = 0.25f + quick * eased(t);
                path.add(wound.add(Mth.cos(angle) * far, 0.9 * quick * t - 1.7 * t * t, Mth.sin(angle) * far));
            }
            brush.ribbon(Effect.RIBBON, path, along -> 0.1f * along, told.rgb(), along -> 1 - part, seed + i);
        }
        brush.facing(Effect.MIST, wound, 0.6f + 0.6f * part, told.rgb(), 1 - part, seed);
        brush.facing(Effect.GLOW, wound, 0.75f, told.rgb(), 0.8f * (1 - over(now, 0, 7)), seed);
        brush.facing(Effect.SPARKS, wound, 1, told.rgb(), 1 - part, seed + 1);
    }

    /** When the constitution takes hold of the body, after the Qi gathered. */
    private static final int BURSTS = 50;

    private void awakened(FxBrush brush, Vec3 at, float now, float partialTick) {
        int rgb = told.rgb();
        int pale = mixed(rgb, 0xFFFFFF, 0.6f);
        float gathers = over(now, 0, BURSTS);
        float since = now - BURSTS;
        float left = 1 - over(now, 92, 28);
        if (body != null) {
            BodyLight.on(body, partialTick, rgb, gathers, left);
        }
        float seen = fromInside() ? 0.35f : 1;
        for (int i = 0; i < 4 && fromInside(); i++) {
            climb(brush, at, Mth.HALF_PI * i, 1.6f, 1.5f, 0.1f, 1.9f, over(now, 6 * i, 60) * 1.5f, 0.5f, 0.08f, i % 2 == 0 ? rgb : pale, left);
        }
        if (since < 0) {                                                                    // threads come from all around
            for (int i = 0; i < 6; i++) {
                float angle = Mth.TWO_PI * i / 6 + seed;
                float head = over(now, 4 * i, 30) * 1.4f;
                List<Vec3> path = new ArrayList<>(POINTS + 1);
                for (int j = 0; j <= POINTS; j++) {
                    float t = Mth.clamp(head - 0.4f * (1 - (float) j / POINTS), 0, 1);
                    float turn = angle + 2.6f * t;
                    float far = Mth.lerp(t, 3.4f, 0.25f);
                    path.add(at.add(Mth.cos(turn) * far, 0.1 + high() * 0.6 * t * t, Mth.sin(turn) * far));
                }
                brush.ribbon(Effect.RIBBON, path, along -> 0.1f * Mth.sin(Mth.PI * (0.06f + 0.88f * along)), i % 2 == 0 ? rgb : pale, along -> along, seed + i);
            }
            brush.flat(Effect.SWIRL, at.add(0, LIFT, 0), 2.6f - 1.2f * gathers, rgb, 0.85f * gathers, seed);
            return;
        }
        float burst = eased(over(since, 0, 22));
        for (int i = 0; i < 2; i++) {
            brush.flat(Effect.WAVE, at.add(0, LIFT, 0), 0.4f + (4.2f - 1.4f * i) * burst, i == 0 ? pale : rgb, 1 - burst, seed + i);
        }
        brush.beam(at, 9 * Math.min(1, since / 5), 0.75f * left * seen, rgb, 0.7f * left * seen, seed);
        brush.flat(Effect.THREADS, at.add(0, LIFT, 0), 2.3f * burst, rgb, left, seed);
        brush.facing(Effect.RAYS, at.add(0, high() * 0.6, 0), 2.2f * burst, pale, 0.5f * left * seen, seed);
        if (rgb == Constitution.LIGHTNING.color()) {
            lightning(brush, at, now, left);
        } else if (rgb == Constitution.INDESTRUCTIBLE.color()) {
            for (int i = 0; i < 10; i++) {                                                  // the blood burns, then hardens
                float angle = Mth.TWO_PI * i / 10 + seed;
                float size = (0.55f + 0.2f * Mth.sin(i * 2.4f + now * 0.3f)) * left;
                brush.facing(i % 2 == 0 ? Effect.FIRE : Effect.FLAME, at.add(Mth.cos(angle) * 1.05, size * 0.85, Mth.sin(angle) * 1.05), size, i % 3 == 0 ? 0xFFA05A : rgb, left, seed + i);
            }
            brush.facing(Effect.EMBERS, at.add(0, 1.1, 0), 1.9f, 0xFF8A4A, 0.9f * left * seen, seed);
        } else {
            brush.flat(Effect.PURITY, at.add(0, LIFT + 0.02, 0), 1.7f * burst, pale, left, seed);
            for (int i = 0; i < 8; i++) {
                float angle = Mth.TWO_PI * i / 8 + 0.02f * now;
                brush.facing(Effect.MIST, at.add(Mth.cos(angle) * 1.3 * burst, 0.35, Mth.sin(angle) * 1.3 * burst), 0.7f, pale, 0.6f * left, seed + i);
            }
        }
        brush.facing(Effect.SPARKS, at.add(0, high() * 0.7, 0), 1.9f, pale, 0.9f * left * seen, seed);
    }

    /** Arcs that leap from the body to the ground, elsewhere every two ticks. */
    private void lightning(FxBrush brush, Vec3 at, float now, float left) {
        RandomSource random = RandomSource.create(seed + (int) (now / 2) * 101L);
        for (int k = 0; k < 5; k++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float near = fromInside() ? 1.5f : 0.25f;
            float reach = 0.9f + 1.3f * random.nextFloat();
            float start = high() * (0.4f + 0.5f * random.nextFloat());
            List<Vec3> path = new ArrayList<>(9);
            for (int i = 0; i <= 8; i++) {
                float t = i / 8f;
                float shake = i == 0 || i == 8 ? 0 : 0.28f;
                path.add(at.add(Mth.cos(angle) * (near + reach * t) + shake * (random.nextFloat() - 0.5f), start * (1 - t * t) + shake * (random.nextFloat() - 0.5f) + LIFT,
                        Mth.sin(angle) * (near + reach * t) + shake * (random.nextFloat() - 0.5f)));
            }
            brush.ribbon(Effect.BOLT, path, along -> fromInside() ? 0.09f : 0.16f, k % 2 == 0 ? 0xE6DCFF : told.rgb(), along -> left, seed + k);
        }
    }
}
