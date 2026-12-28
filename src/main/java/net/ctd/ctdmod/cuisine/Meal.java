package net.ctd.ctdmod.cuisine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** A dish as it was cooked. What it does is weak but lasts, and a body only feels the last one it ate. */
public record Meal(Dish dish, Quality quality) {
    public static final Codec<Meal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Dish.CODEC.fieldOf("dish").forGetter(Meal::dish),
            Quality.CODEC.fieldOf("quality").forGetter(Meal::quality)
    ).apply(instance, Meal::new));
    public static final StreamCodec<ByteBuf, Meal> STREAM_CODEC =
            StreamCodec.composite(Dish.STREAM_CODEC, Meal::dish, Quality.STREAM_CODEC, Meal::quality, Meal::new);

    private static final String LAST = CTDMod.MODID + ":last_dish";

    private record Good(Holder<MobEffect> effect, int amplifier) {
    }

    private Good good() {
        return switch (dish) {
            case JADE_CONGEE -> new Good(CTDMobEffects.QI_SPRING, CTDMobEffects.toAmplifier(quality.pick(CookingSettings.QI)));
            case GINGER_SOUP -> new Good(CTDMobEffects.INNER_WARMTH, 0);
            case TEA_EGGS -> new Good(CTDMobEffects.ACCUMULATION, CTDMobEffects.toAmplifier(quality.pick(CookingSettings.MEDITATION)));
            case HONEY_CAKES -> new Good(CTDMobEffects.CLEANSING, CTDMobEffects.toAmplifier(quality.pick(CookingSettings.CLEANSING)));
            case PEACH_COMPOTE -> new Good(CTDMobEffects.MENDING, CTDMobEffects.toAmplifier(quality.pick(CookingSettings.MENDING)));
            case MUSHROOM_NOODLES -> new Good(MobEffects.DIG_SPEED, quality.pick(CookingSettings.DIGGING));
            case BAMBOO_SHOOTS -> new Good(CTDMobEffects.HASTENED, CTDMobEffects.toAmplifier(quality.pick(CookingSettings.SPEED)));
            case HUNTER_STEW -> new Good(MobEffects.HEALTH_BOOST, quality.pick(CookingSettings.LIFE));
        };
    }

    /** How long it is felt, in ticks. */
    public int lasts() {
        return quality == Quality.BURNT ? 0 : quality.pick(CookingSettings.LASTS);
    }

    /** @param longer how much longer than alone, 1 for as long */
    public void feel(ServerPlayer player, float longer) {
        if (quality == Quality.BURNT) {
            return;
        }
        forgetLast(player);
        Good good = good();
        // Ambient: what tells it from the same effect of a pill
        player.addEffect(new MobEffectInstance(good.effect(), Math.round(lasts() * longer), good.amplifier(), true, false, true));
        player.getPersistentData().put(LAST, CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, this).getOrThrow());
        HerbEffects.show(Kind.DRUNK, player, dish.color());
    }

    private static void forgetLast(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, data.getCompound(LAST)).result().ifPresent(last -> {
            MobEffectInstance felt = player.getEffect(last.good().effect());
            if (felt != null && felt.isAmbient()) {
                player.removeEffect(felt.getEffect());
            }
        });
    }
}
