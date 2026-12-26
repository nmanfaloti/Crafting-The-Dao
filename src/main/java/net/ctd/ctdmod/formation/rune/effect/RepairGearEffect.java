package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Repairs little by little what the friendly players of the zone wear and hold. Overlapping zones do not add up.
 *
 * @param points  given back to each item each time
 * @param seconds between two times
 */
public record RepairGearEffect(int points, int seconds) implements RuneEffect {
    public static final MapCodec<RepairGearEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("points").forGetter(RepairGearEffect::points),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(RepairGearEffect::seconds)
    ).apply(instance, RepairGearEffect::new));

    @Override
    public MapCodec<RepairGearEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("repair_gear", points, seconds);
    }

    /** All formations do it at the same moments, so that only one of them repairs an item. */
    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (!RuneEffect.isMoment(level, seconds)) {
            return;
        }
        for (ServerPlayer friend : FormationFriends.friendsIn(formation)) {
            if (FormationManager.isStrongestAt(formation, friend.position(), one -> one.runes()
                    .total(RepairGearEffect.class, effect -> (double) effect.points() / effect.seconds()))
                    && repair(friend)) {
                CombinationLight.show(formation, friend, 4);
            }
        }
    }

    /** Returns whether something was worn out. */
    private boolean repair(ServerPlayer friend) {
        boolean repaired = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack item = friend.getItemBySlot(slot);
            if (item.isDamaged()) {
                item.setDamageValue(item.getDamageValue() - points);
                repaired = true;
            }
        }
        return repaired;
    }
}
