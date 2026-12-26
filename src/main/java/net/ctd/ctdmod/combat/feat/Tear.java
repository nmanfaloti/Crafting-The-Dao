package net.ctd.ctdmod.combat.feat;

import java.util.HashSet;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.ClawsPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Blades that were planted are torn out: whoever is still there is cut once more, and all the cuts open together.
 *
 * @param cut  what it does; only its reach, its sweep and its strength count
 * @param size how long the cuts are, in blocks
 */
public record Tear(int at, StrikeProfile cut, float size) implements Feat {
    static final String KEY = "tear";
    static final MapCodec<Tear> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(Tear::at),
            // a blow may have feats, that give a blow
            Codec.lazyInitialized(() -> StrikeProfile.CODEC).fieldOf("cut").forGetter(Tear::cut),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("size", 1f).forGetter(Tear::size)).apply(in, Tear::new));
    /** How far the cuts are seen from, in blocks. */
    private static final double SEEN = 48;

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Set<Entity> torn = new HashSet<>();
        Blows.sweep(fighter, StrikeAction.sudden(cut, blow.signal()), cut.sweep().getFirst(), cut.sweep().getSecond(), torn);
        for (Entity one : torn) {
            if (one instanceof LivingEntity target && (target.hurtTime > 0 || !target.isAlive())) {
                CTDNetworking.sendNear((ServerLevel) target.level(), target.position(), SEEN, new ClawsPayload(target.getId(), fighter.body().getId(), size));
            }
        }
    }
}
