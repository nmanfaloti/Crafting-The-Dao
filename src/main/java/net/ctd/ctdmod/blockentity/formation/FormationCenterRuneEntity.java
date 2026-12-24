package net.ctd.ctdmod.blockentity.formation;

import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationHost;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.FormationSupport;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Central rune of a formation: remembers which formation was drawn. It needs no energy and lasts as long as its
 * runes; the {@link FormationRunner} does the rest.
 */
public class FormationCenterRuneEntity extends BlockEntity
        implements FormationCenter, FormationHost, InsightProvider, AnimatedRune {
    private static final String TAG_FORMATION = "Formation";
    private static final int DRAWING_TICKS = 20;

    private final FormationRunner runner = new FormationRunner(this, this, FormationSupport.RUNES);
    @Nullable
    private ResourceKey<Formation> drawn;
    private final RuneAnimation animation = new RuneAnimation(DRAWING_TICKS);
    private final FormationAnimation formationAnimation = new FormationAnimation();

    public FormationCenterRuneEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.FORMATION_CENTER_RUNE.get(), pos, state);
    }

    /** Sets the formation that was drawn, and who drew it. */
    public void setDrawn(ResourceKey<Formation> formation, Player player) {
        drawn = formation;
        runner.setOwner(player);
    }

    @Override
    public FormationRunner runner() {
        return runner;
    }

    // PLAN AND ENERGY

    @Nullable
    @Override
    public ResourceKey<Formation> planKey() {
        return drawn;
    }

    @Override
    public Component noPlanMessage() {
        return Component.translatable("message.ctdmod.formation.unknown_plan");
    }

    @Override
    public Optional<Component> energyProblem() {
        return Optional.empty();
    }

    @Override
    public void startEnergy() {
    }

    @Override
    public boolean useEnergy(int ticks) {
        return true;
    }

    @Override
    public boolean isPermanent() {
        return true;
    }

    @Override
    public Optional<ItemGrade> fuelGrade() {
        return Optional.empty();
    }

    @Override
    public Component duration() {
        return Component.translatable("message.ctdmod.formation.duration.while_intact");
    }

    // INSIGHT TOOLTIP (client)

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        FormationInsight.fill(runner, this, tooltip, context);
    }

    @Override
    public void addEnergyInsight(InsightTooltip tooltip) {
        tooltip.detail(Component.translatable(FormationInsight.KEY + "while_intact"));
    }

    // ANIMATION (client)

    @Override
    public RuneAnimation animation() {
        return animation;
    }

    @Override
    public void clientTick() {
        runner.clientTick();
        formationAnimation.tick(runner);
        animation.tick(formationAnimation.isVisible());
        if (formationAnimation.isVisible()) {
            holdCorners();
        }
    }

    /** The runes go out last, once the great circle is closed. */
    private void holdCorners() {
        for (BlockPos corner : new FormationShape(worldPosition, formationAnimation.radius()).corners()) {
            if (level.getBlockEntity(corner) instanceof FormationRuneEntity rune) {
                rune.holdGlow();
            }
        }
    }

    /** The great circle and the dome. */
    @Override
    public FormationAnimation formationAnimation() {
        return formationAnimation;
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id == EVENT_DRAWN) {
            animation.startDrawing();
            return true;
        }
        return formationAnimation.handleEvent(id) || super.triggerEvent(id, value);
    }

    // LIFECYCLE

    @Override
    public void onLoad() {
        super.onLoad();
        runner.onLoad();
    }

    @Override
    public void setRemoved() {
        runner.onRemoved();
        super.setRemoved();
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
        runner.save(tag);
        if (drawn != null) {
            tag.putString(TAG_FORMATION, drawn.location().toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        runner.load(tag);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(TAG_FORMATION));
        drawn = tag.contains(TAG_FORMATION) && id != null ? ResourceKey.create(CTDRegistries.FORMATION, id) : null;
    }
}
