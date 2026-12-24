package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Particules du mod ; leur rendu est dans {@code client.particle}. */
public final class CTDParticles {

    public static final DeferredRegister<ParticleType<?>> DR = DeferredRegister.create(Registries.PARTICLE_TYPE, CTDMod.MODID);

    /** Grain de Qi qui s'élève en spirale. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> QI_MOTE = simple("qi_mote");

    /** Grain de Qi aspiré : part de position + vitesse et tourbillonne jusqu'à la position donnée. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> QI_ABSORB = simple("qi_absorb");

    /** Éclat bref, en étoile. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> QI_GLINT = simple("qi_glint");

    private CTDParticles() {
    }

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> simple(String nom) {
        return DR.register(nom, () -> new SimpleParticleType(false));
    }
}
