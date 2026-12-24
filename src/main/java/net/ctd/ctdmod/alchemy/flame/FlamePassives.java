package net.ctd.ctdmod.alchemy.flame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of {@link FlamePassive}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FlamePassives {
    public static final DeferredRegister<MapCodec<? extends FlamePassive>> DR =
            DeferredRegister.create(CTDRegistries.FLAME_PASSIVE_TYPE_KEY, CTDMod.MODID);
    private static final String KEY = "flame_passive.ctdmod.";

    static {
        DR.register("poison_ward", () -> PoisonWard.CODEC);
        DR.register("meditation", () -> Meditation.CODEC);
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
