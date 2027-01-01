package net.ctd.ctdmod.village.murim.furniture;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Plays one of its notes, as numbered on a note block, at each click. */
public record Playing(SoundEvent sound, List<Integer> notes) implements Role {
    private static final float VOLUME = 2;

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide) {
            int note = notes.get(level.getRandom().nextInt(notes.size()));
            level.playSound(null, pos, sound, SoundSource.RECORDS, VOLUME, NoteBlock.getPitchFromNote(note));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
