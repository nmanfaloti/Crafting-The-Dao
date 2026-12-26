package net.ctd.ctdmod.formation;

import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.formation.journal.FormationJournal;
import net.ctd.ctdmod.formation.rune.ActiveRunes;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A running formation in the world, as the effects see it. */
public interface ActiveFormation {
    Formation formation();

    Component displayName();

    /** The name its owner gave it, or else its usual one. Strangers must not see it. */
    Component givenName();

    /** Whether it still runs. If not, only this method may be called. */
    boolean isActive();

    FormationShape shape();

    /** How it looks. Also known on the client. */
    FormationLook look();

    Level level();

    /** The level that sets its power. */
    FormationLevel powerLevel();

    /** Grade of the fuel it is using, or empty if it changes nothing. */
    Optional<ItemGrade> fuelGrade();

    /** Who controls it, or {@code null} if it was never set. */
    @Nullable
    UUID owner();

    /** Name of the owner, or an empty text if unknown. */
    String ownerName();

    /** The owner if they are online, in any dimension. Only on the server. */
    Optional<ServerPlayer> onlineOwner();

    /** What its effect saved with the formation, kept while it is off. Do not change it. Also known on the client. */
    CompoundTag effectData();

    /** Replaces what its effect saved. */
    void setEffectData(CompoundTag data);

    /** Position of its centre, also while it is off. */
    BlockPos core();

    /** Share of its power the formation has now, see {@link MentalLink}. */
    float efficiency();

    /** The runes added to it, and what they change. */
    ActiveRunes runes();

    /** What the runes of the formation protecting it make of a value of it. Without one, nothing changes. */
    float protectedValue(ResourceLocation value, float normal);

    /** Whether the formation protecting it hides its circle from strangers. Also known on the client. */
    boolean isCircleHiddenByProtector();

    /** Whether a player chose to see it, see {@link FormationMask}. Also known on the client. */
    DisplayChoice displayChoiceOf(Player player);

    /** What happened to it lately. Only on the server. */
    FormationJournal journal();

    /** To call when the formation helped a player: its owner learns from it. */
    void onUsed();

    /** Gives XP to its owner, if they are online. */
    void teachOwner(int xp);

    /** Uses energy, in ticks of normal use, on top of the normal use. Without enough, it stops. */
    void useEnergy(int ticks);

    /** Shows that it took a hit. */
    void showHit();

    /** Stops it, if it runs. */
    void deactivate();

    /** Breaks it: it stops and loses one of its corners. */
    void shatter();

    /** Whether the player may control it. */
    boolean canBeUsedBy(Player player);

    /** Turns it off if the player may control it, and tells them the result. */
    void toggle(ServerPlayer player);
}
