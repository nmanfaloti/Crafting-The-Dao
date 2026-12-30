package net.ctd.ctdmod.remedy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The good of a dried herb: the older the herb was, the stronger. */
public record Remedy(RemedyKind kind, HerbStage stage) {
    public static final Remedy DEFAULT = new Remedy(RemedyKind.GINSENG, HerbStage.YOUNG);

    public static final Codec<Remedy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RemedyKind.CODEC.fieldOf("kind").forGetter(Remedy::kind),
            HerbStage.CODEC.optionalFieldOf("stage", HerbStage.YOUNG).forGetter(Remedy::stage)
    ).apply(instance, Remedy::new));

    public static final StreamCodec<ByteBuf, Remedy> STREAM_CODEC =
            StreamCodec.composite(RemedyKind.STREAM_CODEC, Remedy::kind, HerbStage.STREAM_CODEC, Remedy::stage, Remedy::new);

    /** What this herb gives as it is now, or empty if it is not one that is dried. A soiled herb is worth the stage before its own. */
    public static Optional<Remedy> of(ItemStack herb) {
        HerbAge age = HerbAge.of(herb);
        HerbStage stage = age.pure() || age.stage() == HerbStage.YOUNG ? age.stage() : HerbStage.values()[age.stage().ordinal() - 1];
        return RemedyKind.of(herb).map(kind -> new Remedy(kind, stage));
    }

    private int pick(int[] byStage) {
        return byStage[Math.max(0, stage.ordinal() - HerbStage.YOUNG.ordinal())];
    }

    /** Drunk: it works from the inside, and lasts. */
    public void drink(ServerPlayer player) {
        switch (kind) {
            case GINSENG -> {
                ReserveQi.rendre(player, ReserveQi.max(player) * pick(RemedySettings.RESERVE) / 100);
                give(player, CTDMobEffects.ACCUMULATION, RemedySettings.ACCUMULATION_TICKS, CTDMobEffects.toAmplifier(pick(RemedySettings.ACCUMULATION)));
            }
            case GINGER -> {
                warm(player);
                CTDMobEffects.give(player, CTDMobEffects.HASTENED, pick(RemedySettings.HASTE) / 100f, pick(RemedySettings.HASTE_TICKS));
            }
            case DEW -> ToxicityManager.add(player, -pick(RemedySettings.TOXICITY));
            case MUSHROOM -> give(player, MobEffects.NIGHT_VISION, pick(RemedySettings.NIGHT_VISION_TICKS), 0);
            case ANTIDOTE -> {
                cure(player);
                give(player, CTDMobEffects.HUNDRED_VENOMS, pick(RemedySettings.IMMUNITY_TICKS), 0);
            }
            case DAWN -> give(player, MobEffects.DAMAGE_BOOST, pick(RemedySettings.STRENGTH_TICKS), 0);
            case LILY -> give(player, CTDMobEffects.ACCUMULATION, RemedySettings.CALM_TICKS, CTDMobEffects.toAmplifier(pick(RemedySettings.CALM)));
            case LINGZHI -> give(player, MobEffects.HEALTH_BOOST, RemedySettings.LIFE_TICKS, pick(RemedySettings.LIFE));
        }
    }

    /** Laid on a wound: it works at once. */
    public void lay(LivingEntity body) {
        switch (kind) {
            case GINSENG -> body.heal(pick(RemedySettings.HEAL));
            case GINGER -> {
                warm(body);
                body.heal(pick(RemedySettings.SMALL_HEAL));
            }
            case DEW -> {
                body.clearFire();
                give(body, MobEffects.FIRE_RESISTANCE, pick(RemedySettings.FIRE_RESISTANCE_TICKS), 0);
            }
            case MUSHROOM -> give(body, MobEffects.ABSORPTION, RemedySettings.ABSORPTION_TICKS, pick(RemedySettings.ABSORPTION));
            case ANTIDOTE -> cure(body);
            case DAWN -> give(body, MobEffects.REGENERATION, pick(RemedySettings.REGENERATION_TICKS), 0);
            case LILY -> purify(body);
            case LINGZHI -> body.heal(pick(RemedySettings.GREAT_HEAL));
        }
    }

    private static void warm(LivingEntity body) {
        body.setTicksFrozen(0);
        body.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    /** All that venoms do. */
    private static void cure(LivingEntity body) {
        warm(body);
        body.removeEffect(MobEffects.POISON);
        body.removeEffect(CTDMobEffects.STUNNED);
    }

    private static void purify(LivingEntity body) {
        warm(body);
        List.copyOf(body.getActiveEffects()).stream().map(MobEffectInstance::getEffect)
                .filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL).forEach(body::removeEffect);
    }

    private static void give(LivingEntity body, Holder<MobEffect> effect, int ticks, int amplifier) {
        body.addEffect(new MobEffectInstance(effect, ticks, amplifier));
    }
}
