package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import com.mojang.serialization.MapCodec;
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

    /** A golden mote that rises slowly from an ancestral herb. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HERB_MOTE = simple("herb_mote");

    /** A leaf of the maples, that falls as the petals of the cherry tree do. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MAPLE_LEAF = simple("maple_leaf");

    /** A firefly of the summer nights. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIREFLY = simple("firefly");

    /** A wide bank of mist that lies in a valley. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MIST_BANK = simple("mist_bank");

    /** A ray of sun between leaves. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIGHT_SHAFT = simple("light_shaft");

    /** A puff of mist, of any color. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> MIST = colored("mist");

    /** A dead leaf, of any color, that falls as those of the maples do. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> LEAF = colored("leaf");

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

    private static DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> colored(String name) {
        return DR.register(name, () -> new ParticleType<ColorParticleOption>(false) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        });
    }
}
