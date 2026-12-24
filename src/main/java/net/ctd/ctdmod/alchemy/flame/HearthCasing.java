package net.ctd.ctdmod.alchemy.flame;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * What a flame hearth is covered with. To add one: a value here, its model in {@code tools/models3d/pixel_items.py},
 * and its line in {@code blockstates/flame_hearth.json}.
 */
public enum HearthCasing implements StringRepresentable {
    /** Bare, as it is crafted. */
    PLAIN(null),
    /** The floor of the Dragon Cauldron. */
    DRAGON(CTDBlocks.DRAGON_CAULDRON_BASE::block);

    @Nullable
    private final Supplier<? extends ItemLike> material;

    HearthCasing(@Nullable Supplier<? extends ItemLike> material) {
        this.material = material;
    }

    /** The casing this item gives, if it is one. */
    public static Optional<HearthCasing> of(ItemStack stack) {
        for (HearthCasing casing : values()) {
            if (casing.material != null && stack.is(casing.material.get().asItem())) {
                return Optional.of(casing);
            }
        }
        return Optional.empty();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
