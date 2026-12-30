package net.ctd.ctdmod.skill.effect;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.SkillLightPayload;
import net.ctd.ctdmod.network.SoulDeparturePayload;
import net.ctd.ctdmod.skill.SkillEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The soul leaves the body and looks around: only the eyes of the player travel, see {@code SoulFlight}. For the server the body
 * never moves. The first wound calls the soul back.
 *
 * @param ticks   how long it can stay away
 * @param longer  ticks more for each rank
 * @param range   how far from the body it goes, in blocks
 * @param farther blocks more for each rank
 */
public record SoulDeparture(int ticks, int longer, float range, float farther) implements SkillEffect {
    private static final float SECOND = 20;

    public static final MapCodec<SoulDeparture> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(SoulDeparture::ticks),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("longer").forGetter(SoulDeparture::longer),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(SoulDeparture::range),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("farther").forGetter(SoulDeparture::farther)
    ).apply(in, SoulDeparture::new));

    @Override
    public MapCodec<SoulDeparture> codec() {
        return CODEC;
    }

    private int lasts(int rank) {
        return ticks + longer * (rank - 1);
    }

    private float reach(int rank) {
        return range + farther * (rank - 1);
    }

    @Override
    public List<Fact> facts(Player reader, int rank, float paid) {
        return List.of(Fact.of("soul_departure", "lasts", lasts(rank) / SECOND), Fact.of("soul_departure", "range", reach(rank)));
    }

    /** Known on both sides. */
    public static boolean isAway(Player player) {
        return player.getExistingData(CTDAttachments.SOUL_AWAY).orElse(0) > 0;
    }

    /** A body left in the air would fall. */
    @Override
    public boolean isArmed(Player caster) {
        return caster.onGround();
    }

    @Override
    public Component lack(Player caster) {
        return Component.translatable("message.ctdmod.skill.ground");
    }

    @Override
    public boolean isUnderWay(Player caster) {
        return isAway(caster);
    }

    @Override
    public boolean strike(ServerPlayer caster, int rank) {
        if (!caster.onGround()) {
            return false;
        }
        caster.setData(CTDAttachments.SOUL_AWAY, lasts(rank));
        tell(caster, new SoulDeparturePayload(lasts(rank), reach(rank)));
        SkillLightPayload.show(SkillLightPayload.Kind.AWAY, caster, lasts(rank));
        return true;
    }

    @Override
    public void callBack(ServerPlayer caster) {
        comeBack(caster);
    }

    private static void comeBack(ServerPlayer caster) {
        if (isAway(caster)) {
            caster.removeData(CTDAttachments.SOUL_AWAY);
            tell(caster, SoulDeparturePayload.BACK);
            SkillLightPayload.show(SkillLightPayload.Kind.BACK, caster, (int) SECOND / 2);
        }
    }

    private static void tell(ServerPlayer caster, SoulDeparturePayload payload) {
        if (caster.connection != null && caster.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(caster, payload);
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Away {
        private Away() {
        }

        @SubscribeEvent
        static void onTick(PlayerTickEvent.Post event) {
            if (event.getEntity() instanceof ServerPlayer player && isAway(player)) {
                int left = player.getData(CTDAttachments.SOUL_AWAY) - 1;
                if (left <= 0 || !player.isAlive()) {
                    comeBack(player);
                } else {
                    player.setData(CTDAttachments.SOUL_AWAY, left);
                }
            }
        }

        @SubscribeEvent
        static void onWound(LivingDamageEvent.Post event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                comeBack(player);
            }
        }

        /** Nobody strikes from afar with a body they left. */
        @SubscribeEvent
        static void onAttack(AttackEntityEvent event) {
            if (event.getEntity() instanceof ServerPlayer player && isAway(player)) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                comeBack(player);
            }
        }
    }
}
