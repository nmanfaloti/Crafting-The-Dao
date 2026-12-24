package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Tells the owner of a Great Protection when an enemy player enters a formation linked to it. */
public record WarnLinkedVisitorsEffect() implements RuneEffect {
    public static final MapCodec<WarnLinkedVisitorsEffect> CODEC = MapCodec.unit(new WarnLinkedVisitorsEffect());

    @Override
    public MapCodec<WarnLinkedVisitorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("warn_linked_visitors");
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        ProtectorEffect.helpedBy(formation).forEach(linked -> {
            for (LivingEntity enemy : FormationFriends.enemiesIn(linked)) {
                if (enemy instanceof Player visitor && Cooldowns.startOnEntry(linked, visitor, "linked_visit", 0)) {
                    OwnerAlert.tell(linked, visitor, "message.ctdmod.formation.linked_entered");
                }
            }
        });
    }
}
