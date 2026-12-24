package net.ctd.ctdmod.core.definition;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.GuestPass;
import net.ctd.ctdmod.formation.teleportation.VoidMark;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CTDDataComponents {
    public static final DeferredRegister.DataComponents DR = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CTDMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GRADE = 
        DR.register("grade", () -> DataComponentType.<Integer>builder()
            .persistent(Codec.INT) //Save to NBT
            .networkSynchronized(ByteBufCodecs.VAR_INT) //Sync
            .build()
        );

    /** The formation drawn on a formation plan. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceKey<Formation>>> FORMATION =
        DR.register("formation", () -> DataComponentType.<ResourceKey<Formation>>builder()
            .persistent(ResourceKey.codec(CTDRegistries.FORMATION))
            .networkSynchronized(ResourceKey.streamCodec(CTDRegistries.FORMATION))
            .build()
        );

    /** The formation engraved on a Void Stone. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<VoidMark>> VOID_MARK =
        DR.register("void_mark", () -> DataComponentType.<VoidMark>builder()
            .persistent(VoidMark.CODEC)
            .networkSynchronized(VoidMark.STREAM_CODEC)
            .build()
        );

    /** The owner whose formations welcome who carries a Guest Jade. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GuestPass>> GUEST_PASS =
        DR.register("guest_pass", () -> DataComponentType.<GuestPass>builder()
            .persistent(GuestPass.CODEC)
            .networkSynchronized(GuestPass.STREAM_CODEC)
            .build()
        );

    public static void register(IEventBus eventBus) {
        DR.register(eventBus);
    }
}
