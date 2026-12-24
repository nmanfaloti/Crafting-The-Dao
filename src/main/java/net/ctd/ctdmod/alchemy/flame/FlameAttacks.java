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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of {@link FlameAttack}. */
public final class FlameAttacks {
    public static final DeferredRegister<MapCodec<? extends FlameAttack>> DR =
            DeferredRegister.create(CTDRegistries.FLAME_ATTACK_TYPE_KEY, CTDMod.MODID);
    private static final Codec<Float> COST = Codec.floatRange(0, Float.MAX_VALUE);

    static {
        DR.register("wave", () -> Wave.CODEC);
        DR.register("eruption", () -> Eruption.CODEC);
        DR.register("spirits", () -> Spirits.CODEC);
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
        public float reach(float age, float power) {
            float t = Mth.clamp(age / duration, 0, 1);
            return radius(power) * t * (2 - t);
        }

        @Override
        public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
            for (LivingEntity foe : FlameTargets.around(field, owner, field.position(), reach(field.tickCount, field.power()))) {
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
        public void burn(FlameField field, ServerLevel level, ServerPlayer owner) {
            if (field.tickCount % interval != 0) {
                return;
            }
            float radius = radius(field.power());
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
                    new FlameGeyserPayload(at, flame.key().location(), field.power())));
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.5f, 0.5f + field.getRandom().nextFloat() * 0.3f);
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
        /** Share of the creatures sent by the weakest attack. */
        private static final float FEWEST = 0.4f;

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

        public int count(float power) {
            return Math.max(1, Math.round(count * Mth.lerp(power, FEWEST, 1)));
        }

        @Override
        public void launch(ServerPlayer player, Holder.Reference<AlchemyFlame> flame, float power) {
            int sent = count(power);
            for (int i = 0; i < sent; i++) {
                FlameSpirit.release(player, flame, this, power, i, sent);
            }
        }
    }
}
