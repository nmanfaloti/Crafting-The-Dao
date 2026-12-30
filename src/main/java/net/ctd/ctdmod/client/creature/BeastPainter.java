package net.ctd.ctdmod.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.stream.Stream;
import net.ctd.ctdmod.herb.guardian.GuardianKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/**
 * Puts together the beasts made by {@code tools/models3d/herb_guardians.py}, and moves them as the animals they come from: tiger, wolf,
 * horse, lion and snake. Their paws are set on the ground, then their legs bend; {@link Gait} says where the paws are.
 */
public final class BeastPainter extends PartPainter {
    static final String FOLDER = "beast";
    private static final List<String> LEGS = List.of("leg", "shin", "hind", "shank", "heel", "paw");
    static final List<String> PARTS = Stream.concat(
            Stream.of("tiger", "wolf", "qilin", "lion").flatMap(beast -> Stream.concat(LEGS.stream(), Stream.of("chest", "rump", "head", "tail")).map(part -> beast + "_" + part)),
            Stream.of("tiger_jaw", "wolf_jaw", "lion_jaw", "lion_tuft", "snake_head", "snake_jaw", "snake_tongue", "snake_neck", "snake_body", "snake_thin", "snake_tip")).toList();

    /**
     * Where the parts of a four-legged beast go.
     *
     * @param tall   how high its legs turn, and {@code bone} the length of the upper ones
     * @param wide   how far they are from its middle
     * @param fore   where the forelegs are, then the hind ones
     * @param head   where its head turns, then how much higher than its back
     * @param jaw    where its jaw turns from there, then how much lower; 0 if it is one with its head
     * @param back   where its tail is, and of how many links
     * @param way    how it moves
     */
    private record Frame(String name, float tall, float bone, float wide, float fore, float hind, float head, float neck, float jaw, float chin, float back, int links, Way way) {
        float shin() {
            return Math.round(tall - bone - ANKLE + 1);
        }

        float shank() {
            return tall - bone - 1;
        }

        /** The bone over its hind paw. */
        float heel() {
            return tall < 16 ? 3 : 4;
        }

        boolean isCat() {
            return this == TIGER || this == LION;
        }
    }

    /**
     * What makes the pace of a beast its own.
     *
     * @param supple   how much its back bends as it gallops, in degrees
     * @param rocks    how much it rocks then, from its hind legs to the front ones
     * @param lifts    how high it lifts its paws, in pixels, when it walks, then when it gallops
     * @param nods     how much its head nods at each step, in degrees: much for a horse, hardly for a cat
     * @param lowers   how much lower it carries its head as it goes, in degrees
     * @param narrow   how much its paws land under its middle, in degrees
     * @param rests    how its tail falls when it stands, then how much each link rises
     * @param streams  the same when it runs
     * @param isRotary see {@link Gait#step}
     */
    private record Way(float supple, float rocks, float lifts, float bounds, float nods, float lowers, float narrow, float rests, float restsLink, float streams, float streamsLink,
            boolean isRotary) {
    }

    private static final Frame TIGER = new Frame("tiger", 15, 8, 4, 11, -12, 19, 5, 3, 4, -17, 6, new Way(15, 4, 2.6f, 5, 0.8f, 9, 5, -62, 17, -16, 6, true));
    private static final Frame WOLF = new Frame("wolf", 16, 8, 3, 10, -10, 17, 6, 2, 3, -13, 3, new Way(11, 5, 3, 5.5f, 1.2f, 10, 6, -66, 6, -26, 3, true));
    private static final Frame QILIN = new Frame("qilin", 18, 9, 3, 10, -11, 13, 5, 0, 0, -14, 4, new Way(3, 8, 4.5f, 7, 3.5f, 4, 3, -44, 6, -8, 5, false));
    private static final Frame LION = new Frame("lion", 15, 8, 5, 11, -13, 18, 5, 3, 5, -17, 4, new Way(11, 4, 2.4f, 4.5f, 1.4f, 5, 5, -60, 18, -18, 9, true));

    private static final float APART = 0.09f;
    private static final float ANKLE = 2.5f;
    /** How far ahead of its ankle its claws are. */
    private static final float TOES = 6;
    /** How high its legs turn when it lies. */
    private static final float LIES = 5;

    /** Links of the serpent behind its raised neck, and the space between two. */
    private static final int RINGS = 11;
    private static final float RING = 5;
    /** How long one of its waves is, in pixels, and how much its body turns in it, in degrees. */
    private static final float WAVE = 46;
    private static final float WINDS = 36;

    public BeastPainter(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super(FOLDER, pose, buffers, light, overlay);
    }

    /** How high its legs turn, in blocks: what its strides come from. */
    static float hip(GuardianKind kind) {
        return switch (kind) {
            case WHITE_TIGER -> TIGER.tall * PIXEL;
            case FROST_WOLF -> WOLF.tall * PIXEL;
            case THUNDER_QILIN -> QILIN.tall * PIXEL;
            case EMBER_LION -> LION.tall * PIXEL;
            case JADE_SERPENT -> 0.5f;
        };
    }

    public void draw(GuardianKind kind, BeastPose at) {
        pose.pushPose();
        pose.scale(PIXEL, PIXEL, PIXEL);
        switch (kind) {
            case WHITE_TIGER -> beast(TIGER, at);
            case FROST_WOLF -> beast(WOLF, at);
            case THUNDER_QILIN -> beast(QILIN, at);
            case EMBER_LION -> beast(LION, at);
            case JADE_SERPENT -> serpent(at);
        }
        pose.popPose();
    }

    private void turnZ(float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    /** From 0 to 1 between these two times, slowly at both ends. */
    private static float over(float t, float from, float to) {
        return Gait.smooth((t - from) / (to - from));
    }

    /** What a beast does now, worked out once for all its parts: heights in pixels, turns in degrees. */
    private static final class Body {
        /** How low its hips are, then its shoulders, from 0 to 1. */
        private float sits;
        private float lies;
        private float hips;
        private float shoulders;
        /** The middle of its back, and how each half of it is turned. */
        private float high;
        private float chest;
        private float rump;
        private float aside;
        /** Forwards. */
        private float ahead;
        /** Its paw in a blow: above 0 when it is up, below 0 when it falls. */
        private float claw;
        private float rears;
        private float breath;
    }

    /** A paw is up almost at once, falls faster still, then goes back slowly. */
    private static float claw(float blow) {
        return blow <= 0 ? 0 : blow < 0.2f ? Mth.sin(blow / 0.2f * Mth.HALF_PI) : blow < 0.38f ? 1 - 2 * Gait.smooth((blow - 0.2f) / 0.18f) : -1 + over(blow, 0.5f, 1);
    }

    /** Its head goes there at once to bite, then back. */
    private static float bites(float blow) {
        return blow <= 0 ? 0 : over(blow, 0, 0.25f) * (1 - over(blow, 0.35f, 1));
    }

    private static float span(Frame frame) {
        return frame.fore - frame.hind;
    }

    private Body body(Frame frame, BeastPose at) {
        Gait gait = at.gait;
        Way way = frame.way;
        Body body = new Body();
        boolean isCat = frame.isCat();
        // Its hips go down first and its shoulders rise first, as those of a cat or of a dog
        body.sits = Gait.smooth(at.lying * 1.7f);
        body.lies = Gait.smooth(at.lying * 1.7f - 0.7f);
        body.breath = Mth.sin(at.age * (at.isAngry ? 0.16f : 0.07f) + at.seed);
        body.claw = isCat ? claw(at.blow) : 0;
        body.rears = frame == QILIN ? at.gathers : 0;

        float creeps = frame == TIGER ? at.gathers : 0;                                       // before it leaps
        float braces = (frame == LION || frame == WOLF ? at.gives : 0) + (frame == QILIN ? over(at.gives, 0, 1) : 0);
        float low = 5.5f * creeps + 1.6f * at.hurt + 1.2f * braces;
        body.hips = Mth.lerp(body.sits, frame.tall - 0.4f - low + 1.5f * creeps, LIES);
        body.shoulders = Mth.lerp(body.lies, frame.tall - 0.4f - low - 1.2f * bites(at.blow), LIES) + span(frame) * 0.62f * body.rears + 2 * Math.max(0, body.claw);

        float leaps = at.air * (1 - at.lying);
        float flex = way.supple * gait.moves() * gait.gallop() * gait.gathered() - 0.6f * way.supple * leaps + (frame == LION ? 5 * at.gives : 0);
        float tilt = -(float) Math.asin(Mth.clamp((body.shoulders - body.hips) / span(frame), -1, 1)) * Mth.RAD_TO_DEG
                - way.rocks * gait.moves() * gait.gallop() * gait.once(0.24f) + 0.5f * gait.moves() * (1 - gait.gallop()) * gait.twice(0.3f);
        body.high = body.hips + (body.shoulders - body.hips) * -frame.hind / span(frame) + 4 + gait.bounce(0.35f, 0.9f, 2.4f) + 0.12f * Math.max(0, flex);
        body.chest = tilt + flex;
        body.rump = tilt - flex;
        body.aside = at.bend + 1.8f * gait.moves() * (1 - gait.gallop()) * gait.once(0.4f) + 7 * at.hurt * at.paw - 8 * body.claw * at.paw * 0.6f;
        body.ahead = 5 * bites(at.blow) + 2.5f * Math.max(0, -body.claw) - 3 * creeps + 1.5f * braces;
        if (frame == TIGER && at.gathers > 0.6f) {                                              // it shifts from one hind paw to the other
            body.aside += 2.6f * (at.gathers - 0.6f) / 0.4f * Mth.sin(at.age * 1.15f);
        }
        return body;
    }

    private void beast(Frame frame, BeastPose at) {
        Body body = body(frame, at);
        Gait gait = at.gait;
        pose.pushPose();
        turnX(0.8f * at.falls * at.air);
        turnZ(1.4f * gait.moves() * (1 - gait.gallop()) * gait.once(0.15f) - 0.5f * at.bend * gait.gallop());
        pose.translate(0, 0, body.ahead);

        pose.pushPose();
        pose.translate(0, body.high, 0);
        turnY(body.aside);
        turnX(body.chest);
        pose.pushPose();
        float swells = 1 + (0.012f + 0.02f * (frame == LION ? at.gathers : 0)) * (1 + body.breath);  // its ribs, as it breathes
        pose.scale(swells, 1 + (swells - 1) * 0.6f, 1);
        part(frame.name + "_chest", 0, 0, 0);
        pose.popPose();
        head(frame, at, body);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, body.high, 0);
        turnY(-body.aside);
        turnX(body.rump);
        part(frame.name + "_rump", 0, 0, 0);
        tail(frame, at, body);
        pose.popPose();

        for (int side = -1; side <= 1; side += 2) {
            foreleg(frame, side, at, body);
            hindleg(frame, side, at, body);
        }
        pose.popPose();
    }

    /** Its head hardly moves while its body does: it keeps its eyes on what it looks at. */
    private void head(Frame frame, BeastPose at, Body body) {
        Gait gait = at.gait;
        Way way = frame.way;
        boolean isQuiet = !at.isAngry && at.dead == 0;
        float glance = isQuiet && Math.abs(at.turn) < 12 ? at.glance(75, 3) * (1 - gait.moves()) : 0;
        float bite = bites(at.blow);
        float yawn = isQuiet && frame != QILIN && at.lying == 1 ? Mth.sin(Mth.PI * at.sometimes(420, 46, 0.5f, 11)) : 0;
        float sleeps = isQuiet && at.lying == 1 ? 1 - yawn : 0;
        float roar = frame == LION ? at.gives : 0;
        float howl = frame == WOLF ? at.gives : 0;
        float steady = frame == QILIN ? 0.55f : 0.85f;

        float nods = way.nods * gait.moves() * Mth.lerp(gait.gallop(), (1 - 0.7f * gait.trot()) * gait.twice(0.08f), 1.4f * gait.once(0.55f));
        float down = at.nod * 0.7f + 1.2f * body.breath + nods + way.lowers * gait.moves() * (1 - 0.4f * gait.gallop()) + 9 * sleeps * (0.5f + 0.5f * Mth.sin(at.age * 0.011f + at.seed));
        down += 10 * bite - 15 * yawn - 8 * roar - 62 * howl + 24 * at.gathers * (frame == LION || frame == WOLF ? 1 : 0) - 6 * at.hurt + 22 * at.dead;
        if (frame == QILIN) {                                                                 // it goes in with its horns low, then throws them up
            down += 46 * over(at.blow, 0, 0.22f) * (1 - over(at.blow, 0.28f, 0.45f)) - 20 * over(at.blow, 0.28f, 0.45f) * (1 - over(at.blow, 0.55f, 1));
            down += 14 * body.rears + 16 * at.gives;
        }
        pose.translate(0, frame.neck - 1.5f * bite, frame.head + 2.5f * roar + 1.5f * bite);
        turnY(at.turn * 0.8f + 26 * glance - body.aside * 0.8f + 0.5f * at.bend);
        turnX(down - steady * body.chest);
        turnZ(5 * glance * at.glance(150, 7) + (roar + howl) * 1.5f * Mth.sin(at.age * 1.9f) + 14 * bite * at.paw * (frame == WOLF ? 1 : 0.3f) + 10 * at.dead);
        part(frame.name + "_head", 0, 0, 0);
        if (frame.jaw > 0) {
            float pants = frame == WOLF ? gait.moves() * gait.trot() * (5 + 3 * Mth.sin(at.age * 0.9f)) : 0;
            float open = Math.max(Math.max(34 * yawn, 36 * roar + 2 * roar * Mth.sin(at.age * 2.3f)), Math.max(4 * howl, at.blow <= 0 ? 0 : 34 * over(at.blow, 0, 0.16f) * (1 - over(at.blow, 0.22f, 0.34f))));
            pose.translate(0, -frame.chin, frame.jaw);
            turnX((at.isAngry ? 11 : 4) + 1.2f * body.breath + pants + open + 8 * at.dead);
            part(frame.name + "_jaw", 0, 0, 0);
        }
    }

    /** It hangs, streams behind when it runs, sweeps to the other side when it turns, and lashes when it is angry. */
    private void tail(Frame frame, BeastPose at, Body body) {
        Way way = frame.way;
        Gait gait = at.gait;
        float runs = Math.max(gait.moves() * Mth.lerp(gait.gallop(), 0.15f + 0.4f * gait.trot(), 1), at.air);
        boolean isLashing = at.isAngry && frame.isCat();
        float wide = isLashing ? 9 : frame == QILIN ? 2 + 9 * Mth.sin(Mth.PI * at.sometimes(90, 30, 0.5f, 5)) : 2.5f;
        float quick = isLashing ? 0.26f : frame == QILIN ? 0.21f : 0.06f;
        float alert = frame == WOLF && at.isAngry ? 30 : 0;
        pose.translate(0, frame.neck - 1, frame.back);
        turnX(Mth.lerp(runs, way.rests, way.streams) + alert * (1 - runs) + 40 * body.sits - 0.7f * body.rump - 20 * at.dead);
        for (int i = 0; i < frame.links; i++) {
            float late = i * 0.75f;
            turnY((wide * Mth.sin(at.age * quick - late + at.seed) + 1.5f * gait.moves() * gait.once(0.2f + 0.12f * i) - 0.75f * at.bend) * (0.5f + 0.5f * i / frame.links) * (1 - at.dead));
            part(frame.name + "_tail", 0, 0, 0);
            pose.translate(0, 0, -5.4f);
            turnX(Mth.lerp(runs, way.restsLink, way.streamsLink) * (1 - 0.8f * body.sits) + 5 * gait.moves() * gait.gallop() * gait.once(0.1f + 0.1f * i));
        }
        if (frame == LION) {
            part("lion_tuft", 0, 0, 0);
        }
    }

    /** Where this place of its body is once it turned: how far behind its middle, then how high. */
    private static float[] turned(float back, float up, float degrees) {
        float cos = Mth.cos(degrees * Mth.DEG_TO_RAD);
        float sin = Mth.sin(degrees * Mth.DEG_TO_RAD);
        return new float[] {back * cos - up * sin, back * sin + up * cos};
    }

    private void foreleg(Frame frame, int side, BeastPose at, Body body) {
        Gait gait = at.gait;
        Way way = frame.way;
        float moves = gait.moves();
        Gait.Step step = gait.step(true, side < 0, way.isRotary);
        float claw = side == at.paw ? body.claw : 0;
        float back = -1 - side * (1 - moves) + step.back();
        float up = Mth.lerp(gait.gallop(), way.lifts, way.bounds) * step.up();
        float wrist = 46 * step.curl() + 16 * step.pushes();
        float across = -side * way.narrow * moves;

        back = Mth.lerp(body.lies, back, 2 - frame.bone - frame.shin() + side);
        if (frame == QILIN) {                                                                 // when it rears, its hooves beat the air
            float beats = Mth.sin(at.age * 0.5f + side);
            back = Mth.lerp(body.rears, back, -5 - 2.5f * beats);
            up = Mth.lerp(body.rears, up, 13 + 2.5f * beats);
            wrist = Mth.lerp(body.rears, wrist, 70);
            float paws = side > 0 && !at.isAngry && moves == 0 && at.lying == 0 ? at.sometimes(260, 44, 0.5f, 9) : 0;   // it scrapes the ground
            float scrapes = Mth.sin(paws * Mth.TWO_PI * 2);
            back += 5 * scrapes * Mth.sin(paws * Mth.PI);
            up += 3.5f * Math.max(0, Mth.cos(paws * Mth.TWO_PI * 2)) * Mth.sin(paws * Mth.PI);
        }
        if (frame == TIGER) {
            back -= 3 * at.gathers;
        }
        if (claw != 0) {                                                                      // up beside its head, then down across
            float much = Math.abs(claw);
            back = Mth.lerp(much, back, claw > 0 ? -7 : -10);
            up = Mth.lerp(much, up, claw > 0 ? 17 : 1);
            wrist = Mth.lerp(much, wrist, claw > 0 ? -35 : 15);
            across += side * (claw > 0 ? 16 * much : -20 * much);
        }
        float flies = at.air * (1 - at.lying);
        boolean lands = at.falls > 8;                                                         // its forepaws reach for the ground first
        back = Mth.lerp(flies, back, lands ? -7 : -12);
        up = Mth.lerp(flies, up, lands ? 1 : 7);
        wrist = Mth.lerp(flies, wrist, lands ? -10 : 25);
        if (at.dead > 0) {
            back = Mth.lerp(over(at.dead, 0.45f, 1), back, -9 + 2 * side);
        }
        up = Math.max(up, onToes(TOES, wrist));
        float[] shoulder = turned(-frame.fore, -4 + 0.9f * moves * step.bears(), body.chest);
        pose.pushPose();
        pose.translate(side * frame.wide + frame.fore * Mth.sin(body.aside * Mth.DEG_TO_RAD), body.high + shoulder[1], -shoulder[0]);
        turnZ(across);
        bones(frame.name + "_leg", frame.bone, frame.name + "_shin", frame.shin(), back - frame.fore - shoulder[0], body.high + shoulder[1] - ANKLE - up, -1);
        turnX(wrist);
        part(frame.name + "_paw", 0, 0, 0);
        pose.popPose();
    }

    private void hindleg(Frame frame, int side, BeastPose at, Body body) {
        Gait gait = at.gait;
        Way way = frame.way;
        float moves = gait.moves();
        Gait.Step step = gait.step(false, side < 0, way.isRotary);
        float back = 2.5f + side * (1 - moves) + step.back();
        float up = Mth.lerp(gait.gallop(), way.lifts, way.bounds) * 0.85f * step.up();
        float tips = -78 * body.sits + 26 * step.curl() + 24 * step.pushes();                  // it sits on its heels when it lies
        float toes = 34 * step.curl();
        back = Mth.lerp(body.sits, back, 3);
        back -= 2.5f * body.rears + (frame == TIGER ? 3 * at.gathers : 0);
        float flies = at.air * (1 - at.lying);
        boolean lands = at.falls > 8;                                                         // pushed far behind, then brought back under it
        back = Mth.lerp(flies, back, lands ? -1 : 13);
        up = Mth.lerp(flies, up, lands ? 5 : 4);
        tips = Mth.lerp(flies, tips, lands ? 10 : 55);
        toes = Mth.lerp(flies, toes, lands ? 0 : 40);
        if (at.dead > 0) {
            float limp = over(at.dead, 0.45f, 1);
            back = Mth.lerp(limp, back, 7 + 2 * side);
            tips = Mth.lerp(limp, tips, 10);
        }
        up = Math.max(up, onToes(TOES, toes));
        float heel = frame.heel() * Mth.cos(tips * Mth.DEG_TO_RAD);
        float behind = frame.heel() * Mth.sin(Math.max(0, tips) * Mth.DEG_TO_RAD);
        float[] hip = turned(-frame.hind, -4, body.rump);
        pose.pushPose();
        pose.translate(side * frame.wide - frame.hind * Mth.sin(body.aside * Mth.DEG_TO_RAD), body.high + hip[1], -hip[0]);
        turnZ(-side * way.narrow * moves);
        bones(frame.name + "_hind", frame.bone, frame.name + "_shank", frame.shank(), back - frame.hind - hip[0] - behind, body.high + hip[1] - ANKLE - heel - up, 1);
        turnX(tips);
        part(frame.name + "_heel", 0, 0, 0);
        pose.translate(0, -frame.heel(), 0);
        turnX(-tips + toes);
        part(frame.name + "_paw", 0, 0, 0);
        pose.popPose();
    }

    /** Its neck goes back in an S, then all of it at once: from below 0 to 1. */
    private static float darts(float blow) {
        return blow <= 0 ? 0 : blow < 0.12f ? -0.5f * over(blow, 0, 0.12f) : Mth.lerp(over(blow, 0.12f, 0.26f), -0.5f, 1) * (1 - over(blow, 0.4f, 1));
    }

    /**
     * Every part of its body goes where its head went, and its waves stay where they are on the ground while it goes through them; at
     * rest it coils around itself, and only its tongue moves.
     */
    private void serpent(BeastPose at) {
        float lying = at.dead > 0 ? 0 : at.lying;
        float dart = darts(at.blow) + 0.7f * at.gives - 0.6f * at.gathers;
        float alert = at.isAngry ? 1 : 0.35f;
        float raised = Mth.lerp(lying, 0.62f + 0.38f * alert, 0.42f) * (1 - 0.5f * at.gait.moves()) * (1 - at.dead);
        float ready = Math.max(0, -dart);
        float gone = Math.max(0, dart);
        float breath = Mth.sin(at.age * 0.06f + at.seed);
        float heading = winds(at, 0) * 0.3f * (1 - lying);
        float glance = at.isAngry || at.dead > 0 ? 0 : 22 * at.glance(90, 3);
        float sweep = 13 * at.gives * Mth.sin(at.age * 0.42f);                                 // it spreads its venom

        pose.pushPose();                                                                    // the neck, link after link from the ground
        pose.translate(0, 0, 14 + 7 * gone - 4 * ready);
        turnY(heading + at.turn * 0.3f);
        turnX(-62 * raised - 16 * ready + 36 * gone);
        for (int i = 0; i < 4; i++) {
            part(i == 0 ? "snake_body" : "snake_neck", 0, i * APART, 0);
            pose.translate(0, 0, 4.6f + 1.4f * gone);
            turnX((i > 1 ? 18 : 14) * raised + (i < 2 ? -12 : 20) * ready - 7 * gone + 0.8f * breath);
            turnY((at.turn * 0.4f + glance + sweep - heading) / 4);
        }
        float bows = at.nod * 0.6f - 8 * raised * (1 - lying) - 4 * ready + 4 * gone + 12 * at.dead;
        turnX(bows / 2);
        part("snake_neck", 0, 0, 0);                                                          // up to its head, that never leaves it
        pose.translate(0, 0, 1);
        turnX(bows / 2);
        pose.translate(0, 0, 0.8f);
        part("snake_head", 0, 0, 0);
        float gape = Math.max(at.gives, at.blow <= 0 ? 0 : over(at.blow, 0.08f, 0.2f) * (1 - over(at.blow, 0.28f, 0.42f)));
        tongue(at, gape);
        pose.translate(0, 0, 1);
        turnX(2 + 46 * gape + 14 * at.dead);
        part("snake_jaw", 0, 0, 0);
        pose.popPose();

        float x = 0;
        float z = 14 - 4 * ready;
        float before = 180;
        float coil = 180;
        for (int i = 0; i < RINGS; i++) {
            coil += 41 - i * 0.5f;
            float way = Mth.lerp(lying, 180 + at.trail(RING * i) + winds(at, RING * i) * Math.min(1, 0.35f + 0.25f * i) + 24 * ready * Mth.sin(i * 1.3f), coil);
            way = Mth.lerp(lying, before + Mth.clamp(way - before, -38, 38), way);
            before = way;
            float step = i == 0 ? 2 : RING;
            x += Mth.sin(way * Mth.DEG_TO_RAD) * step;
            z += Mth.cos(way * Mth.DEG_TO_RAD) * step;
            pose.pushPose();
            pose.translate(x, i % 2 * APART, z);
            turnY(way + 180);
            float swells = 1 + 0.02f * Mth.sin(at.age * 0.06f + at.seed - i * 0.3f);
            pose.scale(swells, swells, 1);
            part(i == RINGS - 1 ? "snake_tip" : i > 6 ? "snake_thin" : "snake_body", 0, 0, 0);
            pose.popPose();
        }
    }

    /** The way of its body that far behind its head, in degrees. */
    private static float winds(BeastPose at, float behind) {
        return WINDS * Mth.sin((at.went - behind) / WAVE * Mth.TWO_PI);
    }

    /** It smells the air: its tongue goes out, up and down a few times, and back in. */
    private void tongue(BeastPose at, float gape) {
        float t = at.sometimes(at.isAngry ? 34 : 62, 16, 0.75f, 2);
        float out = at.dead > 0.5f ? 0.7f : Mth.sin(Mth.PI * t) * (1 - gape);
        if (out <= 0.02f) {
            return;
        }
        pose.pushPose();
        pose.translate(0, 0.2f, 5 + 10 * out);
        turnX(at.dead > 0 ? 25 : 24 * Mth.sin(t * Mth.TWO_PI * 3));
        part("snake_tongue", 0, 0, 0);
        pose.popPose();
    }
}
