package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.PowerPayload;
import net.ctd.ctdmod.forge.weapon.WeaponPowers;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A power, drawn around its caster. The next image is always sculpted aside while the last one is on screen. */
class PowerFx implements WorldEffect {
    private static final double REACH = 80;
    /** An effect never hides the whole view of the one who stands in it. */
    private static final float CLEAR = 1.8f;
    /** Charge, then strike, for each kind of weapon. */
    private static final SoundEvent[] STRIKES = {
        SoundEvents.PLAYER_ATTACK_SWEEP, SoundEvents.TRIDENT_THROW.value(), SoundEvents.FIRECHARGE_USE, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundEvents.ARROW_SHOOT,
        SoundEvents.MACE_SMASH_GROUND, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundEvents.SOUL_ESCAPE.value()};

    final int caster;
    final int code;
    protected final int rank;
    private final Vector3f scale;
    private final Anime anime = new Anime();
    protected Vec3 origin;
    protected float yaw;
    private boolean struck;
    protected int age;

    private CompletableFuture<Anime.Image> next;
    private VertexBuffer buffer;
    private boolean full;
    private List<Object[]> weapons = List.of();
    private float[] pose;
    private Vector3f start = new Vector3f();

    PowerFx(PowerPayload payload) {
        caster = payload.entity();
        code = payload.code();
        rank = code % 6;
        scale = WeaponPowers.of(code).scale();
        origin = payload.pos();
        yaw = payload.yaw();
    }

    void strike(PowerPayload payload) {
        origin = payload.pos();
        yaw = payload.yaw();
        struck = true;
        age = Math.round(Anime.coup(rank) * 20);
    }

    /** Lean, right arm, left arm, legs, wrist, in degrees; null before the first image. */
    float[] pose() {
        return pose;
    }

    /** How much of the pose applies: it comes and goes smoothly. */
    float poseWeight(float partialTick) {
        float t = seconds(partialTick);
        return Mth.clamp(Math.min(t / 0.15f, (Anime.duree(rank) - t) / 0.3f), 0, 1);
    }

    float seconds(float partialTick) {
        return (age + partialTick) / 20f;
    }

    float strikeSeconds() {
        return Anime.coup(rank);
    }

    @Override
    public void tick() {
        age++;
        if (age == 1 && rank > 0) {
            WorldEffects.sound(origin, SoundEvents.BEACON_ACTIVATE, 0.4f + 0.15f * rank, 1.7f - 0.12f * rank);
        }
        if (age == Math.round(Anime.coup(rank) * 20)) {
            WorldEffects.sound(origin, STRIKES[code / 6], 1 + 0.4f * rank, 1.15f - 0.08f * rank);
            if (rank >= 2) {
                WorldEffects.sound(origin, rank >= 4 ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.LIGHTNING_BOLT_IMPACT, 1 + 0.3f * rank, 0.7f);
            }
        }
        if (isOver()) {
            close();
        }
    }

    @Override
    public boolean isOver() {
        return seconds(0) >= Anime.duree(rank);
    }

    private void close() {
        if (buffer != null) {
            buffer.close();
            buffer = null;
        }
        if (next != null) {
            next.thenAccept(image -> {
                if (image.effet() != null) {
                    image.effet().jeter();
                }
            });
            next = null;
        }
        full = false;
        weapons = List.of();
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        if (isOver()) {
            return;
        }
        follow(partialTick);
        if (next != null && next.isDone()) {
            receive(next.join());
            next = null;
        }
        if (next == null) {
            float t = seconds(partialTick);
            next = CompletableFuture.supplyAsync(() -> anime.image(code, t), WeaponMeshes.WORKSHOP);
        }
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Matrix4f world = new Matrix4f().translate((float) (origin.x - eye.x), (float) (origin.y - eye.y) + 0.02f, (float) (origin.z - eye.z))
                .rotateY(-yaw * Mth.DEG_TO_RAD).scale(scale).translate(-start.x, -start.y, -start.z);
        float light = WeaponClient.light(origin.add(0, 1, 0));
        if (full) {
            WeaponMeshes.draw(buffer, world, code, light, CLEAR, 0, WeaponMeshes.WHOLE);
        }
        LightBrush circle = new LightBrush(new Matrix4f().translate(brush.local(origin)).rotateY(-yaw * Mth.DEG_TO_RAD));
        circle.sigil(seconds(partialTick) - strikeSeconds(), strikeSeconds(), rank, WeaponMeshes.tint(code));
        circle.paint();
        for (Object[] weapon : weapons) {
            WeaponMeshes.drawWeapon((int) weapon[0] * 6 + (int) weapon[1], new Matrix4f(world).mul((Matrix4f) weapon[2]), Math.max(light, 0.7f));
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** Until it strikes, it follows its caster. */
    protected void follow(float partialTick) {
        Entity entity = Minecraft.getInstance().level.getEntity(caster);
        if (!struck && entity != null) {
            origin = entity.getPosition(partialTick);
            yaw = entity.getViewYRot(partialTick);
        }
    }

    private void receive(Anime.Image image) {
        weapons = image.armes();
        pose = image.pose();
        start = anime.depart();
        full = image.effet() != null;
        if (full) {
            if (buffer == null) {
                buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            }
            image.effet().envoyer(buffer);
        }
    }

    /** How much it widens the view, in degrees; negative to close in. */
    float zoom(float partialTick) {
        return 0;
    }

    @Override
    public Vec3 center() {
        return origin;
    }

    @Override
    public double reach() {
        return REACH;
    }

    @Override
    public float shake(float partialTick) {
        float since = seconds(partialTick) - Anime.coup(rank);
        return since < 0 ? 0 : 0.16f * rank * (float) Math.exp(-since * 3);
    }

    @Override
    public float flash(float partialTick) {
        float since = seconds(partialTick) - Anime.coup(rank);
        return since < 0 || rank < 3 ? 0 : 0.12f * (rank - 2) * (float) Math.exp(-since * 7);
    }

    @Override
    public float gloom(float partialTick) {
        float t = seconds(partialTick);
        return rank < 3 ? 0 : 0.22f * (rank - 2) * Mth.clamp(Math.min(t / 0.6f, (Anime.duree(rank) - t) / 0.6f), 0, 1);
    }
}
