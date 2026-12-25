package net.ctd.ctdmod.forge;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.trial.Melting;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.minigame.MiniGameEndReason;
import net.ctd.ctdmod.minigame.MiniGameHost;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.minigame.MiniGameSession;
import net.ctd.ctdmod.network.CTDNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Holds the materials of a {@link ForgingRecipe} and the one of an element, and turns the end of a {@link ForgingGame}
 * into a weapon or an explosion. Everything stays on the anvil until then, so nothing is lost if the game stops.
 */
public class SpiritAnvilEntity extends BlockEntity implements MiniGameHost, InsightProvider {
    private static final String INSIGHT = "insight.ctdmod.spirit_anvil.";
    private static final String CONTENTS_TAG = "Contents";
    private static final String ESSENCE_TAG = "Essence";
    private static final String STAGE_TAG = "Stage";
    private static final String WEAPON_TAG = "Weapon";
    private static final String FLAME_TAG = "Flame";
    private static final String FLAME_POWER_TAG = "FlamePower";
    private static final int NO_WEAPON = -1;
    private static final double REACH = 6;
    private static final int HEARTH_REACH = 2;
    /** Same power as a small cauldron explosion; it breaks no block. */
    private static final float EXPLOSION_POWER = 2;
    /** Qi taken by each rank to quench the weapon in its element. */
    private static final float QUENCH_QI = 20;

    private final List<ItemStack> contents = new ArrayList<>();
    private ItemStack essence = ItemStack.EMPTY;
    /** Not saved: a game does not outlive the server. */
    @Nullable
    private ForgingGame game;

    /** What burns over the anvil while someone forges, null for an ordinary fire. */
    @Nullable
    private ResourceLocation flame;
    private float flamePower = 1;

    // For the renderer, on the client.
    private long struckAt = Long.MIN_VALUE / 2;
    private float danger;
    /** Where the hammer struck on the piece, and the time before, 0 to 1. */
    private float struckAlong = 0.5f;
    private float struckFrom = 0.5f;
    @Nullable
    private Stage stage;
    /** Code of the weapon being forged. */
    private int weapon = NO_WEAPON;

    public SpiritAnvilEntity(BlockPos pos, BlockState state) {
        super(Forge.SPIRIT_ANVIL_ENTITY.get(), pos, state);
    }

    // USE

    /** Whether the anvil has a use for this, now or not. */
    public static boolean accepts(Level level, ItemStack stack) {
        return stack.is(Forge.SPIRIT_HAMMER.get()) || ForgeElement.of(stack).isPresent()
                || ForgingRecipe.all(level).stream().anyMatch(recipe -> recipe.canComeFrom(List.of(stack.copyWithCount(1))));
    }

    public void use(ServerPlayer player, ItemStack stack) {
        if (game != null) {
            tell(player, Component.translatable("message.ctdmod.forge.busy"));
        } else if (stack.is(Forge.SPIRIT_HAMMER.get())) {
            start(player, true);
        } else if (put(stack)) {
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

    /** Puts one more material on the anvil, if some recipe still wants it. The stack keeps it: the caller takes it. */
    private boolean put(ItemStack stack) {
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

    public void useEmptyHand(ServerPlayer player) {
        if (game != null) {
            tell(player, Component.translatable("message.ctdmod.forge.busy"));
        } else if (player.isSecondaryUseActive()) {
            contents.forEach(player.getInventory()::placeItemBackInInventory);
            player.getInventory().placeItemBackInInventory(essence);
            clear();
            update();
        } else {
            start(player, false);
        }
    }

    private void start(ServerPlayer player, boolean hammer) {
        Optional<ForgingRecipe> recipe = recipe();
        if (recipe.isEmpty()) {
            tell(player, contents.isEmpty() ? Component.translatable("message.ctdmod.forge.empty") : whatIsMissing());
            return;
        }
        SpiritWeaponItem result = recipe.get().weapon();
        List<Melting.Metal> metals = contents.stream().map(stack -> new Melting.Metal(stack.copy(), recipe.get().heatOf(stack))).toList();
        ForgingGame next = new ForgingGame(result, metals, element().orElse(null), conditions(player, hammer, result.rank()), level.getRandom(),
                event -> onEvent(player, event));
        ForgeFlame.burning(level, worldPosition, player).ifPresentOrElse(fire -> {
            flame = fire.flame().key().location();
            flamePower = fire.power();
        }, () -> flame = null);
        game = next;
        if (MiniGameManager.start(player, next, this) == null) {
            game = null;
        }
        update();
    }

    /** The element of the material on the anvil, or the one a weapon forged again already has. */
    public Optional<ForgeElement> element() {
        return ForgeElement.of(essence).or(() -> contents.stream().map(stack -> stack.get(Forge.ELEMENT.get())).filter(Objects::nonNull).findFirst());
    }

    private void onEvent(ServerPlayer player, ForgingGame.Event event) {
        boolean born = event == ForgingGame.Event.DONE;
        if (born) {
            game.show(forged(game, Optional.of(player)));
        }
        int color = born ? game.rank().color() : game.element().color();
        CTDNetworking.sendNear((ServerLevel) level, worldPosition.getCenter(), ForgeFxPayload.RADIUS,
                new ForgeFxPayload(worldPosition, event, game.stage(), color, born ? game.quality() : game.danger(), game.along()));
        ItemStack hammer = player.getMainHandItem();
        if (game.stage() == Stage.SHAPING && event.compareTo(ForgingGame.Event.MISS) <= 0 && hammer.is(Forge.SPIRIT_HAMMER.get())) {
            hammer.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
    }

    /** Only while someone forges: tells the players around when the forging goes on to something else. */
    void serverTick() {
        if (game != null && game.stage() != stage) {
            stage = game.stage();
            update();
        }
    }

    /** The flame that burns over the anvil while someone forges; empty for an ordinary fire. */
    public Optional<ForgeFlame.Burning> flame() {
        return flame == null ? Optional.empty() : level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME)
                .getHolder(flame).map(holder -> new ForgeFlame.Burning(holder, flamePower));
    }

    // PLACE

    private ForgeConditions conditions(Player player, boolean hammer, WeaponRank rank) {
        ForgeConditions.Tools tools = new ForgeConditions.Tools(hasHearth(), hammer, ForgeFlame.burning(level, worldPosition, player).map(ForgeFlame.Burning::gives).orElse(ForgeFlame.NONE));
        return ForgeConditions.of(element().orElse(null), climate(), tools, realm(player), rank);
    }

    private static int realm(Player player) {
        return CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level());
    }

    private ForgeConditions.Climate climate() {
        var biome = level.getBiome(worldPosition);
        return biome.is(Forge.HOT) ? ForgeConditions.Climate.HOT
                : biome.is(Forge.COLD_OR_WET) ? ForgeConditions.Climate.COLD_OR_WET : ForgeConditions.Climate.TEMPERATE;
    }

    private boolean hasHearth() {
        for (BlockPos near : BlockPos.betweenClosed(worldPosition.offset(-HEARTH_REACH, 0, -HEARTH_REACH),
                worldPosition.offset(HEARTH_REACH, 0, HEARTH_REACH))) {
            if (level.getBlockState(near).is(Forge.FORGE_HEARTH.get())) {
                return true;
            }
        }
        return false;
    }

    // END OF THE GAME

    @Override
    public boolean canContinue(ServerPlayer player) {
        return !isRemoved() && player.level() == level && player.distanceToSqr(worldPosition.getCenter()) <= REACH * REACH;
    }

    @Override
    public void onMiniGameEnd(MiniGameSession session, MiniGameEndReason reason) {
        if (isRemoved()) {
            return;                                              // broken: the metal was dropped
        }
        ForgingGame played = game;
        game = null;
        stage = null;
        Optional<ServerPlayer> smith = session.players().stream().findFirst();
        if (played.isExploding()) {
            boolean spared = played.spares();
            if (!spared) {
                clear();
            }
            smith.ifPresent(player -> tell(player, Component.translatable("message.ctdmod.forge." + (spared ? "spared" : "exploded")).withStyle(net.minecraft.ChatFormatting.RED)));
            level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, EXPLOSION_POWER,
                    Level.ExplosionInteraction.NONE);
        } else if (played.isStarted()) {
            if (reason == MiniGameEndReason.ABORTED) {
                played.giveUp();
            }
            ItemStack made = played.made().isEmpty() ? forged(played, smith) : played.made();
            clear();
            smith.ifPresent(player -> tell(player, Component.translatable("message.ctdmod.forge.done", made.getHoverName())));
            Block.popResource(level, worldPosition.above(), made);
        }
        update();
    }

    private ItemStack forged(ForgingGame played, Optional<ServerPlayer> smith) {
        WeaponRank rank = played.rank();
        Optional<ForgeElement> element = element().filter(e -> smith.isPresent() && canQuench(smith.get(), rank));
        return ForgeWeapons.of(played.weapon().kind(), rank).forged(element.orElse(null),
                played.work(element.orElse(null), smith.map(player -> player.getGameProfile().getName()).orElse("")));
    }

    /** The quench costs Qi and gives the weapon its element. */
    private static boolean canQuench(ServerPlayer player, WeaponRank rank) {
        float cost = QUENCH_QI * (rank.ordinal() + 1);
        if (player.getData(CTDAttachments.CULTIVATION).qi() < cost) {
            player.sendSystemMessage(Component.translatable("message.ctdmod.forge.no_qi"));
            return false;
        }
        CultivationUtil.modifyQi(player, -cost);
        return true;
    }

    private void clear() {
        contents.clear();
        essence = ItemStack.EMPTY;
    }

    public void dropContents() {
        contents.forEach(stack -> Block.popResource(level, worldPosition, stack));
        Block.popResource(level, worldPosition, essence);
        clear();
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    // CLIENT

    /** A strike seen by the client: the renderer swings the hammer. */
    public void onStruck(float danger, float along) {
        struckAt = level.getGameTime();
        struckFrom = struckAlong;
        struckAlong = along;
        this.danger = danger;
    }

    /** Ticks since the last strike. */
    public float sinceStruck(float partialTick) {
        return level.getGameTime() - struckAt + partialTick;
    }

    /** Where the hammer is over the piece, {@code moved} from 0 at its previous place to 1. */
    public float struckAlong(float moved) {
        return Mth.lerp(moved, struckFrom, struckAlong);
    }

    public float danger() {
        return danger;
    }

    public List<ItemStack> contents() {
        return contents;
    }

    /** What the forging is at, null while nobody forges. */
    @Nullable
    public Stage stage() {
        return stage;
    }

    public int weapon() {
        return weapon;
    }

    // INSIGHT

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        if (contents.isEmpty()) {
            tooltip.problem(Component.translatable("message.ctdmod.forge.empty"));
        } else {
            tooltip.status(whatIsMissing());
            tooltip.nextStep(Component.translatable(INSIGHT + "start"));
            tooltip.detail(Component.translatable(INSIGHT + "take"));
        }
        element().ifPresentOrElse(
                element -> tooltip.status(Component.translatable(INSIGHT + "essence", element.displayName())),
                () -> tooltip.detail(Component.translatable(INSIGHT + "put_essence")));
        WeaponRank rank = recipe().map(recipe -> recipe.weapon().rank()).orElse(WeaponRank.MORTAL);
        ForgeConditions conditions = conditions(context.player(), context.player().getItemInHand(InteractionHand.MAIN_HAND).is(Forge.SPIRIT_HAMMER.get()), rank);
        if (conditions.maxReds() > 0) {
            tooltip.problem(Component.translatable("forge.ctdmod.conflict.unstable", conditions.maxReds()));
        } else if (conditions.mastered()) {
            tooltip.status(Component.translatable("forge.ctdmod.conflict.mastered"));
        }
        ForgeFlame.burning(level, worldPosition, context.player()).ifPresentOrElse(fire -> {
            tooltip.status(Component.translatable("minigame.ctdmod.forging.flame", AlchemyFlame.displayName(fire.flame())));
            conditions.flame().gifts().describe().forEach(tooltip::status);
        }, () -> tooltip.detail(Component.translatable(INSIGHT + "put_flame")));
        tooltip.status(Component.translatable(INSIGHT + "zones", String.format("%+d", Math.round(conditions.zones() * 100))));
    }

    // SAVE AND SYNC

    private void update() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        contents.forEach(stack -> list.add(stack.save(registries)));
        tag.put(CONTENTS_TAG, list);
        tag.put(ESSENCE_TAG, essence.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents.clear();
        for (Tag stack : tag.getList(CONTENTS_TAG, Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, stack).ifPresent(contents::add);
        }
        essence = ItemStack.parseOptional(registries, tag.getCompound(ESSENCE_TAG));
        stage = tag.contains(STAGE_TAG) ? Stage.values()[tag.getByte(STAGE_TAG)] : null;
        weapon = stage == null ? NO_WEAPON : tag.getByte(WEAPON_TAG);
        if (stage == null) {
            danger = 0;
        }
        flame = tag.contains(FLAME_TAG) ? ResourceLocation.tryParse(tag.getString(FLAME_TAG)) : null;
        flamePower = tag.getFloat(FLAME_POWER_TAG);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        if (game != null) {
            if (flame != null) {
                tag.putString(FLAME_TAG, flame.toString());
                tag.putFloat(FLAME_POWER_TAG, flamePower);
            }
            tag.putByte(STAGE_TAG, (byte) game.stage().ordinal());
            int code = game.weapon().code();                      // the one that is born may be of a lower rank
            tag.putByte(WEAPON_TAG, (byte) (game.stage() == Stage.OVER ? code / 6 * 6 + game.rank().ordinal() : code));
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
