package net.ctd.ctdmod.blockentity.alchemy;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.api.CTDInventoryBlock;
import net.ctd.ctdmod.blockentity.CTDRecipeBlockEntity;
import net.ctd.ctdmod.blockentity.component.DroppedItemIntake;
import net.ctd.ctdmod.blockentity.component.WorkstationInventory;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.minigame.MiniGameEndReason;
import net.ctd.ctdmod.minigame.MiniGameHost;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.minigame.MiniGameSession;
import net.ctd.ctdmod.recipe.AlchemyInput;
import net.ctd.ctdmod.recipe.AlchemyRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Alchemy cauldron: a {@link WorkstationInventory} of 9 inputs (piles at the bottom) and 1 output
 * (floating above), filled by hand, by hoppers and pipes, or by items dropped on it.
 * <p>
 * The cauldron never crafts on its own: when the inputs match a recipe and a strong enough
 * {@link AlchemyFlame} burns under it, right-clicking with an empty hand starts the refining
 * mini-game ({@link RefiningGame}). Other players can join the refining by right-clicking too.
 * The cauldron is the {@link MiniGameHost}: it locks the inputs during the game and turns the
 * result into a graded pill, sludge or an explosion. Sneak + right-click takes items back.
 */
public class AlchemyCauldronEntity extends CTDRecipeBlockEntity<AlchemyInput, AlchemyRecipe>
        implements CTDInventoryBlock<ItemStack, WorkstationInventory>, MiniGameHost, DroppedItemIntake.Receiver,
        InsightProvider {
    public static final int INPUT_SLOTS = 9;
    /** Players farther than this (squared distance) from the cauldron stop refining. */
    private static final double MAX_REFINING_DISTANCE_SQR = 8 * 8;
    /** Ticks between two progress updates sent to the players watching the cauldron. */
    private static final int PROGRESS_SYNC_INTERVAL = 10;
    /** Explosion power of a failed refining (no block damage). */
    private static final float EXPLOSION_POWER = 1.5f;

    private final WorkstationInventory inventory = new WorkstationInventory(INPUT_SLOTS, 1, this::setChanged)
            .lockInputsWhen(this::isRefining)
            .onInputsChanged(this::updateRecipe);

    /** The refining in progress, or {@code null}. Not saved: a game never survives a restart. */
    @Nullable
    private MiniGameSession refining;
    /** Client copy of "someone is refining", synced for the animation. */
    private boolean refiningOnClient;

    public AlchemyCauldronEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.ALCHEMY_CAULDRON.get(), pos, state, CTDRecipeTypes.ALCHEMY_TYPE);
    }

    @Override
    public void tick() {
        if (level.isClientSide()) {
            // Smooth the animation between the server's progress updates
            var recipe = getCurrentRecipe();
            if (refiningOnClient && recipe != null && craftProgress < recipe.value().craftTime() - 1) {
                craftProgress++;
            }
            return;
        }
        if (refining != null && refining.game() instanceof RefiningGame game) {
            spawnRefiningParticles(game);
            var recipe = getCurrentRecipe();
            if (level.getGameTime() % PROGRESS_SYNC_INTERVAL == 0 && recipe != null) {
                craftProgress = Math.round(game.progress() * recipe.value().craftTime());
                setChanged();
            }
        }
    }

    @Override
    protected AlchemyInput createRecipeInput() {
        return new AlchemyInput(inventory.inputList(), FluidStack.EMPTY);
    }

    // REFINING (mini-game host)

    public boolean isRefining() {
        return level != null && level.isClientSide() ? refiningOnClient : refining != null;
    }

    /**
     * Starts the refining mini-game for the player, or makes them join the one in progress.
     * Otherwise tells the player what is missing.
     *
     * @return {@code true} if the player is now refining
     */
    public boolean tryRefine(ServerPlayer player) {
        if (refining != null) {
            if (MiniGameManager.join(player, refining)) {
                return true;
            }
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.busy"), true);
            return false;
        }
        RecipeHolder<AlchemyRecipe> recipe = getCurrentRecipe();
        if (recipe == null) {
            return false;
        }
        Optional<Holder.Reference<AlchemyFlame>> flame = AlchemyFlame.under(level, worldPosition);
        if (flame.isEmpty()) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.no_flame"), true);
            return false;
        }
        if (recipe.value().rank() > flame.get().value().maxRank()) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.flame_too_weak",
                    AlchemyFlame.displayName(flame.get())), true);
            return false;
        }
        RefiningGame game = new RefiningGame(recipe.value().refining(), recipe.value().craftTime(),
                recipe.value().rank(), flame.get().value());
        refining = MiniGameManager.start(player, game, this);
        if (refining == null) {
            return false;
        }
        craftProgress = 0;
        setChanged();
        return true;
    }

    @Override
    public boolean canContinue(ServerPlayer player) {
        return !isRemoved()
                && level.getBlockEntity(worldPosition) == this
                && player.level() == level
                && player.distanceToSqr(worldPosition.getCenter()) <= MAX_REFINING_DISTANCE_SQR
                && AlchemyFlame.under(level, worldPosition).isPresent()
                && currentRecipeMatches();
    }

    @Override
    public void onMiniGameEnd(MiniGameSession session, MiniGameEndReason reason) {
        refining = null;
        craftProgress = 0;
        if (isRemoved() || !(session.game() instanceof RefiningGame game)) {
            setChanged();
            return;
        }
        RecipeHolder<AlchemyRecipe> recipe = getCurrentRecipe();
        int mastery = Math.round(game.mastery() * 100);
        switch (reason) {
            case COMPLETED -> {
                int grade = game.grade();
                if (recipe != null && grade > 0) {
                    craft(recipe, grade, game.flame());
                    tell(session, Component.translatable("alchemy.ctdmod.success",
                            ItemGrade.fromLevel(grade).displayName(), mastery));
                } else {
                    // Below the threshold the ingredients turn to sludge
                    // TODO give "Boue Toxique" once the item exists
                    consumeIngredients(recipe);
                    level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 0.8f);
                    ((ServerLevel) level).sendParticles(ParticleTypes.LARGE_SMOKE, worldPosition.getX() + 0.5,
                            worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 20, 0.25, 0.2, 0.25, 0.02);
                    tell(session, Component.translatable("alchemy.ctdmod.failed", mastery));
                }
            }
            case FAILED -> {
                consumeIngredients(recipe);
                level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                        EXPLOSION_POWER, Level.ExplosionInteraction.NONE);
                tell(session, Component.translatable("alchemy.ctdmod.exploded"));
            }
            case ABORTED -> {
                // Nothing is lost: the ingredients stay in the cauldron
            }
        }
        updateRecipe();
        setChanged();
    }

    private static void tell(MiniGameSession session, Component message) {
        session.players().forEach(player -> player.displayClientMessage(message, true));
    }

    private void spawnRefiningParticles(RefiningGame game) {
        if (level.getGameTime() % 4 != 0) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.95;
        double z = worldPosition.getZ() + 0.5;
        switch (game.state().zone()) {
            case STABLE -> serverLevel.sendParticles(game.stage() == RefiningGame.Stage.CONDENSATION
                    ? ParticleTypes.CLOUD : ParticleTypes.HAPPY_VILLAGER, x, y, z, 2, 0.2, 0.05, 0.2, 0.0);
            case HOT -> serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 3, 0.2, 0.05, 0.2, 0.01);
            case COLD -> {
            }
        }
    }

    // CRAFTING

    /** Takes the recipe's ingredients out of the inputs. */
    private boolean consumeIngredients(@Nullable RecipeHolder<AlchemyRecipe> holder) {
        if (holder == null) {
            return false;
        }
        int[] consumption = holder.value().computeConsumption(createRecipeInput());
        if (consumption == null) {
            return false;
        }
        inventory.consumeInputs(consumption);
        return true;
    }

    /** Consumes the ingredients and puts the graded result in the output (twice, by flame luck). */
    private void craft(RecipeHolder<AlchemyRecipe> holder, int grade, AlchemyFlame flame) {
        AlchemyRecipe recipe = holder.value();
        AlchemyInput input = createRecipeInput();
        if (!consumeIngredients(holder)) {
            return;
        }
        ItemStack result = GradedItemStack.createFromStack(recipe.assemble(input, level.registryAccess()), grade).getStack();
        if (level.random.nextFloat() < flame.doubleChance()) {
            result.grow(result.getCount());
        }
        DroppedItemIntake.eject(level, worldPosition, inventory.addOutput(result));

        if (level instanceof ServerLevel serverLevel) {
            recipe.onComplete().ifPresent(effect -> effect.apply(serverLevel, worldPosition));
        }
    }

    // PLAYER INTERACTION (server side)

    /**
     * Puts the given stack into the inputs, merging with matching stacks first.
     * The stack is not consumed for players in creative mode.
     */
    @Override
    public void addObject(ItemStack stack, @Nullable Player player) {
        ItemStack remainder = inventory.insertInput(stack, false);
        int inserted = stack.getCount() - remainder.getCount();
        if (inserted <= 0) {
            return;
        }
        if (player == null || !player.hasInfiniteMaterials()) {
            stack.shrink(inserted);
        }
        playPickupSound();
    }

    @Override
    public ItemStack receiveDroppedItem(ItemStack stack) {
        ItemStack remainder = inventory.insertInput(stack, false);
        if (remainder.getCount() != stack.getCount()) {
            playPickupSound();
        }
        return remainder;
    }

    /** Gives the output to the player, or else the last input stack. */
    public void takeOutputOrLastInput(Player player) {
        ItemStack output = inventory.takeFirstOutput();
        giveToPlayer(output.isEmpty() ? inventory.takeLastInput() : output, player);
    }

    /** Removes the last input stack and gives it to the player (dropped if their inventory is full). */
    @Override
    public ItemStack removeObject(int slot, @Nullable Player player) {
        if (slot != inventory.lastInputSlot()) {
            return ItemStack.EMPTY; // Only the last stack can be taken, to keep the piles in order
        }
        ItemStack stack = inventory.takeLastInput();
        if (player != null) {
            giveToPlayer(stack.copy(), player);
        }
        return stack;
    }

    private void giveToPlayer(ItemStack stack, Player player) {
        if (stack.isEmpty()) {
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, stack);
        playPickupSound();
    }

    private void playPickupSound() {
        level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    // INVENTORY

    /** Drops inputs and output, used when the block is broken. */
    public void dropContents() {
        inventory.dropAll(level, worldPosition);
        resetCrafting();
    }

    @Override
    public int getInventorySize() {
        return INPUT_SLOTS;
    }

    @Override
    public ItemStack getObject(int slot) {
        return inventory.inputs().getStackInSlot(slot);
    }

    @Override
    public WorkstationInventory getInventory() {
        return inventory;
    }

    // INSIGHT

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        AlchemyCauldronInsight.fill(this, tooltip, context);
    }

    // NBT AND SYNC

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        inventory.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.load(tag, registries);
        // Only present in client updates
        refiningOnClient = tag.getBoolean("Refining");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        inventory.save(tag, registries);
        tag.putBoolean("Refining", refining != null);
        return tag;
    }
}
