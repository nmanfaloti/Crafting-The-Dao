package net.ctd.ctdmod.skill;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * What a skill does, written in its JSON as {@code {"type": "ctdmod:inner_blast", ...}}. The kinds are registered in
 * {@link SkillEffects} (or by an addon).
 */
public interface SkillEffect {
    Codec<SkillEffect> CODEC = Codec.lazyInitialized(() ->
            CTDRegistries.SKILL_EFFECT_TYPES.byNameCodec().dispatch(SkillEffect::codec, codec -> codec));

    MapCodec<? extends SkillEffect> codec();

    /** The gesture of the caster, when it is not the same whatever they hold. */
    default SkillGesture gesture(Player caster, SkillGesture usual) {
        return usual;
    }

    /** The gesture that ends it begins, for one that lasts. */
    default void beginBack(ServerPlayer caster) {
    }

    /** The gesture begins. @param gesture the one they make */
    default void begin(ServerPlayer caster, SkillGesture gesture, int rank) {
    }

    /** The gesture strikes. Tells whether it served: only then does the caster get better at it. */
    boolean strike(ServerPlayer caster, int rank);

    /** Each tick of the gesture after it struck, unless something ended it before. */
    default void follow(ServerPlayer caster, int rank, int since) {
    }

    /**
     * Each tick of a gesture that is held, once it struck. Tells whether it can go on.
     *
     * @param held ticks since it struck
     */
    default boolean hold(ServerPlayer caster, int rank, int held) {
        return true;
    }

    /** What comes of letting go. Tells whether it served, as {@link #strike}. */
    default boolean release(ServerPlayer caster, int rank) {
        return false;
    }

    /**
     * What it costs this caster at the first rank, when it is not the same whatever they chose.
     *
     * @param usual the cost of the JSON, as a share of all the Qi someone can hold
     */
    default float cost(Player caster, float usual) {
        return usual;
    }

    /** The formations it offers to this one, when they must choose. */
    default List<ResourceLocation> choices(Player caster) {
        return List.of();
    }

    /** The one it draws now. */
    default Optional<ResourceLocation> choice(Player caster) {
        return Optional.empty();
    }

    /** They want another of the {@link #choices}. */
    default void choose(ServerPlayer caster, ResourceLocation choice) {
    }

    /** Whether they hold what it needs. */
    default boolean isArmed(Player caster) {
        return true;
    }

    /** What someone who does not hold it is told. */
    default Component lack(Player caster) {
        return Component.translatable("message.ctdmod.skill.weapon");
    }

    /** Whether what it did still goes on: the key then ends it, for nothing. See {@link Skill#again}. */
    default boolean isUnderWay(Player caster) {
        return false;
    }

    /** Ends what still goes on. */
    default void callBack(ServerPlayer caster) {
    }

    /** The gesture is over, or something ended it. */
    default void end(ServerPlayer caster) {
    }

    /** What keeps them from casting it now, if anything does: they are told, and pay nothing. The server knows more of it than they do. */
    default Optional<Component> obstacle(Player caster, int rank) {
        return Optional.empty();
    }

    /**
     * What a player should know of it at this rank, for the screen.
     *
     * @param reader who asks: what they hold may change it
     * @param paid share of the costs of the first rank that they pay at this one
     */
    List<Fact> facts(Player reader, int rank, float paid);

    /** A line of the screen: what is told, and how much it is. */
    record Fact(Component name, Component value) {
        /** A line whose words are at {@code skill_effect.ctdmod.<kind>.<name>}. */
        public static Fact of(String kind, String name, float... amounts) {
            Object[] told = new Object[amounts.length];
            for (int i = 0; i < amounts.length; i++) {
                told[i] = number(amounts[i]);
            }
            String key = "skill_effect.ctdmod." + kind + "." + name;
            return new Fact(Component.translatable(key), Component.translatable(key + ".value", told));
        }

        /** A number with its tenths, if it has any, as the language of the player writes it. */
        public static Component number(float amount) {
            int tenths = Math.round(amount * 10);
            return tenths % 10 == 0 ? Component.literal(String.valueOf(tenths / 10)) : Component.translatable("number.ctdmod.tenths", tenths / 10, tenths % 10);
        }
    }
}
