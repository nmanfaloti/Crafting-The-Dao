package net.ctd.ctdmod.forge.weapon;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.ctd.ctdmod.forge.ForgeFlame;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.forge.ForgeConditions.Climate;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * What the hands of the smith gave a weapon: each trial made one of its numbers.
 *
 * @param quality  of the whole forging, 0 to 1
 * @param damage   what it hits harder (0.1 = 10 %), from the hammering
 * @param guard    armor while it is held, from the melting and the pouring
 * @param speed    how much faster it strikes, from the quenching; 0 when there was none
 * @param recharge how much sooner its power is back, from the veins; 0 when there were none
 * @param smith    who forged it
 * @param flame    the one that heated it, when a cultivator carried it
 */
public record Workmanship(float quality, float damage, float guard, float speed, float recharge, List<Engraving> engravings, String smith, Optional<ResourceLocation> flame) {
    public record Engraving(Inscription inscription, float value) {
        static final Codec<Engraving> CODEC = RecordCodecBuilder.create(i -> i.group(
                Inscription.CODEC.fieldOf("inscription").forGetter(Engraving::inscription),
                Codec.FLOAT.fieldOf("value").forGetter(Engraving::value)).apply(i, Engraving::new));
    }

    public static final Codec<Workmanship> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("quality").forGetter(Workmanship::quality),
            Codec.FLOAT.fieldOf("damage").forGetter(Workmanship::damage),
            Codec.FLOAT.fieldOf("guard").forGetter(Workmanship::guard),
            Codec.FLOAT.fieldOf("speed").forGetter(Workmanship::speed),
            Codec.FLOAT.fieldOf("recharge").forGetter(Workmanship::recharge),
            Engraving.CODEC.listOf().fieldOf("engravings").forGetter(Workmanship::engravings),
            Codec.STRING.fieldOf("smith").forGetter(Workmanship::smith),
            ResourceLocation.CODEC.optionalFieldOf("flame").forGetter(Workmanship::flame)).apply(i, Workmanship::new));

    /** From a trial that was missed to one that was perfect. */
    public enum Stat {
        DAMAGE(-0.2f, 0.4f), GUARD(0, 4), SPEED(-0.1f, 0.15f), RECHARGE(-0.15f, 0.3f);

        private final float worst;
        private final float best;

        Stat(float worst, float best) {
            this.worst = worst;
            this.best = best;
        }

        /** @param score of its trial, 0 to 1, or less when it was not played, @param mastery how much further than usual the best goes */
        public float of(float score, float mastery) {
            return score < 0 ? 0 : Mth.lerp(score, worst, best * (1 + mastery));
        }

        /** S for the best, down to D; SS for what only a trained smith can reach. */
        public String letter(float value) {
            float score = Mth.inverseLerp(value, worst, best);
            return score > 1.02f ? "SS" : score >= 0.9f ? "S" : score >= 0.78f ? "A" : score >= 0.64f ? "B" : score >= 0.45f ? "C" : "D";
        }
    }

    public enum Grade {
        CRUDE(0, 0x9A8F80), COMMON(0.6f, 0xE0DCD0), FINE(0.7f, 0x7BE38F), SUPERIOR(0.8f, 0x6FC3FF), PERFECT(0.9f, 0xFFD070);

        private final float from;
        private final int color;

        Grade(float from, int color) {
            this.from = from;
            this.color = color;
        }

        public static Grade of(float quality) {
            Grade grade = CRUDE;
            for (Grade next : values()) {
                grade = quality >= next.from ? next : grade;
            }
            return grade;
        }

        public Component displayName() {
            return Component.translatable("quality.ctdmod." + name().toLowerCase(Locale.ROOT)).withColor(color);
        }
    }

    /** One line of the sheet of a weapon. {@code letter} is empty when nothing is judged. */
    public record Line(Component label, String value, String letter) {
    }

    /** Different inscriptions, more of them on a higher rank, stronger on a better weapon; a crude one has none. */
    public static List<Engraving> engrave(WeaponRank rank, float quality, @Nullable ForgeElement element, Climate climate, ForgeFlame.Gifts gifts, RandomSource random) {
        List<Engraving> made = new ArrayList<>();
        List<Inscription> left = new ArrayList<>(Arrays.asList(Inscription.values()));
        for (int i = Grade.of(quality) == Grade.CRUDE ? 0 : 1 + rank.ordinal() / 2 + gifts.engravings(); i > 0; i--) {
            int at = random.nextInt(left.stream().mapToInt(one -> one.weight(element, climate)).sum());
            int next = 0;
            while ((at -= left.get(next).weight(element, climate)) >= 0) {
                next++;
            }
            Inscription drawn = made.isEmpty() && gifts.engraves().isPresent() ? gifts.engraves().get() : left.get(next);
            left.remove(drawn);
            float luck = 0.5f * random.nextFloat() + 0.5f * Mth.clamp((quality - 0.6f) / 0.4f, 0, 1);
            made.add(new Engraving(drawn, Mth.lerp(luck, drawn.least, drawn.most)));
        }
        return List.copyOf(made);
    }

    public Grade grade() {
        return Grade.of(quality);
    }

    /** 0 without that inscription. */
    float value(Inscription inscription) {
        for (Engraving engraving : engravings) {
            if (engraving.inscription == inscription) {
                return engraving.value;
            }
        }
        return 0;
    }

    /** Part of the usual time its power takes to be back. */
    public float recharging() {
        return Math.max(0.4f, 1 - recharge - value(Inscription.FLOW));
    }

    /** What the inscriptions make of a blow. */
    public float strengthen(float amount, LivingEntity target, @Nullable LivingEntity owner) {
        float more = 1;
        if (target.isOnFire()) {
            more += value(Inscription.EMBERS);
        }
        if (target.getArmorValue() > 0) {
            more += value(Inscription.PIERCING);
        }
        if (owner != null && owner.getHealth() < owner.getMaxHealth() / 2) {
            more += value(Inscription.FURY);
        }
        float critical = value(Inscription.CRITICAL);
        return amount * more * (critical > 0 && target.getRandom().nextFloat() < critical ? 1.5f : 1);
    }

    /** What the owner gets back from the harm done. */
    public float drained(float harm) {
        return harm * value(Inscription.LIFESTEAL);
    }

    static String number(float value) {
        return Math.abs(value - Math.round(value)) < 0.05f ? Integer.toString(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static String percent(float part) {
        return String.format(Locale.ROOT, "%+d %%", Math.round(part * 100));
    }

    /** The numbers of a weapon, judged one by one. {@code bonus}: all it hits harder, its metal included. */
    public List<Line> lines(WeaponKind kind, WeaponRank rank, float bonus) {
        List<Line> lines = new ArrayList<>();
        lines.add(line(Stat.DAMAGE, damage, number(Math.round(rank.damage() * kind.strength()) * (1 + bonus)) + " (" + percent(bonus) + ")"));
        lines.add(line(Stat.GUARD, guard, "+" + number(guard)));
        if (speed != 0) {
            lines.add(line(Stat.SPEED, speed, number(kind.speed() * (1 + speed)) + " (" + percent(speed) + ")"));
        }
        if (recharge != 0) {
            lines.add(line(Stat.RECHARGE, recharge, percent(-recharge)));
        }
        return lines;
    }

    private static Line line(Stat stat, float value, String shown) {
        return new Line(Component.translatable("stat.ctdmod.weapon." + stat.name().toLowerCase(Locale.ROOT)), shown, stat.letter(value));
    }
}
