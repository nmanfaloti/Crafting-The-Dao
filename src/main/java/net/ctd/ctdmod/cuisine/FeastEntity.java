package net.ctd.ctdmod.cuisine;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.remedy.RemedyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A table where a whole sect eats: the more guests, the longer it does good, to those who came first too. */
public class FeastEntity extends RemedyBlockEntity {
    private static final String KEY = "insight.ctdmod.feast.";
    private static final String FEAST_TAG = "Feast";

    /** Null once all is eaten. */
    @Nullable
    private Feast feast;

    public FeastEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.FEAST.get(), pos, state);
    }

    public Optional<Feast> feast() {
        return Optional.ofNullable(feast);
    }

    /** @return why not, or null if they did */
    @Nullable
    Component eat(ServerPlayer player) {
        if (feast == null) {
            return Component.translatable(KEY + "empty");
        }
        if (feast.guests().contains(player.getUUID())) {
            return Component.translatable(KEY + "again");
        }
        float longer = feast.longer();
        Meal meal = feast.meal();
        player.getFoodData().eat(meal.dish().nutrition(), 0.8f);
        meal.feel(player, longer);
        for (UUID guest : feast.guests()) {
            Player before = level.getPlayerByUUID(guest);
            if (before instanceof ServerPlayer friend && friend.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= CookingSettings.AROUND * CookingSettings.AROUND) {
                meal.feelLonger(friend, longer);
            }
        }
        feast = feast.servings() == 1 ? null : feast.after(player.getUUID());
        changed(SoundEvents.GENERIC_EAT, 0.9f + level.getRandom().nextFloat() * 0.2f);
        return null;
    }

    /** The table keeps what is on it, see its loot table. */
    @Override
    protected Iterable<ItemStack> contents() {
        return List.of();
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        if (feast == null) {
            tooltip.nextStep(Component.translatable(KEY + "empty"));
            return;
        }
        tooltip.status(feast.meal().dish().displayName()).status(feast.meal().quality().displayName());
        tooltip.nextStep(Component.translatable(KEY + "servings", feast.servings()));
    }

    // SAVED, SENT AND CARRIED

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (feast != null) {
            tag.put(FEAST_TAG, Feast.CODEC.encodeStart(NbtOps.INSTANCE, feast).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        feast = tag.contains(FEAST_TAG) ? Feast.CODEC.parse(NbtOps.INSTANCE, tag.get(FEAST_TAG)).result().orElse(null) : null;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        feast = input.get(CTDDataComponents.FEAST.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(CTDDataComponents.FEAST.get(), feast);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(FEAST_TAG);
    }
}
