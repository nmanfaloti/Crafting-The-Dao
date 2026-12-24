package net.ctd.ctdmod.alchemy;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The explosion reactions of the mod. */
public final class ExplosionReactions {
    public static final DeferredRegister<ExplosionReaction> DR =
            DeferredRegister.create(CTDRegistries.EXPLOSION_REACTION_KEY, CTDMod.MODID);

    /** The cauldron breaks: its contents fall to the ground and the cauldron is lost. */
    public static final DeferredHolder<ExplosionReaction, ExplosionReaction> SHATTER =
            DR.register("shatter", () -> cauldron -> cauldron.shatter());

    /** The cauldron loses one point of durability, and breaks when none is left. */
    public static final DeferredHolder<ExplosionReaction, ExplosionReaction> WEAR =
            DR.register("wear", () -> cauldron -> cauldron.damage(1));

    /** Nothing happens to the cauldron. */
    public static final DeferredHolder<ExplosionReaction, ExplosionReaction> NONE =
            DR.register("none", () -> cauldron -> {
            });

    private ExplosionReactions() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
