package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.CenterAction;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationInsight;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.storage.StorageAnnex;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

/** The part of a formation in a {@link Fusion}, if any. Saved with it, and also known on the client. */
public final class FusionLink {
    private static final String TAG = "Fusion";
    private static final String TAG_OTHER = "Other";
    private static final String TAG_KIND = "Kind";
    private static final String TAG_SINCE = "Since";
    private static final String TAG_MERGED = "Merged";
    private static final String TAG_REFUSED = "Refused";
    private static final String TAG_DATA = "Data";

    private final FormationRunner runner;
    /** Whether its owner does not want it to merge. */
    private boolean refused;
    /** Whether it is merged now. */
    private boolean merged;
    /** Centre of the formation it is merged with, or was merged with last. */
    @Nullable
    private BlockPos other;
    @Nullable
    private ResourceKey<FormationFusion> kind;
    /** When it merged. */
    private long since;
    /** What the power saved. Kept while they are apart, until one of them merges with another one. */
    private CompoundTag data = new CompoundTag();
    /** Only on the server. */
    @Nullable
    private Fusion fusion;
    /** Whether something changed since it last looked for a formation to merge with. */
    private boolean mustLook;

    public FusionLink(FormationRunner runner) {
        this.runner = runner;
    }

    // SERVER

    /** The formation begins to act. It looks around at its next tick, once the world is ready. */
    public void enter() {
        mustLook = true;
    }

    /** The formation does not act any more. */
    public void leave() {
        mustLook = false;
        if (fusion != null) {
            FusionLink otherLink = fusion.otherThan(runner).fusion();
            fusion.stop();
            clear();
            otherLink.clear();
            otherLink.runner.sync();
            otherLink.enter(); // A third one may have waited for its place
        }
        merged = false;
    }

    private void clear() {
        fusion = null;
        merged = false;
    }

    public void tick(ServerLevel level) {
        if (mustLook) {
            mustLook = false;
            look(level);
        }
        if (fusion != null) {
            fusion.tick(level, runner);
        }
    }

    private void look(ServerLevel level) {
        if (canMerge()) {
            Fusions.findFor(runner, level);
        }
        if (merged && fusion == null) { // Since it was saved
            merged = false;
            runner.sync();
        }
    }

    /** Whether it may merge now. */
    boolean canMerge() {
        return fusion == null && !refused && runner.isActive() && !runner.isBrief();
    }

    /** Whether it was already merged the same way before. */
    boolean knows(FormationRunner with, ResourceKey<FormationFusion> itsKind) {
        return with.core().equals(other) && itsKind.equals(kind);
    }

    /** @param kept what their power saved the last time */
    void merge(Fusion with, ResourceKey<FormationFusion> newKind, long time, CompoundTag kept) {
        fusion = with;
        merged = true;
        other = with.otherThan(runner).core();
        kind = newKind;
        since = time;
        data = kept;
        runner.sync();
    }

    /** Tells the power of a merged formation what happened to it. */
    public static void tell(ActiveFormation formation, BiConsumer<FusionTicker, ServerLevel> event) {
        if (formation instanceof FormationRunner runner && runner.fusion().fusion != null) {
            event.accept(runner.fusion().fusion.ticker(), (ServerLevel) runner.level());
        }
    }

    /** The far places whose chests go with those of a formation. */
    public static List<StorageAnnex> annexesOf(ActiveFormation formation) {
        return formation instanceof FormationRunner runner && runner.fusion().fusion != null
                ? runner.fusion().fusion.ticker().annexes() : List.of();
    }

    void setData(CompoundTag newData) {
        data = newData;
        runner.sync();
    }

    void keepData(CompoundTag newData) {
        data = newData;
        runner.saveLater();
    }

    /** Its owner allows it to merge, or not any more. */
    public void toggle() {
        if (setting().isEmpty()) {
            return;
        }
        refused = !refused;
        if (refused) {
            leave();
        } else {
            enter();
        }
        runner.sync();
    }

    // BOTH SIDES

    /** The choice of the owner, for a running formation that can merge with some others. */
    public Optional<CenterAction> setting() {
        ResourceKey<Formation> plan = runner.planKey();
        if (!runner.isActive() || plan == null
                || FormationFusion.with(runner.level().registryAccess(), plan).findAny().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new CenterAction(Component.translatable("gui.ctdmod.formation.fusion."
                + (refused ? "off" : "on")), Component.translatable("gui.ctdmod.formation.fusion.tip")));
    }

    /** What the owner can ask their power, if there is something. */
    public Optional<CenterAction> powerAction() {
        return other().flatMap(with -> value().flatMap(kind -> kind.power().action()));
    }

    /** Does it, on the server. */
    public void actOnPower(ServerPlayer player) {
        if (fusion != null) {
            fusion.ticker().act(runner, player);
        }
    }

    /** The formation it is merged with, if it is in the world. */
    public Optional<FormationRunner> other() {
        return merged && runner.isActive() ? FormationCenter.runnerAt(runner.level(), other)
                .filter(FormationRunner::isActive) : Optional.empty();
    }

    /** Whether it is the one of the two that draws what they share. */
    public boolean isDrawer() {
        return merged && runner.core().compareTo(other) < 0;
    }

    /** Only call it while it is merged. */
    public ResourceKey<FormationFusion> kind() {
        return kind;
    }

    /** When it merged. */
    public long since() {
        return since;
    }

    /** What the power saved. Do not change it. */
    public CompoundTag data() {
        return data;
    }

    /** What it is merged into, or empty if it is not. */
    public Optional<FormationFusion> value() {
        if (fusion != null) {
            return Optional.of(fusion.kind());
        }
        return !merged ? Optional.empty()
                : runner.level().registryAccess().registryOrThrow(CTDRegistries.FORMATION_FUSION).getOptional(kind);
    }

    /** What its energy use is multiplied by. */
    public float energyUse() {
        return merged ? value().map(kind -> kind.energyUse() * kind.power().energyUse(data)).orElse(1f) : 1;
    }

    /** Tells its friends what it is merged into, but not its name if they never found it. */
    public void addInsight(InsightTooltip tooltip, Player player) {
        if (!FormationFriends.isFriend(runner, player)) {
            return;
        }
        value().ifPresent(value -> {
            if (!FormationFusion.foundBy(player).has(kind)) {
                tooltip.status(Component.translatable(FormationInsight.KEY + "fusion.unknown"));
                return;
            }
            tooltip.status(Component.translatable(FormationInsight.KEY + "fusion", FormationFusion.displayName(kind)
                    .withStyle(style -> style.withColor(value.color()))));
            other().ifPresent(with -> tooltip.detail(Component.translatable(FormationInsight.KEY + "fusion.with",
                    with.nameFor(player))));
            value.power().describe().forEach(tooltip::detail);
        });
    }

    public void save(CompoundTag tag) {
        if (other == null && !refused) {
            return;
        }
        CompoundTag saved = new CompoundTag();
        saved.putBoolean(TAG_REFUSED, refused);
        if (other != null) {
            saved.putBoolean(TAG_MERGED, merged);
            saved.put(TAG_OTHER, NbtUtils.writeBlockPos(other));
            saved.putString(TAG_KIND, kind.location().toString());
            saved.putLong(TAG_SINCE, since);
            saved.put(TAG_DATA, data.copy());
        }
        tag.put(TAG, saved);
    }

    public void load(CompoundTag tag) {
        CompoundTag saved = tag.getCompound(TAG);
        refused = saved.getBoolean(TAG_REFUSED);
        other = NbtUtils.readBlockPos(saved, TAG_OTHER).orElse(null);
        ResourceLocation name = ResourceLocation.tryParse(saved.getString(TAG_KIND));
        kind = other == null || name == null ? null : ResourceKey.create(CTDRegistries.FORMATION_FUSION, name);
        merged = kind != null && saved.getBoolean(TAG_MERGED);
        since = saved.getLong(TAG_SINCE);
        data = saved.getCompound(TAG_DATA);
    }
}
