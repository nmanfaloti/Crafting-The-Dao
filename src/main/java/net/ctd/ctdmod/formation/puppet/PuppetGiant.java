package net.ctd.ctdmod.formation.puppet;

import net.minecraft.world.entity.LivingEntity;

/** What all the puppets of a {@link PuppetArmy} can become together for a while. */
public interface PuppetGiant {
    /** Its height, in blocks. */
    float size();

    /** Called on the server when it hits. */
    void strike(StonePuppet giant, LivingEntity target);
}
