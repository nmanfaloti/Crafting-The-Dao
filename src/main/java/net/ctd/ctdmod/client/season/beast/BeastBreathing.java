package net.ctd.ctdmod.client.season.beast;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.season.beast.AzureDragon;
import net.ctd.ctdmod.season.beast.BlackTortoise;
import net.ctd.ctdmod.season.beast.DivineBeast;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.beast.SpringBud;
import net.ctd.ctdmod.season.beast.TigerBlade;
import net.ctd.ctdmod.season.beast.TortoiseSettings;
import net.ctd.ctdmod.season.beast.VermilionBird;
import net.ctd.ctdmod.season.beast.WhiteTiger;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** What is always around a divine beast: the clouds and petals of the dragon and the life it takes from its lotuses, the fire the bird trails, the leaves and clouds of the tiger,
 * the snow and mist of the tortoise. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class BeastBreathing implements WorldEffect {
    private static final int MINT = 0x8FF0C8;
    private static final int GREEN = 0x4FDC9C;
    private static final int PINK = 0xFFB4D0;
    private static final int CLOUD_EVERY = 5;
    private static final int BENDS = 12;
    private static final int ORANGE = 0xFF7A2A;
    private static final int GOLD = 0xFFC552;
    private static final int STEEL = 0xA9C4E6;
    private static final int ICE = 0x7FE6FF;
    /** Places kept of each end of its wings and tail. */
    private static final int TRAIL = 16;
    private static final int BETWEEN = 4;
    /** Blocks between two steps, how much one shakes the view, and a cry; from how far it is felt. */
    private static final double STEP = 3.4;
    private static final float TREAD = 0.28f;
    private static final float CRY = 0.4f;
    private static final double FELT = 40;

    private static final Map<Entity, BeastBreathing> ALL = new WeakHashMap<>();

    private final Entity body;
    private final int seed;
    private final List<Deque<Vec3>> trails = List.of(new ArrayDeque<>(), new ArrayDeque<>(), new ArrayDeque<>());
    private int age;
    private int asEgg;
    /** How much the ground still shakes from its steps and its cries. */
    private float shakes;
    private double gone;

    private BeastBreathing(Entity body) {
        this.body = body;
        seed = Math.floorMod(body.getId() * 31, 200);
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && (event.getEntity() instanceof DivineBeast || event.getEntity() instanceof SpringBud || event.getEntity() instanceof TigerBlade)) {
            BeastBreathing breathing = new BeastBreathing(event.getEntity());
            WorldEffects.add(breathing);
            ALL.put(event.getEntity(), breathing);
        }
    }

    /** For how many ticks this bird has been an egg. */
    static int asEgg(VermilionBird bird) {
        BeastBreathing breathing = ALL.get(bird);
        return breathing == null ? 0 : breathing.asEgg;
    }

    private void tick(VermilionBird bird) {
        asEgg = bird.isEgg() ? asEgg + 1 : 0;
        Vec3[] tips = VermilionBirdRenderer.tips(bird);
        follow(tips);
        RandomSource random = bird.level().random;
        Vec3 from = tips.length == 0 || random.nextInt(3) == 0 ? bird.head() : tips[random.nextInt(tips.length)].lerp(bird.head(), random.nextDouble() * 0.6);
        bird.level().addAlwaysVisibleParticle(random.nextInt(3) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, true, from.x + 0.4 * random.nextGaussian(), from.y + 0.3 * random.nextGaussian(),
                from.z + 0.4 * random.nextGaussian(), 0, -0.02, 0);
    }

    private void tick(WhiteTiger tiger) {
        follow(WhiteTigerRenderer.eyes(tiger));
        RandomSource random = tiger.level().random;
        Vec3 at = tiger.position().add(3 * random.nextGaussian(), 1 + 5 * random.nextDouble(), 3 * random.nextGaussian());
        tiger.level().addAlwaysVisibleParticle(BeastArtEffect.falls(DivineKind.WHITE_TIGER), true, at.x, at.y, at.z, 0, -0.03, 0);
    }

    /** Keeps where these have been. */
    private void follow(Vec3[] tips) {
        for (int i = 0; i < trails.size(); i++) {
            Deque<Vec3> trail = trails.get(i);
            if (i < tips.length) {
                trail.addFirst(tips[i]);
            }
            if (trail.size() > TRAIL || i >= tips.length && !trail.isEmpty()) {
                trail.removeLast();
            }
        }
    }

    /** More places between these, for the line through them to have no corners. */
    private static List<Vec3> rounded(List<Vec3> points) {
        List<Vec3> all = new ArrayList<>();
        int last = points.size() - 1;
        for (int i = 0; i < last; i++) {
            Vec3 a = points.get(Math.max(0, i - 1));
            Vec3 b = points.get(i);
            Vec3 c = points.get(i + 1);
            Vec3 d = points.get(Math.min(last, i + 2));
            for (int k = 0; k < BETWEEN; k++) {
                float t = k / (float) BETWEEN;
                all.add(new Vec3(Mth.catmullrom(t, (float) a.x, (float) b.x, (float) c.x, (float) d.x), Mth.catmullrom(t, (float) a.y, (float) b.y, (float) c.y, (float) d.y),
                        Mth.catmullrom(t, (float) a.z, (float) b.z, (float) c.z, (float) d.z)));
            }
        }
        all.add(points.getLast());
        return all;
    }

    /** Light behind each of these, as wide as {@code wide} on each side. */
    private void trails(FxBrush brush, Vec3[] tips, float wide, int outside, int inside) {
        for (int i = 0; i < trails.size(); i++) {
            List<Vec3> points = new ArrayList<>(trails.get(i));
            if (i < tips.length) {
                points.addFirst(tips[i]);
                brush.facing(Effect.GLOW, tips[i], 1.6f * wide, outside, 0.5f, seed + i);
            }
            if (points.size() > 2) {
                points = rounded(points);
                brush.ribbon(Effect.RIBBON, points, along -> wide * (1 - 0.6f * along), outside, along -> 0.85f * (1 - along), seed + i);
                brush.ribbon(Effect.RIBBON, points, along -> 0.35f * wide * (1 - along), inside, along -> 1 - along, seed + i + 5);
            }
        }
    }

    private void render(WhiteTiger tiger, FxBrush brush, float now, float partialTick) {
        trails(brush, WhiteTigerRenderer.eyes(tiger), 0.32f, GOLD, 0xFFF6D8);
        Vec3 foot = tiger.getPosition(partialTick);
        if (tiger.mode() == DivineBeast.Mode.LEAVES || !tiger.level().getBlockState(BlockPos.containing(foot.x, foot.y - 1.5, foot.z)).isSolid() && tiger.act() != WhiteTiger.Act.LEAPS) {
            for (int i = 0; i < 6; i++) {                                                   // in the sky it runs on clouds
                double turn = now * 0.04 + i * 1.05;
                brush.facing(Effect.CUSHION, foot.add(2.2 * Math.cos(turn), -0.3 + 0.2 * Math.sin(turn * 2), 2.2 * Math.sin(turn)), 1.7f, 0xF6F1E2, 0.7f, seed + i);
            }
        }
        if (!tiger.isArmoured()) {
            brush.facing(Effect.SPARKS, tiger.head(partialTick), 4, GOLD, 0.6f, seed);
        }
    }

    private void render(BlackTortoise tortoise, FxBrush brush, float now, float partialTick) {
        Vec3 foot = tortoise.getPosition(partialTick);
        float sunk = tortoise.sunk(partialTick);
        for (int i = 0; i < 12; i++) {                                                      // cold mist rolls from under it
            double turn = now * 0.008 + i * Mth.TWO_PI / 12;
            double far = 7.6 + 0.8 * Math.sin(now * 0.03 + i * 2.1);
            brush.facing(Effect.CUSHION, foot.add(far * Math.cos(turn), 0.2 + 0.25 * Math.sin(now * 0.04 + i), far * Math.sin(turn)), 2 + 0.4f * (i % 3), 0xDCEFFF, 0.42f, seed + i);
        }
        brush.facing(Effect.GLOW, BlackTortoiseRenderer.jaws(tortoise), 2.6f, ICE, 0.22f, seed);
        if (tortoise.isLying() && tortoise.mode() == DivineBeast.Mode.FIGHTS) {             // one can climb now
            for (int i = 0; i < TortoiseSettings.STEPS.length; i += 2) {
                float beats = 0.55f + 0.45f * Mth.sin(now * 0.25f - i * 0.45f);
                brush.flat(Effect.WAVE, foot.add(0, BlackTortoise.top(i) + 0.1, 0), (float) TortoiseSettings.STEPS[i] + 0.1f, GOLD, 0.8f * sunk * beats, seed + i);
            }
            brush.facing(Effect.RAYS, foot.add(0, 6.4, 0), 4.5f, GOLD, 0.45f * sunk, seed + 7);
        }
    }

    private void render(TigerBlade blade, FxBrush brush, float partialTick) {
        Vec3 foot = blade.getPosition(partialTick);
        float lit = blade.isLit() ? 1 : 0;
        brush.flat(Effect.SWIRL, foot.add(0, 0.08, 0), 1.2f + 0.8f * lit, lit > 0 ? GOLD : STEEL, 0.4f + 0.6f * lit, seed);
        brush.facing(Effect.GLOW, foot.add(0, 2.2, 0), 1.8f + lit, lit > 0 ? GOLD : STEEL, 0.15f + 0.5f * lit, seed);
        if (lit > 0) {                                                                      // here it will break
            brush.beam(foot, 11, 0.7f, GOLD, 0.8f, seed);
            brush.facing(Effect.RAYS, foot.add(0, 2.4, 0), 2.6f, GOLD, 0.8f, seed + 1);
        }
    }

    private void render(VermilionBird bird, FxBrush brush, float partialTick) {
        trails(brush, VermilionBirdRenderer.tips(bird), 0.9f, ORANGE, GOLD);
        if (!bird.isEgg()) {
            brush.facing(Effect.GLOW, bird.head(partialTick), 6.5f, ORANGE, 0.28f, seed);
            brush.facing(Effect.SPARKS, bird.head(partialTick), 5, GOLD, 0.7f, seed + 9);
        }
    }

    /** The ground feels each step of one that walks, and the air its cries. */
    private void weigh() {
        shakes *= 0.8f;
        if (!(body instanceof DivineBeast beast)) {
            return;
        }
        if (beast.isRoaring()) {
            shakes = Math.max(shakes, CRY);
        }
        gone += beast.position().subtract(beast.xo, beast.yo, beast.zo).horizontalDistance();
        if (gone > STEP && (beast instanceof WhiteTiger || beast instanceof BlackTortoise)) {
            gone = 0;
            boolean isGrounded = !beast.level().getBlockState(BlockPos.containing(beast.getX(), beast.getY() - 0.5, beast.getZ())).isAir();
            if (isGrounded) {
                shakes = Math.max(shakes, TREAD);
                WorldEffects.sound(beast.position(), SoundEvents.WARDEN_STEP, 2.5f, 0.6f);
            }
        }
    }

    @Override
    public float shake(float partialTick) {
        double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(body.position());
        return shakes * (float) Mth.clamp(1 - far / FELT, 0, 1);
    }

    @Override
    public void tick() {
        age++;
        weigh();
        if (body instanceof VermilionBird bird) {
            tick(bird);
        } else if (body instanceof WhiteTiger tiger) {
            tick(tiger);
        } else if (body instanceof BlackTortoise tortoise) {
            RandomSource random = tortoise.level().random;
            for (int i = 0; i < 4; i++) {
                Vec3 at = tortoise.position().add(9 * (2 * random.nextDouble() - 1), 4 + 9 * random.nextDouble(), 9 * (2 * random.nextDouble() - 1));
                tortoise.level().addAlwaysVisibleParticle(ParticleTypes.SNOWFLAKE, true, at.x, at.y, at.z, 0.03 * random.nextGaussian(), -0.04, 0.03 * random.nextGaussian());
            }
        }
        if (body instanceof AzureDragon dragon) {
            List<Vec3> links = dragon.body(1);
            for (int i = 0; i < 2; i++) {
                Vec3 at = links.get(body.level().random.nextInt(links.size()));
                body.level().addAlwaysVisibleParticle(ParticleTypes.CHERRY_LEAVES, true, at.x + body.level().random.nextGaussian(), at.y - 0.8, at.z + body.level().random.nextGaussian(), 0, -0.05, 0);
            }
        }
    }

    @Override
    public boolean isOver() {
        return body.isRemoved();
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        if (body instanceof VermilionBird bird) {
            render(bird, brush, partialTick);
        } else if (body instanceof WhiteTiger tiger) {
            render(tiger, brush, now, partialTick);
        } else if (body instanceof BlackTortoise tortoise) {
            render(tortoise, brush, now, partialTick);
        } else if (body instanceof TigerBlade blade) {
            render(blade, brush, partialTick);
        } else if (body instanceof AzureDragon dragon) {
            List<Vec3> links = dragon.body(partialTick);
            for (int i = 2; i < links.size() - 2; i += CLOUD_EVERY) {
                Vec3 at = links.get(i);
                double turn = now * 0.03 + i;
                brush.facing(Effect.CUSHION, at.add(1.3 * Math.cos(turn), -0.9 + 0.3 * Math.sin(turn * 1.7), 1.3 * Math.sin(turn)), 1.5f + 0.3f * (i % 3), 0xDDF7EE, 0.55f, seed + i);
                brush.facing(Effect.GLOW, at, 2.4f, GREEN, 0.16f, seed + i + 1);
            }
            brush.facing(Effect.GLOW, dragon.head(partialTick), 2.8f, MINT, 0.18f, seed);
            brush.facing(Effect.SPARKS, links.getLast(), 2.2f, MINT, 0.9f, seed + 3);
        } else if (body instanceof SpringBud bud) {
            Vec3 heart = bud.getPosition(partialTick).add(0, 0.95, 0);
            brush.facing(Effect.GLOW, heart, 1.8f, PINK, 0.5f, seed);
            brush.flat(Effect.SWIRL, bud.getPosition(partialTick).add(0, 0.08, 0), 2.4f, GREEN, 0.8f, seed);
            if (bud.isAlive() && bud.level().getEntity(bud.dragon()) instanceof AzureDragon dragon) {
                Vec3 to = dragon.head(partialTick);
                Vec3 bent = heart.lerp(to, 0.5).add(2 * Math.cos(seed), 3 + Math.sin(now * 0.06 + seed), 2 * Math.sin(seed));
                List<Vec3> stream = IntStream.rangeClosed(0, BENDS).mapToObj(i -> heart.lerp(bent, i / (double) BENDS).lerp(bent.lerp(to, i / (double) BENDS), i / (double) BENDS)).toList();
                brush.ribbon(Effect.RIBBON, stream, along -> 0.45f, GREEN, along -> 0.85f, seed);
                brush.ribbon(Effect.RIBBON, stream, along -> 0.18f, 0xF0FFE4, along -> 0.8f, seed + 1);
            }
        }
    }

    @Override
    public Vec3 center() {
        return body.position();
    }

    @Override
    public double reach() {
        return 256;
    }
}
