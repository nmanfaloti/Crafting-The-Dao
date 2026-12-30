package net.ctd.ctdmod.remedy;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDRemedies;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** A dried herb under the pestle, then its powder, which water or paper takes away. */
public class MortarEntity extends RemedyBlockEntity {
    private static final String KEY = "insight.ctdmod.mortar.";
    private static final String REMEDY_TAG = "Remedy";
    private static final String GRINDS_TAG = "Grinds";
    private static final String LAST_TAG = "LastGrind";

    @Nullable
    private Remedy remedy;
    private int grinds;
    private long lastGrind;

    public MortarEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.MORTAR.get(), pos, state);
    }

    public Optional<Remedy> remedy() {
        return Optional.ofNullable(remedy);
    }

    /** From 0, a whole herb, to 1, powder. */
    public float ground() {
        return (float) grinds / RemedySettings.GRINDS;
    }

    public long lastGrind() {
        return lastGrind;
    }

    private boolean isPowder() {
        return remedy != null && grinds >= RemedySettings.GRINDS;
    }

    private static boolean isWater(ItemStack stack) {
        return stack.is(Items.POTION) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
    }

    boolean accepts(ItemStack stack) {
        return remedy == null ? stack.getItem() instanceof DriedHerbItem : isPowder() && (isWater(stack) || stack.is(Items.PAPER));
    }

    /** Puts a dried herb in, or takes its powder. Only for what it {@link #accepts}. */
    public void use(ItemStack stack, Player player) {
        if (remedy == null) {
            remedy = RemedyItem.remedy(stack);
            grinds = 0;
            stack.consume(1, player);
            changed(SoundEvents.GRASS_PLACE, 1.2f);
            return;
        }
        boolean water = isWater(stack);
        stack.consume(1, player);
        ItemStack made = water ? CTDRemedies.INFUSION.get().of(remedy, 1) : CTDRemedies.POULTICE.get().of(remedy, RemedySettings.POULTICES);
        empty();
        changed(water ? SoundEvents.BOTTLE_FILL : SoundEvents.BOOK_PAGE_TURN, 1);
        ItemHandlerHelper.giveItemToPlayer(player, made);
    }

    private void empty() {
        remedy = null;
        grinds = 0;
    }

    /** One turn of the pestle. */
    public void grind() {
        long now = level.getGameTime();
        if (remedy == null || isPowder() || grinds > 0 && now - lastGrind < RemedySettings.GRIND_TICKS) {
            return;
        }
        grinds++;
        lastGrind = now;
        changed(SoundEvents.GRINDSTONE_USE, 1.5f + 0.1f * grinds);
        if (level instanceof ServerLevel server) {
            server.sendParticles(new DustParticleOptions(Vec3.fromRGB24(remedy.kind().color()).toVector3f(), 0.7f),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 6, 0.12, 0.05, 0.12, 0);
        }
    }

    /** Gives the herb back, unless it is already crushed. */
    void takeBack(Player player) {
        if (remedy != null && grinds == 0) {
            ItemStack herb = CTDRemedies.DRIED_HERB.get().of(remedy, 1);
            empty();
            changed(SoundEvents.GRASS_BREAK, 1.2f);
            ItemHandlerHelper.giveItemToPlayer(player, herb);
        }
    }

    /** Powder does not spill: the herb falls as it was. */
    @Override
    protected Iterable<ItemStack> contents() {
        return remedy == null ? List.of() : List.of(CTDRemedies.DRIED_HERB.get().of(remedy, 1));
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        if (remedy != null) {
            tooltip.status(CTDRemedies.DRIED_HERB.get().of(remedy, 1).getHoverName());
        }
        tooltip.nextStep(Component.translatable(KEY + (remedy == null ? "empty" : isPowder() ? "powder" : "grind")));
    }

    // SAVED AND SENT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (remedy != null) {
            tag.put(REMEDY_TAG, Remedy.CODEC.encodeStart(NbtOps.INSTANCE, remedy).getOrThrow());
            tag.putInt(GRINDS_TAG, grinds);
        }
        tag.putLong(LAST_TAG, lastGrind);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        remedy = tag.contains(REMEDY_TAG) ? Remedy.CODEC.parse(NbtOps.INSTANCE, tag.get(REMEDY_TAG)).result().orElse(null) : null;
        grinds = tag.getInt(GRINDS_TAG);
        lastGrind = tag.getLong(LAST_TAG);
    }
}
