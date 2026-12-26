package net.ctd.ctdmod.core.definition;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.manual.RecipeManual;
import net.ctd.ctdmod.alchemy.pill.CasketContents;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.teleportation.VoidMark;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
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

    /** Durability an alchemy cauldron has lost, kept on its item when broken (see CauldronTier). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CAULDRON_WEAR =
        DR.register("cauldron_wear", () -> DataComponentType.<Integer>builder()
            .persistent(ExtraCodecs.NON_NEGATIVE_INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build());

    /** By how many percent a pill is less toxic, thanks to its alchemist. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PURITY =
        DR.register("purity", () -> DataComponentType.<Integer>builder()
            .persistent(ExtraCodecs.intRange(0, 100))
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build());

    /** The pill in a Pill Casket, and its lid. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CasketContents>> CASKET_CONTENTS =
        DR.register("casket_contents", () -> DataComponentType.<CasketContents>builder()
            .persistent(CasketContents.CODEC)
            .networkSynchronized(CasketContents.STREAM_CODEC)
            .build());

    /** The recipe a scroll teaches. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RecipeManual>> RECIPE_MANUAL =
        DR.register("recipe_manual", () -> DataComponentType.<RecipeManual>builder()
            .persistent(RecipeManual.CODEC)
            .networkSynchronized(RecipeManual.STREAM_CODEC)
            .build());

    /** The style of fight a manual teaches. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> STYLE_MANUAL =
        DR.register("style_manual", () -> DataComponentType.<String>builder()
            .persistent(Codec.STRING)
            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            .build());

    /** The outfit a piece of clothing comes from. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> OUTFIT =
        DR.register("outfit", () -> DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
            .persistent(net.minecraft.resources.ResourceLocation.CODEC)
            .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
            .build());

    /** The skill a manual teaches. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> SKILL_MANUAL =
        DR.register("skill_manual", () -> DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
            .persistent(net.minecraft.resources.ResourceLocation.CODEC)
            .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
            .build());

    /** What a soul banner keeps. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.ctd.ctdmod.skill.SoulStore>> SOULS =
        DR.register("souls", () -> DataComponentType.<net.ctd.ctdmod.skill.SoulStore>builder()
            .persistent(net.ctd.ctdmod.skill.SoulStore.CODEC)
            .networkSynchronized(net.ctd.ctdmod.skill.SoulStore.STREAM_CODEC)
            .build());

    /** The flame in a flame seed. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> FLAME =
        DR.register("flame", () -> DataComponentType.<net.minecraft.resources.ResourceLocation>builder()
            .persistent(net.minecraft.resources.ResourceLocation.CODEC)
            .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
            .build());

    /** Pills held by a Jade Vial, and the one swallowed next. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.ctd.ctdmod.alchemy.pill.VialContents>> VIAL_CONTENTS =
        DR.register("vial_contents", () -> DataComponentType.<net.ctd.ctdmod.alchemy.pill.VialContents>builder()
            .persistent(net.ctd.ctdmod.alchemy.pill.VialContents.CODEC)
            .networkSynchronized(net.ctd.ctdmod.alchemy.pill.VialContents.STREAM_CODEC)
            .build());

    public static void register(IEventBus eventBus) {
        DR.register(eventBus);
    }
}
