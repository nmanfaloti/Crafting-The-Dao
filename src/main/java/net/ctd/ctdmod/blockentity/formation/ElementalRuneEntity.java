package net.ctd.ctdmod.blockentity.formation;

import javax.annotation.Nullable;

import net.ctd.ctdmod.block.formation.FormationRuneBlock;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.HiddenParts;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneInsight;
import net.ctd.ctdmod.formation.rune.RuneUse;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which {@link FormationRune} was drawn. */
public class ElementalRuneEntity extends FormationRuneEntity implements InsightProvider {
    private static final String TAG_RUNE = "Rune";
    /** A formation says how it uses the rune once per second: after this time, it does not any more. */
    private static final int USE_TICKS = 30;
    /** One particle out of this many ticks, on average. */
    private static final int PARTICLE_INTERVAL = 12;
    private static final double PARTICLE_SPREAD = 0.8;
    private static final double PARTICLE_HEIGHT = 0.1;

    @Nullable
    private ResourceKey<FormationRune> rune;
    /** Client only: what a running formation does with it. */
    @Nullable
    private RuneUse use;
    private int useTicksLeft;

    public ElementalRuneEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.ELEMENTAL_RUNE.get(), pos, state);
    }

    public void setRune(ResourceKey<FormationRune> drawn) {
        rune = drawn;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), FormationRuneBlock.UPDATE_CLIENTS);
    }

    @Nullable
    public ResourceKey<FormationRune> rune() {
        return rune;
    }

    // CLIENT

    /** Called on the client by each formation that has this rune in a slot. The one that uses it counts. */
    public void onUsed(RuneUse newUse) {
        if (use == null || use.status() != RuneUse.Status.ACTIVE || newUse.status() == RuneUse.Status.ACTIVE) {
            use = newUse;
            useTicksLeft = USE_TICKS;
        }
    }

    @Override
    public void clientTick() {
        super.clientTick();
        if (useTicksLeft > 0 && --useTicksLeft == 0) {
            use = null;
        }
        RandomSource random = level.getRandom();
        if (getBlockState().getValue(FormationRuneBlock.LIT) && random.nextInt(PARTICLE_INTERVAL) == 0
                && isShown()) {
            spawnParticle(random);
        }
    }

    /** Whether the player sees it, and did not mask the formation using it. */
    private boolean isShown() {
        return !HiddenParts.isHiddenHere(level, worldPosition) && FormationGuard.protecting(level, worldPosition).stream()
                .map(formation -> level.getBlockEntity(formation.shape().core()))
                .allMatch(center -> !(center instanceof FormationCenter formation)
                        || formation.formationAnimation().isShown());
    }

    private void spawnParticle(RandomSource random) {
        FormationRune drawn = rune == null ? null
                : level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_RUNE).get(rune);
        if (drawn != null) {
            level.addParticle(drawn.particle(),
                    worldPosition.getX() + 0.5 + (random.nextDouble() - 0.5) * PARTICLE_SPREAD,
                    worldPosition.getY() + PARTICLE_HEIGHT,
                    worldPosition.getZ() + 0.5 + (random.nextDouble() - 0.5) * PARTICLE_SPREAD, 0, 0, 0);
        }
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        if (rune != null && !HiddenParts.isHiddenFrom(context.player(), context.level(), worldPosition)) {
            RuneInsight.addRune(rune, use, context.level(), tooltip);
        }
    }

    // SYNC AND NBT

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (rune != null) {
            tag.putString(TAG_RUNE, rune.location().toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(TAG_RUNE));
        rune = tag.contains(TAG_RUNE) && id != null ? ResourceKey.create(CTDRegistries.FORMATION_RUNE, id) : null;
    }
}
