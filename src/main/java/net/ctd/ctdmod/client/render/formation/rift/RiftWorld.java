package net.ctd.ctdmod.client.render.formation.rift;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * The small world on the other side of a rift: the blocks of its {@link RiftView}, and copies of who is there. The
 * copies live only here: nothing they do is heard, seen or felt in the world of the player.
 */
final class RiftWorld extends ClientLevel {
    private static final int CHUNKS = 2;

    private final Int2ObjectMap<Entity> actors = new Int2ObjectLinkedOpenHashMap<>();
    private final Map<BlockPos, BlockEntity> blockEntities = new HashMap<>();
    /** Null while the constructor of Minecraft runs, as other mods may already look at this world. */
    @Nullable
    private volatile RiftView view;

    RiftWorld(RiftView view, ClientLevel real) {
        super(Minecraft.getInstance().getConnection(),
                new ClientLevelData(real.getDifficulty(), real.getLevelData().isHardcore(), false),
                view.level(), view.dimension(), CHUNKS, CHUNKS, real::getProfiler,
                Minecraft.getInstance().levelRenderer, false, 0);
        setView(view);
        followTime(real);
    }

    // BLOCKS

    RiftView view() {
        return view;
    }

    /** Replaces the blocks, and keeps who is there. */
    void setView(RiftView latest) {
        view = latest;
        blockEntities.values().removeIf(entity -> {
            boolean gone = !entity.getType().isValid(getBlockState(entity.getBlockPos()));
            if (gone) {
                entity.setRemoved();
            }
            return gone;
        });
        for (int place = 0; place < RiftView.SIZE; place++) {
            if (latest.blocks()[place].hasBlockEntity()) {
                updateBlockEntity(latest.positionOf(place), latest.blockData().get(place));
            }
        }
    }

    /** Shows a view where only one place changed. */
    void setBlock(RiftView latest, BlockPos pos) {
        view = latest;
        BlockEntity old = blockEntities.get(pos);
        if (old != null && !old.getType().isValid(getBlockState(pos))) {
            blockEntities.remove(pos).setRemoved();
        }
        if (getBlockState(pos).hasBlockEntity()) {
            updateBlockEntity(pos, latest.blockData().get(latest.indexOf(pos)));
        }
    }

    void setLight(RiftView latest) {
        view = latest;
    }

    private void updateBlockEntity(BlockPos pos, @Nullable CompoundTag data) {
        attempt(() -> readBlockEntity(pos, data), () -> blockEntities.remove(pos), getBlockState(pos));
    }

    @SuppressWarnings("deprecation")
    private void readBlockEntity(BlockPos pos, @Nullable CompoundTag data) {
        BlockState state = getBlockState(pos);
        BlockEntity entity = blockEntities.get(pos);
        if (entity == null) {
            entity = ((EntityBlock) state.getBlock()).newBlockEntity(pos, state);
            if (entity == null || Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(entity) == null) {
                return;
            }
            entity.setLevel(this);
            blockEntities.put(pos, entity);
        }
        entity.setBlockState(state);
        if (data != null) {
            entity.loadWithComponents(data, registryAccess());
        }
    }

    Collection<BlockEntity> blockEntities() {
        return blockEntities.values();
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return view == null ? super.getBlockState(pos) : view.blockAt(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return blockEntities == null ? null : blockEntities.get(pos);
    }

    @Override
    public BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
        return this;
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState state, int flags, int depth) {
        return false; // Only the server changes it
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return view == null ? 0 : view.brightness(layer, pos);
    }

    @Override
    public int getRawBrightness(BlockPos pos, int skyDarkening) {
        return Math.max(getBrightness(LightLayer.BLOCK, pos), getBrightness(LightLayer.SKY, pos) - skyDarkening);
    }

    @Override
    public Holder<Biome> getBiome(BlockPos pos) {
        return view == null ? super.getBiome(pos) : view.biomeAt(pos);
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver color) {
        return color.getColor(getBiome(pos).value(), pos.getX(), pos.getZ());
    }

    // WHO IS THERE

    Collection<Entity> actors() {
        return actors.values();
    }

    @Override
    public void addEntity(Entity entity) {
        removeEntity(entity.getId(), Entity.RemovalReason.DISCARDED);
        actors.put(entity.getId(), entity);
        entity.setOldPosAndRot();
    }

    @Override
    public void removeEntity(int id, Entity.RemovalReason reason) {
        Entity entity = actors.remove(id);
        if (entity != null) {
            entity.ejectPassengers();
            entity.stopRiding();
            entity.setRemoved(reason);
        }
    }

    @Nullable
    @Override
    public Entity getEntity(int id) {
        return actors == null ? null : actors.get(id);
    }

    // TIME

    /** Moves the copies one tick further. */
    void tick(ClientLevel real) {
        followTime(real);
        for (Entity actor : actors.values().toArray(Entity[]::new)) {
            if (!actor.isPassenger()) {
                attempt(() -> tickActor(actor), () -> actors.remove(actor.getId()), actor);
            }
        }
        for (BlockEntity entity : blockEntities.values().toArray(BlockEntity[]::new)) {
            attempt(() -> tickBlockEntity(entity), () -> blockEntities.remove(entity.getBlockPos()), entity);
        }
    }

    private void followTime(ClientLevel real) {
        getLevelData().setGameTime(real.getGameTime());
        getLevelData().setDayTime(real.getDayTime());
    }

    private static void tickActor(Entity actor) {
        actor.setOldPosAndRot();
        actor.tickCount++;
        if (actor.isPassenger()) {
            actor.rideTick();
        } else {
            actor.tick();
        }
        actor.getPassengers().forEach(RiftWorld::tickActor);
    }

    @SuppressWarnings("unchecked")
    private <E extends BlockEntity> void tickBlockEntity(E entity) {
        BlockState state = entity.getBlockState();
        BlockEntityTicker<E> ticker = state.getTicker(this, (BlockEntityType<E>) entity.getType());
        if (ticker != null) {
            ticker.tick(this, entity.getBlockPos(), state, entity);
        }
    }

    /** Runs the code of a copy, which other mods may not expect to be in such a world. */
    static void attempt(Runnable action, Runnable giveUp, Object about) {
        try {
            action.run();
        } catch (RuntimeException | LinkageError error) {
            CTDMod.LOGGER.warn("Not shown through a rift: {}", about, error);
            giveUp.run();
        }
    }

    @Override
    public void close() {
        actors.values().forEach(actor -> actor.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK));
        actors.clear();
        blockEntities.values().forEach(BlockEntity::setRemoved);
        blockEntities.clear();
        NeoForge.EVENT_BUS.post(new LevelEvent.Unload(this));
    }

    // NOTHING GOES OUT

    @Override
    public void playSeededSound(@Nullable Player player, double x, double y, double z, Holder<SoundEvent> sound,
            SoundSource source, float volume, float pitch, long seed) {
    }

    @Override
    public void playSeededSound(@Nullable Player player, Entity entity, Holder<SoundEvent> sound, SoundSource source,
            float volume, float pitch, long seed) {
    }

    @Override
    public void playLocalSound(Entity entity, SoundEvent sound, SoundSource source, float volume, float pitch) {
    }

    @Override
    public void playLocalSound(double x, double y, double z, SoundEvent sound, SoundSource source, float volume,
            float pitch, boolean delayed) {
    }

    @Override
    public void addParticle(ParticleOptions particle, double x, double y, double z, double speedX, double speedY,
            double speedZ) {
    }

    @Override
    public void addParticle(ParticleOptions particle, boolean force, double x, double y, double z, double speedX,
            double speedY, double speedZ) {
    }

    @Override
    public void addAlwaysVisibleParticle(ParticleOptions particle, double x, double y, double z, double speedX,
            double speedY, double speedZ) {
    }

    @Override
    public void addAlwaysVisibleParticle(ParticleOptions particle, boolean ignoreRange, double x, double y, double z,
            double speedX, double speedY, double speedZ) {
    }

    @Override
    public void addDestroyBlockEffect(BlockPos pos, BlockState state) {
    }

    @Override
    public void createFireworks(double x, double y, double z, double speedX, double speedY, double speedZ,
            List<FireworkExplosion> explosions) {
    }

    @Override
    public void levelEvent(@Nullable Player player, int type, BlockPos pos, int data) {
    }

    @Override
    public void globalLevelEvent(int type, BlockPos pos, int data) {
    }

    @Override
    public void gameEvent(Holder<GameEvent> event, Vec3 pos, GameEvent.Context context) {
    }

    @Override
    public void destroyBlockProgress(int breaker, BlockPos pos, int progress) {
    }

    @Override
    public void sendBlockUpdated(BlockPos pos, BlockState old, BlockState latest, int flags) {
    }

    @Override
    public void setBlocksDirty(BlockPos pos, BlockState old, BlockState latest) {
    }

    @Override
    public void setSectionDirtyWithNeighbors(int x, int y, int z) {
    }

    @Override
    public void sendPacketToServer(Packet<?> packet) {
    }

    @Override
    public void disconnect() {
    }
}
