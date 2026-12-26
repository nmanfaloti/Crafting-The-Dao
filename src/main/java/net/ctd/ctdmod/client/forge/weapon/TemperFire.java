package net.ctd.ctdmod.client.forge.weapon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.client.combat.anim.BodyPose;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.WeaponTemper;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.network.WeaponTemperPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** The flame around a tempered weapon: drawn where the weapon has just been, it always rises, however the weapon is held. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class TemperFire implements WorldEffect {
    /** Seconds to catch, then to go out. */
    private static final float CATCH = 0.45f;
    private static final float DIE = 0.6f;
    /** How far the fire goes from a blade and from a glove, and how high it rises over them, in blocks. */
    private static final float AROUND_BLADE = 0.045f;
    private static final float OVER_BLADE = 0.24f;
    private static final float AROUND_FIST = 0.05f;
    private static final float OVER_FIST = 0.19f;
    /** It must not hide the enemy. */
    private static final float SHARE_BEFORE_EYES = 0.9f;
    /** Its skins are seen closer to each other. */
    private static final float SHARE_FROM_AFAR = 0.6f;

    /** Where a weapon has been drawn in this picture. @param longer how many times longer than its model its blade was */
    private record Held(LivingEntity body, int code, Matrix4f at, float longer) {
    }

    private static final List<Held> HELD = new ArrayList<>();
    /** The last flame of each. */
    private static final Map<LivingEntity, TemperFire> LIT = new HashMap<>();
    private static LivingEntity holder;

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
            TemperFire fire = new TemperFire(body, temper);
            LIT.put(body, fire);
            WorldEffects.add(fire);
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
        if (isOver()) {
            LIT.remove(body, this);
        }
    }

    /** A weapon put away burns again when it comes back. */
    @Override
    public boolean isOver() {
        return body.isRemoved() || left <= 0 && body.level().getGameTime() >= temper.until() || Fighter.of(body).temper() != temper;
    }

    /** From now on, what is drawn in a hand is in the hands of this one. */
    public static void holder(LivingEntity body) {
        holder = body;
    }

    /** What the hands of the player hold is about to be drawn. */
    public static void beforeHands(LivingEntity player) {
        HELD.clear();
        holder = player;
    }

    /** A weapon has just been drawn before the eyes of the player, and nothing else will be. */
    static void burnAtOnce(int code, Matrix4f at) {
        if (LIT.containsKey(holder)) {
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
            held(code, at);
            burnInHands(holder, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        }
    }

    /** A weapon of the forge has just been drawn there: its flame comes with everything that is seen through. */
    static void held(int code, Matrix4f at) {
        if (LIT.containsKey(holder)) {
            HELD.add(new Held(holder, code, new Matrix4f(at), WeaponMeshes.longer));
        }
    }

    /** The same for another blade, its hand at the origin and its point towards +y. */
    public static void held(Matrix4f at) {
        held(FlameSheath.PLAIN, at);
    }

    @SubscribeEvent
    static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            HELD.clear();
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        LIT.clear();
        HELD.clear();
        holder = null;
    }

    /** Before the eyes of the player, right after their hands. */
    public static void burnInHands(LivingEntity body, float partialTick) {
        TemperFire fire = LIT.get(body);
        if (fire != null) {
            fire.burn(partialTick, SHARE_BEFORE_EYES);
        }
        HELD.clear();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        if (CombatAnimator.isOnlyHands(body)) {
            return;
        }
        BodyPose pose = CombatAnimator.shown(body);
        if (pose != null && !(body.getMainHandItem().getItem() instanceof SpiritWeaponItem)) {
            boolean slim = body instanceof AbstractClientPlayer client && client.getSkin().model() == PlayerSkin.Model.SLIM;
            Matrix4f weapon = BladeTrail.body(body, fx.camera(), partialTick).mul(pose.held(slim));
            HELD.add(new Held(body, FlameSheath.PLAIN, weapon, 1));
        }
        burn(partialTick, SHARE_FROM_AFAR);
    }

    private void burn(float partialTick, float share) {
        float strength = share * left * Math.min(1, (age + partialTick) / 20 / CATCH) * (0.55f + 0.45f * temper.power());
        if (strength <= 0) {
            return;
        }
        boolean worn = WeaponHold.isWorn(body.getMainHandItem());
        for (Held held : HELD) {
            if (held.body == body) {
                FlameSheath.draw(held.code, held.at, held.longer, color(temper), strength, worn ? AROUND_FIST : AROUND_BLADE, worn ? OVER_FIST : OVER_BLADE);
            }
        }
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
