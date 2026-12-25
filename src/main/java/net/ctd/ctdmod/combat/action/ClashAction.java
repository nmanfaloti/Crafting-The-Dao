package net.ctd.ctdmod.combat.action;

import net.ctd.ctdmod.combat.Clash;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** One side of a {@link Clash}. The client of a player has one too, that only follows. */
public final class ClashAction extends CombatAction {
    private static final float APART = 1.9f;
    /** Without news for this long, in ticks, it is over. */
    private static final int LONGEST = 80;

    private final LivingEntity opponent;
    @Nullable
    private final Clash clash;
    /** The last beat they answered: each one is worth a single click. */
    private int answered;
    /** How far ahead they are, as this client knows, and what their last click was worth. */
    private int lead;
    private boolean well;
    private int pushed = -LONGEST;

    /** @param clash nothing on a client */
    public ClashAction(LivingEntity opponent, @Nullable Clash clash) {
        this.opponent = opponent;
        this.clash = clash;
    }

    /** For a client that hears of it a little late. */
    public static ClashAction seen(LivingEntity opponent, int age) {
        ClashAction action = new ClashAction(opponent, null);
        action.age = age;
        return action;
    }

    public int lead() {
        return lead;
    }

    public void setLead(int lead) {
        this.lead = lead;
    }

    public boolean lastWasWell() {
        return well;
    }

    /** Ticks since their last click. */
    public int sincePush() {
        return age - pushed;
    }

    /** They push now. @param late ticks this took to come from their hand */
    public void push(int late) {
        int when = age - late;
        well = Clash.isOnBeat(when) && Clash.beat(when) > answered;
        answered = well ? Clash.beat(when) : answered;
        pushed = age;
        if (clash != null) {
            clash.push(this, well);
        }
    }

    @Override
    public void begin(Fighter fighter) {
        fighter.show(CombatCue.stay(fighter.style(), "clash"), false);
    }

    @Override
    public void tick(Fighter fighter) {
        super.tick(fighter);
        fighter.face(opponent, APART);
        if (clash != null) {
            clash.tick(this);
        }
    }

    @Override
    public boolean takes(Fighter fighter, CombatInput input) {
        if (input == CombatInput.STRIKE) {
            push(fighter.late());
        }
        return input == CombatInput.STRIKE;
    }

    @Override
    public boolean isOver(Fighter fighter) {
        return age >= LONGEST;
    }

    /** Nobody comes between them. */
    @Override
    public boolean isUntouched() {
        return true;
    }

    @Override
    public boolean yields(CombatInput wanted) {
        return false;
    }

    @Override
    public boolean remembers(CombatInput wanted, boolean server) {
        return false;
    }

    @Override
    public float pace() {
        return 0;
    }

    @Override
    public boolean staysPosed() {
        return true;
    }
}
