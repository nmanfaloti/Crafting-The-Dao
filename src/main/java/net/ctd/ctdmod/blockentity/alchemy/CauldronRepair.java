package net.ctd.ctdmod.blockentity.alchemy;

import java.util.List;

import javax.annotation.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.RefiningGame;
import net.ctd.ctdmod.alchemy.alchemist.Alchemists;
import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.alchemy.repair.RepairGame;
import net.ctd.ctdmod.alchemy.repair.RepairProfile;
import net.ctd.ctdmod.alchemy.repair.RepairSetup;
import net.ctd.ctdmod.minigame.MiniGameEndReason;
import net.ctd.ctdmod.minigame.MiniGameHost;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.minigame.MiniGameSession;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.RefiningPulsePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hosts the repair of a cauldron ({@link RepairGame}): checks what it needs, takes the material and gives the durability
 * back as the cracks are sealed. It needs a flame sent into a brazier, which burns the Qi of its owner.
 */
public final class CauldronRepair implements MiniGameHost {
    private static final String KEY = "alchemy.ctdmod.repair.";

    private final AlchemyCauldronEntity cauldron;
    @Nullable
    private MiniGameSession session;

    CauldronRepair(AlchemyCauldronEntity cauldron) {
        this.cauldron = cauldron;
    }

    public boolean isRunning() {
        return session != null;
    }

    /** Whether the pot holds what repairs it and nothing else, and needs it. On both sides. */
    public boolean isReady() {
        return cauldron.isWorn() && cauldron.isAssembled() && cauldron.getCurrentRecipe() == null && !material().isEmpty();
    }

    /** Whether the flame under the cauldron can melt metal: one fed by the Qi of a player. */
    public static boolean hasFlame(Level level, BlockPos cauldronPos) {
        return level.getBlockEntity(cauldronPos.below()) instanceof FlameHearthEntity hearth && hearth.isAwake();
    }

    /** What the pot holds, all together, or nothing if something else is in it. */
    private ItemStack material() {
        RepairProfile profile = cauldron.tier().repair().orElse(null);
        List<ItemStack> held = cauldron.getInventory().inputList().stream().filter(stack -> !stack.isEmpty()).toList();
        if (profile == null || held.isEmpty() || !held.stream().allMatch(profile.material())) {
            return ItemStack.EMPTY;
        }
        return held.get(0).copyWithCount(held.stream().mapToInt(ItemStack::getCount).sum());
    }

    /**
     * Starts the repair for the player, or makes them join it.
     *
     * @return whether they are now repairing
     */
    public boolean tryStart(ServerPlayer player) {
        if (session != null) {
            if (MiniGameManager.join(player, session)) {
                return true;
            }
            player.displayClientMessage(Component.translatable("alchemy.ctdmod.busy"), true);
            return false;
        }
        if (!isReady()) {
            return false;
        }
        Level level = cauldron.getLevel();
        BlockPos pos = cauldron.getBlockPos();
        if (!hasFlame(level, pos)) {
            player.displayClientMessage(Component.translatable(KEY + "no_flame"), true);
            return false;
        }
        session = MiniGameManager.start(player, new RepairGame(new RepairSetup(cauldron.tier().repair().orElseThrow(),
                () -> AlchemyFlame.influenceUnder(level, pos), cauldron.tier().greenZoneBonus() + Alchemists.of(player).greenZoneBonus(),
                material(), cauldron.durabilityLeft(), cauldron.tier().durability())), this);
        cauldron.setChanged();
        return session != null;
    }

    void tick() {
        if (session == null || !(session.game() instanceof RepairGame game)) {
            return;
        }
        applySealed(game);
        ServerLevel level = (ServerLevel) cauldron.getLevel();
        if (level.getGameTime() % RefiningPulsePayload.INTERVAL == 0) {
            RepairGame.State state = game.state();
            boolean melting = state.stage() == RepairGame.Stage.MELTING;
            CTDNetworking.sendNear(level, cauldron.getBlockPos().getCenter(), RefiningPulsePayload.RADIUS,
                    new RefiningPulsePayload(cauldron.getBlockPos(), melting ? RefiningGame.Stage.EXTRACTION : RefiningGame.Stage.OPENING,
                            state.temperature(), melting ? state.danger() : 0, state.melted(), cauldron.tier().repair().orElseThrow().color()));
        }
    }

    private void applySealed(RepairGame game) {
        int points = game.pollSealed();
        if (points > 0) {
            takeOne();
            cauldron.repair(points);
            Level level = cauldron.getLevel();
            level.playSound(null, cauldron.getBlockPos(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, points > 1 ? 1.3f : 1.0f);
            sparks(points * 10);
        }
    }

    private void takeOne() {
        int[] taken = new int[AlchemyCauldronEntity.INPUT_SLOTS];
        taken[cauldron.getInventory().lastInputSlot()] = 1;
        cauldron.getInventory().consumeInputs(taken);
    }

    private void sparks(int count) {
        Vec3 at = cauldron.getBlockPos().getCenter();
        ((ServerLevel) cauldron.getLevel()).sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.7, at.z, count, 0.4, 0.3, 0.4, 0);
    }

    @Override
    public boolean canContinue(ServerPlayer player) {
        return cauldron.canWorkHere(player) && cauldron.isAssembled() && hasFlame(player.level(), cauldron.getBlockPos());
    }

    @Override
    public void onMiniGameEnd(MiniGameSession ended, MiniGameEndReason reason) {
        session = null;
        if (cauldron.isRemoved() || !(ended.game() instanceof RepairGame game)) {
            return;
        }
        applySealed(game);
        Component message = switch (reason) {
            case COMPLETED -> Component.translatable(KEY + (cauldron.isWorn() ? "done" : "like_new"),
                    cauldron.durabilityLeft(), cauldron.tier().durability());
            case FAILED -> {
                takeOne();
                cauldron.scorch();
                sparks(30);
                cauldron.getLevel().playSound(null, cauldron.getBlockPos(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 0.7f);
                yield Component.translatable(KEY + "boiled_over", cauldron.durabilityLeft(), cauldron.tier().durability());
            }
            case ABORTED -> null;
        };
        if (message != null) {
            ended.players().forEach(player -> player.displayClientMessage(message, true));
        }
        cauldron.setChanged();
    }
}
