package net.ctd.ctdmod.alchemy.flame;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.FlameBurstPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A wild flame that a player absorbs to tame it. Which one is in the {@code ctdmod:flame} component. */
public class FlameSeedItem extends Item {
    private static final float ABSORB_BURST = 1.6f;

    public FlameSeedItem(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    public static ItemStack of(ResourceLocation flame) {
        ItemStack seed = CTDItems.FLAME_SEED.stack(1);
        seed.set(CTDDataComponents.FLAME.get(), flame);
        return seed;
    }

    /** The flame in the seed, if it exists. */
    public static Optional<Holder.Reference<AlchemyFlame>> flame(ItemStack seed, @Nullable HolderLookup.Provider registries) {
        ResourceLocation id = seed.get(CTDDataComponents.FLAME.get());
        return id == null || registries == null ? Optional.empty()
                : registries.lookup(CTDRegistries.ALCHEMY_FLAME)
                        .flatMap(flames -> flames.get(ResourceKey.create(CTDRegistries.ALCHEMY_FLAME, id)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack seed = player.getItemInHand(hand);
        Optional<Holder.Reference<AlchemyFlame>> flame = flame(seed, level.registryAccess());
        if (flame.isEmpty()) {
            return InteractionResultHolder.pass(seed);
        }
        if (player instanceof ServerPlayer tamer) {
            absorb(tamer, seed, flame.get());
        }
        return InteractionResultHolder.sidedSuccess(seed, level.isClientSide());
    }

    private static void absorb(ServerPlayer player, ItemStack seed, Holder.Reference<AlchemyFlame> flame) {
        PlayerFlames flames = PlayerFlame.all(player);
        ResourceLocation id = flame.key().location();
        if (!PlayerFlame.hasRealm(player, flame.value())) {
            player.displayClientMessage(Component.translatable("message.ctdmod.flame.realm",
                    flame.value().carried().map(AlchemyFlame.Carried::minRealm).orElse(1)), true);
        } else if (flames.has(id)) {
            player.displayClientMessage(Component.translatable("message.ctdmod.flame.known", AlchemyFlame.displayName(flame)), true);
        } else {
            seed.consume(1, player);
            PlayerFlame.set(player, flames.with(id));
            player.displayClientMessage(Component.translatable("message.ctdmod.flame.tamed", AlchemyFlame.displayName(flame)), true);
            CTDNetworking.sendNear(player.serverLevel(), player.position(), FlameBurstPayload.RADIUS,
                    new FlameBurstPayload(player.position().add(0, player.getBbHeight() / 2, 0), id, 1, ABSORB_BURST));
            player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1, 0.5f);
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 0.8f);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation id = stack.get(CTDDataComponents.FLAME.get());
        return id == null ? super.getName(stack)
                : Component.translatable("item.ctdmod.flame_seed.of", Component.translatable("alchemy_flame." + id.getNamespace() + "." + id.getPath()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        flame(stack, context.registries()).ifPresent(flame -> {
            tooltip.addAll(describe(flame.value(), 1));
            tooltip.add(Component.translatable("tooltip.ctdmod.flame_seed.hint").withStyle(ChatFormatting.DARK_GRAY));
        });
    }

    /** What a flame is and does, when it gives this share of its power. */
    public static List<Component> describe(AlchemyFlame flame, float power) {
        List<Component> lines = new java.util.ArrayList<>();
        flame.carried().ifPresent(carried -> {
            carried.grade().map(ItemGrade::displayName).ifPresent(lines::add);
            flame.influence().at(power).describe().forEach(line -> lines.add(line.copy().withStyle(ChatFormatting.GRAY)));
            carried.passives().forEach(passive -> lines.add(passive.describe(power).copy().withStyle(ChatFormatting.GRAY)));
            carried.attack().ifPresent(attack -> lines.add(Component.translatable("tooltip.ctdmod.flame.attack", attack.displayName(),
                    String.format("%.1f", attack.hit().damage() * power / 2)).withStyle(ChatFormatting.GRAY)));
        });
        return lines;
    }
}
