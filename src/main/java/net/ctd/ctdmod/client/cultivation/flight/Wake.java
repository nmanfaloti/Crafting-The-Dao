package net.ctd.ctdmod.client.cultivation.flight;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.ctd.ctdmod.cultivation.flight.Leaning;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.joml.Vector3f;

/** Threads of light behind a flying artifact: one from its handle, and one from each side of its guard, long and bright in the turns. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class Wake implements WorldEffect {
    private static final double SEEN = 96;
    private static final float SECOND = 20;
    private static final int KEPT = 16;
    /** Where they start from: to the right, then ahead, in blocks. */
    private static final Vector3f HANDLE = new Vector3f(0, 0, -1.35f);
    private static final Vector3f RIGHT = new Vector3f(0.36f, 0, -0.62f);
    private static final Vector3f LEFT = new Vector3f(-0.36f, 0, -0.62f);
    /** In blocks per second: slower than this, nothing is left behind. */
    private static final float FROM = 3;
    private static final float WHOLE = 7;
    private static final float FOLLOW = 0.25f;
    /** It leans this much, in degrees, when the threads of the sides are whole. */
    private static final float WHOLE_TURN = 35;
    private static final int WHITE = 0xFFFFFF;
    /** The white heart of a thread, compared to its width. */
    private static final float HEART = 0.35f;
    /** The newest part of a thread, over which it comes out of nothing. */
    private static final float BORN = 0.07f;
    /** A mortal artifact only moves the air. */
    private static final float AIR = 0.35f;

    /** The last places one end went through, the newest first. */
    private static final class Thread {
        private final Vector3f from;
        private final List<Vec3> way = new ArrayList<>();

        private Thread(Vector3f from) {
            this.from = from;
        }
    }

    private final FlyingMount mount;
    private final Thread handle = new Thread(HANDLE);
    private final Thread right = new Thread(RIGHT);
    private final Thread left = new Thread(LEFT);
    private final List<Thread> threads = List.of(handle, right, left);
    private Vec3 last;
    private float speed;

    private Wake(FlyingMount mount) {
        this.mount = mount;
        last = mount.position();
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof FlyingMount mount) {
            WorldEffects.add(new Wake(mount));
        }
    }

    @Override
    public void tick() {
        double gone = mount.position().distanceTo(last);
        last = mount.position();
        if (gone > Leaning.LEAP) {
            threads.forEach(thread -> thread.way.clear());
        } else {
            speed += ((float) gone * SECOND - speed) * FOLLOW;
        }
        if (gone == 0 && speed < FROM && !mount.isVehicle()) {
            // it waits for its owner
            threads.forEach(thread -> thread.way.clear());
            return;
        }
        for (Thread thread : threads) {
            thread.way.addFirst(place(thread.from, 1));
            if (thread.way.size() > KEPT) {
                thread.way.removeLast();
            }
        }
        if (speed > WHOLE) {
            Skimming.tick(mount);
        }
    }

    /** Where a part of the artifact is, as it leans. */
    private Vec3 place(Vector3f part, float partialTick) {
        Leaning leaning = mount.leaning();
        Vector3f at = new Vector3f(-part.x, part.y, part.z).rotateZ(leaning.roll(partialTick) * Mth.DEG_TO_RAD).rotateX(leaning.pitch(partialTick) * Mth.DEG_TO_RAD)
                .rotateY(-mount.getViewYRot(partialTick) * Mth.DEG_TO_RAD);
        return mount.getPosition(partialTick).add(at.x, FlyingMount.HEIGHT + at.y, at.z);
    }

    @Override
    public boolean isOver() {
        return mount.isRemoved();
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float strength = Mth.clamp((speed - FROM) / (WHOLE - FROM), 0, 1);
        if (strength == 0) {
            return;
        }
        ItemGrade grade = ItemGrade.fromLevel(GradedItemStack.getGradeFromStack(mount.artifact()));
        int rgb = grade == ItemGrade.MORTAL ? WHITE : grade.haloColor();
        float light = grade == ItemGrade.MORTAL ? strength * AIR : strength;
        float roll = mount.leaning().roll(partialTick);
        float turns = Math.min(1, Math.abs(roll) / WHOLE_TURN);
        draw(brush, handle, partialTick, 6 + speed / 4, 0.16f, 0.8f * light, rgb, 40);
        float side = Mth.lerp(turns, 0.3f, 1) * light;
        // the one outside the turn goes the farthest
        draw(brush, right, partialTick, 5 + 9 * turns, 0.05f + 0.09f * turns, roll > 0 ? 0.7f * side : side, rgb, 41);
        draw(brush, left, partialTick, 5 + 9 * turns, 0.05f + 0.09f * turns, roll < 0 ? 0.7f * side : side, rgb, 42);
    }

    /** @param ticks how much of its way is seen */
    private void draw(FxBrush brush, Thread thread, float partialTick, float ticks, float wide, float light, int rgb, int seed) {
        List<Vec3> way = thread.way;
        int end = Math.min(way.size() - 1, Mth.ceil(ticks));
        if (end < 2) {
            return;
        }
        List<Vec3> points = new ArrayList<>();
        points.add(way.get(end).lerp(way.get(end - 1), partialTick));
        // the newest place is where it is about to be drawn, not yet behind it
        for (int i = end - 1; i >= 1; i--) {
            points.add(way.get(i));
        }
        points.add(place(thread.from, partialTick));
        brush.ribbon(Effect.RIBBON, points, along -> wide * along, rgb, along -> light * along * along * born(along), seed);
        brush.ribbon(Effect.RIBBON, points, along -> HEART * wide * along, WHITE, along -> light * along * born(along), seed + 10);
    }

    private static float born(float along) {
        return Mth.clamp((1 - along) / BORN, 0, 1);
    }

    @Override
    public Vec3 center() {
        return mount.position();
    }

    @Override
    public double reach() {
        return SEEN;
    }
}
