package net.ctd.ctdmod.insect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** The venom on a weapon, for some blows given by hand. Clients only know the blows left by steps, see {@link InsectSettings#TOLD_BLOWS}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public record VenomCoating(Venom venom, int blows) {
    public static final Codec<VenomCoating> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Venom.CODEC.fieldOf("venom").forGetter(VenomCoating::venom),
            ExtraCodecs.POSITIVE_INT.fieldOf("blows").forGetter(VenomCoating::blows)
    ).apply(instance, VenomCoating::new));

    public static final StreamCodec<ByteBuf, VenomCoating> STREAM_CODEC = StreamCodec.composite(
            Venom.STREAM_CODEC, VenomCoating::venom,
            ByteBufCodecs.VAR_INT, VenomCoating::toldBlows,
            VenomCoating::new);

    private int toldBlows() {
        return (blows + InsectSettings.TOLD_BLOWS - 1) / InsectSettings.TOLD_BLOWS * InsectSettings.TOLD_BLOWS;
    }

    /** Blades, and all the weapons a style is for but the bow, whose arrows carry nothing. */
    public static boolean canCoat(ItemStack weapon) {
        return weapon.is(ItemTags.SWORDS) || weapon.is(ItemTags.AXES) || CombatStyles.of(weapon).filter(style -> !style.equals("bow")).isPresent();
    }

    /** Coats the weapon with what is in the vial, instead of what it had. */
    static boolean coat(ItemStack weapon, ItemStack vial, Player player) {
        if (!canCoat(weapon)) {
            return false;
        }
        weapon.set(CTDDataComponents.VENOM_COATING.get(), new VenomCoating(VenomItem.venom(vial), InsectSettings.BLOWS));
        vial.shrink(1);
        player.playSound(SoundEvents.HONEY_BLOCK_SLIDE, 0.7f, 1.3f);
        return true;
    }

    @SubscribeEvent
    public static void onBlow(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || event.getEntity() == attacker) {
            return;
        }
        ItemStack weapon = attacker.getMainHandItem();
        VenomCoating coating = weapon.get(CTDDataComponents.VENOM_COATING.get());
        if (coating == null || !(attacker.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        coating.venom.strike(victim, attacker);
        level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(coating.venom.kind().color()).toVector3f(), 0.9f),
                victim.getX(), victim.getY(0.6), victim.getZ(), 6, 0.2, 0.25, 0.2, 0);
        if (coating.blows > 1) {
            weapon.set(CTDDataComponents.VENOM_COATING.get(), new VenomCoating(coating.venom, coating.blows - 1));
        } else {
            weapon.remove(CTDDataComponents.VENOM_COATING.get());
            level.playSound(null, attacker.blockPosition(), SoundEvents.HONEY_BLOCK_BREAK, SoundSource.PLAYERS, 0.5f, 1.5f);
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        VenomCoating coating = event.getItemStack().get(CTDDataComponents.VENOM_COATING.get());
        if (coating != null) {
            event.getToolTip().add(1, Component.translatable("tooltip.ctdmod.venom.coated", VenomItem.name(coating.venom), coating.blows)
                    .withColor(coating.venom.kind().color()));
        }
    }
}
