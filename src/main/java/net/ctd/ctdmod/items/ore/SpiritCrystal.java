package net.ctd.ctdmod.items.ore;

import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.GainQi;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Cristal d'Esprit : consommé d'un clic droit, il donne le Qi d'un court temps de méditation.
 * <p>
 * Quatre cristaux d'un rang en font un du rang suivant (recettes {@code ore/spirit_crystal_*}) : il donne autant de Qi
 * que les quatre réunis. Un cristal sans rang est mortel.
 */
public class SpiritCrystal extends CTDBaseItem {
    public SpiritCrystal(Item.Properties properties) {
        super(properties);
    }

    /** Durée de méditation que remplace ce cristal, en ticks. */
    public static double ticks(ItemStack stack) {
        int rangs = ItemGrade.clamp(GradedItemStack.getGradeFromStack(stack)) - ItemGrade.min().level();
        return CultivationSettings.SPIRIT_CRYSTAL_TICKS * Math.pow(CultivationSettings.SPIRIT_CRYSTAL_FUSION, rangs);
    }

    /** Le mortel n'a pas de rang : il s'empile avec ceux que donnent les Pierres d'Esprit. */
    public ItemStack ofGrade(ItemGrade grade) {
        ItemStack stack = new ItemStack(this);
        return grade == ItemGrade.MORTAL ? stack : GradedItemStack.createFromStack(stack, grade.level()).getStack();
    }

    @Override
    public void addToMainCreativeTab(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        for (ItemGrade grade : ItemGrade.values()) {
            output.accept(ofGrade(grade));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CultivationData data = player.getData(CTDAttachments.CULTIVATION);
        if (data.level() >= CultivationSettings.MAX_SUBLEVEL && data.qi() >= data.maxQi()) {
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            CultivationUtil.modifyQi(serverPlayer, GainQi.pourDuree(data, ticks(stack)));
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
