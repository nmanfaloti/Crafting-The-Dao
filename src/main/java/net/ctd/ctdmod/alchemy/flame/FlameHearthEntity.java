package net.ctd.ctdmod.alchemy.flame;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The flame in a {@link FlameHearthBlock}, and whose it is. It costs nothing while it waits, and burns the Qi of its
 * owner while the cauldron above refines (not during the Fusion, when the fire rests). Without its owner nearby it sleeps:
 * it stays there to be seen, but refines nothing. It dies only when a refining takes the last Qi of its owner.
 */
public class FlameHearthEntity extends BlockEntity implements InsightProvider {
    private static final String KEY = "insight.ctdmod.flame_hearth.";
    private static final String FLAME_TAG = "Flame";
    private static final String OWNER_TAG = "Owner";
    private static final String OWNER_NAME_TAG = "OwnerName";
    private static final String POWER_TAG = "Power";
    private static final String AWAKE_TAG = "Awake";
    /** Ticks between two takings of Qi, and two checks of the owner. */
    private static final int INTERVAL = 20;
    /** How far the owner can go before the flame falls asleep, in blocks. */
    private static final double REACH = 32;
    /** Changes of power smaller than this are not worth telling the clients. */
    private static final float VISIBLE_CHANGE = 0.04f;

    @Nullable
    private ResourceKey<AlchemyFlame> flame;
    @Nullable
    private UUID owner;
    private String ownerName = "";
    /** What the owner draws from the flame, 0 to 1 (see {@link FlameMastery}). */
    private float power = 1;
    /** Whether its owner is near enough to feed it. */
    private boolean awake;

    public FlameHearthEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.FLAME_HEARTH.get(), pos, state);
    }

    /** The flame burning in it, if any. */
    public Optional<Holder.Reference<AlchemyFlame>> flame() {
        return flame == null || level == null ? Optional.empty()
                : level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getHolder(flame);
    }

    /** Whether the flame can refine: it burns, and its owner is there to feed it. */
    public boolean isAwake() {
        return flame != null && awake;
    }

    /** Share of its power the flame gives, 0 to 1. */
    public float power() {
        return power;
    }

    /** Right-click: sends the player's flame, or takes it back. */
    public void use(ServerPlayer player) {
        if (flame != null) {
            if (player.getUUID().equals(owner)) {
                extinguish();
                tell(player, Component.translatable("message.ctdmod.flame.back"));
            } else {
                tell(player, Component.translatable("message.ctdmod.flame.other", ownerName));
            }
            return;
        }
        PlayerFlame.of(player).ifPresent(carried -> {
            Optional<Component> refusal = PlayerFlame.refusal(player, carried.value());
            if (refusal.isPresent()) {
                tell(player, refusal.get());
                return;
            }
            flame = carried.key();
            owner = player.getUUID();
            ownerName = player.getGameProfile().getName();
            power = FlameMastery.of(player, carried.value());
            awake = true;
            level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.7f, 1.4f);
            update(true);
            tell(player, Component.translatable("message.ctdmod.flame.sent", AlchemyFlame.displayName(carried)));
        });
    }

    public void tick() {
        if (level.getGameTime() % INTERVAL != 0) {
            return;
        }
        boolean supports = FlameHearthBlock.needsSupports(level, worldPosition);   // a structure forms without a neighbour changing
        if (getBlockState().getValue(FlameHearthBlock.SUPPORTS) != supports) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(FlameHearthBlock.SUPPORTS, supports));
        }
        if (flame == null) {
            return;
        }
        if (flame().isEmpty()) {                                                // no longer in any datapack
            extinguish();
            return;
        }
        if (!(level.getPlayerByUUID(owner) instanceof ServerPlayer player)
                || player.distanceToSqr(worldPosition.getCenter()) > REACH * REACH) {
            wake(false);
            return;
        }
        wake(true);
        float now = FlameMastery.of(player, flame().get().value());
        if (Math.abs(now - power) >= VISIBLE_CHANGE || now == 1 && power != 1) {
            power = now;
            update(true);
        }
        if (level.getBlockEntity(worldPosition.above()) instanceof AlchemyCauldronEntity cauldron
                && cauldron.isRefining() && !cauldron.isFusing() && cauldron.getCurrentRecipe() != null
                && !PlayerFlame.burn(player, flame().get().value(), cauldron.getCurrentRecipe().value().rank(), INTERVAL)) {
            extinguish();
            tell(player, Component.translatable("message.ctdmod.flame.no_qi"));
        }
    }

    private void wake(boolean now) {
        if (awake != now) {
            awake = now;
            update(true);
        }
    }

    private void extinguish() {
        flame = null;
        awake = false;
        owner = null;
        ownerName = "";
        level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.3f);
        update(false);
    }

    private void update(boolean lit) {
        setChanged();
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(FlameHearthBlock.LIT, lit));
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    // INSIGHT

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        flame().ifPresentOrElse(burning -> {
            tooltip.status(Component.translatable(KEY + "lit", AlchemyFlame.displayName(burning), ownerName));
            if (!awake) {
                tooltip.problem(Component.translatable(KEY + "asleep", ownerName));
            }
            tooltip.detail(Component.translatable(KEY + "power", Math.round(power * 100)));
            burning.value().influence().at(power).describe().forEach(tooltip::detail);
            tooltip.detail(Component.translatable(KEY + "rank", burning.value().maxRank()));
        }, () -> {
            tooltip.problem(Component.translatable(KEY + "empty"));
            tooltip.nextStep(Component.translatable(KEY + "send"));
        });
        tooltip.detail(Component.translatable(KEY + "casing"));
    }

    // SAVE AND SYNC

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (flame != null) {
            tag.putString(FLAME_TAG, flame.location().toString());
            tag.putUUID(OWNER_TAG, owner);
            tag.putString(OWNER_NAME_TAG, ownerName);
            tag.putFloat(POWER_TAG, power);
            tag.putBoolean(AWAKE_TAG, awake);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation id = tag.hasUUID(OWNER_TAG) ? ResourceLocation.tryParse(tag.getString(FLAME_TAG)) : null;
        flame = id == null ? null : ResourceKey.create(CTDRegistries.ALCHEMY_FLAME, id);
        owner = id == null ? null : tag.getUUID(OWNER_TAG);
        ownerName = tag.getString(OWNER_NAME_TAG);
        awake = tag.getBoolean(AWAKE_TAG);
        power = tag.contains(POWER_TAG) ? tag.getFloat(POWER_TAG) : 1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    /** An empty tag would be ignored by the client, so "no flame" is always sent along. */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this, (entity, registries) -> {
            CompoundTag tag = entity.getUpdateTag(registries);
            tag.putBoolean("Lit", flame != null);
            return tag;
        });
    }
}
