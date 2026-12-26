package net.ctd.ctdmod.formation.storage;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** The items the owner of a Storage lets out through a hopper: one model of each, saved with the formation. */
public final class StorageExports {
    public static final int SIZE = 9;
    private static final String TAG = "Exports";
    private static final Codec<List<ItemStack>> CODEC = ItemStack.OPTIONAL_CODEC.listOf(0, SIZE);

    private StorageExports() {
    }

    /** One for each place, empty or not. */
    public static List<ItemStack> of(ActiveFormation formation) {
        List<ItemStack> models = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        CompoundTag data = formation.effectData();
        if (data.contains(TAG)) {
            List<ItemStack> saved = CODEC.parse(ops(formation), data.get(TAG)).result().orElse(List.of());
            for (int i = 0; i < saved.size(); i++) {
                models.set(i, saved.get(i));
            }
        }
        return models;
    }

    /** @param item what to let out, or empty for nothing. It is only a model: nothing is taken from it */
    public static void set(ActiveFormation formation, int place, ItemStack item) {
        List<ItemStack> models = new ArrayList<>(of(formation));
        models.set(place, item.copyWithCount(1));
        CompoundTag data = formation.effectData().copy();
        data.put(TAG, CODEC.encodeStart(ops(formation), models).getOrThrow());
        formation.setEffectData(data);
    }

    private static DynamicOps<Tag> ops(ActiveFormation formation) {
        return formation.level().registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }
}
