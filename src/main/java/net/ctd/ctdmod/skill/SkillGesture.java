package net.ctd.ctdmod.skill;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.util.ExtraCodecs;

/**
 * What the body does to cast a skill.
 *
 * @param movement of {@code combat_anim/skill}
 * @param strike   tick when it takes effect
 * @param length   ticks before the caster can do something else, without the time it is held
 * @param pace     how fast they walk meanwhile, 1 as usual
 * @param hold     for one that lasts as long as its key is held
 * @param flourish what the weapon does with it
 */
public record SkillGesture(String movement, int strike, int length, float pace, Optional<SkillHold> hold, Optional<Flourish> flourish) {
    /** The folder of the gestures, named in the cues as the style of a weapon would be. */
    public static final String STYLE = "skill";

    public static final Codec<SkillGesture> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.fieldOf("movement").forGetter(SkillGesture::movement),
            ExtraCodecs.POSITIVE_INT.fieldOf("strike").forGetter(SkillGesture::strike),
            ExtraCodecs.POSITIVE_INT.fieldOf("length").forGetter(SkillGesture::length),
            Codec.floatRange(0, 1).fieldOf("pace").forGetter(SkillGesture::pace),
            SkillHold.CODEC.optionalFieldOf("hold").forGetter(SkillGesture::hold),
            Flourish.CODEC.optionalFieldOf("flourish").forGetter(SkillGesture::flourish)
    ).apply(in, SkillGesture::new));

    /** The same in its time, told by another movement. */
    public SkillGesture as(String other) {
        return new SkillGesture(other, strike, length, pace, hold, flourish);
    }

    /** Someone who holds a weapon goes on with it. On the server only. @param age ticks since the gesture began */
    public void goesOn(Fighter fighter, int age) {
        if (fighter.isFree() && age >= strike && age < length) {
            flourish.ifPresent(blows -> blows.show(fighter, age - strike));
        }
    }
}
