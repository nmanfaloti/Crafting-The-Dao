package net.ctd.ctdmod.alchemy.pill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The kinds of pill effects. Each one reads its numbers from the pill's JSON; {@code potency}
 * scales them (grade, toxicity).
 */
public final class PillEffects {
    public static final DeferredRegister<MapCodec<? extends PillEffect>> DR =
            DeferredRegister.create(CTDRegistries.PILL_EFFECT_TYPE_KEY, CTDMod.MODID);

    private static final String KEY = "pill_effect.ctdmod.";
    private static final int TICKS_PER_SECOND = 20;

    static {
        DR.register("heal", () -> Heal.CODEC);
        DR.register("restore_qi", () -> RestoreQi.CODEC);
        DR.register("shadow", () -> Shadow.CODEC);
        DR.register("meditation_boost", () -> MeditationBoost.CODEC);
        DR.register("purify", () -> Purify.CODEC);
        DR.register("poison_immunity", () -> PoisonImmunity.CODEC);
        DR.register("tribulation_ward", () -> TribulationWard.CODEC);
        DR.register("breakthrough", () -> Breakthrough.CODEC);
    }

    private PillEffects() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }

    private static String one(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format("%.1f", value);
    }

    private static String percent(float share) {
        return String.valueOf(Math.round(share * 100));
    }

    /** Health points at once, then more over some seconds. */
    public record Heal(float instant, float overTime, int seconds) implements PillEffect {
        public static final MapCodec<Heal> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("instant").forGetter(Heal::instant),
                Codec.FLOAT.optionalFieldOf("over_time", 0f).forGetter(Heal::overTime),
                Codec.INT.optionalFieldOf("seconds", 8).forGetter(Heal::seconds)
        ).apply(i, Heal::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            player.heal(instant * potency);
            if (overTime > 0 && seconds > 0) {
                float perSecond = overTime * potency / seconds;
                player.addEffect(new MobEffectInstance(CTDMobEffects.MENDING, seconds * TICKS_PER_SECOND,
                        CTDMobEffects.toAmplifier(perSecond * 100)));
            }
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "heal", one(instant * potency / 2), one(overTime * potency / 2), seconds);
        }

        @Override
        public MapCodec<Heal> codec() {
            return CODEC;
        }
    }

    /** A share of the max Qi, at once. */
    public record RestoreQi(float share) implements PillEffect {
        public static final MapCodec<RestoreQi> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("share").forGetter(RestoreQi::share)
        ).apply(i, RestoreQi::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            CultivationUtil.modifyQi(player, player.getData(CTDAttachments.CULTIVATION).maxQi() * share * potency);
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "restore_qi", percent(share * potency));
        }

        @Override
        public MapCodec<RestoreQi> codec() {
            return CODEC;
        }
    }

    /** Invisible, and mobs notice you from less far. */
    public record Shadow(int seconds, float hidden) implements PillEffect {
        public static final MapCodec<Shadow> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.fieldOf("seconds").forGetter(Shadow::seconds),
                Codec.FLOAT.fieldOf("detection_reduction").forGetter(Shadow::hidden)
        ).apply(i, Shadow::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            int ticks = Math.round(seconds * potency) * TICKS_PER_SECOND;
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks));
            player.addEffect(new MobEffectInstance(CTDMobEffects.SHADOW, ticks, CTDMobEffects.toAmplifier(hidden * 100)));
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "shadow", Math.round(seconds * potency), percent(hidden));
        }

        @Override
        public MapCodec<Shadow> codec() {
            return CODEC;
        }
    }

    /** More Qi from meditation, for a while. */
    public record MeditationBoost(float bonus, int seconds) implements PillEffect {
        public static final MapCodec<MeditationBoost> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("bonus").forGetter(MeditationBoost::bonus),
                Codec.INT.fieldOf("seconds").forGetter(MeditationBoost::seconds)
        ).apply(i, MeditationBoost::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            player.addEffect(new MobEffectInstance(CTDMobEffects.ACCUMULATION, seconds * TICKS_PER_SECOND,
                    CTDMobEffects.toAmplifier(bonus * potency * 100)));
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "meditation_boost", percent(bonus * potency), seconds / 60);
        }

        @Override
        public MapCodec<MeditationBoost> codec() {
            return CODEC;
        }
    }

    /** Removes toxicity. */
    public record Purify(float amount) implements PillEffect {
        public static final MapCodec<Purify> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("amount").forGetter(Purify::amount)
        ).apply(i, Purify::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            ToxicityManager.add(player, -amount * potency);
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "purify", one(amount * potency));
        }

        @Override
        public MapCodec<Purify> codec() {
            return CODEC;
        }
    }

    /** Immune to poison and to toxicity from outside, for a while. */
    public record PoisonImmunity(int seconds) implements PillEffect {
        public static final MapCodec<PoisonImmunity> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.fieldOf("seconds").forGetter(PoisonImmunity::seconds)
        ).apply(i, PoisonImmunity::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            player.addEffect(new MobEffectInstance(CTDMobEffects.HUNDRED_VENOMS,
                    Math.round(seconds * potency) * TICKS_PER_SECOND));
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "poison_immunity", Math.round(seconds * potency));
        }

        @Override
        public MapCodec<PoisonImmunity> codec() {
            return CODEC;
        }
    }

    /** Less damage from the lightning of the next Tribulation. */
    public record TribulationWard(float reduction) implements PillEffect {
        public static final MapCodec<TribulationWard> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("damage_reduction").forGetter(TribulationWard::reduction)
        ).apply(i, TribulationWard::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            TribulationBlessing.grant(player, reduction * potency, 0f);
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "tribulation_ward",
                    percent(Math.min(TribulationBlessing.CAP, reduction * potency)));
        }

        @Override
        public MapCodec<TribulationWard> codec() {
            return CODEC;
        }
    }

    /**
     * A better chance to come through the next breakthrough: each lightning strike of the
     * Tribulation may do no harm.
     */
    public record Breakthrough(float chance) implements PillEffect {
        public static final MapCodec<Breakthrough> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("resist_chance").forGetter(Breakthrough::chance)
        ).apply(i, Breakthrough::new));

        @Override
        public void apply(ServerPlayer player, float potency) {
            TribulationBlessing.grant(player, 0f, chance * potency);
        }

        @Override
        public Component describe(float potency) {
            return Component.translatable(KEY + "breakthrough",
                    percent(Math.min(TribulationBlessing.CAP, chance * potency)));
        }

        @Override
        public MapCodec<Breakthrough> codec() {
            return CODEC;
        }
    }
}
