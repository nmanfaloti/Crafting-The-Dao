package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationPush;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.Mob;

/** Pushes the monsters away from the players who meditate in the zone. */
public record RepelFromMeditatorsEffect(float blocks) implements RuneEffect {
    /** Monsters this close to a player are pushed. */
    private static final double NEAR = 3;

    public static final MapCodec<RepelFromMeditatorsEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks")
            .xmap(RepelFromMeditatorsEffect::new, RepelFromMeditatorsEffect::blocks);

    @Override
    public MapCodec<RepelFromMeditatorsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("repel_from_meditators", RuneEffect.number(blocks * strength));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        for (ServerPlayer player : level.players()) {
            if (!MeditationServerHandler.estEnMeditation(player) || !formation.shape().contains(player.position())) {
                continue;
            }
            for (Mob monster : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(NEAR),
                    mob -> FormationFriends.isEnemy(formation, mob))) {
                FormationPush.away(monster, player.position(), blocks * strength * formation.efficiency());
            }
        }
    }
}
