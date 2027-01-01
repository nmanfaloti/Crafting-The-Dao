package net.ctd.ctdmod.village.murim.talk.reply;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of {@link Reply}. */
public final class Replies {
    private static final DeferredRegister<MapCodec<? extends Reply>> DR = DeferredRegister.create(CTDRegistries.REPLY_TYPE_KEY, CTDMod.MODID);

    static {
        DR.register("go", () -> Go.CODEC);
        DR.register("leave", () -> Leave.CODEC);
        DR.register("sell", () -> Sell.CODEC);
        DR.register("lodge", () -> Lodge.CODEC);
        DR.register("rumor", () -> Rumor.CODEC);
        DR.register("secret", () -> Secret.CODEC);
        DR.register("treasures", () -> Wares.CODEC);
        DR.register("reward", () -> Reward.CODEC);
        DR.register("challenge", () -> Challenge.CODEC);
    }

    private Replies() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
