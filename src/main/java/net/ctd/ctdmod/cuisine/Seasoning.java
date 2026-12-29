package net.ctd.ctdmod.cuisine;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import net.ctd.ctdmod.core.definition.CTDGarden;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDOrchard;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One more thing in a pot that already has all it needs. It adds its own good to that of the dish. */
public enum Seasoning implements StringRepresentable {
    /** Lasts longer. */
    HONEY(() -> CTDGarden.SPIRIT_HONEY.get()),
    /** Washes some toxicity away at once. */
    DEW(() -> CTDHerbs.SPIRIT_DEW_GRASS.item().get()),
    /** Gives some Qi back at once. */
    TEA(() -> CTDOrchard.TEA_LEAVES.get()),
    /** Keeps the cold away. */
    BLAZE(() -> Items.BLAZE_POWDER);

    public static final Codec<Seasoning> CODEC = StringRepresentable.fromEnum(Seasoning::values);
    public static final StreamCodec<ByteBuf, Seasoning> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(Seasoning::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP), Seasoning::ordinal);

    private final Supplier<? extends Item> item;

    Seasoning(Supplier<? extends Item> item) {
        this.item = item;
    }

    public ItemStack stack() {
        return new ItemStack(item.get());
    }

    static Optional<Seasoning> of(ItemStack stack) {
        return Arrays.stream(values()).filter(one -> stack.is(one.item.get())).findFirst();
    }

    float longer() {
        return this == HONEY ? CookingSettings.HONEY_LONGER : 1;
    }

    void feel(ServerPlayer player, int ticks) {
        switch (this) {
            case HONEY -> {
            }
            case DEW -> ToxicityManager.add(player, -CookingSettings.DEW_TOXICITY);
            case TEA -> ReserveQi.rendre(player, ReserveQi.max(player) * CookingSettings.TEA_QI / 100);
            case BLAZE -> player.addEffect(new MobEffectInstance(CTDMobEffects.INNER_WARMTH, ticks, 0, true, false, true));
        }
    }

    public Component description() {
        return Component.translatable("tooltip.ctdmod.seasoning." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
