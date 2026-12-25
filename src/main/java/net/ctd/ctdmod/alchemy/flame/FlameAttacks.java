package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.FlameGeyserPayload;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of {@link FlameAttack}. */
public final class FlameAttacks {
    public static final DeferredRegister<MapCodec<? extends FlameAttack>> DR =
            DeferredRegister.create(CTDRegistries.FLAME_ATTACK_TYPE_KEY, CTDMod.MODID);
    static final Codec<Float> COST = Codec.floatRange(0, Float.MAX_VALUE);

    static {
        DR.register("wave", () -> Wave.CODEC);
        DR.register("eruption", () -> Eruption.CODEC);
        DR.register("spirits", () -> Spirits.CODEC);
        DR.register("bloom", () -> Bloom.CODEC);
        DR.register("tide", () -> Tide.CODEC);
        DR.register("frost", () -> FrostBloom.CODEC);
        DR.register("dragons", () -> DragonStorm.CODEC);
        DR.register("stars", () -> StarRain.CODEC);
        DR.register("tree", () -> LifeTree.CODEC);
        DR.register("judgement", () -> FallingLotus.CODEC);
        DR.register("void", () -> BlackHole.CODEC);
    }

    private FlameAttacks() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }

    /** A ring of fire that spreads from the owner and strikes each enemy once. */
    public record Wave(float meditationCost, float radius, int duration, FlameHit hit) implements FlameField.Attack {
        static final MapCodec<Wave> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                COST.fieldOf("meditation_cost").forGetter(Wave::meditationCost),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Wave::radius),
                ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(Wave::duration),
                FlameHit.CODEC.fieldOf("hit").forGetter(Wave::hit)
        ).apply(instance, Wave::new));

        @Override
        public MapCodec<Wave> codec() {
            return CODEC;
        }

        /** Radius of the ring at this age, in ticks. */
        public float reach(float age, float size) {
            float t = Mth.clamp(age / duration, 0, 1);
            return radius * size * t * (2 - t);
        }

        @Override
        public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
            for (LivingEntity foe : FlameTargets.around(field, owner, field.position(), reach(field.tickCount, field.size()))) {
                if (field.spared(foe, Integer.MAX_VALUE)) {
                    field.strike(foe, hit, field.position());
                }
            }
        }
    }

    /**
     * The ground cracks around the place, and geysers of fire burst under the enemies.
     *
     * @param interval ticks between two bursts
     * @param rest     ticks before the same enemy is struck again
     */
    public record Eruption(float meditationCost, float radius, int duration, int interval, int rest, FlameHit hit) implements FlameField.Attack {
        static final MapCodec<Eruption> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                COST.fieldOf("meditation_cost").forGetter(Eruption::meditationCost),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Eruption::radius),
                ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(Eruption::duration),
                ExtraCodecs.POSITIVE_INT.fieldOf("interval").forGetter(Eruption::interval),
                ExtraCodecs.POSITIVE_INT.fieldOf("rest").forGetter(Eruption::rest),
                FlameHit.CODEC.fieldOf("hit").forGetter(Eruption::hit)
        ).apply(instance, Eruption::new));

        @Override
        public MapCodec<Eruption> codec() {
            return CODEC;
        }

        @Override
        public float violence(float age) {
            return 0.35f * Math.max(FlameField.blow(age, 0, 12), 0.4f * FlameField.blow(age % interval, 0, interval));
        }

        @Override
        public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
            if (field.tickCount % interval != 0) {
                return;
            }
            float radius = this.radius * field.size();
            for (LivingEntity foe : FlameTargets.around(field, owner, field.position(), radius)) {
                if (field.spared(foe, rest)) {
                    Vec3 under = FlameField.ground(level, foe.position(), field);
                    geyser(field, level, under);
                    field.strike(foe, hit, under);
                }
            }
            double angle = field.getRandom().nextDouble() * Mth.TWO_PI;                 // and one somewhere, for show
            double far = radius * Math.sqrt(field.getRandom().nextDouble());
            geyser(field, level, FlameField.ground(level, field.position().add(Math.cos(angle) * far, 0.5, Math.sin(angle) * far), field));
        }

        private static void geyser(FlameField field, ServerLevel level, Vec3 at) {
            field.flame().ifPresent(flame -> CTDNetworking.sendNear(level, at, FlameGeyserPayload.RADIUS,
                    new FlameGeyserPayload(at, flame.key().location(), field.size())));
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.5f, 0.5f + field.getRandom().nextFloat() * 0.3f);
        }
    }

    /**
     * A giant lotus of fire: its petals strike as they open, draw the enemies in as they close, then it bursts.
     *
     * @param unfold ticks its petals take to open
     * @param hold   ticks it stays open
     * @param fold   ticks its petals take to close
     * @param hit    of the petals that open
     * @param burst  of the explosion
     */
    public record Bloom(float meditationCost, float radius, int unfold, int hold, int fold, FlameHit hit, FlameHit burst) implements FlameField.Attack {
        /** Ticks its ashes last. */
        private static final int ASHES = 18;
        /** Speeds at which it draws the enemies in, in blocks per tick: fast enough for them to be there when it bursts. */
        private static final double PULL = 0.28;
        private static final double FASTEST = 0.9;
        /** It draws nobody nearer than this. */
        private static final double HEART = 1.6;

        static final MapCodec<Bloom> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                COST.fieldOf("meditation_cost").forGetter(Bloom::meditationCost),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Bloom::radius),
                ExtraCodecs.POSITIVE_INT.fieldOf("unfold").forGetter(Bloom::unfold),
                ExtraCodecs.POSITIVE_INT.fieldOf("hold").forGetter(Bloom::hold),
                ExtraCodecs.POSITIVE_INT.fieldOf("fold").forGetter(Bloom::fold),
                FlameHit.CODEC.fieldOf("hit").forGetter(Bloom::hit),
                FlameHit.CODEC.fieldOf("burst").forGetter(Bloom::burst)
        ).apply(instance, Bloom::new));

        @Override
        public MapCodec<Bloom> codec() {
            return CODEC;
        }

        /** Age at which it bursts. */
        public int burstAt() {
            return unfold + hold + fold;
        }

        @Override
        public int duration() {
            return burstAt() + ASHES;
        }

        /** How open it is at this age, from 0 (a bud) to 1. */
        public float open(float age) {
            float opening = Mth.clamp(age / unfold, 0, 1);
            float closing = Mth.clamp((age - unfold - hold) / fold, 0, 1);
            return opening * (2 - opening) * (1 - closing * closing);
        }

        @Override
        public float violence(float age) {
            return Math.max(0.35f * FlameField.blow(age, 0, unfold), FlameField.blow(age, burstAt(), ASHES));
        }

        /** How far the explosion has gone at this age, from 0 to 1. */
        public float burstProgress(float age) {
            return Mth.clamp((age - burstAt()) / ASHES, 0, 1);
        }

        @Override
        public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
            int age = field.tickCount;
            float radius = this.radius * field.size();
            Vec3 centre = field.position();
            if (age <= unfold) {
                for (LivingEntity foe : FlameTargets.around(field, owner, centre, radius * open(age))) {
                    if (field.spared(foe, Integer.MAX_VALUE)) {
                        field.strikeInPlace(foe, hit, centre);                  // it must not push them out of its reach
                    }
                }
            } else if (age > unfold + hold && age < burstAt()) {
                for (LivingEntity foe : FlameTargets.around(field, owner, centre, radius)) {
                    Vec3 way = centre.subtract(foe.position()).multiply(1, 0, 1);
                    double speed = Mth.clamp((way.length() - HEART) / (burstAt() - age), PULL, FASTEST);
                    field.drag(foe, way.length() < HEART ? Vec3.ZERO : way.normalize().scale(speed * field.power()));
                }
            } else if (age == burstAt()) {
                FlameTargets.around(field, owner, centre, radius).forEach(foe -> field.strike(foe, burst, centre));
                level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2f, 0.8f);
            }
            if (age == 1 || age == unfold + hold + 1) {
                level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, age == 1 ? 0.6f : 1.1f);
            }
        }
    }

    /**
     * Tall waves of burning water that leave the place one after another and carry the enemies away.
     *
     * @param waves    how many
     * @param interval ticks between two of them
     * @param travel   ticks each one takes to reach the rim
     */
    public record Tide(float meditationCost, float radius, int waves, int interval, int travel, FlameHit hit) implements FlameField.Attack {
        /** Thickness of a wave before and behind its crest, in blocks. */
        private static final double AHEAD = 0.7;
        private static final double BEHIND = 1.1;
        /** A player is thrown on the crest, this much faster than the wave and this high: they would slip through it. */
        private static final double THROW = 1.2;
        private static final double CREST = 0.36;
        /** A wave slows down by this share on its way. */
        private static final float SLOWS = 0.35f;

        static final MapCodec<Tide> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                COST.fieldOf("meditation_cost").forGetter(Tide::meditationCost),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Tide::radius),
                ExtraCodecs.POSITIVE_INT.fieldOf("waves").forGetter(Tide::waves),
                ExtraCodecs.POSITIVE_INT.fieldOf("interval").forGetter(Tide::interval),
                ExtraCodecs.POSITIVE_INT.fieldOf("travel").forGetter(Tide::travel),
                FlameHit.CODEC.fieldOf("hit").forGetter(Tide::hit)
        ).apply(instance, Tide::new));

        @Override
        public MapCodec<Tide> codec() {
            return CODEC;
        }

        @Override
        public int duration() {
            return (waves - 1) * interval + travel;
        }

        @Override
        public float violence(float age) {
            return age < duration() ? 0.45f * FlameField.blow(age % interval, 0, interval) : 0;
        }

        /** How far on its way a wave is at this age of the attack: under 0 before it leaves, over 1 once it is gone. */
        public float progress(int wave, float age) {
            return (age - wave * interval) / travel;
        }

        /** Distance of its crest from the centre. */
        public float reach(float progress, float size) {
            return radius * size * progress * (1 + SLOWS * (1 - progress));
        }

        @Override
        public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
            Vec3 centre = field.position();
            for (int wave = 0; wave < waves; wave++) {
                float progress = progress(wave, field.tickCount);
                if (progress < 0 || progress > 1) {
                    continue;
                }
                if (field.tickCount == wave * interval + 1) {
                    level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.8f, 0.6f);
                    level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7f, 0.5f);
                }
                float reach = reach(progress, field.size());
                double speed = reach - reach(progress - 1f / travel, field.size());
                for (LivingEntity foe : FlameTargets.around(field, owner, centre, reach + AHEAD)) {
                    Vec3 way = foe.position().subtract(centre).multiply(1, 0, 1);
                    if (way.length() < reach - BEHIND) {
                        continue;
                    }
                    boolean struck = field.spared(foe, interval);
                    if (struck) {
                        field.strike(foe, hit, centre);
                    }
                    if (!(foe instanceof Player)) {
                        field.drag(foe, way.normalize().scale(speed));
                    } else if (struck) {
                        field.pull(foe, way.normalize().scale(speed * THROW).add(0, CREST, 0));
                    }
                }
            }
        }
    }

    /**
     * Small creatures of fire that hunt the enemies.
     *
     * @param count     at full power
     * @param following whether they stay around their owner, or hunt around the place where they were let loose
     * @param speed     blocks per tick
     * @param rest      ticks between two blows of the same creature
     */
    public record Spirits(SpiritKind kind, float meditationCost, float radius, int duration, int count, boolean following, float speed,
            int rest, FlameHit hit) implements FlameAttack {
        /** Share of the creatures sent by the smallest attack. */
        private static final float FEWEST = 0.5f;

        static final MapCodec<Spirits> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                SpiritKind.CODEC.fieldOf("kind").forGetter(Spirits::kind),
                COST.fieldOf("meditation_cost").forGetter(Spirits::meditationCost),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Spirits::radius),
                ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(Spirits::duration),
                ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(Spirits::count),
                Codec.BOOL.fieldOf("following").forGetter(Spirits::following),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("speed").forGetter(Spirits::speed),
                ExtraCodecs.POSITIVE_INT.fieldOf("rest").forGetter(Spirits::rest),
                FlameHit.CODEC.fieldOf("hit").forGetter(Spirits::hit)
        ).apply(instance, Spirits::new));

        @Override
        public MapCodec<Spirits> codec() {
            return CODEC;
        }

        @Override
        public Component displayName() {
            return Component.translatable("flame_attack.ctdmod.spirits." + kind.getSerializedName());
        }

        public int count(float size) {
            return Math.max(1, Math.round(count * Math.max(FEWEST, size)));
        }

        @Override
        public void launch(ServerPlayer player, Holder.Reference<AlchemyFlame> flame, float power) {
            int sent = count(count == 1 ? 1 : FlameAttack.size(power, FlameMastery.growth(player, flame.value())));
            for (int i = 0; i < sent; i++) {
                FlameSpirit.release(player, flame, this, power, i, sent);
            }
        }
    }
}
