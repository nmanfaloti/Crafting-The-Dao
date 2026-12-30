package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.LightningLeapPayload;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Leaps like lightning from one side to the other. Nothing touches the caster during a leap; an image of them stays where each one began.
 *
 * @param distance from the start to the end, in blocks
 * @param growth   what each rank adds to it
 * @param aside    how far from the straight way the leaps go, the first one to the right
 * @param leaps    in order; the last one comes back to the straight way
 * @param stride   what stops them
 */
public record LightningStep(float distance, float growth, float aside, List<Leap> leaps, Stride stride, Images images) implements SkillEffect {
    /** How far a leap is seen from, in blocks. */
    private static final double SEEN = 64;
    /** A leap shorter than this goes nowhere, in blocks. */
    private static final double LEAST = 0.3;

    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();

    /** @param at ticks since the strike @param ticks how long it lasts */
    public record Leap(int at, int ticks) {
        static final Codec<Leap> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("at").forGetter(Leap::at),
                ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(Leap::ticks)
        ).apply(in, Leap::new));

        boolean isAt(int since) {
            return since >= at && since < at + ticks;
        }
    }

    /**
     * What stays behind.
     *
     * @param life  in ticks
     * @param stun  ticks whoever strikes one cannot move
     * @param fools how far the monsters that wanted the caster are fooled, in blocks
     * @param more  the rank from which one more stays halfway through the last leap
     */
    public record Images(int life, int stun, float fools, int more) {
        static final Codec<Images> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("life").forGetter(Images::life),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("stun").forGetter(Images::stun),
                Codec.floatRange(0, 128).fieldOf("fools").forGetter(Images::fools),
                ExtraCodecs.POSITIVE_INT.fieldOf("more_at_rank").forGetter(Images::more)
        ).apply(in, Images::new));
    }

    public static final MapCodec<LightningStep> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("distance").forGetter(LightningStep::distance),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("growth").forGetter(LightningStep::growth),
            Codec.FLOAT.fieldOf("aside").forGetter(LightningStep::aside),
            ExtraCodecs.nonEmptyList(Leap.CODEC.listOf()).fieldOf("leaps").forGetter(LightningStep::leaps),
            Codec.doubleRange(0, 16).fieldOf("climb").forGetter(step -> step.stride.climb()),
            Codec.doubleRange(0, 64).fieldOf("drop").forGetter(step -> step.stride.drop()),
            Images.CODEC.fieldOf("images").forGetter(LightningStep::images)
    ).apply(in, (distance, growth, aside, leaps, climb, drop, images) -> new LightningStep(distance, growth, aside, leaps, new Stride(climb, drop), images)));

    @Override
    public MapCodec<LightningStep> codec() {
        return CODEC;
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(
                Fact.of("lightning_step", "reach", reach(rank)),
                Fact.of("lightning_step", "images", leaps.size() + (rank >= images.more() ? 1 : 0), images.life() / 20f),
                Fact.of("lightning_step", "stun", images.stun() / 20f));
    }

    private float reach(int rank) {
        return distance + growth * (rank - 1);
    }

    // ------------------------------------------------------------------ the leaps

    /** One cast of it. */
    private static final class Run {
        private final Vec3 start;
        private final Vec3 ahead;
        /** Someone who had jumped does not stop before a hole. */
        private final boolean flies;
        private final List<LightningImage> left = new ArrayList<>();
        private boolean leaping;

        private Run(ServerPlayer caster) {
            start = caster.position();
            ahead = Vec3.directionFromRotation(0, caster.getYRot() + SkillCaster.of(caster).way());
            flies = !caster.onGround();
        }
    }

    /** Whether someone is between two places, where nothing touches them. */
    public static boolean isLeaping(Entity entity) {
        Run run = entity instanceof ServerPlayer player ? RUNS.get(player) : null;
        return run != null && run.leaping && SkillCaster.of((ServerPlayer) entity).isCasting();
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        Run run = new Run(caster);
        RUNS.put(caster, run);
        advance(caster, run, rank, 0);
        return caster.position().distanceToSqr(run.start) >= LEAST * LEAST;
    }

    @Override
    public void follow(ServerPlayer caster, int rank, int since) {
        Run run = RUNS.get(caster);
        if (run != null) {
            advance(caster, run, rank, since);
        }
    }

    private void advance(ServerPlayer caster, Run run, int rank, int since) {
        run.leaping = false;
        for (int i = 0; i < leaps.size(); i++) {
            if (leaps.get(i).isAt(since)) {
                run.leaping = true;
                leap(caster, run, rank, i, since - leaps.get(i).at());
            }
        }
        if (!run.leaping && since > leaps.getLast().at()) {
            RUNS.remove(caster);
        }
    }

    /** @param tick of this leap */
    private void leap(ServerPlayer caster, Run run, int rank, int index, int tick) {
        Vec3 from = caster.position();
        Vec3 to = end(run, rank, index);
        int left = leaps.get(index).ticks() - tick;
        boolean last = index == leaps.size() - 1;
        if (tick == 0) {
            Vec3 there = stride.walk(caster, from, to, run.flies);
            if (there.distanceToSqr(from) >= LEAST * LEAST) {
                LightningImage image = image(caster, run, from);
                CTDNetworking.sendNear(caster.serverLevel(), from, SEEN, new LightningLeapPayload(caster.getId(), image.getId(), from, there, leaps.get(index).ticks()));
            }
        } else if (last && left == 1 && rank >= images.more()) {
            image(caster, run, from);
        }
        go(caster, stride.walk(caster, from, from.lerp(to, 1.0 / left), run.flies));
        if (last && left == 1) {
            LightningImage.fool(caster, run.left, images.fools());
        }
    }

    /** From side to side of the straight way, then back on it. */
    private Vec3 end(Run run, int rank, int index) {
        double along = reach(rank) * (index + 1) / leaps.size();
        double side = index == leaps.size() - 1 ? 0 : index % 2 == 0 ? aside : -aside;
        return run.start.add(run.ahead.scale(along)).add(new Vec3(-run.ahead.z, 0, run.ahead.x).scale(side));
    }

    private LightningImage image(ServerPlayer caster, Run run, Vec3 at) {
        LightningImage image = LightningImage.leave(caster, at, images, run.left);
        run.left.add(image);
        return image;
    }

    /** Their eyes stay free. */
    private static void go(ServerPlayer caster, Vec3 to) {
        caster.setDeltaMovement(Vec3.ZERO);
        caster.resetFallDistance();
        caster.connection.teleport(to.x, to.y, to.z, caster.getYRot(), caster.getXRot(), RelativeMovement.ROTATION);
        ArtifactFlight.carry(caster);
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Untouched {
        private Untouched() {
        }

        /** Before the fight judges the blow. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        static void onDamage(LivingIncomingDamageEvent event) {
            if (!RUNS.isEmpty() && isLeaping(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
            }
        }
    }
}
