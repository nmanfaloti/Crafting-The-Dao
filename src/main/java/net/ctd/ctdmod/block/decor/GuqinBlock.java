package net.ctd.ctdmod.block.decor;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A guqin on its table: the note depends on where its strings are touched, lower on one end, higher on the other. */
public class GuqinBlock extends DecorBlock {
    /** Five notes, twice, as numbered on a note block: any tune sounds right. */
    private static final List<Integer> NOTES = List.of(1, 3, 6, 8, 10, 13, 15, 18, 20, 22);
    private static final float VOLUME = 2;
    private static final double OVER = 0.9;
    private static final double HIGHEST = 24;

    public GuqinBlock(Properties properties, Ambience ambience, double[]... boxes) {
        super(properties, ambience, boxes);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            int note = note(state, hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)));
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.RECORDS, VOLUME, NoteBlock.getPitchFromNote(note));
            // For this one, the count is 0 and the first speed is the colour
            server.sendParticles(ParticleTypes.NOTE, hit.getLocation().x, pos.getY() + OVER, hit.getLocation().z, 0, note / HIGHEST, 0, 0, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** From the left to the right of whoever sits before it. */
    private static int note(BlockState state, Vec3 at) {
        Direction right = state.getValue(FACING).getCounterClockWise();
        double along = (at.x - 0.5) * right.getStepX() + (at.z - 0.5) * right.getStepZ() + 0.5;
        return NOTES.get(Mth.clamp((int) (along * NOTES.size()), 0, NOTES.size() - 1));
    }
}
