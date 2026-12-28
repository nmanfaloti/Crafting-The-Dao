package net.ctd.ctdmod.insect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.alchemy.pill.effect.HundredVenomsEffect;
import net.ctd.ctdmod.herb.Constitution;
import net.ctd.ctdmod.herb.Constitutions;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** What an insect gives: the older it is, the stronger. */
public record Venom(InsectKind kind, HerbStage stage) {
    private static final Codec<HerbStage> STAGE = Codec.stringResolver(stage -> stage.name().toLowerCase(java.util.Locale.ROOT),
            name -> java.util.Arrays.stream(HerbStage.values()).filter(stage -> stage.name().equalsIgnoreCase(name)).findFirst().orElse(null));

    public static final Venom DEFAULT = new Venom(InsectKind.BLACK_SCORPION, HerbStage.YOUNG);

    public static final Codec<Venom> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            InsectKind.CODEC.fieldOf("kind").forGetter(Venom::kind),
            STAGE.optionalFieldOf("stage", HerbStage.YOUNG).forGetter(Venom::stage)
    ).apply(instance, Venom::new));

    public static final StreamCodec<ByteBuf, Venom> STREAM_CODEC = StreamCodec.composite(
            InsectKind.STREAM_CODEC, Venom::kind,
            ByteBufCodecs.idMapper(i -> HerbStage.values()[Math.floorMod(i, HerbStage.values().length)], HerbStage::ordinal), Venom::stage,
            Venom::new);

    /** Whether no venom has a hold on this body. */
    public static boolean isRefusedBy(LivingEntity body) {
        return HundredVenomsEffect.protects(body) || body instanceof Player player && Constitutions.has(player, Constitution.PURE_HEART);
    }

    /** One bite, or one blow of a coated weapon. */
    public void strike(LivingEntity victim, LivingEntity from) {
        if (isRefusedBy(victim)) {
            return;
        }
        int rank = InsectSettings.strength(stage) - 1;
        switch (kind) {
            case AZURE_CENTIPEDE -> {
                if (from.getRandom().nextFloat() < InsectSettings.STUN_CHANCE[rank]) {
                    Stuns.stun(victim, InsectSettings.STUN_TICKS);
                }
            }
            case BLACK_SCORPION -> victim.addEffect(new MobEffectInstance(MobEffects.POISON, InsectSettings.POISON_TICKS[rank], rank), from);
            case ICE_SILKWORM -> {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, InsectSettings.COLD_TICKS[rank], rank), from);
                if (victim.canFreeze()) {
                    victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), InsectSettings.COLD_TICKS[rank] * 2));
                }
            }
        }
    }
}
