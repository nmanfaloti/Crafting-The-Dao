package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.WorldEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What is seen of a boon on whoever has it, until it ends. The server tells when it begins, grows and ends. */
abstract class BoonLight implements WorldEffect {
    /** Ticks to appear and to fade. */
    private static final float FADES = 8;
    /** The server and the clients do not count the same ticks: this near its end, it was not cut. */
    private static final int SOON = 3;

    protected final LivingEntity body;
    protected int age;
    protected int charge;
    private int left;
    private int gone;

    BoonLight(LivingEntity body) {
        this.body = body;
    }

    final boolean isOn(LivingEntity other) {
        return body == other && left > 0;
    }

    /** @param ticks 0 when it ends */
    final void tell(int ticks, int charge) {
        if (ticks == 0 && left > 0 && left <= SOON) {
            ends();
        }
        left = ticks;
        if (ticks > 0) {
            int before = this.charge;
            this.charge = charge;
            if (age > 0 && charge > before) {
                grows();
            }
        }
    }

    protected void grows() {
    }

    /** Its time is over: nobody cut it. */
    protected void ends() {
    }

    /** Whether the body itself is not to be seen. */
    boolean hides() {
        return false;
    }

    @Override
    public void tick() {
        age++;
        if (left > 0) {
            if (--left == 0) {
                ends();
            }
        } else {
            gone++;
        }
    }

    @Override
    public boolean isOver() {
        return gone >= FADES || body.isRemoved();
    }

    protected final float shown(float partialTick) {
        return Math.min(1, (age + partialTick) / FADES) * Math.max(0, 1 - (gone > 0 ? gone + partialTick : 0) / FADES);
    }

    protected final Vec3 at(float partialTick) {
        return body.getPosition(partialTick);
    }

    @Override
    public Vec3 center() {
        return body.position();
    }

    @Override
    public double reach() {
        return 64;
    }
}
