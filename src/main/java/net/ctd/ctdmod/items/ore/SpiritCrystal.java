package net.ctd.ctdmod.items.ore;

import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.GainQi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Cristal d'Esprit : consommé d'un clic droit, il donne le Qi d'un court temps de méditation. */
public class SpiritCrystal extends Item {
    public SpiritCrystal(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CultivationData data = player.getData(CTDAttachments.CULTIVATION);
        if (data.level() >= CultivationSettings.MAX_SUBLEVEL && data.qi() >= data.maxQi()) {
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            CultivationUtil.modifyQi(serverPlayer, GainQi.pourDuree(data, CultivationSettings.SPIRIT_CRYSTAL_TICKS));
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS,
                1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
            // Le Qi du cristal converge vers le dantian ; envoyé par le serveur, donc vu de tous.
            double y = player.getY() + player.getBbHeight() * 0.55;
            serverPlayer.serverLevel().sendParticles(CTDParticles.QI_ABSORB.get(), player.getX(), y, player.getZ(),
                40, 0.05, 0.1, 0.05, 1.1);
            serverPlayer.serverLevel().sendParticles(CTDParticles.QI_GLINT.get(), player.getX(), y, player.getZ(),
                8, 0.35, 0.45, 0.35, 0.01);
        }
        player.getCooldowns().addCooldown(this, CultivationSettings.SPIRIT_CRYSTAL_COOLDOWN_TICKS);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
