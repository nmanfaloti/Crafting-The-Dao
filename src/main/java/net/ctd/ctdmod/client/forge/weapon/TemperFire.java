package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.anim.FirstPersonFight;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.WeaponTemper;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.network.WeaponTemperPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The flame that runs along a tempered weapon: it always rises, however the weapon is held. */
public final class TemperFire implements WorldEffect {
    private static final int TONGUES = 11;
    /** Seconds to catch, then to go out. */
    private static final float CATCH = 0.45f;
    private static final float DIE = 0.6f;
    private static final float TALL = 0.34f;
    private static final float WIDE = 0.13f;
    /** The hands are drawn with a view of their own; this is drawn further than them, at the same place of the screen. */
    private static final float FURTHER = 1.7f;
    /** On a glove, from the wrist to the knuckles, in blocks. */
    private static final float GLOVE = 0.22f;

    private final LivingEntity body;
    private final WeaponTemper temper;
    private int age;
    /** 1, then down to 0 once the weapon no longer burns. */
    private float left = 1;

    private TemperFire(LivingEntity body, WeaponTemper temper) {
        this.body = body;
        this.temper = temper;
    }

    public static void light(Level level, WeaponTemperPayload payload) {
        if (!(level.getEntity(payload.entity()) instanceof LivingEntity body) || Fighter.of(body) == null) {
            return;
        }
        level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getHolder(payload.flame()).ifPresent(flame -> {
            WeaponTemper temper = new WeaponTemper(flame, payload.power(), body.getMainHandItem().getItem(), level.getGameTime() + payload.ticks());
            Fighter.of(body).setTemper(temper);
            WorldEffects.add(new TemperFire(body, temper));
        });
    }

    /** The colour of the flame on the weapon of someone, or this one if there is none. */
    static int color(LivingEntity body, int usual) {
        WeaponTemper temper = WeaponTemper.on(body);
        return temper == null ? usual : color(temper);
    }

    private static int color(WeaponTemper temper) {
        return temper.flame().value().carried().map(AlchemyFlame.Carried::accent).filter(accent -> temper.flame().value().carried().get().grade().isPresent())
                .orElse(temper.flame().value().color());
    }

    @Override
    public void tick() {
        age++;
        left = Mth.clamp(left + (WeaponTemper.on(body) == temper ? 1 : -1) / (DIE * 20), 0, 1);
    }

    /** A weapon put away burns again when it comes back. */
    @Override
    public boolean isOver() {
        return body.isRemoved() || left <= 0 && body.level().getGameTime() >= temper.until() || Fighter.of(body).temper() != temper;
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float strength = left * Math.min(1, (age + partialTick) / 20 / CATCH) * (0.55f + 0.45f * temper.power());
        if (strength <= 0) {
            return;
        }
        if (CombatAnimator.isOnlyHands(body)) {
            Matrix4f view = new Matrix4f().rotate(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
            float wide = 1 / RenderSystem.getProjectionMatrix().m11() / Strike.HAND_VIEW;
            view.scale(FURTHER * wide, FURTHER * wide, FURTHER);
            for (FirstPersonFight.Seen seen : FirstPersonFight.seen()) {
                burn(new Matrix4f(view), seen.hand(), seen.way(), seen.worn(), new Vector3f(0, 1, 0), strength * 0.7f, partialTick);
            }
            return;
        }
        BodyPose pose = CombatAnimator.shown(body);
        if (pose == null) {
            return;
        }
        boolean slim = body instanceof AbstractClientPlayer client && client.getSkin().model() == PlayerSkin.Model.SLIM;
        Matrix4f model = BladeTrail.body(body, fx.camera(), partialTick);
        if (WeaponHold.isWorn(body.getMainHandItem())) {
            for (int side = -1; side <= 1; side += 2) {
                Vector3f fist = model.transformPosition(pose.fistAt(side, slim));
                Vector3f elbow = model.transformPosition(pose.elbowAt(side, slim));
                burn(new Matrix4f(), fist, new Vector3f(fist).sub(elbow).normalize(), true, new Vector3f(0, 1, 0), strength, partialTick);
            }
        } else {
            Matrix4f weapon = model.mul(pose.held(slim));
            burn(new Matrix4f(), weapon.getTranslation(new Vector3f()), weapon.transformDirection(new Vector3f(0, 1, 0)).normalize(), false, new Vector3f(0, 1, 0), strength, partialTick);
        }
    }

    private void burn(Matrix4f frame, Vector3f hand, Vector3f way, boolean worn, Vector3f up, float strength, float partialTick) {
        WeaponHold.Edge edge = WeaponHold.edge(body.getMainHandItem());
        float from = worn ? -GLOVE / 2 : edge.from();
        float to = worn ? GLOVE : edge.to();
        float time = (age + partialTick) / 20;
        int rgb = color(temper);
        LightBrush light = new LightBrush(frame);
        int tongues = worn ? TONGUES / 2 : TONGUES;
        for (int i = 0; i < tongues; i++) {
            float along = (i + 0.5f) / tongues;
            float beat = 0.75f + 0.25f * Mth.sin(time * 9 + i * 2.4f);
            // shorter near the point, as if the air of the blade thinned it
            float tall = TALL * (1 - 0.45f * along) * beat;
            Vector3f foot = new Vector3f(hand).fma(Mth.lerp(along, from, to), way);
            // the fire of an upright blade clings to it
            Vector3f rise = new Vector3f(up).mul(0.75f).fma(0.25f, way).normalize(tall);
            light.line(LightBrush.Light.FLAME, new Vector3f(foot).fma(-0.25f, rise), new Vector3f(foot).add(rise), WIDE * beat, rgb, strength, i * 5);
        }
        light.line(LightBrush.Light.SLASH, new Vector3f(hand).fma(from, way), new Vector3f(hand).fma(to, way), 0.05f, rgb, 0.45f * strength, 1);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return body.position().add(0, body.getBbHeight() * 0.6, 0);
    }

    @Override
    public double reach() {
        return 48;
    }
}
