package net.ctd.ctdmod.forge;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Melts the materials of a {@link ForgingRecipe}, and the one of an element with them, over a flame: out comes a {@link Billet}. */
public class ForgeHearthEntity extends ForgeStationEntity {
    private static final String ESSENCE_TAG = "Essence";

    private ItemStack essence = ItemStack.EMPTY;

    public ForgeHearthEntity(BlockPos pos, BlockState state) {
        super(Forge.FORGE_HEARTH_ENTITY.get(), pos, state);
    }

    /** Whether some recipe wants it, or it gives an element. */
    static boolean melts(Level level, ItemStack stack) {
        return ForgeElement.of(stack).isPresent() || ForgingRecipe.all(level).stream().anyMatch(recipe -> recipe.canComeFrom(List.of(stack.copyWithCount(1))));
    }

    @Override
    boolean accepts(ItemStack stack) {
        return stack.is(Forge.SPIRIT_HAMMER.get()) || melts(level, stack);
    }

    @Override
    protected void put(ServerPlayer player, ItemStack stack) {
        if (add(stack)) {
            stack.consume(1, player);
            level.playSound(null, worldPosition, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.3f);
            update();
            tell(player, whatIsMissing());
        } else if (ForgeElement.of(stack).isPresent() && essence.isEmpty()) {
            essence = stack.copyWithCount(1);
            stack.consume(1, player);
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1);
            update();
            tell(player, Component.translatable(INSIGHT + "essence", ForgeElement.of(essence).orElseThrow().displayName()));
        } else {
            tell(player, contents.isEmpty() ? Component.translatable("message.ctdmod.forge.does_not_fit") : whatIsMissing());
        }
    }

    /** Puts one more material in the hearth, if some recipe still wants it. The stack keeps it: the caller takes it. */
    private boolean add(ItemStack stack) {
        List<ItemStack> next = new ArrayList<>(contents);
        int same = 0;
        while (same < next.size() && !ItemStack.isSameItemSameComponents(next.get(same), stack)) {
            same++;
        }
        if (same < next.size()) {
            next.set(same, next.get(same).copyWithCount(next.get(same).getCount() + 1));
        } else {
            next.add(stack.copyWithCount(1));
        }
        if (ForgingRecipe.all(level).stream().noneMatch(recipe -> recipe.canComeFrom(next))) {
            return false;
        }
        contents.clear();
        contents.addAll(next);
        return true;
    }

    private Optional<ForgingRecipe> recipe() {
        return level.getRecipeManager().getRecipeFor(Forge.FORGING_RECIPE.get(), new ForgingRecipe.Contents(contents), level).map(RecipeHolder::value);
    }

    /** What to add for the weapon that lacks the least, or that it is ready. */
    private Component whatIsMissing() {
        Optional<ForgingRecipe> ready = recipe();
        if (ready.isPresent()) {
            return Component.translatable("message.ctdmod.forge.ready", ready.get().result().getHoverName());
        }
        List<ForgingRecipe> possible = ForgingRecipe.all(level).stream().filter(recipe -> recipe.canComeFrom(contents)).toList();
        if (possible.size() != 1) {
            return Component.translatable("message.ctdmod.forge.possible", possible.size());
        }
        MutableComponent missing = Component.empty();
        for (ForgingRecipe.Material material : possible.getFirst().materials()) {
            int count = material.missing(contents);
            if (count > 0) {
                missing.append(missing.getSiblings().isEmpty() ? "" : ", ").append(material.displayName(count));
            }
        }
        return Component.translatable("message.ctdmod.forge.missing", possible.getFirst().result().getHoverName(), missing);
    }

    @Override
    protected void start(ServerPlayer player, boolean hammer) {
        Optional<ForgingRecipe> recipe = recipe();
        Optional<ForgeFlame.Burning> fire = ForgeFlame.burning(level, worldPosition, player);
        if (recipe.isEmpty()) {
            tell(player, contents.isEmpty() ? Component.translatable("message.ctdmod.forge.empty") : whatIsMissing());
        } else if (fire.isEmpty()) {
            tell(player, Component.translatable("message.ctdmod.forge.no_flame"));
        } else {
            List<ItemStack> metals = contents.stream().map(ItemStack::copy).sorted(Comparator.comparingDouble(recipe.get()::heatOf)).toList();
            play(player, Billet.raw(recipe.get().weapon(), element(), fire), Stage.MELTING, metals, conditions(player, hammer, recipe.get().weapon().rank(), fire));
        }
    }

    /** The one of the material added for it, or the one a weapon forged again already has. */
    @Override
    public Optional<ForgeElement> element() {
        return ForgeElement.of(essence).or(() -> contents.stream().map(stack -> stack.get(Forge.ELEMENT.get())).filter(Objects::nonNull).findFirst());
    }

    @Override
    void useEmptyHand(ServerPlayer player) {
        ItemStack back = essence;
        super.useEmptyHand(player);
        if (essence.isEmpty()) {
            player.getInventory().placeItemBackInInventory(back);
        }
    }

    @Override
    void dropContents() {
        Block.popResource(level, worldPosition, essence);
        super.dropContents();
    }

    @Override
    protected void clear() {
        super.clear();
        essence = ItemStack.EMPTY;
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        Optional<ForgeFlame.Burning> fire = ForgeFlame.burning(level, worldPosition, context.player());
        if (contents.isEmpty()) {
            tooltip.problem(Component.translatable("message.ctdmod.forge.empty"));
        } else {
            tooltip.status(whatIsMissing());
            tooltip.nextStep(Component.translatable(INSIGHT + "melt"));
            tooltip.detail(Component.translatable(INSIGHT + "take"));
        }
        if (fire.isEmpty()) {
            tooltip.problem(Component.translatable("message.ctdmod.forge.no_flame"));
        }
        if (element().isEmpty()) {
            tooltip.detail(Component.translatable(INSIGHT + "put_essence"));
        }
        describe(tooltip, conditions(context.player(), holdsHammer(context), recipe().map(recipe -> recipe.weapon().rank()).orElse(WeaponRank.MORTAL), fire), fire, context.player());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(ESSENCE_TAG, essence.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        essence = ItemStack.parseOptional(registries, tag.getCompound(ESSENCE_TAG));
    }
}
