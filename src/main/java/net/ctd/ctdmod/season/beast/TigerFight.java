package net.ctd.ctdmod.season.beast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.season.beast.WhiteTiger.Act;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The arts of the White Tiger. It plants great blades, then leaps: who stands so that a blade is in its way makes it break its armour
 * on it, and can strike it while it lies there.
 */
public final class TigerFight extends BeastFight {
    private static final List<Step> ARTS = List.of(Step.POUNCE, Step.CLAWS, Step.BLADES);

    private final WhiteTiger tiger;
    private final List<TigerBlade> blades = new ArrayList<>();
    private boolean justPlanted;
    private int bare;
    private Vec3 from = Vec3.ZERO;

    TigerFight(WhiteTiger tiger) {
        super(tiger, BossEvent.BossBarColor.WHITE);
        this.tiger = tiger;
    }

    /** Those that are planted now. */
    public List<TigerBlade> blades() {
        return List.copyOf(blades);
    }

    /** It always leaps after it planted its blades, and plants others when there are none. */
    @Override
    protected List<Step> arts() {
        return justPlanted ? List.of(Step.POUNCE) : blades.isEmpty() ? List.of(Step.BLADES) : ARTS;
    }

    private boolean isFurious() {
        return share() < TigerSettings.FURIOUS;
    }

    @Override
    protected int wanders() {
        return isFurious() ? BeastSettings.WANDERS / 2 : BeastSettings.WANDERS;
    }

    @Override
    public void begin(Step next, LivingEntity enemy) {
        super.begin(next, enemy);
        tiger.act(next == Step.STUNNED ? Act.LIES : Act.NONE);
        blades.forEach(blade -> blade.light(false));
        justPlanted = next == Step.BLADES || justPlanted && next != Step.POUNCE;
    }

    @Override
    protected void tickAlways(@Nullable LivingEntity enemy) {
        blades.removeIf(Entity::isRemoved);
        if (enemy == null) {
            tiger.act(Act.NONE);
        }
        if (!tiger.isArmoured() && ++bare > TigerSettings.BARE && step() != Step.STUNNED) {
            tiger.arm(true);
            tiger.playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 4, 0.5f);
            tiger.playSound(tiger.cry(), 3, 0.8f);
        }
    }

    @Override
    protected boolean art(Step step, LivingEntity enemy) {
        return switch (step) {
            case POUNCE -> pounce(enemy);
            case CLAWS -> claws(enemy);
            case BLADES -> blades(enemy);
            default -> age > TigerSettings.STUNNED;
        };
    }

    // ITS BLADES

    /** It roars, and swords fall from the sky. */
    private boolean blades(LivingEntity enemy) {
        tiger.act(Act.ROARS);
        tiger.roar(age < 40);
        tiger.glide(tiger.head(), 0.1, enemy.getEyePosition());
        if (age == 0) {
            tiger.playSound(tiger.cry(), 5, 0.75f);
        }
        int waves = TigerSettings.BLADES_WAVES + (isFurious() ? 1 : 0);
        if (age % TigerSettings.BLADES_EVERY == 0 && age / TigerSettings.BLADES_EVERY < waves) {
            for (ServerPlayer player : enemies()) {
                blade(footing(player.position()));
                for (int i = 0; i < TigerSettings.BLADES_AROUND; i++) {
                    float angle = random.nextFloat() * Mth.TWO_PI;
                    double far = 5 + random.nextDouble() * 5;
                    blade(footing(player.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far)));
                }
            }
        }
        return age > waves * TigerSettings.BLADES_EVERY + TigerSettings.BLADES_WARN;
    }

    private void blade(Vec3 at) {
        tiger.show(BeastArtPayload.Art.BLADE, at, at, TigerSettings.BLADES_WARN, 10);
        after(TigerSettings.BLADES_WARN, () -> {
            for (LivingEntity body : bodies(new AABB(at, at).inflate(TigerSettings.BLADE_RADIUS, 2.5, TigerSettings.BLADE_RADIUS))) {
                if (Math.hypot(body.getX() - at.x, body.getZ() - at.z) < TigerSettings.BLADE_RADIUS + body.getBbWidth() / 2) {
                    strike(body, TigerSettings.BLADE_DAMAGE);
                }
            }
            plant(at);
        });
    }

    /** Leaves a blade there. */
    public TigerBlade plant(Vec3 at) {
        TigerBlade blade = CTDDivineBeasts.TIGER_BLADE.get().create(level());
        blade.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
        level().addFreshEntity(blade);
        blades.add(blade);
        if (blades.size() > TigerSettings.MOST_BLADES) {
            blades.removeFirst().discard();
        }
        return blade;
    }

    // ITS POUNCE

    private boolean pounce(LivingEntity enemy) {
        if (age < TigerSettings.FOLLOWS) {
            tiger.act(Act.CROUCHES);
            tiger.glide(tiger.head(), 0.1, enemy.getEyePosition());
            return false;
        }
        if (aim == null) {
            from = tiger.position();
            Vec3 way = enemy.position().subtract(from).multiply(1, 0, 1);
            way = way.lengthSqr() < 1 ? tiger.getViewVector(1).multiply(1, 0, 1) : way;
            aim = footing(from.add(way.normalize().scale(Math.min(TigerSettings.LEAP_FAR, way.length()))).add(0, enemy.getY() - from.y, 0));
            tiger.show(BeastArtPayload.Art.POUNCE, from, aim, TigerSettings.POUNCE_WARNS, TigerSettings.LEAP_LASTS);
            tiger.playSound(SoundEvents.RAVAGER_AMBIENT, 4, 0.5f);
        }
        int since = age - TigerSettings.FOLLOWS - TigerSettings.POUNCE_WARNS;
        TigerBlade stops = inTheWay();
        if (since < 0) {
            blades.forEach(blade -> blade.light(blade == stops));
            tiger.glide(tiger.head(), 0.1, aim);
            return false;
        }
        if (since == 0) {
            tiger.act(Act.LEAPS);
            tiger.roar(true);
            tiger.playSound(tiger.cry(), 5, 1);
        }
        float part = (since + 1) / (float) TigerSettings.LEAP_LASTS;
        if (stops != null && part >= along(stops)) {
            breaksOn(stops, enemy);
            return false;
        }
        tiger.leap(from.lerp(aim, part).add(0, TigerSettings.LEAP_HEIGHT * 4 * part * (1 - part), 0));
        if (part < 1) {
            return false;
        }
        lands();
        return true;
    }

    /** How far along its leap this blade is, from 0 to 1. */
    private double along(TigerBlade blade) {
        Vec3 way = aim.subtract(from).multiply(1, 0, 1);
        return Mth.clamp(blade.position().subtract(from).multiply(1, 0, 1).dot(way) / Math.max(0.01, way.lengthSqr()), 0, 1);
    }

    /** The first blade it will meet. */
    @Nullable
    private TigerBlade inTheWay() {
        TigerBlade first = null;
        for (TigerBlade blade : blades) {
            Vec3 there = from.lerp(aim, along(blade));
            boolean isMet = Math.hypot(there.x - blade.getX(), there.z - blade.getZ()) < TigerSettings.BLADE_STOPS && along(blade) > 0.05;
            if (isMet && (first == null || along(blade) < along(first))) {
                first = blade;
            }
        }
        return first;
    }

    private void lands() {
        double wide = TigerSettings.POUNCE_RADIUS;
        for (LivingEntity body : bodies(new AABB(aim, aim).inflate(wide, 3, wide))) {
            Vec3 off = body.position().subtract(aim).multiply(1, 0, 1);
            if (off.length() < wide + body.getBbWidth() / 2 && strike(body, TigerSettings.POUNCE_DAMAGE)) {
                Vec3 way = off.lengthSqr() < 0.01 ? aim.subtract(from).multiply(1, 0, 1).normalize() : off.normalize();
                body.push(way.x, 0.45, way.z);
                body.hurtMarked = true;
            }
        }
    }

    /** The blade shatters, and its armour with it; it falls there. */
    private void breaksOn(TigerBlade blade, LivingEntity enemy) {
        Vec3 there = blade.position();
        blade.discard();
        blades.remove(blade);
        boolean wasArmoured = tiger.isArmoured();
        tiger.arm(false);
        bare = 0;
        tiger.leap(new Vec3(there.x, tiger.ground(there.x, there.z), there.z));
        tiger.show(BeastArtPayload.Art.BREAK, there, there, 0, TigerSettings.STUNNED);
        tiger.playSound(SoundEvents.RAVAGER_STUNNED, 5, 0.7f);
        if (wasArmoured) {
            tiger.playSound(SoundEvents.ANVIL_DESTROY, 4, 0.6f);
        }
        begin(Step.STUNNED, enemy);
    }

    // ITS CLAWS

    /** Three gashes run over the ground away from its paw. */
    private boolean claws(LivingEntity enemy) {
        boolean isSet = aim != null;
        if (!faces(enemy, TigerSettings.CLAWS_FROM, tiger.getBbHeight() / 2)) {
            return false;
        }
        if (!isSet) {
            Vec3 paw = new Vec3(beyond.x, tiger.ground(beyond.x, beyond.z), beyond.z);
            Vec3 way = aim.subtract(paw).multiply(1, 0, 1).normalize();
            gashes(paw, way, TigerSettings.CLAWS_WARN);
            if (isFurious()) {
                gashes(paw, way.yRot(TigerSettings.CLAWS_APART / 2), TigerSettings.CLAWS_WARN + TigerSettings.AGAIN);
            }
        }
        if (age == TigerSettings.CLAWS_WARN - 8) {
            tiger.act(Act.STRIKES);
            tiger.roar(true);
        }
        return age > TigerSettings.CLAWS_WARN + 12 + (isFurious() ? TigerSettings.AGAIN : 0);
    }

    private void gashes(Vec3 paw, Vec3 way, int warns) {
        int runs = Mth.ceil(TigerSettings.CLAWS_REACH / TigerSettings.CLAWS_SPEED);
        tiger.show(BeastArtPayload.Art.CLAWS, paw, paw.add(way), warns, runs);
        for (int side = -1; side <= 1; side++) {
            Vec3 line = way.yRot(side * TigerSettings.CLAWS_APART);
            Set<LivingEntity> met = new HashSet<>();
            for (int t = 1; t <= runs; t++) {
                Vec3 there = paw.add(line.scale(t * TigerSettings.CLAWS_SPEED));
                after(warns + t, () -> {
                    for (LivingEntity body : bodies(new AABB(there, there).inflate(2, 4, 2))) {
                        Vec3 off = body.position().subtract(there).multiply(1, 0, 1);
                        boolean isOnIt = Math.abs(off.dot(line)) < TigerSettings.CLAWS_SPEED && off.subtract(line.scale(off.dot(line))).length() < TigerSettings.CLAWS_WIDTH;
                        if (isOnIt && met.add(body)) {
                            strike(body, TigerSettings.CLAWS_DAMAGE);
                        }
                    }
                });
            }
        }
    }

    @Override
    protected void end() {
        super.end();
        blades.forEach(Entity::discard);
        blades.clear();
        tiger.arm(true);
        tiger.act(Act.NONE);
    }
}
