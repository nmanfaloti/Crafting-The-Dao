package net.ctd.ctdmod.blockentity.alchemy;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.block.alchemy.AlchemyCauldron;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.multiblock.MultiblockController;
import net.ctd.ctdmod.multiblock.MultiblockShapes;
import net.ctd.ctdmod.multiblock.MultiblockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.ctd.ctdmod.alchemy.FusionOrder;
import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.alchemy.RefiningSetup;
import net.ctd.ctdmod.alchemy.alchemist.Alchemists;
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
import net.minecraft.resources.ResourceLocation;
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
 * At the Fusion the cauldron gives the ingredients back, and the players put them in again, in order.
 * The cauldron is the {@link MiniGameHost}: it locks the inputs during the game and turns the
 * result into a graded pill, sludge or an explosion. Sneak + right-click takes items back.
 * <p>
 * The block decides the {@link CauldronTier} (clay, bronze, jade, dragon...): the highest pill rank,
 * a wider green zone, the durability, what an explosion does and the multiblock structure the
 * cauldron must be built into before it can refine.
 */
public class AlchemyCauldronEntity extends CTDRecipeBlockEntity<AlchemyInput, AlchemyRecipe>
        implements CTDInventoryBlock<ItemStack, WorkstationInventory>, MiniGameHost, DroppedItemIntake.Receiver,
        InsightProvider, MultiblockController {
    public static final int INPUT_SLOTS = 9;
    /** Players farther than this (squared distance) from the cauldron stop refining. */
    private static final double MAX_REFINING_DISTANCE_SQR = 8 * 8;
    /** Ticks between two progress updates sent to the players watching the cauldron. */
    private static final int PROGRESS_SYNC_INTERVAL = 10;
    /** Explosion power of a failed refining (no block damage). */
    private static final float EXPLOSION_POWER = 1.5f;
    private static final String WEAR_TAG = "Wear";

    private final WorkstationInventory inventory = new WorkstationInventory(INPUT_SLOTS, 1, this::setChanged)
            .lockInputsWhen(this::isRefining)
            .onInputsChanged(this::updateRecipe);

    /** The refining in progress, or {@code null}. Not saved: a game never survives a restart. */
    @Nullable
    private MiniGameSession refining;
    /** The recipe being refined: during the Fusion the inputs no longer match it. {@code null} when idle. */
    @Nullable
    private RecipeHolder<AlchemyRecipe> refinedRecipe;
    /** Whether the ingredients were given back for the Fusion. */
    private boolean fusionStarted;
    /** Client copy of "someone is refining", synced for the animation. */
    private boolean refiningOnClient;
    /** Client copy of "the ingredients are being added", for the lid and the insight. */
    private boolean fusingOnClient;
    private static final String REFINED_RECIPE_TAG = "RefinedRecipe";
    /** Recipe id received by the client, looked up on first use. */
    @Nullable
    private ResourceLocation refinedRecipeOnClient;
    /** Dev preview: draws the lid closed without refining (see {@code /ctd dev cauldron}). */
    private boolean lidPreviewClosed;
    private static final String LID_PREVIEW_TAG = "LidPreviewClosed";

    /** Resolved on first use from the block (tiers are datapack data). */
    @Nullable
    private CauldronTier tier;
    /** The multiblock structure, for tiers that have one; created on first use. */
    @Nullable
    private MultiblockState structure;
    /** Formed state read before the tier is known (loading), applied when the structure is created. */
    private CompoundTag pendingStructureTag = new CompoundTag();
    /** Shapes of the formed structure, lid closed and lid open; made on first use, from any thread. */
    private final Map<Boolean, MultiblockShapes> formedShapes = new ConcurrentHashMap<>();
    /** Durability lost to explosions (see {@link CauldronTier#durability()}). */
    private int wear;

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
        if (structure() != null) {
            structure.tick(level, worldPosition);
        }
        if (refining != null && refining.game() instanceof RefiningGame game) {
            if (game.stage() == RefiningGame.Stage.FUSION && !fusionStarted) {
                startFusion();
            }
            spawnRefiningParticles(game);
            if (level.getGameTime() % PROGRESS_SYNC_INTERVAL == 0 && refinedRecipe != null) {
                craftProgress = Math.round(game.progress() * refinedRecipe.value().craftTime());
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

    /** Whether the pot waits for the ingredients of the Fusion. */
    public boolean isFusing() {
        if (level != null && level.isClientSide()) {
            return fusingOnClient;
        }
        return refining != null && refining.game() instanceof RefiningGame game
                && game.stage() == RefiningGame.Stage.FUSION;
    }

    /** The lid is closed while refining, except to add ingredients, or when forced closed for a preview. */
    public boolean isLidClosed() {
        return isRefining() && !isFusing() || lidPreviewClosed;
    }

    /** Forces the lid closed (or back to normal) to preview the model; synced to clients. */
    public void setLidPreviewClosed(boolean closed) {
        lidPreviewClosed = closed;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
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
        if (!isAssembled()) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.structure_incomplete"), true);
            return false;
        }
        if (recipe.value().rank() > tier().maxRank()) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.cauldron_too_weak",
                    recipe.value().rank()), true);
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
        RefiningGame game = new RefiningGame(new RefiningSetup(recipe.value().refining(), recipe.value().craftTime(),
                recipe.value().rank(), flame.get().value(), tier().greenZoneBonus(), recipe.value().ingredients(),
                recipe.value().makesPills() ? Alchemists.of(player).maxPills() : 0,
                viewer -> knowsRecipe(viewer, recipe.id())));
        refining = MiniGameManager.start(player, game, this);
        if (refining == null) {
            return false;
        }
        refinedRecipe = recipe;
        fusionStarted = false;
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
                && isAssembled()
                && refinedRecipe != null
                && (isFusing() || refinedRecipe.value().computeConsumption(createRecipeInput()) != null);
    }

    private boolean knowsRecipe(UUID playerId, ResourceLocation recipe) {
        Player player = level.getPlayerByUUID(playerId);
        return player != null && Alchemists.of(player).knows(recipe);
    }

    // FUSION

    /** Gives the purified ingredients back to the alchemist, who must put them in again in order. */
    private void startFusion() {
        fusionStarted = true;
        int[] amounts = refinedRecipe.value().computeConsumption(createRecipeInput());
        if (amounts == null || refining.players().isEmpty()) {
            return; // The game ends by itself: canContinue no longer holds
        }
        ServerPlayer alchemist = refining.players().stream()
                .filter(player -> player.getUUID().equals(refining.owner()))
                .findFirst().orElse(refining.players().getFirst());
        inventory.consumeInputs(amounts).forEach(stack -> ItemHandlerHelper.giveItemToPlayer(alchemist, stack));
        level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0f, 1.3f);
        tell(refining, Component.translatable("alchemy.ctdmod.fusion.start"));
        setChanged();
    }

    /** A player adds the held ingredient during the Fusion. */
    public void addToFusion(ServerPlayer player, ItemStack held) {
        if (!isFusing() || !fusionStarted || !(refining.game() instanceof RefiningGame game)) {
            return;
        }
        if (!refining.players().contains(player)) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.fusion.not_yours"), true);
            return;
        }
        Component name = held.getHoverName();
        FusionOrder.Offer offer = game.offer(held);
        if (offer.verdict() == FusionOrder.Verdict.REFUSED) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.fusion.refused", name), true);
            return;
        }
        DroppedItemIntake.eject(level, worldPosition, inventory.putInput(held.copyWithCount(offer.amount()), false));
        held.consume(offer.amount(), player);
        boolean right = offer.verdict() == FusionOrder.Verdict.RIGHT;
        level.playSound(null, worldPosition, right ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.FIRE_EXTINGUISH,
                SoundSource.BLOCKS, 1.0f, right ? 1.2f : 0.7f);
        ((ServerLevel) level).sendParticles(right ? ParticleTypes.END_ROD : ParticleTypes.LARGE_SMOKE,
                worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 10, 0.2, 0.15, 0.2, 0.02);
        if (!right) {
            tell(refining, Component.translatable("alchemy.ctdmod.fusion.too_early", name,
                    Math.round(refinedRecipe.value().refining().fusionPenalty() * 100)));
        }
    }

    /** Right-click with an empty hand during the Fusion: sneaking gives up, otherwise joins or reminds what to do. */
    public void useDuringFusion(ServerPlayer player) {
        if (!refining.players().contains(player)) {
            tryRefine(player);
        } else if (player.isShiftKeyDown()) {
            MiniGameManager.leave(player);
        } else {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.fusion.hint"), true);
        }
    }

    /** On the client too: the recipe being refined, known while the inputs do not match it. */
    @Nullable
    public RecipeHolder<AlchemyRecipe> refinedRecipe() {
        if (refinedRecipe == null && refinedRecipeOnClient != null && level != null) {
            refinedRecipe = level.getRecipeManager().byKey(refinedRecipeOnClient)
                    .filter(holder -> holder.value() instanceof AlchemyRecipe)
                    .map(holder -> new RecipeHolder<>(holder.id(), (AlchemyRecipe) holder.value()))
                    .orElse(null);
        }
        return refinedRecipe;
    }

    @Override
    public void onMiniGameEnd(MiniGameSession session, MiniGameEndReason reason) {
        RecipeHolder<AlchemyRecipe> recipe = refinedRecipe;
        refining = null;
        refinedRecipe = null;
        craftProgress = 0;
        if (isRemoved() || !(session.game() instanceof RefiningGame game)) {
            setChanged();
            return;
        }
        int mastery = Math.round(game.mastery() * 100);
        switch (reason) {
            case COMPLETED -> {
                int grade = game.grade();
                if (recipe != null && grade > 0) {
                    craft(recipe, grade, game);
                    Component gradeName = ItemGrade.fromLevel(grade).displayName();
                    tell(session, recipe.value().makesPills()
                            ? Component.translatable("alchemy.ctdmod.success_pills", gradeName, mastery, game.pills())
                            : Component.translatable("alchemy.ctdmod.success", gradeName, mastery));
                    teach(session, recipe);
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
                tier().onExplosion().react(this);
                if (isRemoved()) {
                    return; // Shattered
                }
            }
            case ABORTED -> {
                // Nothing is lost: the ingredients stay in the cauldron
            }
        }
        updateRecipe();
        setChanged();
    }

    /** Whoever succeeds knows the recipe from then on. */
    private static void teach(MiniGameSession session, RecipeHolder<AlchemyRecipe> recipe) {
        for (ServerPlayer player : session.players()) {
            if (Alchemists.learn(player, recipe.id())) {
                player.sendSystemMessage(Component.translatable("alchemy.ctdmod.recipe_learned",
                        recipe.value().result().getHoverName()));
            }
        }
    }

    private static void tell(MiniGameSession session, Component message) {
        session.players().forEach(player -> player.displayClientMessage(message, true));
    }

    private void spawnRefiningParticles(RefiningGame game) {
        if (level.getGameTime() % 4 != 0 || !game.stage().isHeated()) {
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

    /** Consumes the ingredients and puts the graded pills in the output (twice as many, by flame luck). */
    private void craft(RecipeHolder<AlchemyRecipe> holder, int grade, RefiningGame game) {
        AlchemyRecipe recipe = holder.value();
        AlchemyInput input = createRecipeInput();
        if (!consumeIngredients(holder)) {
            return;
        }
        ItemStack result = GradedItemStack.createFromStack(recipe.assemble(input, level.registryAccess()), grade).getStack();
        result.setCount(result.getCount() * game.pills());
        if (level.random.nextFloat() < game.flame().doubleChance()) {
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

    // TIER, STRUCTURE AND DURABILITY

    public CauldronTier tier() {
        if (tier == null) {
            tier = level != null ? CauldronTier.of(level, getBlockState().getBlock())
                    : CauldronTier.fallback(getBlockState().getBlock());
        }
        return tier;
    }

    /** The multiblock structure, or {@code null} for a single-block cauldron. */
    @Override
    @Nullable
    public MultiblockState structure() {
        if (structure == null && level != null) {
            tier().structure().ifPresent(key -> {
                structure = new MultiblockState(key, this::onStructureChanged);
                structure.load(pendingStructureTag);
            });
        }
        return structure;
    }

    /** Follows the model, lid included, as it is now. */
    @Override
    public VoxelShape formedShape(BlockPos offset) {
        return formedShapes(isLidClosed()).inBlock(offset);
    }

    @Override
    public Set<BlockPos> formedCells() {
        Set<BlockPos> cells = new HashSet<>(formedShapes(true).cells());
        cells.addAll(formedShapes(false).cells());
        cells.remove(BlockPos.ZERO.below()); // The fire goes there
        return cells;
    }

    private MultiblockShapes formedShapes(boolean lidClosed) {
        return formedShapes.computeIfAbsent(lidClosed, tier().collision()::shapes);
    }

    /** Whether the cauldron can refine: single-block, or its structure is formed. */
    public boolean isAssembled() {
        return structure() == null || structure.isFormed();
    }

    /** A refining in progress stops on its own when the structure is undone (see {@link #canContinue}). */
    private void onStructureChanged() {
        // Also called while the core is being removed: it must not put itself back
        if (level.getBlockState(worldPosition).is(getBlockState().getBlock())) {
            level.setBlock(worldPosition, getBlockState().setValue(AlchemyCauldron.FORMED, structure.isFormed()),
                    Block.UPDATE_ALL);
        }
        setChanged();
    }

    @Override
    public void onPartRemoved(BlockPos partPos) {
        if (structure() != null) {
            structure.disassemble(level, worldPosition);
        }
    }

    /** Undoes the structure; called when the core is removed. */
    public void disassemble() {
        if (structure() != null) {
            structure.disassemble(level, worldPosition);
        }
    }

    public int durabilityLeft() {
        return Math.max(0, tier().durability() - wear);
    }

    /** Loses durability; breaks the cauldron when none is left. No effect on cauldrons that do not wear. */
    public void damage(int amount) {
        if (!tier().wears()) {
            return;
        }
        wear = Math.min(tier().durability(), wear + amount);
        setChanged();
        if (durabilityLeft() == 0) {
            shatter();
        }
    }

    /**
     * Gives durability back. The single entry point for every way of repairing (planned: forge
     * hammer + materials, Qi + flame).
     */
    public void repair(int amount) {
        wear = Math.max(0, wear - amount);
        setChanged();
    }

    /** Breaks the cauldron: its contents fall to the ground and the cauldron itself is lost. */
    public void shatter() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, 3, 0.4, 0.3, 0.4, 0.0);
        level.playSound(null, worldPosition, SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, 1.0f, 0.8f);
        level.destroyBlock(worldPosition, false); // onRemove drops the contents and undoes the structure
    }

    // NBT AND SYNC

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        inventory.save(tag, registries);
        tag.putInt(WEAR_TAG, wear);
        tag.putBoolean(LID_PREVIEW_TAG, lidPreviewClosed);
        if (structure != null) {
            structure.save(tag);
        } else {
            tag.merge(pendingStructureTag);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.load(tag, registries);
        wear = tag.getInt(WEAR_TAG);
        lidPreviewClosed = tag.getBoolean(LID_PREVIEW_TAG);
        pendingStructureTag = tag.copy();
        if (structure != null) {
            structure.load(tag);
        }
        // Only present in client updates
        refiningOnClient = tag.getBoolean("Refining");
        fusingOnClient = tag.getBoolean("Fusing");
        if (level != null && level.isClientSide()) {
            refinedRecipe = null;
        }
        refinedRecipeOnClient = tag.contains(REFINED_RECIPE_TAG) ? ResourceLocation.tryParse(tag.getString(REFINED_RECIPE_TAG)) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        inventory.save(tag, registries);
        tag.putBoolean("Refining", refining != null);
        tag.putBoolean("Fusing", isFusing());
        if (refinedRecipe != null) {
            tag.putString(REFINED_RECIPE_TAG, refinedRecipe.id().toString());
        }
        tag.putBoolean(LID_PREVIEW_TAG, lidPreviewClosed);
        tag.putInt(WEAR_TAG, wear);
        if (structure != null) {
            structure.save(tag);
        }
        return tag;
    }

    // ITEM COMPONENTS: the lost durability stays on the item when the cauldron is broken

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        wear = input.getOrDefault(CTDDataComponents.CAULDRON_WEAR.get(), 0);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (wear > 0) {
            builder.set(CTDDataComponents.CAULDRON_WEAR.get(), wear);
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(WEAR_TAG);
    }
}
