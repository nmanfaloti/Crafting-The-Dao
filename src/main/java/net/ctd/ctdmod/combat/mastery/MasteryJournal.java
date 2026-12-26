package net.ctd.ctdmod.combat.mastery;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.entity.LivingEntity;

/** What a player has done lately. It is forgotten when they leave; what they earned is in their styles. */
public final class MasteryJournal {
    private final Deque<String> lately = new ArrayDeque<>();
    private final Map<LivingEntity, Integer> given = new WeakHashMap<>();
    private long now;
    private String tried = "";
    @Nullable
    private Trial trial;
    @Nullable
    private Trial.Attempt attempt;
    /** How far the attempt was when the player was last told. */
    private int told;

    long now() {
        return now;
    }

    void pass() {
        now++;
    }

    /** What this deed is worth, now that it is done. */
    int weigh(MasteryRules rules, String deed) {
        int worth = rules.worth(deed);
        if (worth > 0) {
            worth = lately.contains(deed) ? Math.max(1, (int) (worth * rules.repeated())) : worth;
            lately.add(deed);
            while (lately.size() > rules.remembers()) {
                lately.poll();
            }
        }
        return worth;
    }

    /** What is left of these points once the enemy has given all they could. */
    int take(MasteryRules rules, LivingEntity foe, int points) {
        int before = given.getOrDefault(foe, 0);
        int left = Math.min(points, rules.mostPerFoe() - before);
        given.put(foe, before + left);
        return left;
    }

    /** Their attempt at this trial of this style: a new one if they have just come to it. */
    Trial.Attempt attempt(String style, Trial asked) {
        if (attempt == null || !tried.equals(style) || trial != asked) {
            tried = style;
            trial = asked;
            attempt = asked.begin();
            told = 0;
        }
        return attempt;
    }

    void forget() {
        attempt = null;
        trial = null;
        told = 0;
    }

    int told() {
        return told;
    }

    void tell(int done) {
        told = done;
    }
}
