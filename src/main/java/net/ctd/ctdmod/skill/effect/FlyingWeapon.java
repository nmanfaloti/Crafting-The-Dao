package net.ctd.ctdmod.skill.effect;

import java.util.Locale;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * How a kind of weapon flies: a file of {@code data/<namespace>/ctdmod/flying_weapon/}, named as this kind is for a fight. One that has no file does not fly.
 *
 * @param launch how it leaves the hand
 * @param flight how it moves
 * @param pass   what it does to those it goes through
 * @param middle from the hand to the place of the weapon that follows its way, in blocks: the middle of its blade if it is not told
 * @param pair   how its two pieces fly together, for a weapon of both hands; it is still one thing, that touches once
 * @param spin   how it turns meanwhile
 * @param trace  the light it leaves
 */
public record FlyingWeapon(Launch launch, Flight flight, Pass pass, Optional<Float> middle, Optional<Pair> pair, Spin spin, Trace trace) {
    /**
     * @param movement of {@code combat_anim/skill}, as long as that of the skill
     * @param aside    from the eyes to where it leaves the hand: to the right, in blocks
     * @param above    the same, up
     * @param rise     how much it first goes up, 0 straight ahead, 1 as much up as ahead
     */
    public record Launch(String movement, float aside, float above, float rise) {
        static final Codec<Launch> CODEC = RecordCodecBuilder.create(in -> in.group(
                Codec.STRING.fieldOf("movement").forGetter(Launch::movement),
                Codec.floatRange(-2, 2).fieldOf("aside").forGetter(Launch::aside),
                Codec.floatRange(-2, 2).fieldOf("above").forGetter(Launch::above),
                Codec.floatRange(0, 4).fieldOf("rise").forGetter(Launch::rise)
        ).apply(in, Launch::new));
    }

    /**
     * @param slow its speed when it turns back, in blocks per tick
     * @param fast its speed when it goes straight
     * @param turn the most it turns in a tick, in degrees
     * @param past how far past what it aims at it goes before it turns, in blocks
     */
    public record Flight(float slow, float fast, float turn, float past) {
        static final Codec<Flight> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("slow").forGetter(Flight::slow),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("fast").forGetter(Flight::fast),
                Codec.floatRange(1, 180).fieldOf("turn").forGetter(Flight::turn),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("past").forGetter(Flight::past)
        ).apply(in, Flight::new));
    }

    /**
     * @param wide    how far aside of its middle it touches, in blocks
     * @param again   ticks before it can touch the same one again
     * @param force   how many times the damage of the weapon it does
     * @param posture what it takes from someone who has one
     */
    public record Pass(float wide, int again, float force, float posture) {
        static final Codec<Pass> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(Pass::wide),
                ExtraCodecs.POSITIVE_INT.fieldOf("again").forGetter(Pass::again),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("force").forGetter(Pass::force),
                Codec.floatRange(0, 1000).fieldOf("posture").forGetter(Pass::posture)
        ).apply(in, Pass::new));
    }

    /** How two pieces keep together. */
    public enum Together implements StringRepresentable {
        /** Handle beside handle, one pointing away from the other. */
        BACK_TO_BACK,
        /** Both pointing ahead, one before the other in turn. */
        SIDE_BY_SIDE;

        static final Codec<Together> CODEC = StringRepresentable.fromEnum(Together::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * @param apart from the middle to each of them, in blocks
     * @param ahead how far each one goes before the middle, then behind it
     * @param beat  ticks from the time one is ahead to the next time
     */
    public record Pair(Together kind, float apart, float ahead, float beat) {
        static final Codec<Pair> CODEC = RecordCodecBuilder.create(in -> in.group(
                Together.CODEC.fieldOf("kind").forGetter(Pair::kind),
                Codec.floatRange(0, 2).fieldOf("apart").forGetter(Pair::apart),
                Codec.floatRange(0, 2).optionalFieldOf("ahead", 0f).forGetter(Pair::ahead),
                ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("beat", 1f).forGetter(Pair::beat)
        ).apply(in, Pair::new));
    }

    /** Around what it turns. */
    public enum Axis implements StringRepresentable {
        NONE,
        /** As a wheel that lies flat. */
        FLAT,
        /** Its own length. */
        LENGTH,
        /** The way it goes, as a propeller: it lies across. */
        WAY;

        static final Codec<Axis> CODEC = StringRepresentable.fromEnum(Axis::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * @param speed   in degrees per tick
     * @param passing whether it only turns once, each time it goes through someone
     */
    public record Spin(Axis axis, float speed, boolean passing) {
        static final Spin NONE = new Spin(Axis.NONE, 0, false);
        static final Codec<Spin> CODEC = RecordCodecBuilder.create(in -> in.group(
                Axis.CODEC.fieldOf("axis").forGetter(Spin::axis),
                Codec.FLOAT.fieldOf("speed").forGetter(Spin::speed),
                Codec.BOOL.optionalFieldOf("passing", false).forGetter(Spin::passing)
        ).apply(in, Spin::new));
    }

    /**
     * @param ticks  how long the line behind it stays, 0 for none
     * @param wide   how wide this line is, 1 for that of the sword
     * @param circle how far from its middle the circle it draws as it turns is, in blocks, 0 for none
     * @param spiral how far from the line another one winds around it, 0 for none
     * @param pierce the size of the ring where it goes through someone, 0 for none
     * @param cuts   how many cuts are seen there
     */
    public record Trace(int ticks, float wide, float circle, float spiral, float pierce, int cuts) {
        public static final Trace NONE = new Trace(0, 1, 0, 0, 0, 0);
        static final Codec<Trace> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("ticks").forGetter(Trace::ticks),
                Codec.floatRange(0, 4).optionalFieldOf("wide", 1f).forGetter(Trace::wide),
                Codec.floatRange(0, 4).optionalFieldOf("circle", 0f).forGetter(Trace::circle),
                Codec.floatRange(0, 4).optionalFieldOf("spiral", 0f).forGetter(Trace::spiral),
                Codec.floatRange(0, 4).optionalFieldOf("pierce", 0f).forGetter(Trace::pierce),
                Codec.intRange(0, 8).optionalFieldOf("cuts", 0).forGetter(Trace::cuts)
        ).apply(in, Trace::new));
    }

    public static final Codec<FlyingWeapon> CODEC = RecordCodecBuilder.create(in -> in.group(
            Launch.CODEC.fieldOf("launch").forGetter(FlyingWeapon::launch),
            Flight.CODEC.fieldOf("flight").forGetter(FlyingWeapon::flight),
            Pass.CODEC.fieldOf("pass").forGetter(FlyingWeapon::pass),
            Codec.FLOAT.optionalFieldOf("middle").forGetter(FlyingWeapon::middle),
            Pair.CODEC.optionalFieldOf("pair").forGetter(FlyingWeapon::pair),
            Spin.CODEC.optionalFieldOf("spin", Spin.NONE).forGetter(FlyingWeapon::spin),
            Trace.CODEC.fieldOf("trace").forGetter(FlyingWeapon::trace)
    ).apply(in, FlyingWeapon::new));

    /** How an item flies, if it does. */
    public static Optional<FlyingWeapon> of(RegistryAccess registries, ItemStack item) {
        return CombatStyles.of(item).flatMap(kind -> named(registries, kind));
    }

    static Optional<FlyingWeapon> named(RegistryAccess registries, String kind) {
        return registries.registryOrThrow(CTDRegistries.FLYING_WEAPON).getOptional(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, kind));
    }

    /** Whether this gesture throws one of them. */
    public static boolean isThrownBy(RegistryAccess registries, String movement) {
        return registries.registryOrThrow(CTDRegistries.FLYING_WEAPON).stream().anyMatch(weapon -> weapon.launch().movement().equals(movement));
    }
}
