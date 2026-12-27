package net.ctd.ctdmod.client.skill.art;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.ctd.ctdmod.client.forge.weapon.LightBrush;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.network.ArtGatherPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Qi of an art comes from all around to who casts it, until it leaves: whoever faces them sees it coming. */
public final class ArtGather implements WorldEffect {
    private static final int THREADS = 26;
    /** Turns a thread makes on its way, and how long it is, as a share of the way. */
    private static final float TURNS = 0.45f;
    private static final float TAIL = 0.22f;
    private static final float FAR = 2.4f;
    private static final float THIN = 0.045f;
    private static final float HIGH = 0.75f;
    private static final float GROUND = 0.05f;
    private static final float RIM = 1.7f;

    private final Entity author;
    private final ArtGatherPayload told;
    private int age;

    private ArtGather(Entity author, ArtGatherPayload told) {
        this.author = author;
        this.told = told;
    }

    public static void tell(Level level, ArtGatherPayload told) {
        Entity author = level.getEntity(told.author());
        if (author != null) {
            WorldEffects.add(new ArtGather(author, told));
            WorldEffects.sound(author.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, 0.7f);
        }
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= told.ticks() || author.isRemoved() || author instanceof LivingEntity living && !living.isAlive();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = Math.min(1, (age + partialTick) / told.ticks());
        Vector3f foot = fx.local(author.getPosition(partialTick));
        Vector3f heart = new Vector3f(foot).add(0, author.getBbHeight() * HIGH * 0.8f, 0);
        LightBrush light = new LightBrush(new Matrix4f());
        light.ground(LightBrush.Light.GROUND, foot.x, foot.y + GROUND, foot.z, RIM * (0.5f + 0.5f * time), told.color().deep(), 0.8f * time, 5);
        light.ground(LightBrush.Light.SHOCK, foot.x, foot.y + GROUND, foot.z, RIM * 1.6f * (1.1f - time), told.color().deep(), 0.8f * time, 9);
        for (int i = 0; i < THREADS; i++) {
            float own = Mth.clamp(time * 1.6f - 0.6f * i / THREADS, 0, 1);
            if (own > 0 && own < 1) {
                Vector3f head = on(heart, i, own);
                Vector3f tail = on(heart, i, Math.max(0, own - TAIL));
                light.line(LightBrush.Light.SPARK, tail, head, THIN, i % 2 == 0 ? told.color().bright() : told.color().deep(), Mth.sin(own * Mth.PI) * light.away(head, 1), i);
            }
        }
        light.paint();
    }

    /** Where a thread is, from far around at 0 to the heart at 1. */
    private static Vector3f on(Vector3f heart, int which, float way) {
        float angle = which * 2.4f + Mth.TWO_PI * TURNS * way;
        float far = FAR * (0.6f + 0.4f * Mth.sin(which * 1.3f)) * (1 - way * way);
        return new Vector3f(heart).add(far * Mth.cos(angle), 0.7f * Mth.sin(which * 2.1f) * (1 - way), far * Mth.sin(angle));
    }

    @Override
    public Vec3 center() {
        return author.position();
    }

    @Override
    public double reach() {
        return 48;
    }
}
