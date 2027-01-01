package net.ctd.ctdmod.block.living;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.joml.Vector3f;

import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The moving parts of a build, drawn over the world by {@code LivingBuildRenderer}: their places hold no block, so nothing collides with them. */
public class LivingBuildEntity extends BlockEntity {
    /** Ticks from one heartbeat to the next. */
    public static final int BEAT = 36;
    private static final int SWING = 120;
    /** Ticks from one slam to the next. */
    private static final int SNAP_EVERY = 200;
    private static final int SLAM = 5;
    private static final double HEARD_FROM = 96;
    private static final double DRIPS_SEEN_FROM = 80;

    /** How a part moves. */
    public enum Motion {
        /** Swells around its pivot at each beat. */
        BEAT,
        /** Swells around an axis when the blood passes. */
        WAVE,
        /** Swings around an axis. */
        SWAY,
        /** Waits drawn back along an axis, then slams shut. */
        SNAP;

        static Motion byName(String name) {
            for (Motion motion : values()) {
                if (motion.name().toLowerCase(Locale.ROOT).equals(name)) {
                    return motion;
                }
            }
            return BEAT;
        }
    }

    /**
     * @param pivot    from the corner of the block of this entity
     * @param axis     of length 1
     * @param delay    in ticks
     * @param strength how much larger it gets, or the angle of its swing in radians, or how far it draws back in blocks
     */
    public record Part(Motion motion, Vector3f pivot, Vector3f axis, float delay, float strength, BlockPos[] places, BlockState[] states) {
        /** From about 0 to 1 for a beat: two knocks, then rest. From -1 to 1 for a swing. From 1, drawn back, to 0, shut, for a slam. */
        public float phase(long time, float partialTick) {
            if (motion == Motion.SWAY) {
                return Mth.sin((Math.floorMod(time + (long) delay, SWING) + partialTick) / SWING * Mth.TWO_PI);
            }
            if (motion == Motion.SNAP) {
                float since = Math.floorMod(time + (long) delay, SNAP_EVERY) + partialTick;
                return since < SLAM ? 1 - since * since / (SLAM * SLAM) : Mth.clamp((since - 45) / 30, 0, 1);
            }
            float tick = Mth.positiveModulo(time % BEAT + partialTick - delay, BEAT);
            return knock(tick, 5, 3) + 0.55f * knock(tick, 14, 3.4f);
        }

        private static float knock(float tick, float centre, float width) {
            float x = (tick - centre) / width;
            return (float) Math.exp(-x * x);
        }
    }

    /** Those that the client has loaded; only its render thread touches it. */
    private static final Set<LivingBuildEntity> SHOWN = new LinkedHashSet<>();

    private CompoundTag saved = new CompoundTag();
    private List<Part> parts = List.of();
    private int[] drips = {};
    private boolean heard;
    private AABB bounds;
    /** What the renderer made of the parts. */
    private AutoCloseable drawing;

    public LivingBuildEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.LIVING_BUILD.get(), pos, state);
        bounds = new AABB(pos);
    }

    public List<Part> parts() {
        return parts;
    }

    public AABB bounds() {
        return bounds;
    }

    public AutoCloseable drawing() {
        return drawing;
    }

    public void setDrawing(AutoCloseable made) {
        clearDrawing();
        drawing = made;
    }

    private void clearDrawing() {
        if (drawing != null) {
            try {
                drawing.close();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            drawing = null;
        }
    }

    public static Set<LivingBuildEntity> shown() {
        return SHOWN;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level.isClientSide) {
            SHOWN.add(this);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        forget();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        forget();
    }

    private void forget() {
        if (level != null && level.isClientSide) {
            SHOWN.remove(this);
            clearDrawing();
        }
    }

    // CLIENT

    void clientTick() {
        long time = level.getGameTime();
        boolean knock = time % BEAT == 5 || time % BEAT == 14;
        var camera = level.getNearestPlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), HEARD_FROM, false);
        if (camera == null) {
            return;
        }
        Motion motion = parts.isEmpty() ? Motion.BEAT : parts.getFirst().motion();
        long late = parts.isEmpty() ? 0 : (long) parts.getFirst().delay();
        if (heard && motion == Motion.SNAP && Math.floorMod(time + late, SNAP_EVERY) == SLAM) {
            level.playLocalSound(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    SoundEvents.IRON_DOOR_CLOSE, SoundSource.AMBIENT, 5, 0.5f, false);
        } else if (heard && motion == Motion.SWAY && Math.floorMod(time + late, SWING) == SWING / 4) {
            level.playLocalSound(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 5, 0.5f, false);
        } else if (heard && motion == Motion.BEAT && knock) {
            level.playLocalSound(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 6, time % BEAT == 5 ? 0.55f : 0.7f, false);
        }
        var blood = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.RED_CONCRETE.defaultBlockState());
        for (int i = 0; i < Math.min(drips.length, knock ? 24 : 4); i++) {
            BlockPos place = unpack(drips[level.random.nextInt(drips.length)]).offset(worldPosition);
            if (camera.distanceToSqr(place.getCenter()) < DRIPS_SEEN_FROM * DRIPS_SEEN_FROM) {
                level.addAlwaysVisibleParticle(blood, true, place.getX() + level.random.nextDouble(), place.getY() - 0.05,
                        place.getZ() + level.random.nextDouble(), 0, 0, 0);
            }
        }
    }

    // DATA

    /** Places are saved in 10 bits each, from -512 to 511. */
    private static BlockPos unpack(int place) {
        return new BlockPos((place >> 20 & 1023) - 512, (place >> 10 & 1023) - 512, (place & 1023) - 512);
    }

    private static Vector3f vector(CompoundTag tag, String name) {
        ListTag list = tag.getList(name, Tag.TAG_FLOAT);
        return new Vector3f(list.getFloat(0), list.getFloat(1), list.getFloat(2));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        saved = new CompoundTag();
        for (String key : List.of("Palette", "Parts", "Drips", "Heard")) {
            if (tag.contains(key)) {
                saved.put(key, tag.get(key).copy());
            }
        }
        var blocks = registries.lookupOrThrow(Registries.BLOCK);
        ListTag palette = tag.getList("Palette", Tag.TAG_COMPOUND);
        BlockState[] known = new BlockState[palette.size()];
        for (int i = 0; i < known.length; i++) {
            known[i] = NbtUtils.readBlockState(blocks, palette.getCompound(i));
        }
        List<Part> read = new ArrayList<>();
        AABB box = new AABB(worldPosition);
        for (Tag element : tag.getList("Parts", Tag.TAG_COMPOUND)) {
            CompoundTag part = (CompoundTag) element;
            int[] packed = part.getIntArray("Places");
            int[] indices = part.getIntArray("States");
            BlockPos[] places = new BlockPos[Math.min(packed.length, indices.length)];
            BlockState[] states = new BlockState[places.length];
            for (int i = 0; i < places.length; i++) {
                places[i] = unpack(packed[i]);
                states[i] = indices[i] >= 0 && indices[i] < known.length ? known[indices[i]] : Blocks.AIR.defaultBlockState();
                box = box.minmax(new AABB(places[i].offset(worldPosition)));
            }
            read.add(new Part(Motion.byName(part.getString("Motion")), vector(part, "Pivot"), vector(part, "Axis"),
                    part.getFloat("Delay"), part.getFloat("Strength"), places, states));
        }
        parts = read;
        bounds = box.inflate(12);
        drips = tag.getIntArray("Drips");
        heard = tag.getBoolean("Heard");
        clearDrawing();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(saved);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saved.copy();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
