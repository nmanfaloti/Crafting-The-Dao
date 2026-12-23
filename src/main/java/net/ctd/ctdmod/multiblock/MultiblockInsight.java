package net.ctd.ctdmod.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Words for the insight tooltip of a multiblock: which block is missing and where, relative to
 * the controller ("Bronze Cauldron Leg: 1 below, north-east").
 */
public final class MultiblockInsight {
    private static final String KEY = "insight.ctdmod.multiblock.";

    private MultiblockInsight() {
    }

    public static Component missing(MultiblockPattern.Missing missing) {
        return Component.translatable(KEY + "missing", blockName(missing), position(missing.offset()));
    }

    private static Component blockName(MultiblockPattern.Missing missing) {
        return missing.blocks().size() > 0
                ? missing.blocks().get(0).value().getName()
                : Component.literal("?");
    }

    /** "1 below, north-east", "same level, west", "2 above, centre". */
    static Component position(BlockPos offset) {
        Component vertical = offset.getY() < 0 ? Component.translatable(KEY + "below", -offset.getY())
                : offset.getY() > 0 ? Component.translatable(KEY + "above", offset.getY())
                : Component.translatable(KEY + "level");
        return Component.translatable(KEY + "position", vertical, Component.translatable(KEY + direction(offset)));
    }

    private static String direction(BlockPos offset) {
        String northSouth = offset.getZ() < 0 ? "north" : offset.getZ() > 0 ? "south" : "";
        String eastWest = offset.getX() > 0 ? "east" : offset.getX() < 0 ? "west" : "";
        if (northSouth.isEmpty() && eastWest.isEmpty()) {
            return "centre";
        }
        return northSouth.isEmpty() ? eastWest : eastWest.isEmpty() ? northSouth : northSouth + "_" + eastWest;
    }
}
