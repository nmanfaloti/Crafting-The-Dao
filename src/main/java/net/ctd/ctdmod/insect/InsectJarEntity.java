package net.ctd.ctdmod.insect;

import java.util.Optional;
import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDInsects;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightProvider;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** A jar and its insect: fed with poison, it gives venom to a glass bottle. The date tells when, so nothing ticks. */
public class InsectJarEntity extends BlockEntity implements InsightProvider {
    private static final String KEY = "insight.ctdmod.insect_jar.";
    private static final String INSECT_TAG = "Insect";
    /** Herbs an insect eats, whatever its kind. */
    private static final TagKey<Item> POISON_HERBS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ctdmod", "poison_herbs"));

    @Nullable
    private JarredInsect insect;

    public InsectJarEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.INSECT_JAR.get(), pos, state);
    }

    public Optional<JarredInsect> insect() {
        return Optional.ofNullable(insect);
    }

    private void set(@Nullable JarredInsect next, SoundEvent sound) {
        insect = next;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.7f, 1.2f);
    }

    // CARE

    /** What a stack is worth to an insect, or 0 if it does not eat it. */
    public static int meal(ItemStack stack) {
        if (stack.is(CTDHerbs.TOXIC_SLUDGE.get())) {
            return InsectSettings.SLUDGE_MEAL;
        }
        return stack.is(POISON_HERBS) && stack.getItem() instanceof HerbItem ? InsectSettings.meal(HerbAge.of(stack).stage()) : 0;
    }

    boolean accepts(ItemStack stack) {
        return insect != null && (meal(stack) > 0 || stack.is(Items.GLASS_BOTTLE));
    }

    /** Feeds the insect, or takes its venom; tells why not otherwise. */
    public void use(ItemStack stack, Player player) {
        long now = level.getGameTime();
        int meal = meal(stack);
        if (meal > 0 && insect.isHungry()) {
            stack.consume(1, player);
            set(insect.fed(meal, now), SoundEvents.GENERIC_EAT);
        } else if (stack.is(Items.GLASS_BOTTLE) && insect.isReady(now)) {
            stack.consume(1, player);
            ItemStack vial = CTDInsects.VENOM.get().of(insect.venom());
            set(insect.milked(), SoundEvents.BOTTLE_FILL);
            ItemHandlerHelper.giveItemToPlayer(player, vial);
        }
        player.displayClientMessage(state(), true);
    }

    Component state() {
        if (insect == null) {
            return Component.translatable(KEY + "empty");
        }
        return Component.translatable(KEY + (insect.isHungry() ? "hungry" : insect.isReady(level.getGameTime()) ? "ready" : "digesting"));
    }

    void free() {
        if (insect != null && level instanceof ServerLevel server) {
            VenomousInsect out = CTDInsects.type(insect.kind()).create(server);
            out.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, server.random.nextFloat() * 360, 0);
            out.free(insect.stage());
            server.addFreshEntity(out);
            set(null, SoundEvents.DECORATED_POT_INSERT);
        }
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        if (insect == null) {
            tooltip.nextStep(Component.translatable(KEY + "catch"));
            return;
        }
        tooltip.status(insect.kind().displayName());
        tooltip.status(insect.stage().displayName());
        boolean ready = insect.isReady(context.level().getGameTime());
        if (insect.isHungry() || ready) {
            tooltip.nextStep(Component.translatable(KEY + (ready ? "ready" : "hungry")));
        } else {
            tooltip.detail(state());
        }
    }

    // SAVED, SENT, AND CARRIED BY THE ITEM

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (insect != null) {
            tag.put(INSECT_TAG, JarredInsect.CODEC.encodeStart(NbtOps.INSTANCE, insect).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        insect = tag.contains(INSECT_TAG) ? JarredInsect.CODEC.parse(NbtOps.INSTANCE, tag.get(INSECT_TAG)).result().orElse(null) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        insect = components.get(CTDDataComponents.JARRED_INSECT.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(CTDDataComponents.JARRED_INSECT.get(), insect);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(INSECT_TAG);
    }
}
