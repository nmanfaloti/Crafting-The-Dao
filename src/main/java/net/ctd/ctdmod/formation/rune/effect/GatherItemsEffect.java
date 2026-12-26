package net.ctd.ctdmod.formation.rune.effect;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.storage.StorageContents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The items on the ground in the zone of a Storage go to its chests, once a player could pick them up. */
public record GatherItemsEffect() implements RuneEffect {
    public static final MapCodec<GatherItemsEffect> CODEC = MapCodec.unit(new GatherItemsEffect());

    @Override
    public MapCodec<GatherItemsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("gather_items");
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        List<ItemEntity> items = formation.shape().entities(level, ItemEntity.class,
                item -> item.isAlive() && !item.hasPickUpDelay());
        if (items.isEmpty()) {
            return;
        }
        StorageContents chests = StorageContents.of(formation);
        Set<Item> refused = new HashSet<>(); // Full chests would be looked through for each item
        for (ItemEntity item : items) {
            ItemStack stack = item.getItem();
            if (refused.contains(stack.getItem())) {
                continue;
            }
            ItemStack rest = chests.store(stack);
            if (rest.getCount() == stack.getCount()) {
                refused.add(stack.getItem());
                continue;
            }
            level.sendParticles(ParticleTypes.POOF, item.getX(), item.getY(0.5), item.getZ(), 2, 0.1, 0.1, 0.1, 0.01);
            if (rest.isEmpty()) {
                item.discard();
            } else {
                item.setItem(rest);
            }
        }
    }
}
