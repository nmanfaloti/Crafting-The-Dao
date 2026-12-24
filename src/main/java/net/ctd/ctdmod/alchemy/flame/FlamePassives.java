package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of {@link FlamePassive}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FlamePassives {
    public static final DeferredRegister<MapCodec<? extends FlamePassive>> DR =
            DeferredRegister.create(CTDRegistries.FLAME_PASSIVE_TYPE_KEY, CTDMod.MODID);
    private static final String KEY = "flame_passive.ctdmod.";
    /** Ticks between two effects of the passives that act by themselves. */
    private static final int PULSE = 40;
    /** Places where a plant may grow at each of them. */
    private static final int GROWN = 6;

    static {
        DR.register("poison_ward", () -> PoisonWard.CODEC);
        DR.register("meditation", () -> Meditation.CODEC);
        DR.register("lightning_ward", () -> LightningWard.CODEC);
        DR.register("regeneration", () -> Regeneration.CODEC);
        DR.register("growth", () -> Growth.CODEC);
    }

    private FlamePassives() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }

    /**
     * The owner shakes poison off.
     *
     * @param chance to ignore each poisoning at full power; 1 = immune
     */
    public record PoisonWard(float chance) implements FlamePassive {
        static final MapCodec<PoisonWard> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(PoisonWard::chance)
        ).apply(instance, PoisonWard::new));

        @Override
        public MapCodec<PoisonWard> codec() {
            return CODEC;
        }

        @Override
        public Component describe(float power) {
            return Component.translatable(KEY + "poison_ward", Math.round(chance * power * 100));
        }
    }

    /**
     * Meditation gives more Qi.
     *
     * @param bonus share of the Qi added at full power
     */
    public record Meditation(float bonus) implements FlamePassive {
        static final MapCodec<Meditation> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("bonus").forGetter(Meditation::bonus)
        ).apply(instance, Meditation::new));

        @Override
        public MapCodec<Meditation> codec() {
            return CODEC;
        }

        @Override
        public Component describe(float power) {
            return Component.translatable(KEY + "meditation", Math.round(bonus * power * 100));
        }
    }

    /**
     * Lightning hurts less, that of the Tribulation too.
     *
     * @param reduction share of the damage removed at full power
     */
    public record LightningWard(float reduction) implements FlamePassive {
        static final MapCodec<LightningWard> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.floatRange(0, 1).fieldOf("reduction").forGetter(LightningWard::reduction)
        ).apply(instance, LightningWard::new));

        @Override
        public MapCodec<LightningWard> codec() {
            return CODEC;
        }

        @Override
        public Component describe(float power) {
            return Component.translatable(KEY + "lightning_ward", Math.round(reduction * power * 100));
        }
    }

    /**
     * Gives life back.
     *
     * @param health half hearts given every {@link #PULSE} ticks at full power
     */
    public record Regeneration(float health) implements FlamePassive {
        static final MapCodec<Regeneration> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("health").forGetter(Regeneration::health)
        ).apply(instance, Regeneration::new));

        @Override
        public MapCodec<Regeneration> codec() {
            return CODEC;
        }

        @Override
        public Component describe(float power) {
            return Component.translatable(KEY + "regeneration", String.format("%.1f", health * power / 2));
        }
    }

    /**
     * Plants grow faster around the owner.
     *
     * @param radius in blocks, at full power
     */
    public record Growth(float radius) implements FlamePassive {
        static final MapCodec<Growth> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Growth::radius)
        ).apply(instance, Growth::new));

        @Override
        public MapCodec<Growth> codec() {
            return CODEC;
        }

        @Override
        public Component describe(float power) {
            return Component.translatable(KEY + "growth", Math.round(radius * power));
        }
    }

    @SubscribeEvent
    static void onLightning(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_LIGHTNING) && event.getEntity() instanceof Player player) {
            FlamePassive.of(player, LightningWard.class)
                    .ifPresent(ward -> event.setAmount(event.getAmount() * (1 - ward.reduction() * FlameMastery.of(player))));
        }
    }

    @SubscribeEvent
    static void onPulse(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % PULSE != 0 || !player.isAlive()) {
            return;
        }
        FlamePassive.of(player, Regeneration.class).ifPresent(passive -> player.heal(passive.health() * FlameMastery.of(player)));
        FlamePassive.of(player, Growth.class).ifPresent(passive -> FlameScars.grow(player.serverLevel(), player.position(),
                passive.radius() * FlameMastery.of(player), GROWN));
    }

    @SubscribeEvent
    static void onMeditation(MeditationGainEvent event) {
        FlamePassive.of(event.getPlayer(), Meditation.class)
                .ifPresent(passive -> event.multiply(1 + passive.bonus() * FlameMastery.of(event.getPlayer())));
    }

    @SubscribeEvent
    static void onPoison(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance() != null && event.getEffectInstance().is(MobEffects.POISON)
                && event.getEntity() instanceof Player player
                && FlamePassive.of(player, PoisonWard.class)
                        .filter(ward -> player.getRandom().nextFloat() < ward.chance() * FlameMastery.of(player)).isPresent()) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }
}
