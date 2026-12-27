package net.ctd.ctdmod.forge;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.sect.weapon.SectWeapons;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What the forged weapons need of the forge. The weapons come from the branch {@code evel}, which has the whole forge: when it is
 * merged, its own version of this class replaces this one.
 */
public final class Forge {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CTDMod.MODID);

    public static final Supplier<DataComponentType<ForgeElement>> ELEMENT = COMPONENTS.registerComponentType("forge_element",
            builder -> builder.persistent(ForgeElement.CODEC).networkSynchronized(NeoForgeStreamCodecs.enumCodec(ForgeElement.class)));

    /** What a forged weapon hits harder than another of its rank (0.1 = 10 %). */
    public static final Supplier<DataComponentType<Float>> BONUS = COMPONENTS.registerComponentType("forge_bonus",
            builder -> builder.persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT));

    private Forge() {
    }

    public static void register(IEventBus modEventBus) {
        ForgeWeapons.register(modEventBus);
        SectWeapons.register(modEventBus);
        COMPONENTS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Forge::onHurt);
    }

    /** Swords, arrows and powers alike: whatever a forged weapon hurts feels its element. */
    private static void onHurt(LivingDamageEvent.Post event) {
        ItemStack weapon = event.getSource().getWeaponItem();
        ForgeElement element = weapon == null ? null : weapon.get(ELEMENT.get());
        if (element != null && !event.getEntity().level().isClientSide) {
            element.strike(event.getEntity());
        }
    }
}
