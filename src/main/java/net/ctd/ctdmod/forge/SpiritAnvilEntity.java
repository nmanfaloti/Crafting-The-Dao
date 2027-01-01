package net.ctd.ctdmod.forge;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Where a {@link Billet} is worked: hammered on the anvil while it is liquid, then plunged in the water once it is shaped. */
public class SpiritAnvilEntity extends ForgeStationEntity {
    public SpiritAnvilEntity(BlockPos pos, BlockState state) {
        super(Forge.SPIRIT_ANVIL_ENTITY.get(), pos, state);
    }

    private boolean isWater() {
        return getBlockState().is(Forge.QUENCHING_TROUGH.get());
    }

    private Optional<Billet> billet() {
        return contents.stream().map(stack -> stack.get(Forge.BILLET.get())).filter(Objects::nonNull).findFirst();
    }

    /** Raw materials too, to say where they go. */
    @Override
    boolean accepts(ItemStack stack) {
        return stack.has(Forge.BILLET.get()) || !isWater() && (stack.is(Forge.SPIRIT_HAMMER.get()) || ForgeHearthEntity.melts(level, stack));
    }

    @Override
    protected void put(ServerPlayer player, ItemStack stack) {
        Billet billet = stack.get(Forge.BILLET.get());
        if (billet == null) {
            tell(player, Component.translatable("message.ctdmod.forge.melt_first"));
        } else if (billet.shaped() != isWater()) {
            tell(player, Component.translatable("item.ctdmod.molten_metal." + (billet.shaped() ? "to_water" : "to_anvil")));
        } else if (!contents.isEmpty()) {
            tell(player, Component.translatable("message.ctdmod.forge.taken"));
        } else {
            contents.add(stack.split(1));
            level.playSound(null, worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 1, 0.8f);
            update();
            if (isWater()) {
                start(player, false);
            } else {
                tell(player, Component.translatable(INSIGHT + "strike"));
            }
        }
    }

    @Override
    protected void start(ServerPlayer player, boolean hammer) {
        billet().ifPresentOrElse(billet -> play(player, billet, isWater() ? Stage.QUENCHING : Stage.POURING, List.of(),
                        conditions(player, hammer, billet.result().rank(), billet.fire(level.registryAccess()))),
                () -> tell(player, Component.translatable("message.ctdmod.forge.empty_" + (isWater() ? "water" : "anvil"))));
    }

    @Override
    public Optional<ForgeElement> element() {
        return billet().flatMap(Billet::element);
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        Optional<Billet> billet = billet();
        if (billet.isEmpty()) {
            tooltip.nextStep(Component.translatable("message.ctdmod.forge.empty_" + (isWater() ? "water" : "anvil")));
        } else {
            tooltip.status(contents.getFirst().getHoverName());
            tooltip.nextStep(Component.translatable(INSIGHT + (isWater() ? "plunge" : "strike")));
            tooltip.detail(Component.translatable(INSIGHT + "take"));
        }
        Optional<ForgeFlame.Burning> fire = billet.flatMap(one -> one.fire(level.registryAccess()));
        describe(tooltip, conditions(context.player(), holdsHammer(context), billet.map(one -> one.result().rank()).orElse(WeaponRank.MORTAL), fire), fire, context.player());
    }
}
