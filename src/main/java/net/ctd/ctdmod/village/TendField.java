package net.ctd.ctdmod.village;

import com.google.common.collect.ImmutableMap;
import java.util.List;
import java.util.Optional;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.core.definition.CTDHerbs.Herb;
import net.ctd.ctdmod.herb.HerbBlock;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.ctd.ctdmod.village.HerbStallEntity.Chore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** The herbalist cuts what is ripe, sows what is bare with the herbs of the season, and waters the rest, tool in hand. */
public class TendField extends Behavior<Villager> {
    private static final float PACE = 0.5f;
    private static final double AT_HAND = 1.8;

    private Chore chore;
    private ItemStack tool = ItemStack.EMPTY;
    private Herb seed;
    private int worked;
    private long next;

    public TendField() {
        super(ImmutableMap.of(MemoryModuleType.JOB_SITE, MemoryStatus.VALUE_PRESENT), StallSettings.GIVE_UP);
    }

    private static Optional<HerbStallEntity> stall(ServerLevel level, Villager villager) {
        return villager.getBrain().getMemory(MemoryModuleType.JOB_SITE)
                .filter(site -> site.dimension() == level.dimension() && level.isLoaded(site.pos()))
                .map(site -> level.getBlockEntity(site.pos()) instanceof HerbStallEntity stall ? stall : null);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, Villager villager) {
        if (level.getGameTime() < next || villager.isTrading() || !EventHooks.canEntityGrief(level, villager)) {
            return false;
        }
        next = level.getGameTime() + StallSettings.REST;
        chore = stall(level, villager).flatMap(HerbStallEntity::chore).orElse(null);
        return chore != null;
    }

    @Override
    protected void start(ServerLevel level, Villager villager, long time) {
        worked = 0;
        seed = seed(level, chore.pos());
        tool = switch (chore.kind()) {
            case CUT -> CTDHerbs.JADE_SHEARS.stack(1);
            case SOW -> seed.seeds().stack(1);
            case WATER -> PotionContents.createItemStack(Items.POTION, Potions.WATER);
        };
        villager.setItemSlot(EquipmentSlot.MAINHAND, tool);
        villager.setDropChance(EquipmentSlot.MAINHAND, 0);
        goThere(villager);
    }

    /** One that lives on this ground. */
    private static Herb seed(ServerLevel level, BlockPos plot) {
        RandomSource random = level.getRandom();
        List<Herb> crops = StallSettings.crops(HerbStallBlock.season(level));
        Herb crop = random.nextFloat() < StallSettings.FIRST_CROP ? crops.getFirst() : crops.get(1 + random.nextInt(crops.size() - 1));
        return crop.plant().get().defaultBlockState().canSurvive(level, plot) ? crop : CTDHerbs.GINSENG;
    }

    /** Told again and again: the other things a villager does at work would lead astray. */
    private void goThere(Villager villager) {
        BlockPosTracker there = new BlockPosTracker(chore.pos());
        villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, there);
        villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(there, PACE, 1));
    }

    @Override
    protected boolean canStillUse(ServerLevel level, Villager villager, long time) {
        return worked < StallSettings.CHORE && !villager.isTrading() && stall(level, villager).filter(stall -> isStillToDo(level, stall)).isPresent();
    }

    private boolean isStillToDo(ServerLevel level, HerbStallEntity stall) {
        BlockState state = level.getBlockState(chore.pos());
        return level.getBlockState(chore.pos().below()).getBlock() instanceof FarmBlock && switch (chore.kind()) {
            case SOW -> state.isAir();
            case CUT -> stall.isSown(chore.pos()) && HerbStallEntity.isRipe(state);
            case WATER -> stall.isSown(chore.pos()) && state.getBlock() instanceof HerbBlock;
        };
    }

    @Override
    protected void tick(ServerLevel level, Villager villager, long time) {
        if (!chore.pos().closerToCenterThan(villager.position(), AT_HAND)) {
            goThere(villager);
            return;
        }
        villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(chore.pos()));
        worked++;
        if (chore.kind() == Chore.Kind.WATER) {
            pour(level, villager);
        }
        if (worked == StallSettings.CHORE) {
            stall(level, villager).ifPresent(stall -> finish(level, villager, stall));
        }
    }

    /** Drops from the hands to the plant. */
    private void pour(ServerLevel level, Villager villager) {
        Vec3 plant = chore.pos().getBottomCenter();
        Vec3 from = plant.lerp(villager.position(), 0.35).add(0, 1, 0);
        level.sendParticles(ParticleTypes.FALLING_WATER, from.x, from.y, from.z, 2, 0.12, 0.04, 0.12, 0);
        level.sendParticles(ParticleTypes.SPLASH, plant.x, plant.y + 0.1, plant.z, 2, 0.25, 0, 0.25, 0);
    }

    private void finish(ServerLevel level, Villager villager, HerbStallEntity stall) {
        BlockPos pos = chore.pos();
        BlockState state = level.getBlockState(pos);
        switch (chore.kind()) {
            case CUT -> {
                HerbBlock plant = (HerbBlock) state.getBlock();
                HerbEffects.show(level, Kind.CUT, pos, villager.position(), plant.element().color());
                level.playSound(null, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.NEUTRAL, 0.7f, 1.2f);
                level.destroyBlock(pos, false, villager);
                stall.cut(pos);
                CTDHerbs.all().stream().filter(herb -> herb.plant().get() == plant).forEach(herb -> HerbalistTrades.restock(villager, herb));
            }
            case SOW -> {
                BlockState sprout = seed.plant().get().defaultBlockState();
                level.setBlockAndUpdate(pos, sprout);
                level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(villager, sprout));
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.NEUTRAL, 1, 1);
                stall.sown(pos);
            }
            case WATER -> {
                BlockPos ground = pos.below();
                level.setBlock(ground, level.getBlockState(ground).setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.NEUTRAL, 0.6f, 1.1f);
                // Water gives it one more chance to grow
                state.randomTick(level, pos, level.getRandom());
            }
        }
    }

    @Override
    protected void stop(ServerLevel level, Villager villager, long time) {
        if (ItemStack.matches(villager.getMainHandItem(), tool)) {
            villager.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        next = time + StallSettings.REST;
    }
}
