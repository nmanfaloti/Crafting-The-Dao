package net.ctd.ctdmod.client.combat.anim;

import com.google.gson.JsonObject;

import net.minecraft.util.GsonHelper;
import net.minecraft.util.StringRepresentable;

/**
 * What a movement does to the ground or the air around it, told by the movement itself.
 *
 * @param at    seconds after it starts
 * @param size  how far it goes, in blocks
 * @param ahead how far before the feet it is born, in blocks, and {@code up} how high
 * @param climb for a wave, how far above the horizon it goes, in degrees
 * @param roll  for a crescent, which way it is drawn, in degrees: 0 from the left to the right, 90 from below to above, 180 from the right to the left
 * @param arc   for a crescent, how much of a turn it is, in degrees
 * @param far   for hands, how far they go, in blocks
 * @param delay for several hands, seconds before the first one leaves, and {@code beat} between two
 */
public record Shock(float at, Kind kind, float size, float ahead, float up, float climb, float roll, float arc, float far, float delay, float beat) {
    private static final float ARC = 160;

    public enum Kind implements StringRepresentable {
        /** The ground breaks, and pieces of it fly. */
        QUAKE("quake"),
        /** The air is pushed away, straight ahead. */
        WAVE("wave"),
        /** A cut far wider than the blade. */
        CRESCENT("crescent"),
        /** A dragon of light goes with the body, up and down again. */
        DRAGON("dragon"),
        /** A moon rises, and the ground turns towards it: the giant scythe that waits. */
        MOON("moon"),
        /** That scythe goes over the field. */
        HARVEST("harvest"),
        /** The cut of a crescent, thin as a hair; a straight line without an arc. */
        THREAD("thread"),
        /** The guard of a sheathed blade clicks. */
        SPARK("spark"),
        /** A pale moon hangs behind the body, or it is cut in two. */
        STILL_MOON("still_moon"),
        MOON_CUT("moon_cut"),
        /** The point of the arrow on the string shines. */
        GLINT("glint"),
        /** An arrow leaves straight ahead: only seen, the server knows nothing of it. */
        SHOT("shot"),
        /** One thin ring where a great arrow leaves. */
        RING("ring"),
        /** A plum blossom of light opens where the blade ends. */
        BLOSSOM("blossom"),
        /** The cut of a crescent, that leaves petals. */
        PETALS("petals"),
        /** The ground splits ahead, {@code roll} degrees to the right. */
        RIFT("rift"),
        /** The air is torn by three great claws, drawn as a crescent is. */
        GASH("gash"),
        /** A hand of light goes straight ahead, {@code roll} degrees aside of upright. */
        PALM("palm"),
        /** Hands of light open behind the body, and leave one after the other. */
        HANDS("hands"),
        /** A wave runs in the ground, whose blocks jump one circle after the other. */
        RIPPLE("ripple"),
        /** The cut of a crescent in black ink, that a white one follows. */
        INK("ink"),
        /** Rings run on the ground as on a lake, and jets of ink stand up. */
        WATER("water"),
        /** The two halves of the great ultimate turn before the body, for as long as {@code delay}. */
        TWO_INKS("two_inks"),
        /** A spear of light goes on where the point stops; {@code roll} is how far aside it leaves from, in blocks, and {@code delay} how long it waits there. */
        PIKE("pike"),
        /** The cut of a crescent, in the red of those spears whatever the weapon is. */
        LASH("lash"),
        /** A ring of flames runs away on the ground from a spear that went once round. */
        FLAME_WHEEL("flame_wheel"),
        /** The spears of a whole line burst out of the ground around the place where one is planted. */
        SPEAR_CROWN("spear_crown"),
        /** A red and gold dragon leaves the point, and goes {@code far} blocks straight ahead. */
        DRAGON_THRUST("dragon_thrust"),
        /** A swarm of throwing knives opens around the body as a lotus, and shut after {@code delay}. */
        BLADE_LOTUS("blade_lotus"),
        /** The cut of a crescent, that leaves stars behind it, tied by lightning. */
        STAR_ARC("star_arc"),
        /** The sword of the sky, held by nobody, goes through the cut of a crescent. */
        SKY_BLADE("sky_blade"),
        /** A sword of the sky falls {@code roll} degrees to the right of what is ahead, and stays planted for a moment. */
        PLANTED_SWORD("planted_sword"),
        /** The sky comes down all around, sheet after sheet. */
        PRESSURE("pressure"),
        /** The cut of a crescent, black, that black fire is torn off. */
        BLACK_ARC("black_arc"),
        /** Three cuts hang in the air ahead, over {@code far} blocks, and open together after {@code delay}. */
        HUNG_CUTS("hung_cuts");

        private static final EnumCodec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        private final String key;

        Kind(String key) {
            this.key = key;
        }

        @Override
        public String getSerializedName() {
            return key;
        }
    }

    static Shock read(JsonObject json) {
        String kind = GsonHelper.getAsString(json, "kind");
        Kind known = Kind.CODEC.byName(kind);
        if (known == null) {
            throw new IllegalArgumentException("Unknown shock: " + kind);
        }
        return new Shock(GsonHelper.getAsFloat(json, "at"), known, GsonHelper.getAsFloat(json, "size"), GsonHelper.getAsFloat(json, "ahead", 0),
                GsonHelper.getAsFloat(json, "up", 0), GsonHelper.getAsFloat(json, "climb", 0), GsonHelper.getAsFloat(json, "roll", 0), GsonHelper.getAsFloat(json, "arc", ARC),
                GsonHelper.getAsFloat(json, "far", 0), GsonHelper.getAsFloat(json, "delay", 0), GsonHelper.getAsFloat(json, "beat", 0));
    }
}
