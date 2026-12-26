package net.ctd.ctdmod.combat.mastery;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.chat.Component;

/**
 * Something that happens in a fight and that a mastery may count. {@code combat_mastery} tells what each is worth, by name: one that is not
 * there is worth nothing by itself. To add one: a constant here, and a call to {@link Deeds#tell} where it happens.
 */
public record Deed(String name) {
    public static final Codec<Deed> CODEC = Codec.STRING.xmap(Deed::new, Deed::name);

    public static final Deed DEFEAT = new Deed("defeat");
    /** A blow turned away at the last moment, one given in answer to it, and one avoided at the last moment. */
    public static final Deed DEFLECT = new Deed("deflect");
    public static final Deed COUNTER = new Deed("counter");
    public static final Deed DODGE = new Deed("dodge");
    public static final Deed BREAK = new Deed("break");
    public static final Deed EXECUTE = new Deed("execute");
    /** Someone thrown up was struck down to the ground. */
    public static final Deed SLAM = new Deed("slam");
    /** A blow went in. */
    public static final Deed LAND = new Deed("land");
    /** An arrow reached someone, or nobody. */
    public static final Deed ARROW = new Deed("arrow");
    public static final Deed MISS = new Deed("miss");
    /** They were hurt. */
    public static final Deed WOUNDED = new Deed("wounded");
    /** They raised their guard, or took a blow on it. */
    public static final Deed GUARD = new Deed("guard");
    /** They stepped aside, in time or not. */
    public static final Deed EVADE = new Deed("evade");

    public Component title() {
        return Component.translatable("deed." + CTDMod.MODID + "." + name);
    }
}
