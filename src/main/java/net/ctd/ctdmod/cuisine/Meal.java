package net.ctd.ctdmod.cuisine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** A dish as it was cooked. What it does is weak but lasts, and a body only feels the last one it ate. */
public record Meal(Dish dish, Quality quality, Optional<Seasoning> seasoning) {
    public static final Codec<Meal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Dish.CODEC.fieldOf("dish").forGetter(Meal::dish),
            Quality.CODEC.fieldOf("quality").forGetter(Meal::quality),
            Seasoning.CODEC.optionalFieldOf("seasoning").forGetter(Meal::seasoning)
    ).apply(instance, Meal::new));
    public static final StreamCodec<ByteBuf, Meal> STREAM_CODEC = StreamCodec.composite(Dish.STREAM_CODEC, Meal::dish, Quality.STREAM_CODEC, Meal::quality,
            ByteBufCodecs.optional(Seasoning.STREAM_CODEC), Meal::seasoning, Meal::new);

    private static final String LAST = CTDMod.MODID + ":last_dish";
    /** What a dubious stew may do, one at random. */
    private static final List<Holder<MobEffect>> WHIMS = List.of(MobEffects.CONFUSION, MobEffects.JUMP, MobEffects.GLOWING, MobEffects.SLOW_FALLING,
            MobEffects.NIGHT_VISION, MobEffects.MOVEMENT_SPEED, MobEffects.POISON, MobEffects.HUNGER, MobEffects.INVISIBILITY, MobEffects.ABSORPTION);

    private record Good(Holder<MobEffect> effect, int amplifier) {
        static Good percent(Holder<MobEffect> effect, float strength) {
            return new Good(effect, CTDMobEffects.toAmplifier(strength));
        }
    }

    public Meal(Dish dish, Quality quality) {
        this(dish, quality, Optional.empty());
    }

    /** @param realm of who eats, from 1 on */
    private List<Good> goods(int realm) {
        float grown = 1 + CookingSettings.EACH_REALM * (realm - 1);
        int life = (realm - 1) / CookingSettings.REALMS_FOR_LIFE;
        return switch (dish) {
            case JADE_CONGEE -> List.of(Good.percent(CTDMobEffects.QI_SPRING, quality.pick(CookingSettings.QI)));
            case GINGER_SOUP -> {
                int guard = quality.pick(CookingSettings.GINGER_GUARD);
                Good warmth = new Good(CTDMobEffects.INNER_WARMTH, 0);
                yield guard == 0 ? List.of(warmth) : List.of(warmth, Good.percent(CTDMobEffects.HARDENED, guard));
            }
            case TEA_EGGS -> List.of(Good.percent(CTDMobEffects.ACCUMULATION, quality.pick(CookingSettings.MEDITATION)));
            case HONEY_CAKES -> List.of(Good.percent(CTDMobEffects.CLEANSING, quality.pick(CookingSettings.CLEANSING) * grown));
            case PEACH_COMPOTE -> List.of(Good.percent(CTDMobEffects.MENDING, quality.pick(CookingSettings.MENDING) * grown));
            case MUSHROOM_NOODLES -> List.of(new Good(MobEffects.DIG_SPEED, quality.pick(CookingSettings.DIGGING)));
            case BAMBOO_SHOOTS -> List.of(Good.percent(CTDMobEffects.HASTENED, quality.pick(CookingSettings.SPEED)));
            case HUNTER_STEW -> List.of(new Good(MobEffects.HEALTH_BOOST, quality.pick(CookingSettings.LIFE) + life));
            case TIGER_ROAST -> List.of(Good.percent(CTDMobEffects.MIGHT, quality.pick(CookingSettings.MIGHT)));
            case SERPENT_BROTH -> List.of(new Good(CTDMobEffects.HUNDRED_VENOMS, 0), Good.percent(CTDMobEffects.MENDING, quality.pick(CookingSettings.MENDING) * grown));
            case FROST_HOTPOT -> List.of(Good.percent(CTDMobEffects.HARDENED, quality.pick(CookingSettings.FROST_GUARD)));
            case QILIN_NOODLES -> List.of(Good.percent(CTDMobEffects.QI_SPRING, quality.pick(CookingSettings.QILIN_QI)));
            case LION_BRAISE -> List.of(new Good(MobEffects.FIRE_RESISTANCE, 0), new Good(MobEffects.HEALTH_BOOST, quality.pick(CookingSettings.LION_LIFE) + life));
            case DUBIOUS_STEW -> List.of();
        };
    }

    /** How long it is felt, in ticks. */
    public int lasts() {
        return quality == Quality.BURNT || dish.isDubious() ? 0 : Math.round(quality.pick(CookingSettings.LASTS) * seasoning.map(Seasoning::longer).orElse(1f));
    }

    /** @param longer how much longer than alone, 1 for as long */
    public void feel(ServerPlayer player, float longer) {
        if (quality == Quality.BURNT) {
            return;
        }
        if (dish.isDubious()) {
            Holder<MobEffect> whim = WHIMS.get(player.getRandom().nextInt(WHIMS.size()));
            player.addEffect(new MobEffectInstance(whim, CookingSettings.WHIM));
            HerbEffects.show(Kind.DRUNK, player, dish.color());
            return;
        }
        forgetLast(player);
        int ticks = Math.round(lasts() * longer);
        for (Good good : goods(realm(player))) {
            // Ambient: what tells it from the same effect of a pill
            player.addEffect(new MobEffectInstance(good.effect(), ticks, good.amplifier(), true, false, true));
        }
        seasoning.ifPresent(one -> one.feel(player, ticks));
        player.getPersistentData().put(LAST, CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow());
        HerbEffects.show(Kind.DRUNK, player, dish.color());
    }

    /** The same again for a guest who already ate, with more company: what works at once does not work twice. */
    void feelLonger(ServerPlayer player, float longer) {
        new Meal(dish, quality, seasoning.filter(one -> one == Seasoning.HONEY || one == Seasoning.BLAZE)).feel(player, longer);
    }

    private static int realm(ServerPlayer player) {
        return Math.max(1, CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level()));
    }

    private static void forgetLast(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        CODEC.parse(NbtOps.INSTANCE, data.getCompound(LAST)).result().ifPresent(last -> {
            last.goods(1).forEach(good -> forget(player, good.effect()));
            if (last.seasoning.filter(one -> one == Seasoning.BLAZE).isPresent()) {
                forget(player, CTDMobEffects.INNER_WARMTH);
            }
        });
    }

    private static void forget(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance felt = player.getEffect(effect);
        if (felt != null && felt.isAmbient()) {
            player.removeEffect(effect);
        }
    }
}
