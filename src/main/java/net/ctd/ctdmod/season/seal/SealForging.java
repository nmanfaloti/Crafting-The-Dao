package net.ctd.ctdmod.season.seal;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.season.beast.DivineKind;
import net.ctd.ctdmod.season.seal.SealPayload.Act;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** The four essences, left together under the sky, rise, turn around each other and become the seal. The azure one leads the others. */
public final class SealForging {
    /** On the azure one: how far they are. On all: until when they float. */
    private static final String TAG = "ctdmod_seal";
    private static final String HELD = "ctdmod_seal_held";
    private static final int LETS_GO = 5;
    private static final double SEEN_FROM = 64;

    private SealForging() {
    }

    /** At each tick of an essence that lies in the world. */
    public static void tick(ItemEntity essence, DivineKind kind) {
        if (!(essence.level() instanceof ServerLevel level)) {
            return;
        }
        CompoundTag data = essence.getPersistentData();
        if (data.contains(HELD) && level.getGameTime() > data.getLong(HELD)) {
            data.remove(HELD);
            essence.setNoGravity(false);
        }
        if (kind != DivineKind.AZURE_DRAGON) {
            return;
        }
        Map<DivineKind, ItemEntity> all = gathered(level, essence);
        int age = data.getInt(TAG);
        if (all.size() < DivineKind.values().length || age == 0 && !essence.onGround() || !level.canSeeSky(essence.blockPosition().above())) {
            data.remove(TAG);
            return;
        }
        Vec3 heart = age == 0 ? essence.position() : new Vec3(data.getDouble(TAG + "X"), data.getDouble(TAG + "Y"), data.getDouble(TAG + "Z"));
        if (age == 0) {
            data.putDouble(TAG + "X", heart.x);
            data.putDouble(TAG + "Y", heart.y);
            data.putDouble(TAG + "Z", heart.z);
        }
        if (age % 40 == 0) {                                                // again now and then, for those who come
            CTDNetworking.sendNear(level, heart, SEEN_FROM, new SealPayload(Act.GATHERS, kind, essence.getId(), heart, SealSettings.FORGES - age));
        }
        int next = age + 1;
        data.putInt(TAG, next);
        if (next >= SealSettings.FORGES) {
            finish(level, all, heart);
            return;
        }
        all.forEach((which, item) -> lift(level, item, place(heart, which, next)));
    }

    private static Map<DivineKind, ItemEntity> gathered(ServerLevel level, ItemEntity azure) {
        Map<DivineKind, ItemEntity> all = new EnumMap<>(DivineKind.class);
        List<ItemEntity> near = level.getEntitiesOfClass(ItemEntity.class, azure.getBoundingBox().inflate(SealSettings.GATHERS), ItemEntity::isAlive);
        for (DivineKind kind : DivineKind.values()) {
            near.stream().filter(item -> item.getItem().is(CTDDivineBeasts.essence(kind).get())).findFirst().ifPresent(item -> all.put(kind, item));
        }
        if (all.get(DivineKind.AZURE_DRAGON) != azure) {                    // another azure one leads
            all.clear();
        }
        return all;
    }

    /** They climb in a ring that closes as it turns faster. */
    private static Vec3 place(Vec3 heart, DivineKind which, int age) {
        float part = age / (float) SealSettings.FORGES;
        float angle = Mth.HALF_PI * which.ordinal() + Mth.TWO_PI * 5 * part * part;
        double far = 1.4 * (1 - part * part);
        return heart.add(Mth.cos(angle) * far, SealSettings.FLOATS * Math.min(1, 2.5 * part), Mth.sin(angle) * far);
    }

    private static void lift(ServerLevel level, ItemEntity item, Vec3 to) {
        item.getPersistentData().putLong(HELD, level.getGameTime() + LETS_GO);
        item.setNoGravity(true);
        item.setPickUpDelay(LETS_GO);
        item.setDeltaMovement(to.subtract(item.position()).scale(0.3));
        item.hasImpulse = true;
    }

    private static void finish(ServerLevel level, Map<DivineKind, ItemEntity> all, Vec3 heart) {
        for (ItemEntity item : all.values()) {
            item.getPersistentData().remove(TAG);
            item.setItem(item.getItem().copyWithCount(item.getItem().getCount() - 1));
            if (item.getItem().isEmpty()) {
                item.discard();
            }
        }
        Vec3 at = heart.add(0, SealSettings.FLOATS, 0);
        ItemEntity seal = new ItemEntity(level, at.x, at.y, at.z, CTDDivineBeasts.SEASONS_SEAL.stack(1), 0, 0.05, 0);
        seal.setPickUpDelay(20);
        seal.setGlowingTag(true);
        seal.setUnlimitedLifetime();
        level.addFreshEntity(seal);
        level.playSound(null, seal.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1, 0.8f);
        CTDNetworking.sendNear(level, at, SEEN_FROM, new SealPayload(Act.BORN, DivineKind.AZURE_DRAGON, seal.getId(), at, 0));
    }
}
