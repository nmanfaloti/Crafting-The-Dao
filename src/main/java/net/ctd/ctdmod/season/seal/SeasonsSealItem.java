package net.ctd.ctdmod.season.seal;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.items.CTDBaseItem;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.season.Season;
import net.ctd.ctdmod.season.Seasons;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.seal.SealPayload.Act;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The four divine essences made one. Crouched, one turns it to the next beast; a tap calls the beast; held, it brings the season of the
 * beast to the whole world.
 */
public class SeasonsSealItem extends CTDBaseItem {
    private static final int FOREVER = 72_000;
    private static final double SEEN_FROM = 160;

    public SeasonsSealItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant().component(CTDDataComponents.SEAL, SealState.NEW));
    }

    public static SealState state(ItemStack stack) {
        return stack.getOrDefault(CTDDataComponents.SEAL, SealState.NEW);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive()) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        if (!level.isClientSide()) {
            SealState next = state(stack).next();
            stack.set(CTDDataComponents.SEAL, next);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8f + 0.2f * next.chosen());
            level.playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.25f, 1.7f);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity holder) {
        return FOREVER;
    }

    @Override
    public void onUseTick(Level level, LivingEntity holder, ItemStack stack, int left) {
        int held = FOREVER - left;
        DivineKind kind = state(stack).kind();
        if (held < SealSettings.TAP) {
            return;
        }
        float part = (held - SealSettings.TAP) / (float) (SealSettings.TURNS - SealSettings.TAP);
        if (level.isClientSide()) {
            swirl(level, holder, SealSettings.color(kind), held, part);
        } else if (held % 8 == 4) {
            level.playSound(null, holder.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 0.6f + part);
        }
        if (held >= SealSettings.TURNS && holder instanceof Player player) {
            if (player instanceof ServerPlayer caller) {
                turn(caller, kind);
            }
            player.stopUsingItem();
        }
    }

    /** The colour of the season climbs around who holds it. */
    private static void swirl(Level level, LivingEntity holder, int rgb, int held, float part) {
        for (int i = 0; i < 4; i++) {
            float angle = held * 0.35f + i * Mth.HALF_PI;
            float far = 1.5f - 0.7f * part;
            level.addParticle(new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), 1.2f), holder.getX() + Mth.cos(angle) * far, holder.getY() + 0.1 + 2.2 * part,
                    holder.getZ() + Mth.sin(angle) * far, 0, 0.05, 0);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity holder, int left) {
        if (FOREVER - left < SealSettings.TAP && holder instanceof ServerPlayer caller) {
            call(caller, stack);
        }
    }

    /** Calls the beast, if it has rested. */
    public static boolean call(ServerPlayer caller, ItemStack stack) {
        ServerLevel level = caller.serverLevel();
        SealState state = state(stack);
        DivineKind kind = state.kind();
        if (state.rest(kind, level.getGameTime()) > 0 || caller.isPassenger() && kind == DivineKind.VERMILION_BIRD) {
            refuse(caller);
            return false;
        }
        boolean isAtHome = Seasons.season(level).filter(kind.season()::equals).isPresent();
        stack.set(CTDDataComponents.SEAL, state.calls(level.getGameTime(), SealSettings.rests(kind) / (isAtHome ? SealSettings.OWN_SEASON : 1)));
        SealSpirit.call(caller, kind);
        return true;
    }

    /** Brings the season of the beast, if the world lets it. */
    public static boolean turn(ServerPlayer caller, DivineKind kind) {
        ServerLevel level = caller.serverLevel();
        Season season = kind.season();
        if (level.dimension() != Level.OVERWORLD || !Seasons.turn(level, season)) {
            refuse(caller);
            return false;
        }
        CTDNetworking.sendNear(level, caller.position(), SEEN_FROM, new SealPayload(Act.TURNS, kind, caller.getId(), caller.position(), 0));
        return true;
    }

    private static void refuse(ServerPlayer caller) {
        caller.serverLevel().playSound(null, caller.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.5f);
        CTDNetworking.sendNear(caller.serverLevel(), caller.position(), 24, new SealPayload(Act.REFUSES, DivineKind.AZURE_DRAGON, caller.getId(), caller.position(), 0));
    }

    /** Only when it is another one: what it remembers changes while it is held. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean isAnotherSlot) {
        return isAnotherSlot || !ItemStack.isSameItem(before, after);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        DivineKind kind = state(stack).kind();
        lines.add(CTDDivineBeasts.type(kind).getDescription().copy().withColor(SealSettings.color(kind)));
        lines.add(Component.translatable("tooltip.ctdmod.seasons_seal." + kind.id()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.empty());
        for (String how : new String[] {"tap", "hold", "crouch"}) {
            lines.add(Component.translatable("tooltip.ctdmod.seasons_seal." + how).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
