package net.ctd.ctdmod.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.forge.ForgingGame.Stage;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.forge.weapon.Workmanship;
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
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the three places a weapon goes through: the hearth, the anvil and the water. It holds what is worked until the
 * {@link ForgingGame} ends there, so nothing is lost if the game stops, and tells the players around what they must see.
 */
public abstract class ForgeStationEntity extends BlockEntity implements MiniGameHost, InsightProvider {
    protected static final String INSIGHT = "insight.ctdmod.forge.";
    private static final String CONTENTS_TAG = "Contents";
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

    protected final List<ItemStack> contents = new ArrayList<>();
    /** Not saved: a game does not outlive the server. */
    @Nullable
    private ForgingGame game;

    /** What melts the metal, or has melted it, while someone forges; null for an ordinary fire. */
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

    protected ForgeStationEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // USE

    /** Whether it has something to say or do about this, now or not. */
    abstract boolean accepts(ItemStack stack);

    /** Something it accepts, while nobody forges here. */
    protected abstract void put(ServerPlayer player, ItemStack stack);

    protected abstract void start(ServerPlayer player, boolean hammer);

    /** The element the weapon will have. */
    public abstract Optional<ForgeElement> element();

    void use(ServerPlayer player, ItemStack stack) {
        if (game != null) {
            tell(player, Component.translatable("message.ctdmod.forge.busy"));
        } else if (stack.is(Forge.SPIRIT_HAMMER.get())) {
            start(player, true);
        } else {
            put(player, stack);
        }
    }

    void useEmptyHand(ServerPlayer player) {
        if (game != null) {
            tell(player, Component.translatable("message.ctdmod.forge.busy"));
        } else if (player.isSecondaryUseActive()) {
            contents.forEach(player.getInventory()::placeItemBackInInventory);
            clear();
            update();
        } else {
            start(player, false);
        }
    }

    /** @param metals to melt, only at the hearth */
    protected void play(ServerPlayer player, Billet billet, Stage first, List<ItemStack> metals, ForgeConditions conditions) {
        flame = billet.flame().orElse(null);
        flamePower = billet.power();
        game = new ForgingGame(billet, first, metals, conditions, level.getRandom(), event -> onEvent(player, event));
        if (MiniGameManager.start(player, game, this) == null) {
            game = null;
        }
        update();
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

    /** The flame of the metal while someone forges; empty for an ordinary fire. */
    public Optional<ForgeFlame.Burning> flame() {
        return flame == null ? Optional.empty() : level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME)
                .getHolder(flame).map(holder -> new ForgeFlame.Burning(holder, flamePower));
    }

    // PLACE

    protected ForgeConditions conditions(Player player, boolean hammer, WeaponRank rank, Optional<ForgeFlame.Burning> fire) {
        ForgeConditions.Tools tools = new ForgeConditions.Tools(hasHearth(), hammer, fire.map(ForgeFlame.Burning::gives).orElse(ForgeFlame.NONE));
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
            boolean born = played.stage() == Stage.QUENCHING || played.stage() == Stage.OVER;
            ItemStack made = !born ? played.billet().stack() : played.made().isEmpty() ? forged(played, smith) : played.made();
            clear();
            smith.ifPresent(player -> tell(player, Component.translatable("message.ctdmod.forge." + (born ? "done" : played.billet().shaped() ? "shaped" : "melted"), made.getHoverName())));
            Block.popResource(level, worldPosition.above(), made);
        }
        update();
    }

    private ItemStack forged(ForgingGame played, Optional<ServerPlayer> smith) {
        WeaponRank rank = played.rank();
        Optional<ForgeElement> element = element().filter(e -> smith.isPresent() && canQuench(smith.get(), rank));
        Workmanship work = played.work(element.orElse(null), smith.map(player -> player.getGameProfile().getName()).orElse(""),
                smith.map(player -> ForgeSkill.of(player).mastery()).orElse(0f));
        smith.ifPresent(player -> ForgeSkill.reward(player, ForgeSkill.xpOf(rank.ordinal(), Workmanship.Grade.of(work.quality()).ordinal())));
        return ForgeWeapons.of(played.weapon().kind(), rank).forged(element.orElse(null), work);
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

    protected void clear() {
        contents.clear();
    }

    void dropContents() {
        contents.forEach(stack -> Block.popResource(level, worldPosition, stack));
        clear();
    }

    protected static void tell(ServerPlayer player, Component message) {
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

    protected void describe(InsightTooltip tooltip, ForgeConditions conditions, Optional<ForgeFlame.Burning> fire, Player smith) {
        element().ifPresent(element -> {
            tooltip.status(Component.translatable(INSIGHT + "essence", element.displayName()));
            tooltip.detail(element.rivals());
        });
        if (conditions.maxReds() > 0) {
            tooltip.problem(Component.translatable("forge.ctdmod.conflict.unstable", conditions.maxReds()));
        } else if (conditions.mastered()) {
            tooltip.status(Component.translatable("forge.ctdmod.conflict.mastered"));
        }
        fire.ifPresent(burning -> {
            tooltip.status(Component.translatable("minigame.ctdmod.forging.flame", AlchemyFlame.displayName(burning.flame())));
            conditions.flame().gifts().describe().forEach(tooltip::status);
        });
        tooltip.status(Component.translatable(INSIGHT + "zones", String.format("%+d", Math.round(conditions.zones() * 100))));
        ForgeSkill skill = ForgeSkill.of(smith);
        tooltip.status(Component.translatable("forge_skill.ctdmod.line", skill.level(), Math.round(skill.mastery() * 100)));
    }

    protected static boolean holdsHammer(InsightContext context) {
        return context.player().getItemInHand(InteractionHand.MAIN_HAND).is(Forge.SPIRIT_HAMMER.get());
    }

    // SAVE AND SYNC

    protected void update() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        contents.forEach(stack -> list.add(stack.save(registries)));
        tag.put(CONTENTS_TAG, list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents.clear();
        for (Tag stack : tag.getList(CONTENTS_TAG, Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, stack).ifPresent(contents::add);
        }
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
