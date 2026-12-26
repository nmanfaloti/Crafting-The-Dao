package net.ctd.ctdmod.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of each player, for what they see. */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue RIFT_VIEW = BUILDER
            .comment("Whether the other side is seen through the rifts of the Teleportation formation")
            .translation("ctdmod.configuration.riftView")
            .define("riftView", true);

    public static final ModConfigSpec.ConfigValue<String> DEFLECT_COLOR = color("deflectColor", "#FF2A1C", "Colour of the flash of a blow to deflect, a cross");
    public static final ModConfigSpec.ConfigValue<String> DODGE_COLOR = color("dodgeColor", "#FFC23A", "Colour of the flash of a blow to dodge, a ring");

    public static final ModConfigSpec.ConfigValue<String> DEFLECTED_COLOR = color("deflectedColor", "#EAF4FF", "Colour of the star of a blow that was deflected");
    public static final ModConfigSpec.BooleanValue DEFLECT_FLASH = BUILDER
            .comment("Whether a deflected blow makes a star of light")
            .translation("ctdmod.configuration.deflectFlash")
            .define("deflectFlash", true);

    public static final ModConfigSpec.BooleanValue IMPACTS = BUILDER
            .comment("Whether great blows stop both bodies for an instant and shake the view")
            .translation("ctdmod.configuration.impacts")
            .define("impacts", true);

    public static final ModConfigSpec.BooleanValue COMBAT_HUD = BUILDER
            .comment("Whether a fight has its own interface: life, Qi, posture and techniques, and the life of the enemies")
            .translation("ctdmod.configuration.combatHud")
            .define("combatHud", true);

    public static final ModConfigSpec.IntValue COMBAT_HUD_SECONDS = BUILDER
            .comment("Seconds the interface of the fight stays after the last blow")
            .translation("ctdmod.configuration.combatHudSeconds")
            .defineInRange("combatHudSeconds", 8, 2, 60);

    public static final ModConfigSpec.BooleanValue KEEP_VANILLA_BARS = BUILDER
            .comment("Whether hearts, armour, hunger and experience stay on the screen during a fight")
            .translation("ctdmod.configuration.keepVanillaBars")
            .define("keepVanillaBars", false);

    public static final ModConfigSpec.BooleanValue BODY_BARS = BUILDER
            .comment("Whether life and hunger are shown as bars instead of icons once the player has more than ten hearts")
            .translation("ctdmod.configuration.bodyBars")
            .define("bodyBars", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {
    }

    private static ModConfigSpec.ConfigValue<String> color(String name, String usual, String comment) {
        return BUILDER.comment(comment + " (#RRGGBB)").translation("ctdmod.configuration." + name).define(name, usual, value -> value instanceof String text && text.matches("#[0-9a-fA-F]{6}"));
    }

    public static int rgb(ModConfigSpec.ConfigValue<String> color) {
        return Integer.parseInt(color.get().substring(1), 16);
    }
}
