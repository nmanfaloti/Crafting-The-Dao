package net.ctd.ctdmod.herb;

import java.util.function.Supplier;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.insect.Venom;
import net.ctd.ctdmod.insect.VenomousInsect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** An herb that poisons whoever walks through it, or cuts it, without jade shears in hand. Venomous insects live on it, bees come to it unharmed, and villagers know where not to step. */
public class PoisonHerbBlock extends HerbBlock {
    public PoisonHerbBlock(Properties properties, HerbNeed need, ForgeElement element, Supplier<HerbItem> herb, boolean common) {
        super(properties, need, element, herb, common);
    }

    private static void poison(BlockState state, LivingEntity body) {
        if (years(state) >= HerbStage.YOUNG.years() && !(body instanceof VenomousInsect) && !(body instanceof Bee) && !(body instanceof Villager) && !body.getMainHandItem().is(JadeShearsItem.CUTTERS) && !Venom.isRefusedBy(body) && !body.hasEffect(MobEffects.POISON)) {
            body.addEffect(new MobEffectInstance(MobEffects.POISON, HerbSettings.POISON_TICKS));
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide() && entity instanceof LivingEntity body) {
            poison(state, body);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && !player.isCreative()) {
            poison(state, player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
