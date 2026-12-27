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

    /** Volute d'encens ; la vitesse en x donne son retard, en ticks. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> INCENSE = simple("incense");

    /** Grain qui flotte dans la pièce ; la vitesse donne sa couleur, en rouge, vert et bleu de 0 à 1. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DRIFT_MOTE = simple("drift_mote");

    /** Nappe de brume qui glisse au ras du sol. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GROUND_MIST = simple("ground_mist");

    private CTDParticles() {
    }

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> simple(String nom) {
        return DR.register(nom, () -> new SimpleParticleType(false));
    }
}
