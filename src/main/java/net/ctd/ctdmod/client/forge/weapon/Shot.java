package net.ctd.ctdmod.client.forge.weapon;

import static net.ctd.ctdmod.client.forge.weapon.LightBrush.v;
import static net.ctd.ctdmod.client.forge.weapon.Modele.alea;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.forge.weapon.LightBrush.Light;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A forged bow, from the moment its string is pulled until the arrow is far: light gathers, bursts, then follows the arrow. Only drawn. */
final class Shot implements WorldEffect {
    private static final int FULL = 20;
    /** Ticks the arms stay up after the arrow has left. */
    private static final int AFTER = 9;
    private static final int LOOK_FOR_ARROW = 6;
    private static final int TAIL = 9;
    private static final int LONGEST = 60;
    /** Points of the threads around an arrow, for each tick of its flight. */
    private static final int THREAD = 8;
    private static final Map<Integer, Shot> LAST = new HashMap<>();

    private final Player archer;
    private final int code;
    private final int rank;
    private final int rgb;
    private int drawn;
    /** Ticks since the arrow left, or -1. */
    private int gone = -1;
    private float power;
    private Vec3 from = Vec3.ZERO;
    private Vec3 aim = Vec3.ZERO;
    @Nullable
    private AbstractArrow arrow;
    private final List<Vec3> path = new ArrayList<>();
    private boolean over;

    private Shot(Player archer, int code) {
        this.archer = archer;
        this.code = code;
        this.rank = code % 6;
        this.rgb = WeaponMeshes.tint(code);
    }

    /** Looks for players who pull the string of a forged bow. */
    static void watch(@Nullable ClientLevel level) {
        if (level == null) {
            LAST.clear();
            return;
        }
        LAST.values().removeIf(shot -> shot.over);
        for (Player player : level.players()) {
            Shot shot = LAST.get(player.getId());
            int code = pulls(player) ? ((SpiritWeaponItem) player.getUseItem().getItem()).code() : -1;
            if (code >= 0 && (shot == null || shot.gone >= 0 || shot.code != code)) {
                if (shot != null && shot.gone < 0) {                               // another bow taken without letting the key go
                    shot.over = true;
                }
                shot = new Shot(player, code);
                LAST.put(player.getId(), shot);
                WorldEffects.add(shot);
            }
        }
    }

    private static boolean pulls(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof SpiritWeaponItem weapon && weapon.kind() == WeaponKind.BOW;
    }

    @Nullable
    private static Shot justShot(LivingEntity entity) {
        Shot shot = LAST.isEmpty() ? null : LAST.get(entity.getId());
        return shot != null && shot.gone >= 0 && shot.gone < AFTER && entity.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon
                && weapon.kind() == WeaponKind.BOW ? shot : null;
    }

    /** 1 when the arrow leaves, 0 once the bow is down again. */
    static float kick(LivingEntity entity, float partialTick) {
        Shot shot = justShot(entity);
        return shot == null ? 0 : Mth.clamp(1 - (shot.gone + partialTick) / AFTER, 0, 1);
    }

    /** The bow stays aimed for a moment, while the other hand flies open behind. */
    static boolean pose(LivingEntity entity, PlayerModel<?> model) {
        float kick = kick(entity, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        if (kick <= 0) {
            return false;
        }
        float held = Anime.lisse(2.2f * kick);
        float open = Anime.vif((1 - kick) * 3);
        model.rightArm.xRot = Mth.lerp(held, model.rightArm.xRot, -Mth.HALF_PI + model.head.xRot - 0.22f * kick);
        model.rightArm.yRot = Mth.lerp(held, model.rightArm.yRot, -0.1f + model.head.yRot);
        model.rightArm.zRot = Mth.lerp(held, model.rightArm.zRot, 0);
        model.leftArm.xRot = Mth.lerp(held, model.leftArm.xRot, -Mth.HALF_PI + model.head.xRot);
        model.leftArm.yRot = Mth.lerp(held, model.leftArm.yRot, 0.5f + model.head.yRot - 2.0f * open);
        model.leftArm.zRot = Mth.lerp(held, model.leftArm.zRot, 0);
        return held > 0.5f;
    }

    @Override
    public void tick() {
        if (gone < 0) {
            if (pulls(archer) && !archer.isRemoved()) {
                int before = drawn;
                drawn = archer.getTicksUsingItem();                                // faster in the domain of the bow
                power = BowItem.getPowerForTime(drawn);
                if (before == 0) {
                    WorldEffects.sound(center(), SoundEvents.CROSSBOW_LOADING_START.value(), 0.6f, 1.2f - 0.08f * rank);
                }
                if (before < FULL && drawn >= FULL) {
                    WorldEffects.sound(center(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f + 0.1f * rank, 1.5f - 0.1f * rank);
                }
                return;
            }
            if (power < 0.1f || archer.isRemoved() || !(archer.getMainHandItem().getItem() instanceof SpiritWeaponItem)) {
                over = true;                                                       // let go without shooting
                return;
            }
            gone = 0;
            aim = archer.getViewVector(1);
            from = archer.getEyePosition().add(0, -0.15, 0).add(aim.scale(0.9));
            WorldEffects.sound(from, SoundEvents.TRIDENT_THROW.value(), 0.3f + 0.12f * rank * power, 1.7f - 0.12f * rank);
            if (rank >= 3 && power >= 1) {
                WorldEffects.sound(from, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.25f + 0.1f * (rank - 3), 1.7f - 0.15f * (rank - 3));
            }
        }
        gone++;
        if (arrow == null && gone <= LOOK_FOR_ARROW) {
            for (AbstractArrow near : archer.level().getEntitiesOfClass(AbstractArrow.class, archer.getBoundingBox().inflate(4 + 4 * gone),
                    a -> a.getOwner() == archer && a.tickCount <= LOOK_FOR_ARROW)) {
                arrow = near;
                path.add(from);
            }
        }
        boolean flies = arrow != null && !arrow.isRemoved() && gone < LONGEST && (path.size() < 2 || path.getLast().distanceToSqr(arrow.position()) > 0.01);
        if (flies) {
            path.add(arrow.position());
        }
        if (path.size() > TAIL || !flies && !path.isEmpty()) {
            path.removeFirst();
        }
        over = gone > AFTER && path.size() < 2;
    }

    @Override
    public boolean isOver() {
        return over;
    }

    @Override
    public Vec3 center() {
        return path.isEmpty() ? archer.position().add(0, 1.4, 0) : path.getLast();
    }

    @Override
    public double reach() {
        return 96;
    }

    @Override
    public float shake(float partialTick) {
        return gone < 0 ? 0 : 0.04f * rank * power * LightArt.fade((gone + partialTick) / 20, 0, 0.2f);
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        Vec3 eye = fx.camera();
        if (gone < 0) {
            gather(eye, partialTick);
            return;
        }
        LightBrush b = new LightBrush(new Matrix4f().translate((float) (from.x - eye.x), (float) (from.y - eye.y), (float) (from.z - eye.z)));
        float t = (gone - 1 + partialTick) / 20;
        burst(b, t);
        if (path.size() > 1) {
            follow(b, partialTick);
        }
        b.paint();
    }

    /** While the string is pulled, light runs to the point of the arrow. */
    private void gather(Vec3 eye, float partialTick) {
        float t = drawn + partialTick;
        float full = Mth.clamp(BowItem.getPowerForTime(Mth.floor(t)), 0, 1);
        Vec3 look = archer.getViewVector(partialTick);
        boolean own = archer == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 point = archer.getEyePosition(partialTick).add(look.scale(own ? 1.5 : 1.0)).add(right.scale(own ? 0.22 : 0.1)).add(0, own ? -0.14 : -0.15, 0);
        LightBrush b = new LightBrush(new Matrix4f().translate((float) (point.x - eye.x), (float) (point.y - eye.y), (float) (point.z - eye.z)));
        Vector3f way = look.toVector3f();
        for (int i = 0; i < 4 + 3 * rank; i++) {
            float life = Mth.frac(t * 0.07f + alea(i));
            float far = (0.35f + 0.09f * rank) * (1 - life) * (1 - life);
            Vector3f off = v(alea(i, -1, 1), alea(i + 20, -1, 1), alea(i + 40, -1, 1)).normalize();
            b.line(Light.SPARK, new Vector3f(off).mul(far + 0.10f), new Vector3f(off).mul(far), 0.012f, rgb, full * Mth.sin(Mth.PI * life), i);
        }
        float beat = t < FULL ? 0 : LightArt.fade((t - FULL) / 20, 0, 0.35f);
        b.facing(Light.STAR, v(0, 0, 0), (0.10f + 0.035f * rank) * full + 0.25f * beat, 0.1f * t, rgb, 0.45f * full + 0.5f * beat, 1);
        b.line(Light.CUT, new Vector3f(way).mul(-0.7f), new Vector3f(way).mul(0.1f), 0.05f, rgb, 0.5f * full, 2);
        b.paint();
    }

    /** The string lets go: rings open across the way of the arrow. */
    private void burst(LightBrush b, float t) {
        float shown = LightArt.fade(t, 0, 0.3f) * (0.4f + 0.6f * power);
        if (shown <= 0) {
            return;
        }
        Vector3f way = aim.toVector3f();
        Vector3f right = new Vector3f(way).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize();
        Vector3f up = new Vector3f(right).cross(way);
        float open = Anime.vif(t / 0.25f);
        b.facing(Light.STAR, v(0, 0, 0), 0.35f + 0.10f * rank, 0.3f, rgb, 0.8f * shown, 3);
        for (int n = 0; n < 1 + rank / 2; n++) {
            float size = (0.18f + 0.055f * rank) * open * (1 - 0.2f * n);
            b.quad(Light.SHOCK, new Vector3f(way).mul(0.3f + 0.9f * n * open), new Vector3f(right).mul(size), new Vector3f(up).mul(size), rgb, 0.5f * shown, n);
        }
        for (int i = 0; i < 6 + 3 * rank; i++) {
            float w = i * 2.399f;
            Vector3f off = new Vector3f(right).mul(Mth.cos(w)).fma(Mth.sin(w), up).mul(0.35f * open * alea(i, 0.3f, 1)).fma(open * alea(i + 9, 0.5f, 1.8f + 0.3f * rank), way);
            b.line(Light.SPARK, new Vector3f(off).mul(0.6f), off, 0.022f, rgb, shown, i);
        }
    }

    private void follow(LightBrush b, float partialTick) {
        int last = path.size() - 1;
        Vector3f[] p = new Vector3f[last + 1];
        for (int i = 0; i <= last; i++) {
            p[i] = path.get(i).subtract(from).toVector3f();
        }
        // the arrow is drawn between its last two places
        p[last] = new Vector3f(p[last - 1]).lerp(p[last], partialTick);
        float strong = 0.45f + 0.55f * power;
        b.ribbon(Light.SPARK, p, k -> (0.05f + 0.022f * rank) * (0.3f + 0.7f * k), rgb, k -> strong * k, true, 1);
        b.ribbon(Light.CUT, p, k -> 0.05f + 0.015f * rank, rgb, k -> strong * k, true, 2);
        for (int s = 0; s < (rank >= 3 ? 2 : 0); s++) {                            // from the divine rank on, two threads wind around it
            Vector3f[] thread = new Vector3f[THREAD * last + 1];
            for (int i = 0; i < thread.length; i++) {
                int j = Math.min(last - 1, i / THREAD);
                float w = 0.32f * i + s * Mth.PI + 0.6f * gone;
                float wide = 0.10f + 0.03f * rank;
                Vector3f side = new Vector3f(p[last]).sub(p[0]).cross(0, 1, 0);
                side = side.lengthSquared() < 1e-4f ? v(1, 0, 0) : side.normalize();
                thread[i] = new Vector3f(p[j]).lerp(p[j + 1], (float) i / THREAD - j).fma(wide * Mth.cos(w), side).add(0, wide * Mth.sin(w), 0);
            }
            b.ribbon(Light.CUT, thread, k -> 0.03f, rgb, k -> 0.8f * strong * k, true, 3 + s);
        }
        b.facing(Light.STAR, p[last], 0.25f + 0.07f * rank, 0.4f * gone, rgb, 0.8f * strong, 4);
    }
}
