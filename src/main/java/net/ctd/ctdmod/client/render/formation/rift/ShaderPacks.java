package net.ctd.ctdmod.client.render.formation.rift;

import java.util.function.BooleanSupplier;

import net.ctd.ctdmod.CTDMod;
import net.neoforged.fml.ModList;

/** Knows whether a shader pack replaces how the game draws the world, which only Iris can say. */
public final class ShaderPacks {
    private static final String IRIS = "iris";
    private static final BooleanSupplier IN_USE = find();

    private ShaderPacks() {
    }

    public static boolean isInUse() {
        return IN_USE.getAsBoolean();
    }

    private static BooleanSupplier find() {
        if (!ModList.get().isLoaded(IRIS)) {
            return () -> false;
        }
        try {
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = type.getMethod("getInstance").invoke(null);
            var question = type.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return (boolean) question.invoke(api);
                } catch (ReflectiveOperationException e) {
                    return true;
                }
            };
        } catch (ReflectiveOperationException e) {
            CTDMod.LOGGER.warn("Unknown version of Iris: rifts will not show the other side", e);
            return () -> true;
        }
    }
}
