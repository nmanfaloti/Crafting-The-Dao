package net.ctd.ctdmod.blockentity.alchemy;

import java.util.function.BiFunction;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.CauldronTier;
import net.ctd.ctdmod.alchemy.FusionOrder;
import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.alchemy.RefiningSetup;
import net.ctd.ctdmod.alchemy.alchemist.Alchemist;
import net.ctd.ctdmod.alchemy.alchemist.Alchemists;
import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.alchemy.pill.Pill;
import net.ctd.ctdmod.alchemy.pill.PillBirth;
import net.ctd.ctdmod.alchemy.pill.PillBirthTimeline;
import net.ctd.ctdmod.api.CTDInventoryBlock;
import net.ctd.ctdmod.block.alchemy.AlchemyCauldron;
import net.ctd.ctdmod.blockentity.CTDRecipeBlockEntity;
import net.ctd.ctdmod.blockentity.component.DroppedItemIntake;
import net.ctd.ctdmod.blockentity.component.WorkstationInventory;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.minigame.MiniGameEndReason;
import net.ctd.ctdmod.minigame.MiniGameHost;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.minigame.MiniGameSession;
import net.ctd.ctdmod.multiblock.MultiblockController;
import net.ctd.ctdmod.multiblock.MultiblockShapes;
import net.ctd.ctdmod.multiblock.MultiblockState;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.PillBirthPayload;
import net.ctd.ctdmod.network.RefiningFailurePayload;
import net.ctd.ctdmod.network.RefiningPulsePayload;
import net.ctd.ctdmod.recipe.AlchemyInput;
import net.ctd.ctdmod.recipe.AlchemyRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Alchemy cauldron: a {@link WorkstationInventory} of 9 inputs (piles at the bottom) and 1 output
 * (floating above), filled by hand, by hoppers and pipes, or by items dropped on it.
 * <p>
 * The cauldron never crafts on its own: when the inputs match a recipe and a strong enough
 * {@link AlchemyFlame} burns under it, right-clicking with an empty hand starts the refining
 * mini-game ({@link RefiningGame}). Other players can join the refining by right-clicking too.
 * At the Fusion the ingredients float over the pot, and the players send them back in, in order.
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
    /** Most things that can float over the pot during the Fusion. */
    public static final int MAX_FLOATING = 9;
    /** Players farther than this (squared distance) from the cauldron stop refining. */
    private static final double MAX_REFINING_DISTANCE_SQR = 8 * 8;
    /** Ticks between two progress updates sent to the players watching the cauldron. */
    private static final int PROGRESS_SYNC_INTERVAL = 10;
    /** Explosion power of a failed refining (no block damage). */
    private static final float EXPLOSION_POWER = 1.5f;
    /** Ticks the lid takes to open or close. */
    public static final int LID_TIME = 20;
    private static final String WEAR_TAG = "Wear";

    private final WorkstationInventory inventory = new WorkstationInventory(INPUT_SLOTS, 1, this::setChanged)
            .lockInputsWhen(this::isBusy)
            .onInputsChanged(this::onInputsChanged);

    /** The refining in progress, or {@code null}. Not saved: a game never survives a restart. */
    @Nullable
    private MiniGameSession refining;
    /** What the skill of the alchemist who started it takes off the toxicity of the pills, in percent. */
    private int purity;
    /** Ticks before the pot explodes, 0 when it does not. */
    private int ticksToBlast;
    /** The pill coming out of the pot, or {@code null}; its grade is only told once it is refined. Not saved. */
    @Nullable
    private PillBirthPayload newborn;
    private int newbornAge;
    private Runnable announcement = () -> { };
    /** The stage last sent to the clients. */
    @Nullable
    private RefiningGame.Stage syncedStage;
    /** Client copy of "someone is refining", synced for the animation. */
    private boolean refiningOnClient;
    /** What floats over the pot during the Fusion; client side, {@code null} the rest of the time. */
    @Nullable
    private FloatingIngredients floatingOnClient;
    private static final String FLOATING_TAG = "Floating";
    /** Someone closed the lid of the empty pot. Anything put in opens it again. */
    private boolean lidShut;
    /** Game time from which the lid can be moved by hand. */
    private long lidRestsAt;
    private static final String LID_SHUT_TAG = "LidShut";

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
    private final CauldronRepair repair = new CauldronRepair(this);
    /** What the client shows of the wear. */
    private final CrackState cracks = new CrackState();
    private static final String REPAIRING_TAG = "Repairing";

    public AlchemyCauldronEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.ALCHEMY_CAULDRON.get(), pos, state, CTDRecipeTypes.ALCHEMY_TYPE);
    }

    @Override
    public void tick() {
        if (level.isClientSide()) {
            cracks.tick();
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
        if (ticksToBlast > 0 && --ticksToBlast == 0) {
            blast();
            if (isRemoved()) {
                return; // Shattered
            }
        }
        if (newborn != null) {
            newbornAge++;
            if (newbornAge == PillBirthTimeline.refinedAt(newborn.grade())) {
                PillBirth.push((ServerLevel) level, worldPosition, PillBirth.pushOf(newborn));
            }
            if (newbornAge >= PillBirthTimeline.openAt(newborn.grade())) {
                endBirth();
            }
        }
        repair.tick();
        if (refining != null && refining.game() instanceof RefiningGame game) {
            showFusion(game);
            if (game.stage() != syncedStage) {
                syncedStage = game.stage();
                setChanged();
            }
            if (level.getGameTime() % RefiningPulsePayload.INTERVAL == 0) {
                RefiningGame.State state = game.state();
                CTDNetworking.sendNear((ServerLevel) level, worldPosition.getCenter(), RefiningPulsePayload.RADIUS,
                        new RefiningPulsePayload(worldPosition, state.stage(), state.temperature(), state.danger(),
                                state.progress(), pillColor(getCurrentRecipe())));
            }
            var recipe = getCurrentRecipe();
            if (level.getGameTime() % PROGRESS_SYNC_INTERVAL == 0 && recipe != null) {
                craftProgress = Math.round(game.progress() * recipe.value().craftTime());
                setChanged();
            }
        }
    }

    @Override
    protected AlchemyInput createRecipeInput() {
        return AlchemyInput.today(inventory.inputList(), level);
    }

    // REFINING (mini-game host)

    public boolean isRefining() {
        return level != null && level.isClientSide() ? refiningOnClient : refining != null;
    }

    /** Whether a mini-game is played on the cauldron. */
    private boolean isBusy() {
        return isRefining() || repair.isRunning() || cracks.isRepairing();
    }

    /**
     * How hungry the fire under the cauldron is now, as the rank of a recipe (see
     * {@link net.ctd.ctdmod.alchemy.flame.PlayerFlame#burn}); 0 while it rests.
     */
    public int fireRank() {
        if (repair.isRunning()) {
            return tier().maxRank();
        }
        return isRefining() && !isFusing() && getCurrentRecipe() != null ? getCurrentRecipe().value().rank() : 0;
    }

    /** Whether the ingredients float over the pot, waiting to be sent back in order. */
    public boolean isFusing() {
        if (level != null && level.isClientSide()) {
            return floatingOnClient != null;
        }
        return refining != null && refining.game() instanceof RefiningGame game
                && game.stage() == RefiningGame.Stage.FUSION;
    }

    /** The lid is closed while refining, except during the Fusion, or when someone shut it. */
    public boolean isLidClosed() {
        return isRefining() && !isFusing() || lidShut;
    }

    public void setLidShut(boolean shut) {
        lidShut = shut;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Opens or closes the lid by hand, if there is one, nothing in the pot and the lid at rest. */
    public boolean toggleLid() {
        if (!isAssembled() || tier().formedModel().flatMap(CauldronTier.FormedModel::lid).isEmpty()
                || isBusy() || !isEmpty()) {
            return false;
        }
        if (level.getGameTime() >= lidRestsAt) {
            letLidRest();
            setLidShut(!lidShut);
        }
        return true;
    }

    /** A held click must not slam the lid again and again, nor close it right after emptying the pot. */
    private void letLidRest() {
        lidRestsAt = level.getGameTime() + LID_TIME;
    }

    private boolean isEmpty() {
        return inventory.lastInputSlot() < 0 && inventory.firstOutput().isEmpty();
    }

    private void onInputsChanged() {
        if (lidShut && level != null && !level.isClientSide() && !isEmpty()) {
            setLidShut(false);
        }
        updateRecipe();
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
        updateRecipe(); // Its herbs may have become too young since they were put in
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
        Alchemist alchemist = Alchemists.of(player);
        if (recipe.value().rank() > alchemist.maxRank()) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.alchemist_too_weak",
                    recipe.value().rank(), Alchemist.levelForRank(recipe.value().rank())), true);
            return false;
        }
        Optional<Holder.Reference<AlchemyFlame>> flame = AlchemyFlame.under(level, worldPosition);
        if (flame.isEmpty()) {
            boolean asleep = level.getBlockEntity(worldPosition.below()) instanceof FlameHearthEntity hearth && hearth.flame().isPresent();
            player.displayClientMessage(Component.translatable(asleep ? "alchemy.ctdmod.flame_asleep" : "alchemy.ctdmod.no_flame"), true);
            return false;
        }
        if (recipe.value().rank() > flame.get().value().maxRank()) {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.flame_too_weak",
                    AlchemyFlame.displayName(flame.get())), true);
            return false;
        }
        RefiningGame game = new RefiningGame(new RefiningSetup(recipe.value().refining(), recipe.value().craftTime(),
                recipe.value().rank(), () -> AlchemyFlame.influenceUnder(level, worldPosition), tier().greenZoneBonus() + alchemist.greenZoneBonus(), worldPosition,
                recipe.value().fusionOrder(createRecipeInput(), MAX_FLOATING),
                recipe.value().makesPills() ? alchemist.maxPills() : 0, recipe.value().maxGrade(createRecipeInput()),
                viewer -> knowsRecipe(viewer, recipe.id())));
        refining = MiniGameManager.start(player, game, this);
        if (refining == null) {
            return false;
        }
        changeHerbs(HerbAge::kept);
        purity = alchemist.purity();
        syncedStage = null;
        craftProgress = 0;
        setChanged();
        return true;
    }

    @Override
    public boolean canContinue(ServerPlayer player) {
        return canWorkHere(player)
                && AlchemyFlame.under(level, worldPosition).isPresent()
                && isAssembled()
                && currentRecipeMatches();
    }

    /** Whether the cauldron is still there, with the player near it. */
    boolean canWorkHere(ServerPlayer player) {
        return !isRemoved()
                && level.getBlockEntity(worldPosition) == this
                && player.level() == level
                && player.distanceToSqr(worldPosition.getCenter()) <= MAX_REFINING_DISTANCE_SQR;
    }

    private boolean knowsRecipe(UUID playerId, ResourceLocation recipe) {
        Player player = level.getPlayerByUUID(playerId);
        return player != null && Alchemists.of(player).knows(recipe);
    }

    // FUSION

    /** Sounds, sparks and messages for the ingredients the players just sent back. */
    private void showFusion(RefiningGame game) {
        for (FusionOrder.Pick pick = game.fusion().pollNews(); pick != null; pick = game.fusion().pollNews()) {
            boolean right = pick.right();
            level.playSound(null, worldPosition, right ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS, 1.0f, right ? 1.2f : 0.7f);
            ((ServerLevel) level).sendParticles(right ? ParticleTypes.END_ROD : ParticleTypes.LARGE_SMOKE,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, 10, 0.2, 0.15, 0.2, 0.02);
            RecipeHolder<AlchemyRecipe> recipe = getCurrentRecipe();
            if (!right && recipe != null) {
                tell(refining, Component.translatable("alchemy.ctdmod.fusion.too_early", pick.stack().getHoverName(),
                        Math.round(recipe.value().refining().fusionPenalty() * 100)));
            }
            setChanged();
        }
    }

    /** Right-click on the pot during the Fusion: sneaking gives up, otherwise joins or reminds what to do. */
    public void useDuringFusion(ServerPlayer player) {
        if (!refining.players().contains(player)) {
            tryRefine(player);
        } else if (player.isShiftKeyDown()) {
            MiniGameManager.leave(player);
        } else {
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.fusion.hint"), true);
        }
    }

    /** What floats over the pot, for the renderer and to aim at; {@code null} outside the Fusion. Client side. */
    @Nullable
    public FloatingIngredients floatingIngredients() {
        return floatingOnClient;
    }

    @Override
    public void onMiniGameEnd(MiniGameSession session, MiniGameEndReason reason) {
        RecipeHolder<AlchemyRecipe> recipe = getCurrentRecipe();
        refining = null;
        craftProgress = 0;
        if (isRemoved() || !(session.game() instanceof RefiningGame game)) {
            setChanged();
            return;
        }
        finish(session, game, reason, recipe);
        changeHerbs(HerbAge::aging);
        updateRecipe();
        setChanged();
    }

    /** Time stands still for the herbs on the fire, so that none becomes too young for the recipe there. */
    private void changeHerbs(BiFunction<HerbAge, Long, HerbAge> change) {
        for (ItemStack stack : inventory.inputList()) {
            if (stack.getItem() instanceof HerbItem) {
                HerbAge.set(stack, change.apply(HerbAge.of(stack), HerbAge.today(level)));
            }
        }
    }

    private void finish(MiniGameSession session, RefiningGame game, MiniGameEndReason reason, @Nullable RecipeHolder<AlchemyRecipe> recipe) {
        int color = pillColor(recipe);
        int mastery = Math.round(game.mastery() * 100);
        switch (reason) {
            case COMPLETED -> {
                int grade = game.grade();
                if (recipe != null && grade > 0) {
                    Component gradeName = ItemGrade.fromLevel(grade).displayName();
                    craft(recipe, grade, game, () -> conclude(session, recipe, grade, recipe.value().makesPills()
                            ? Component.translatable("alchemy.ctdmod.success_pills", gradeName, mastery, game.pills())
                            : Component.translatable("alchemy.ctdmod.success", gradeName, mastery)));
                    teach(session, recipe);
                } else {
                    // Below the threshold the ingredients turn to sludge
                    boolean saved = !loseIngredients(recipe);
                    if (!saved) {
                        DroppedItemIntake.eject(level, worldPosition, inventory.addOutput(CTDHerbs.TOXIC_SLUDGE.stack(1)));
                    }
                    showFailure(false, color);
                    conclude(session, recipe, 0, saved ? Component.translatable("alchemy.ctdmod.failed_saved", mastery)
                            : Component.translatable("alchemy.ctdmod.failed", mastery));
                }
            }
            case FAILED -> {
                boolean saved = !loseIngredients(recipe);
                showFailure(true, color);
                ticksToBlast = RefiningFailurePayload.FUSE;
                conclude(session, recipe, 0, Component.translatable(saved ? "alchemy.ctdmod.exploded_saved" : "alchemy.ctdmod.exploded"));
            }
            case ABORTED -> {
                // Nothing is lost: the ingredients stay in the cauldron
            }
        }
    }

    /**
     * Shows a pill coming out of this cauldron.
     *
     * @param announcement run once its grade is revealed
     */
    public void showBirth(PillBirthPayload birth, Runnable announcement) {
        endBirth();
        newborn = birth;
        newbornAge = 0;
        this.announcement = announcement;
        CTDNetworking.sendNear((ServerLevel) level, worldPosition.getCenter(), birth.radius(), birth);
    }

    private void endBirth() {
        if (newborn != null) {
            newborn = null;
            announcement.run();
        }
    }

    /** Gone or unloaded before the grade was told: it is told, and rewarded, now. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            endBirth();
        }
    }

    private void showFailure(boolean exploded, int color) {
        CTDNetworking.sendNear((ServerLevel) level, worldPosition.getCenter(), RefiningFailurePayload.RADIUS,
                new RefiningFailurePayload(worldPosition, exploded, color));
    }

    /** The explosion itself, once the Qi has collapsed into the pot. */
    private void blast() {
        level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5,
                EXPLOSION_POWER, Level.ExplosionInteraction.NONE);
        tier().onExplosion().react(this);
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

    /**
     * Tells how it ended, and what it taught.
     *
     * @param grade 0 for a failure
     */
    private void conclude(MiniGameSession session, @Nullable RecipeHolder<AlchemyRecipe> recipe, int grade, Component message) {
        for (ServerPlayer player : session.players()) {
            int xp = recipe == null ? 0 : Alchemists.reward(player, recipe.value().rank(), grade,
                    AlchemyFlame.influenceUnder(level, worldPosition).experience());
            player.displayClientMessage(xp == 0 ? message
                    : message.copy().append(Component.translatable("alchemy.ctdmod.xp", xp)), true);
        }
    }

    private static void tell(MiniGameSession session, Component message) {
        session.players().forEach(player -> player.displayClientMessage(message, true));
    }

    /** Colour of the pill the recipe makes, or of plain Qi. */
    private int pillColor(@Nullable RecipeHolder<AlchemyRecipe> recipe) {
        return recipe == null ? Pill.PLAIN_QI
                : Pill.of(level.registryAccess(), recipe.value().result().getItem()).map(Pill::color).orElse(Pill.PLAIN_QI);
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

    /**
     * A failure takes the ingredients, unless the flame keeps them whole.
     *
     * @return whether they are lost
     */
    private boolean loseIngredients(@Nullable RecipeHolder<AlchemyRecipe> recipe) {
        if (level.random.nextFloat() < AlchemyFlame.influenceUnder(level, worldPosition).refund()) {
            return false;
        }
        consumeIngredients(recipe);
        return true;
    }

    /** Consumes the ingredients and puts the graded pills in the output (twice as many, by flame luck). */
    private void craft(RecipeHolder<AlchemyRecipe> holder, int grade, RefiningGame game, Runnable announcement) {
        AlchemyRecipe recipe = holder.value();
        AlchemyInput input = createRecipeInput();
        if (!consumeIngredients(holder)) {
            return;
        }
        ItemStack result = GradedItemStack.createFromStack(recipe.assemble(input, level.registryAccess()), grade).getStack();
        result.setCount(result.getCount() * game.pills());
        if (level.random.nextFloat() < AlchemyFlame.influenceUnder(level, worldPosition).doubleChance()) {
            result.grow(result.getCount());
        }
        int pure = Math.max(purity, Math.round(100 * AlchemyFlame.influenceUnder(level, worldPosition).purity()));
        if (recipe.makesPills() && pure > 0) {
            result.set(CTDDataComponents.PURITY.get(), pure);
        }
        PillBirthPayload birth = new PillBirthPayload(worldPosition, result.copyWithCount(1), recipe.rank(), grade,
                pillColor(holder), level.random.nextLong(), false);
        DroppedItemIntake.eject(level, worldPosition, inventory.addOutput(result));
        if (recipe.makesPills()) {
            showBirth(birth, announcement);
        } else {
            announcement.run();
        }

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
        if (!isEmpty()) {
            letLidRest();
        }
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

    /** The mini-game that gives durability back. */
    public CauldronRepair repairing() {
        return repair;
    }

    /** The cracks to draw. Client side. */
    public CrackState cracks() {
        return cracks;
    }

    public boolean isWorn() {
        return tier().wears() && wear > 0;
    }

    /** Loses one point to a repair gone wrong, but never the last one. */
    void scorch() {
        if (durabilityLeft() > 1) {
            damage(1);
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
     * Gives durability back. The single entry point for every way of repairing ({@link CauldronRepair}; planned:
     * forge hammer + materials).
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
        tag.putBoolean(LID_SHUT_TAG, lidShut);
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
        lidShut = tag.getBoolean(LID_SHUT_TAG);
        pendingStructureTag = tag.copy();
        if (structure != null) {
            structure.load(tag);
        }
        // Only present in client updates
        refiningOnClient = tag.getBoolean("Refining");
        if (level != null && level.isClientSide()) {
            cracks.accept(tag.getBoolean(REPAIRING_TAG), wear);
            floatingOnClient = tag.contains(FLOATING_TAG)
                    ? FloatingIngredients.read(tag.getCompound(FLOATING_TAG), registries, floatingOnClient, level.getGameTime())
                    : null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        inventory.save(tag, registries);
        tag.putBoolean("Refining", refining != null);
        tag.putBoolean(REPAIRING_TAG, repair.isRunning());
        if (isFusing() && refining.game() instanceof RefiningGame game) {
            tag.put(FLOATING_TAG, FloatingIngredients.write(game.fusion(), registries));
        }
        tag.putBoolean(LID_SHUT_TAG, lidShut);
        tag.putInt(WEAR_TAG, wear);
        if (structure() != null) {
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
