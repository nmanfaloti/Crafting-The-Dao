package net.ctd.ctdmod.skill.effect;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.network.SkillLightPayload;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * The body turns to diamond for a while: what strikes it hurts less.
 *
 * @param share  part of the damage that it stops
 * @param ticks  how long it lasts
 * @param longer ticks more for each rank
 */
public record DiamondBody(float share, int ticks, int longer) implements SkillEffect {
    private static final float SECOND = 20;
    private static final float WHOLE = 100;

    public static final MapCodec<DiamondBody> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Codec.floatRange(0, 1).fieldOf("share").forGetter(DiamondBody::share),
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(DiamondBody::ticks),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("longer").forGetter(DiamondBody::longer)
    ).apply(in, DiamondBody::new));

    /** Those whose diamond has not been struck yet: it serves with the first blow. */
    private static final Map<ServerPlayer, Runnable> UNTRIED = new WeakHashMap<>();

    @Override
    public MapCodec<DiamondBody> codec() {
        return CODEC;
    }

    private int lasts(int rank) {
        return ticks + longer * (rank - 1);
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(Fact.of("diamond_body", "share", share * WHOLE), Fact.of("diamond_body", "lasts", lasts(rank) / SECOND));
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        CTDMobEffects.give(caster, CTDMobEffects.HARDENED, share, lasts(rank));
        UNTRIED.put(caster, SkillCaster.of(caster).served());
        SkillLightPayload.show(SkillLightPayload.Kind.DIAMOND, caster, lasts(rank));
        return false;
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Struck {
        private Struck() {
        }

        @SubscribeEvent
        static void onDamage(LivingDamageEvent.Post event) {
            if (!UNTRIED.isEmpty() && event.getEntity() instanceof ServerPlayer player) {
                Runnable served = UNTRIED.remove(player);
                if (served != null && player.hasEffect(CTDMobEffects.HARDENED)) {
                    served.run();
                }
            }
        }
    }
}
