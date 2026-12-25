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
 */
public record Shock(float at, Kind kind, float size, float ahead, float up, float climb) {
    public enum Kind implements StringRepresentable {
        /** The ground breaks, and pieces of it fly. */
        QUAKE("quake"),
        /** The air is pushed away, straight ahead. */
        WAVE("wave");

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
                GsonHelper.getAsFloat(json, "up", 0), GsonHelper.getAsFloat(json, "climb", 0));
    }
}
