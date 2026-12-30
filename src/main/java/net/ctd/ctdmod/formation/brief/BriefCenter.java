package net.ctd.ctdmod.formation.brief;

import java.util.Optional;

import net.ctd.ctdmod.blockentity.formation.FormationAnimation;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationHost;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.FormationSupport;
import net.ctd.ctdmod.formation.journal.FormationJournal;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.network.BriefFormationPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The centre of a formation that a skill drew for a moment. It is not in the world: {@link BriefFormations} keeps it, and nothing of it is
 * saved. It needs no energy.
 */
public final class BriefCenter extends BlockEntity implements FormationCenter, FormationHost {
    private static final int DOME_TICKS = 5;
    private static final int TICKS_PER_SECOND = 20;

    private final ResourceKey<Formation> plan;
    private final FormationRunner runner;
    private final FormationShape shape;
    /** Ticks it takes to draw, then ticks it acts. */
    private final int drawing;
    private final int lasts;
    /** Where its caster looked, in degrees: its edge goes out from there. */
    private final float front;
    private final FormationAnimation animation;
    /** Ticks since it began to be drawn. */
    private int age;
    private boolean over;

    /** @param age ticks since it began to be drawn, for who only sees it now */
    public BriefCenter(Level level, ResourceKey<Formation> plan, FormationLevel power, FormationShape shape, int drawing, int lasts, float front, int age) {
        super(CTDBlockEntities.FORMATION_CENTER_RUNE.get(), shape.core(), CTDBlocks.FORMATION_CENTER_RUNE.get().defaultBlockState());
        this.plan = plan;
        this.shape = shape;
        this.drawing = drawing;
        this.lasts = lasts;
        this.front = front;
        this.age = age;
        setLevel(level);
        runner = new FormationRunner(this, this, FormationSupport.RUNES.cap(power) == power ? FormationSupport.RUNES : FormationSupport.FLAGS);
        animation = new FormationAnimation(Math.max(1, drawing), DOME_TICKS);
        if (age < drawing) {
            animation.open();
        }
    }

    @Override
    public FormationRunner runner() {
        return runner;
    }

    @Override
    public FormationAnimation formationAnimation() {
        return animation;
    }

    public FormationShape shape() {
        return shape;
    }

    public float front() {
        return front;
    }

    /** Ticks it still acts. */
    public int left() {
        return Mth.clamp(drawing + lasts - age, 0, lasts);
    }

    /** The same as a share of all its time, 0 to 1. On the client. */
    public float left(float partialTick) {
        return over ? 0 : Mth.clamp((drawing + lasts - age - partialTick) / lasts, 0, 1);
    }

    public boolean isDrawn() {
        return age < drawing;
    }

    public boolean isOver() {
        return over;
    }

    // ON THE SERVER

    /** It is drawn: it acts from now on. */
    void act() {
        age = drawing;
        runner.beginBriefly(shape);
    }

    public void serverTick() {
        age++;
        if (!runner.isActive()) {
            return;
        }
        if (left() == 0) {
            runner.deactivate();
        } else {
            runner.tickBriefly();
        }
    }

    /** Its formation does nothing any more. */
    public void onOver() {
        over = true;
        BriefFormations.forget(this);
        BriefFormations.send(this, payload());
    }

    /** Something changed that players see. */
    public void sync() {
        if (level != null && !level.isClientSide() && !over) {
            BriefFormations.send(this, payload());
        }
    }

    /** An event that a block would tell. */
    public void tell(int event) {
        BriefFormations.sendEvent(this, event);
    }

    BriefFormationPayload payload() {
        CompoundTag state = new CompoundTag();
        if (!over) {
            runner.save(state);
            // it is seen while it is drawn, before it does anything
            FormationRunner.saveShape(shape, state);
        }
        return new BriefFormationPayload(worldPosition, plan, over ? Optional.empty() : Optional.of(FormationJournal.hideIn(state)), drawing, lasts, age, front);
    }

    // ON THE CLIENT

    void read(CompoundTag state) {
        runner.load(state);
    }

    void fade() {
        over = true;
        runner.load(new CompoundTag());
    }

    void clientTick() {
        age++;
        // the server may be a little late to tell that it is over
        runner.clientTick();
        animation.tick(runner);
    }

    // NOTHING TO SAVE, NOTHING TO FEED

    @Override
    public void setChanged() {
    }

    @Override
    public ResourceKey<Formation> planKey() {
        return plan;
    }

    @Override
    public Component noPlanMessage() {
        return Component.translatable("message.ctdmod.formation.unknown_plan");
    }

    @Override
    public Optional<Component> energyProblem() {
        return Optional.empty();
    }

    @Override
    public void startEnergy() {
    }

    @Override
    public boolean useEnergy(int ticks) {
        return true;
    }

    @Override
    public boolean addQi(int ticks) {
        return false;
    }

    @Override
    public boolean hasCrystals() {
        return false;
    }

    @Override
    public void takeCrystals(ServerPlayer player) {
    }

    @Override
    public int ticksLeft() {
        return left();
    }

    @Override
    public Optional<ItemGrade> fuelGrade() {
        return Optional.empty();
    }

    @Override
    public Component duration() {
        return Component.translatable("message.ctdmod.instant_formation.duration", Mth.positiveCeilDiv(left(), TICKS_PER_SECOND));
    }

    @Override
    public void addEnergyInsight(InsightTooltip tooltip) {
    }
}
