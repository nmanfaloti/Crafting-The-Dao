package net.ctd.ctdmod.alchemy.pill;

import java.util.Optional;

import net.ctd.ctdmod.herb.HerbSettings;
import net.ctd.ctdmod.herb.Constitutions;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.toxicity.Toxicity;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Swallowing a pill: whether it is allowed, how strong it is, and the toxicity it leaves. */
public final class PillConsumption {
    /** Pills are half as strong above {@link net.ctd.ctdmod.toxicity.ToxicitySettings#WEAKER_PILLS}. */
    private static final float WEAKENED = 0.5f;

    private PillConsumption() {
    }

    /** Why a pill cannot be swallowed, or empty when it can. */
    public static Optional<Component> refusal(ServerPlayer player, ItemStack stack) {
        Optional<Pill> pill = Pill.of(player.registryAccess(), stack.getItem());
        if (pill.isEmpty()) {
            return Optional.of(Component.translatable("message.ctdmod.pill.unknown"));
        }
        if (ToxicityManager.get(player).deviated()) {
            return Optional.of(Component.translatable("message.ctdmod.pill.deviated"));
        }
        int realm = CultivationTier.getTierIndexFromSublevel(player.getData(CTDAttachments.CULTIVATION).level());
        if (pill.get().realms().filter(range -> !range.contains(realm)).isPresent()) {
            Pill.RealmRange range = pill.get().realms().get();
            return Optional.of(Component.translatable("message.ctdmod.pill.wrong_realm", range.min(), range.max()));
        }
        return Optional.empty();
    }

    /** How strong a pill of this grade is for this player. */
    public static float potency(ItemGrade grade, Toxicity toxicity) {
        return grade.pillPotency() * (toxicity.weakensPills() ? WEAKENED : 1f);
    }

    /** How strong this very pill is for this player: a soiled herb takes half of it away. */
    public static float potency(ItemStack stack, Toxicity toxicity) {
        return potency(gradeOf(stack), toxicity) * (stack.has(CTDDataComponents.SOILED.get()) ? HerbSettings.SOILED_POTENCY : 1);
    }

    /** Toxicity this very pill leaves: less for a better grade or a better alchemist. */
    public static float toxicity(Pill pill, ItemStack stack) {
        return gradeOf(stack).pillToxicity() * pill.toxicityFactor() * (100 - stack.getOrDefault(CTDDataComponents.PURITY.get(), 0)) / 100f;
    }

    public static ItemGrade gradeOf(ItemStack stack) {
        return ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(stack));
    }

    /**
     * Applies the pill (one of the stack, which is not shrunk here) and adds its toxicity.
     *
     * @return whether it was swallowed; when not, the player was told why
     */
    public static boolean swallow(ServerPlayer player, ItemStack stack) {
        Optional<Component> refusal = refusal(player, stack);
        if (refusal.isPresent()) {
            player.displayClientMessage(refusal.get(), true);
            return false;
        }
        Pill pill = Pill.of(player.registryAccess(), stack.getItem()).orElseThrow();
        float potency = potency(stack, ToxicityManager.get(player));
        for (PillEffect effect : pill.effects()) {
            effect.apply(player, potency);
        }
        ToxicityManager.add(player, toxicity(pill, stack) * Constitutions.toxicityFactor(player));
        player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.6f, 1.6f);
        return true;
    }
}
