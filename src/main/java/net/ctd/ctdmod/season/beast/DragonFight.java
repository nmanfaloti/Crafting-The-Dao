package net.ctd.ctdmod.season.beast;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.ctd.ctdmod.alchemy.flame.Stuns;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The arts of the Azure Dragon. Twice, it plants lotuses that give it its life back until they are cut. */
public final class DragonFight extends BeastFight {
    private static final List<Step> ARTS = List.of(Step.DIVE, Step.ROOTS, Step.BREATH);

    private final AzureDragon dragon;
    private final List<SpringBud> buds = new ArrayList<>();
    private int planted;

    DragonFight(AzureDragon dragon) {
        super(dragon, BossEvent.BossBarColor.BLUE);
        this.dragon = dragon;
    }

    /** How many times it planted its lotuses. */
    public int planted() {
        return planted;
    }

    @Override
    protected List<Step> arts() {
        return ARTS;
    }

    @Override
    protected int wanders() {
        return planted > 0 ? BeastSettings.WANDERS * 3 / 5 : BeastSettings.WANDERS;
    }

    @Override
    protected int rests() {
        return planted > 1 ? BeastSettings.RESTS * 3 / 4 : BeastSettings.RESTS;
    }

    @Override
    protected void tickAlways(@Nullable LivingEntity enemy) {
        buds.removeIf(bud -> !bud.isAlive());
        if (time % 20 == 0 && !buds.isEmpty()) {
            dragon.heal(dragon.getMaxHealth() * DragonSettings.BUD_HEALS * buds.size());
        }
        if (enemy != null && planted < DragonSettings.LOTUSES_AT.length && share() <= DragonSettings.LOTUSES_AT[planted]) {
            planted++;
            plant(enemy);
            begin(Step.ROOTS, enemy);
        }
    }

    @Override
    protected boolean art(Step step, LivingEntity enemy) {
        return step == Step.ROOTS ? roots(enemy) : breath(enemy);
    }

    private boolean roots(LivingEntity enemy) {
        dragon.circle(over(enemy, 11), 12, 0.45);
        int waves = DragonSettings.ROOTS_WAVES + (planted > 0 ? 2 : 0);
        if (age % DragonSettings.ROOTS_EVERY == 0 && age / DragonSettings.ROOTS_EVERY < waves) {
            for (ServerPlayer player : enemies()) {
                raise(footing(player.position()));
                for (int i = 0; i < 2 * planted; i++) {
                    float angle = random.nextFloat() * Mth.TWO_PI;
                    double far = 4 + random.nextDouble() * 5;
                    raise(footing(player.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far)));
                }
            }
            dragon.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 3, 0.6f);
        }
        return age > waves * DragonSettings.ROOTS_EVERY + DragonSettings.ROOTS_WARN;
    }

    private void raise(Vec3 at) {
        dragon.show(BeastArtPayload.Art.ROOTS, at, at, DragonSettings.ROOTS_WARN, 16);
        after(DragonSettings.ROOTS_WARN, () -> {
            double wide = DragonSettings.ROOTS_RADIUS;
            for (LivingEntity body : bodies(new AABB(at, at).inflate(wide, DragonSettings.ROOTS_HEIGHT, wide))) {
                if (Math.hypot(body.getX() - at.x, body.getZ() - at.z) < wide + body.getBbWidth() / 2 && strike(body, DragonSettings.ROOTS_DAMAGE)) {
                    Stuns.stun(body, DragonSettings.ROOTS_STUN);
                }
            }
        });
    }

    /** It comes to face them, then breathes where they were. */
    private boolean breath(LivingEntity enemy) {
        boolean isSet = aim != null;
        if (!faces(enemy, DragonSettings.BREATH_FROM, 3)) {
            return false;
        }
        if (!isSet) {
            dragon.show(BeastArtPayload.Art.BREATH, new Vec3(beyond.x, aim.y, beyond.z), aim, DragonSettings.BREATH_WARNS, DragonSettings.BREATH_LASTS);
            dragon.playSound(SoundEvents.ENDER_DRAGON_AMBIENT, 4, 1.2f);
        }
        if (age < DragonSettings.BREATH_WARNS) {
            return false;
        }
        dragon.roar(true);
        int since = age - DragonSettings.BREATH_WARNS;
        Vec3 way = aim.subtract(beyond).multiply(1, 0, 1).normalize();
        for (LivingEntity body : bodies(new AABB(beyond, beyond).inflate(DragonSettings.BREATH_REACH))) {
            Vec3 to = body.position().subtract(beyond).multiply(1, 0, 1);
            double far = to.length();
            if (Math.abs(body.getY() - aim.y) < 5 && far < DragonSettings.BREATH_REACH && to.dot(way) > far * Math.cos(DragonSettings.BREATH_WIDE)) {
                body.push(way.x * 0.08, 0, way.z * 0.08);
                body.hurtMarked = true;
                if (since % DragonSettings.BREATH_EVERY == 0) {
                    strike(body, DragonSettings.BREATH_DAMAGE);
                }
            }
        }
        return since >= DragonSettings.BREATH_LASTS;
    }

    private void plant(LivingEntity enemy) {
        float turn = random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < DragonSettings.BUDS; i++) {
            float angle = turn + Mth.TWO_PI * i / DragonSettings.BUDS;
            SpringBud bud = CTDDivineBeasts.SPRING_BUD.get().create(level());
            Vec3 at = footing(enemy.position().add(Math.cos(angle) * DragonSettings.BUDS_AWAY, 2, Math.sin(angle) * DragonSettings.BUDS_AWAY));
            bud.moveTo(at.x, at.y, at.z, angle * Mth.RAD_TO_DEG, 0);
            bud.feed(dragon);
            level().addFreshEntity(bud);
            buds.add(bud);
        }
        dragon.playSound(SoundEvents.ENDER_DRAGON_GROWL, 5, 0.6f);
    }

    @Override
    protected void end() {
        super.end();
        buds.forEach(SpringBud::discard);
        buds.clear();
    }
}
