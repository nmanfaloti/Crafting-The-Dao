package net.ctd.ctdmod.multiblock;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Access to the datapack registry of {@link MultiblockPattern}s. */
public final class MultiblockPatterns {
    public static final ResourceKey<Registry<MultiblockPattern>> REGISTRY = CTDRegistries.MULTIBLOCK_PATTERN;

    private MultiblockPatterns() {
    }

    public static ResourceKey<MultiblockPattern> key(ResourceLocation id) {
        return ResourceKey.create(REGISTRY, id);
    }
}
