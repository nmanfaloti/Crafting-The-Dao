package net.ctd.ctdmod.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of each player, for what they see. */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue RIFT_VIEW = BUILDER
            .comment("Whether the other side is seen through the rifts of the Teleportation formation")
            .translation("ctdmod.configuration.riftView")
            .define("riftView", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {
    }
}
