package net.ctd.ctdmod.cultivation;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.data.ReserveQi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerPlayer;

/** Tells a player what a higher step brought them. */
final class GainsNews {
    private GainsNews() {
    }

    static void tell(ServerPlayer player, int before, int now) {
        List<Component> gained = new ArrayList<>();
        for (CultivationGains.Gain gain : CultivationGains.of(player.registryAccess()).gains()) {
            double more = gain.at(now) - gain.at(before);
            if (more > 0) {
                gained.add(GainsText.of(gain, more));
            }
        }
        float reserve = ReserveQi.max(now) - ReserveQi.max(before);
        if (reserve > 0) {
            gained.add(GainsText.reserve(reserve));
        }
        if (!gained.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ctdmod.cultivation.gains", ComponentUtils.formatList(gained, Component.literal(", ")))
                    .withStyle(ChatFormatting.GRAY), false);
        }
    }
}
