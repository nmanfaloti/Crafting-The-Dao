package net.ctd.ctdmod.formation.puppet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What a formation remembers of one of its puppets, also known on the client.
 *
 * @param health   the share it has left
 * @param returnAt when it is whole again, if it was destroyed
 * @param waiting  whether there is no room for it near the centre
 * @param cramped  whether there is no room around it for the size chosen by the owner
 */
public record PuppetState(float health, long returnAt, boolean waiting, boolean cramped) {
    static final PuppetState NEW = new PuppetState(1, 0, false, false);

    static final Codec<PuppetState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("health").forGetter(PuppetState::health),
            Codec.LONG.fieldOf("return_at").forGetter(PuppetState::returnAt),
            Codec.BOOL.fieldOf("waiting").forGetter(PuppetState::waiting),
            Codec.BOOL.fieldOf("cramped").forGetter(PuppetState::cramped)
    ).apply(instance, PuppetState::new));

    static PuppetState brokenUntil(long time) {
        return new PuppetState(1, time, false, false);
    }

    PuppetState waitingForRoom() {
        return new PuppetState(health, returnAt, true, false);
    }

    PuppetState standing(float health, boolean cramped) {
        return new PuppetState(health, returnAt, false, cramped);
    }

    public boolean isBroken(long time) {
        return time < returnAt;
    }
}
