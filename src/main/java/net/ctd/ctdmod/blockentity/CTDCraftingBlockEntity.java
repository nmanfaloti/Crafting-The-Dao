package net.ctd.ctdmod.blockentity;

import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.api.CTDSyncedBlockEntity;
import net.ctd.ctdmod.recipe.CTDTimedRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base class for blocks that run a timed recipe from the vanilla {@link net.minecraft.world.item.crafting.RecipeManager}.
 * <p>
 * Subclasses provide the recipe input and perform the craft; this class finds the recipe, counts the
 * ticks, saves the state and syncs it to clients (who run the same timer to animate).
 *
 * @param <I> the recipe input built from the block's contents
 * @param <R> the recipe class
 */
public abstract class CTDCraftingBlockEntity<I extends RecipeInput, R extends CTDTimedRecipe<I>>
        extends BlockEntity implements CTDSyncedBlockEntity {
    private static final String TAG_CRAFT_PROGRESS = "CraftProgress";
    private static final String TAG_CURRENT_RECIPE = "CurrentRecipe";

    private final Supplier<RecipeType<R>> recipeType;

    @Nullable
    private RecipeHolder<R> currentRecipe = null;
    /** Recipe id read from NBT, resolved once the level (and its RecipeManager) is available. */
    @Nullable
    private ResourceLocation pendingRecipeId = null;
    protected int craftProgress = 0;

    protected CTDCraftingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            Supplier<RecipeType<R>> recipeType) {
        super(type, pos, state);
        this.recipeType = recipeType;
    }

    /** Builds the recipe input from the current contents. */
    protected abstract I createRecipeInput();

    /**
     * Called on the server when the craft time is reached and the recipe still matches.
     * Must consume the ingredients and produce the result.
     */
    protected abstract void performCraft(RecipeHolder<R> recipe);

    /** Called every tick by the block's ticker, on both sides. */
    public abstract void tick();

    // RECIPE STATE

    public boolean isCrafting() {
        return getCurrentRecipe() != null;
    }

    @Nullable
    public RecipeHolder<R> getCurrentRecipe() {
        resolvePendingRecipe();
        return currentRecipe;
    }

    public int getCraftProgress() {
        return craftProgress;
    }

    public void resetCrafting() {
        currentRecipe = null;
        pendingRecipeId = null;
        craftProgress = 0;
    }

    /**
     * Looks up the recipe matching the current contents. Call it on the server whenever the contents change.
     * Progress is kept if the same recipe still matches.
     */
    public void updateRecipe() {
        if (level == null || level.isClientSide()) {
            return;
        }
        RecipeHolder<R> found = level.getRecipeManager()
                .getRecipeFor(recipeType.get(), createRecipeInput(), level)
                .orElse(null);
        RecipeHolder<R> current = getCurrentRecipe();

        if (found == null && current == null) {
            return;
        }
        if (found != null && current != null && found.id().equals(current.id())) {
            return;
        }
        currentRecipe = found;
        craftProgress = 0;
        setChanged();
    }

    // TICK LOGIC

    protected void tickCrafting() {
        RecipeHolder<R> recipe = getCurrentRecipe();
        if (recipe == null) {
            return;
        }
        craftProgress++;

        if (!level.isClientSide() && craftProgress >= recipe.value().craftTime()) {
            if (recipe.value().matches(createRecipeInput(), level)) {
                performCraft(recipe);
            }
            resetCrafting();
            updateRecipe(); // Chain the next craft if enough ingredients are left
            setChanged();
        }
    }

    @SuppressWarnings("unchecked")
    private void resolvePendingRecipe() {
        if (pendingRecipeId == null || level == null) {
            return;
        }
        RecipeType<R> type = recipeType.get();
        currentRecipe = level.getRecipeManager().byKey(pendingRecipeId)
                .filter(holder -> holder.value().getType() == type)
                .map(holder -> (RecipeHolder<R>) holder)
                .orElse(null);
        if (currentRecipe == null) {
            craftProgress = 0; // The recipe was removed or renamed by a datapack
        }
        pendingRecipeId = null;
    }

    // NBT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeCraftingState(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        craftProgress = tag.getInt(TAG_CRAFT_PROGRESS);
        currentRecipe = null;
        pendingRecipeId = tag.contains(TAG_CURRENT_RECIPE)
                ? ResourceLocation.tryParse(tag.getString(TAG_CURRENT_RECIPE))
                : null;
    }

    private void writeCraftingState(CompoundTag tag) {
        tag.putInt(TAG_CRAFT_PROGRESS, craftProgress);
        ResourceLocation id = currentRecipe != null ? currentRecipe.id() : pendingRecipeId;
        if (id != null) {
            tag.putString(TAG_CURRENT_RECIPE, id.toString());
        }
    }

    // SYNC

    /** Saves and sends the new state to the players tracking this block. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Subclasses add their own data (inventory, ...) to this tag. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        writeCraftingState(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        loadAdditional(tag, registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
