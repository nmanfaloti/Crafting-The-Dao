package net.ctd.ctdmod.formation.sect;

import java.util.Optional;
import java.util.function.IntFunction;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringUtil;

/** What a player can change in the list of their formations. */
public enum SectEdit {
    NEW_GROUP((sect, asked) -> sect.withName(asked, false, name -> sect.notes().addGroup(name) ? Optional.empty()
            : Optional.of(text("too_many_groups", SectEdit.MAX_GROUPS)))),
    RENAME_GROUP((sect, asked) -> sect.withName(asked, false, name -> {
        sect.notes().renameGroup(asked.group(), name);
        return Optional.empty();
    })),
    DELETE_GROUP((sect, asked) -> {
        sect.notes().removeGroup(asked.group());
        return Optional.empty();
    }),
    MOVE_GROUP((sect, asked) -> {
        sect.notes().moveGroup(asked.group(), asked.place());
        return Optional.empty();
    }),
    PUT_IN_GROUP((sect, asked) -> {
        asked.core().filter(sect::owns).ifPresent(core -> sect.notes().put(core, asked.group()));
        return Optional.empty();
    }),
    /** Without a name, the formation has its usual one again. */
    RENAME_FORMATION((sect, asked) -> asked.core().filter(sect::owns)
            .flatMap(core -> sect.withName(asked, true, name -> {
                sect.rename(core, name);
                return Optional.empty();
            }))),
    TURN_ON((sect, asked) -> turn(sect, asked.group(), true)),
    TURN_OFF((sect, asked) -> turn(sect, asked.group(), false));

    public static final int MAX_GROUPS = 20;
    public static final int MAX_NAME_LENGTH = 24;

    /** A name as it can be kept, or nothing if it is too long. It is empty if nothing is written in it. */
    public static Optional<String> cleanName(String written) {
        String name = StringUtil.filterText(written).strip();
        return name.length() > MAX_NAME_LENGTH ? Optional.empty() : Optional.of(name);
    }

    /**
     * What a change is about. Each kind of change only reads what it needs.
     *
     * @param place among the other groups
     */
    public record Args(Optional<GlobalPos> core, int group, int place, String name) {
        public static final StreamCodec<ByteBuf, Args> STREAM_CODEC = StreamCodec.composite(
                GlobalPos.STREAM_CODEC.apply(ByteBufCodecs::optional), Args::core,
                ByteBufCodecs.VAR_INT, Args::group,
                ByteBufCodecs.VAR_INT, Args::place,
                ByteBufCodecs.STRING_UTF8, Args::name,
                Args::new);

        public static Args of(int group) {
            return new Args(Optional.empty(), group, 0, "");
        }

        public static Args of(int group, String name) {
            return new Args(Optional.empty(), group, 0, name);
        }

        public static Args of(GlobalPos core, int group) {
            return new Args(Optional.of(core), group, 0, "");
        }

        public static Args of(GlobalPos core, String name) {
            return new Args(Optional.of(core), SectGroup.NONE, 0, name);
        }

        public static Args moving(int group, int place) {
            return new Args(Optional.empty(), group, place, "");
        }
    }

    private interface Change {
        /** Returns what the player has to know, if there is something. */
        Optional<Component> make(SectRegistry.Sect sect, Args asked);
    }

    private static final IntFunction<SectEdit> BY_ID =
            ByIdMap.continuous(SectEdit::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, SectEdit> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, SectEdit::ordinal);

    private final Change change;

    SectEdit(Change change) {
        this.change = change;
    }

    /** Makes the change for a player. Returns what they have to know, if there is something. */
    public Optional<Component> run(ServerPlayer player, Args asked) {
        SectRegistry.Sect sect = SectRegistry.of(player.server).sectOf(player);
        Optional<Component> told = change.make(sect, asked);
        sect.keep();
        return told;
    }

    /** A text of the list. */
    public static Component text(String key, Object... args) {
        return Component.translatable("gui.ctdmod.sect." + key, args);
    }

    /** Turns all the formations of a group on or off, and tells how many of them. */
    private static Optional<Component> turn(SectRegistry.Sect sect, int group, boolean on) {
        int done = 0;
        int failed = 0;
        for (GlobalPos core : sect.in(group)) {
            Optional<FormationRunner> formation = SectRegistry.find(sect.owner(), core);
            if (formation.isPresent() && formation.get().isActive() == on) {
                continue;
            }
            formation.filter(runner -> !runner.isBreached())
                    .ifPresent(runner -> FormationAction.TOGGLE.run(runner, sect.owner()));
            if (formation.filter(runner -> runner.isActive() == on).isPresent()) {
                done++;
            } else {
                failed++;
            }
        }
        return Optional.of(text(on ? "turned_on" : "turned_off", done, failed));
    }
}
