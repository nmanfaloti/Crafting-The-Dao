package net.ctd.ctdmod.alchemy.flame;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.GainQi;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** The flame a player carries inside, that they can send into a {@link FlameHearthBlock} and that burns their Qi. */
public final class PlayerFlame {
    /** The one every cultivator gets. */
    public static final ResourceKey<AlchemyFlame> QI = ResourceKey.create(CTDRegistries.ALCHEMY_FLAME,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "qi"));

    private PlayerFlame() {
    }

    /** The flame this player carries, whether or not they are able to use it. */
    public static Optional<Holder.Reference<AlchemyFlame>> of(ServerPlayer player) {
        return player.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getHolder(QI);
    }

    /** Why this player cannot send the flame, or empty when they can. */
    public static Optional<Component> refusal(ServerPlayer player, AlchemyFlame flame) {
        int needed = flame.carried().map(AlchemyFlame.Carried::minRealm).orElse(1);
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        if (CultivationTier.getTierIndexFromSublevel(cultivation.level()) < needed) {
            return Optional.of(Component.translatable("message.ctdmod.flame.realm", needed));
        }
        return cultivation.qi() > 0 ? Optional.empty() : Optional.of(Component.translatable("message.ctdmod.flame.no_qi"));
    }

    /**
     * Takes the Qi the flame burns during a refining.
     *
     * @param rank rank of the recipe: the higher, the hungrier
     * @return whether the player had enough
     */
    public static boolean burn(ServerPlayer player, AlchemyFlame flame, int rank, int ticks) {
        float cost = flame.carried().map(AlchemyFlame.Carried::meditationCost).orElse(0f);
        CultivationData cultivation = player.getData(CTDAttachments.CULTIVATION);
        float qi = GainQi.pourDuree(cultivation, (double) cost * rank * ticks);
        CultivationUtil.modifyQi(player, -qi);
        return cultivation.qi() >= qi;
    }
}
