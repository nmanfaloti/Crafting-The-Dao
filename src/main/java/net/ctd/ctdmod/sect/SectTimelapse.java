package net.ctd.ctdmod.sect;

import static net.ctd.ctdmod.sect.Grid.N;
import static net.ctd.ctdmod.sect.Grid.SIZE;
import static net.ctd.ctdmod.sect.Grid.at;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;

/** Fait grandir une secte sous les yeux du joueur : lit le terrain, calcule dans un fil à part, pose les blocs petit à petit. */
final class SectTimelapse {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("ctdmod_sect", Comparator.comparingLong(ChunkPos::toLong));
    /** Pas de mise à jour des voisins ni d'objets lâchés. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final long BUDGET = 14_000_000L;
    private static final int CHUNKS = N / 16;

    private enum Phase { WAITING, READING, GROWING, ERASING }

    /** Une étape du calcul, prête à être posée. */
    private record Step(String text, SectPainter.Change change, double day, int rank, int people, float x, float z, float radius, int[] ring, String report, boolean last) {}

    private final ServerLevel level;
    private final BlockPos origin;
    private final String type;
    private final int minX, minZ;
    private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Secte"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private final ArrayBlockingQueue<Step> queue = new ArrayBlockingQueue<>(4);
    private final Int2ObjectLinkedOpenHashMap<BlockState> originals = new Int2ObjectLinkedOpenHashMap<>();
    private final List<BlockState> states = new ArrayList<>();
    private final IntArrayList shapes = new IntArrayList();

    private Phase phase = Phase.WAITING;
    private boolean paused, marks = true, built, finished, ticketed;
    private volatile boolean closed;
    private volatile String error;
    private int chunk, cursor, shapeCursor, eraseCursor, wait, interval = 20;
    private int[] height, waterTop, canopy, under, below, eraseKeys;
    private boolean[] water, trunk;
    private String[] surface;
    private String wood = "oak", status = "La secte n'a pas encore commencé à grandir.";
    private Step step;
    private SectPayload mark;
    private SectGrowth growth;
    private SectPainter painter;

    SectTimelapse(ServerLevel level, BlockPos origin, String type) {
        this.level = level; this.origin = origin; this.type = type;
        minX = (origin.getX() - N / 2 >> 4) << 4; minZ = (origin.getZ() - N / 2 >> 4) << 4;
        int[] ring = new int[SectPayload.POINTS];
        java.util.Arrays.fill(ring, origin.getY());
        mark = new SectPayload(origin, origin.getX() + .5f, origin.getY(), origin.getZ() + .5f, 0, ring);
        send();
    }

    boolean hasBuilt() { return built || phase != Phase.WAITING; }

    // ------------------------------------------------------------------ commandes

    Component start(double seconds) {
        interval = (int) Math.max(1, Math.round(seconds * 20));
        paused = false;
        if (phase == Phase.WAITING) {
            phase = Phase.READING;
            height = new int[SIZE]; waterTop = new int[SIZE]; canopy = new int[SIZE]; under = new int[SIZE]; below = new int[SIZE]; water = new boolean[SIZE]; trunk = new boolean[SIZE]; surface = new String[SIZE];
            for (ServerPlayer p : level.players()) bar.addPlayer(p);
            return Component.literal("La secte lit le terrain, puis elle commence à grandir.");
        }
        return Component.literal(finished ? "La secte a déjà fini de grandir." : "Vitesse changée : une étape toutes les " + seconds + " s au minimum.");
    }

    Component pause() { paused = !paused; return Component.literal(paused ? "Time-lapse en pause." : "Time-lapse repris."); }

    Component decline() {
        if (!finished || growth == null) return Component.literal("Attends d'abord la fin du time-lapse.");
        finished = false;
        think(true);
        return Component.literal("La veine d'énergie s'épuise.");
    }

    Component status() { return Component.literal(status); }

    Component toggleMarks() { marks = !marks; send(); return Component.literal(marks ? "Repères affichés." : "Repères cachés."); }

    Component erase() {
        closed = true;
        queue.clear();
        step = null; shapes.clear(); shapeCursor = 0; cursor = 0; eraseCursor = 0;
        eraseKeys = originals.keySet().toIntArray();
        java.util.Arrays.sort(eraseKeys);
        phase = Phase.ERASING;
        bar.setName(Component.literal("Le terrain d'origine revient"));
        return Component.literal("La secte s'efface.");
    }

    void close() {
        closed = true;
        queue.clear();
        bar.removeAllPlayers();
        tickets(false);
        PacketDistributor.sendToAllPlayers(new SectPayload(origin, 0, 0, 0, 0, new int[0]));
    }

    void show(ServerPlayer player) {
        if (marks) PacketDistributor.sendToPlayer(player, mark);
        if (phase != Phase.WAITING && player.level() == level) bar.addPlayer(player);
    }

    private void send() { PacketDistributor.sendToPlayersInDimension(level, marks ? mark : new SectPayload(origin, 0, 0, 0, 0, new int[0])); }

    // ------------------------------------------------------------------ avancement

    /** Vrai quand la secte est complètement effacée. */
    boolean tick() {
        if (error != null) { announce(error); error = null; finished = true; bar.removeAllPlayers(); tickets(false); if (!built) { phase = Phase.WAITING; closed = false; } }
        long end = System.nanoTime() + BUDGET;
        switch (phase) {
            case READING -> read(end);
            case GROWING -> { if (!paused) grow(end); }
            case ERASING -> { if (restore(end)) { announce("Le terrain d'origine est revenu."); close(); return true; } }
            default -> {}
        }
        return false;
    }

    private void announce(String text) { for (ServerPlayer p : level.players()) p.sendSystemMessage(Component.literal(text)); }

    private void tickets(boolean add) {
        if (add == ticketed) return;
        ticketed = add;
        for (int i = 0; i < CHUNKS * CHUNKS; i++) {
            ChunkPos p = new ChunkPos((minX >> 4) + i / CHUNKS, (minZ >> 4) + i % CHUNKS);
            if (add) level.getChunkSource().addRegionTicket(TICKET, p, 0, p); else level.getChunkSource().removeRegionTicket(TICKET, p, 0, p);
        }
        chunk = 0;
    }

    /** Lit le sol, l'eau et les arbres, morceau par morceau. */
    private void read(long end) {
        if (!ticketed) tickets(true);
        while (chunk < CHUNKS * CHUNKS) {
            ChunkPos p = new ChunkPos((minX >> 4) + chunk / CHUNKS, (minZ >> 4) + chunk % CHUNKS);
            LevelChunk c = level.getChunkSource().getChunkNow(p.x, p.z);
            if (c == null) break;                                           // le jeu crée encore ce morceau de monde
            chunk++;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int i = at(p.getMinBlockX() - minX + x, p.getMinBlockZ() - minZ + z), y = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                canopy[i] = y;
                pos.set(p.getMinBlockX() + x, y, p.getMinBlockZ() + z);
                BlockState s = c.getBlockState(pos);
                while (y > level.getMinBuildHeight() && !ground(s, pos, c)) {
                    if (!water[i] && !s.getFluidState().isEmpty()) { water[i] = true; waterTop[i] = y; }
                    trunk[i] = s.is(BlockTags.LOGS) || s.is(Blocks.MUSHROOM_STEM);     // la dernière valeur : juste au-dessus du sol
                    pos.setY(--y);
                    s = c.getBlockState(pos);
                }
                height[i] = y;
                hollow(c, pos, i, y, level.getMinBuildHeight());
                pos.setY(y);
                surface[i] = s.is(Blocks.DIRT_PATH) || s.is(Blocks.FARMLAND) || !s.isCollisionShapeFullBlock(c, pos) ? "minecraft:grass_block" : BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
            }
            if (System.nanoTime() > end) break;
        }
        bar.setName(Component.literal("Lecture du terrain"));
        bar.setProgress(chunk / (float) (CHUNKS * CHUNKS));
        if (chunk < CHUNKS * CHUNKS) return;
        float heat = level.getBiome(origin).value().getBaseTemperature();
        wood = type.equals("lotus_eau") ? "birch" : heat < .4f ? "spruce" : "oak";
        phase = Phase.GROWING;
        bar.setName(Component.literal("La secte choisit sa place"));
        think(false);
    }

    /** Cherche un vide sous la roche du dessus : un surplomb, une arche ou un rocher en l'air. */
    private void hollow(LevelChunk c, BlockPos.MutableBlockPos pos, int i, int top, int floor) {
        under[i] = Integer.MIN_VALUE;
        int y = top;
        while (y > floor && y > top - 40 && ground(c.getBlockState(pos.setY(y)), pos, c)) y--;
        if (y <= floor || y <= top - 40) return;
        int low = y + 1;
        while (y > floor && y > low - 160 && !ground(c.getBlockState(pos.setY(y)), pos, c)) y--;
        if (low - y < 3) return;                                            // une fente, pas un vide
        under[i] = low; below[i] = y;
    }

    private static boolean ground(BlockState s, BlockPos pos, LevelChunk c) {
        return !s.isAir() && s.getFluidState().isEmpty() && !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES) && !s.canBeReplaced() && !s.getCollisionShape(c, pos).isEmpty()
                && !s.is(Blocks.BROWN_MUSHROOM_BLOCK) && !s.is(Blocks.RED_MUSHROOM_BLOCK) && !s.is(Blocks.MUSHROOM_STEM) && !s.is(Blocks.BAMBOO) && !s.is(Blocks.CACTUS);
    }

    /** Lance le calcul. Il attend tout seul quand la pose a quatre étapes de retard. */
    private void think(boolean decline) {
        Thread thread = new Thread(() -> {
            try {
                if (!decline) {
                    growth = new SectGrowth(SectData.get(), type, origin.asLong(), origin.getX() - minX, origin.getZ() - minZ, height, water, waterTop);
                    painter = new SectPainter(growth, canopy, surface, wood, trunk, under, below);
                    if (!growth.found()) { error = "Pas assez de place plate ici pour une secte. Essaie un autre endroit, avec /ctd secte centre"; return; }
                    if (!offer("Le grand hall et le portail sont fondés", false)) return;
                    growth.live(growth.day + 420, 24, this::advance);
                } else {
                    growth.flux = .3;
                    growth.live(growth.day + 60, 99, this::advance);
                    growth.flux = 1;
                }
                for (String isle; !decline && !closed && (isle = painter.raise()) != null; ) if (!offer("Dernier palier : " + isle, false)) return;
                if (!closed) offer(decline ? "La secte a décliné" : "La secte a fini de grandir", true);
            } catch (Throwable t) {
                CTDMod.LOGGER.error("Croissance de la secte", t);
                error = "La croissance s'est arrêtée à cause d'une erreur : " + t;
            }
        }, "ctdmod-secte");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    private boolean advance(String action, String title, int rank) {
        if (closed) return false;
        String text = switch (action) {
            case "neuf" -> "Nouveau : " + title;
            case "agrandir" -> "Agrandi : " + title;
            case "demenager" -> "Déménagé : " + title;
            case "annexe" -> "Ajouté : " + title;
            case "reparer" -> "Réparé : " + title;
            case "ruine" -> "En ruine : " + title;
            case "muraille" -> title;
            default -> null;
        };
        return text == null || offer(text, false);
    }

    private boolean offer(String text, boolean last) {
        int[] ring = new int[SectPayload.POINTS];
        for (int i = 0; i < ring.length; i++) {
            double a = i * Math.PI * 2 / ring.length;
            ring[i] = floor(growth.centerX + Math.cos(a) * growth.radius, growth.centerZ + Math.sin(a) * growth.radius);
        }
        int people = (int) Math.round(growth.stats.get("disciples") + growth.stats.get("habitants"));
        Step s = new Step(text, painter.update(), growth.day, growth.rank(), people, (float) growth.centerX, (float) growth.centerZ, (float) growth.radius, ring, report(), last);
        try {
            while (!closed) if (queue.offer(s, 200, TimeUnit.MILLISECONDS)) return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    /** L'état de la secte en clair, écrit par le fil de calcul. */
    private String report() {
        String[] zones = {"Coeur", "Anneau interne", "Ville", "Champs"};
        float[] built = growth.density();
        StringBuilder t = new StringBuilder("Jour " + Math.round(growth.day) + ", rang " + growth.rank() + ". " + growth.plots.size() + " bâtiments, " + growth.annexes.size() + " annexes et espaces verts, " + growth.moves + " déménagements.");
        for (int i = 0; i < 4; i++) t.append("\n").append(zones[i]).append(" : ").append(Math.round(built[i] * 100)).append(" % bâti (cible ").append(Math.round(SectGrowth.DENSITY[i][1] * 100)).append(" %, maximum ").append(Math.round(SectGrowth.DENSITY[i][2] * 100)).append(" %)");
        if (!growth.alerts.isEmpty()) t.append("\nAllées et chantiers :");
        growth.alerts.forEach((k, v) -> t.append(" ").append(k).append(" ").append(v).append(" fois ;"));
        return t.toString();
    }

    private int floor(double x, double z) {
        int i = at(Math.max(0, Math.min(N - 1, (int) x)), Math.max(0, Math.min(N - 1, (int) z)));
        return growth.water[i] ? growth.waterTop[i] : growth.road[i] ? growth.roadY[i] : growth.height[i];
    }

    private void grow(long end) {
        wait--;
        if (step == null) {
            if (wait > 0 || (step = queue.poll()) == null) return;
            cursor = 0; shapeCursor = 0; shapes.clear(); wait = interval; built = true;
            List<String> palette = step.change.palette();
            for (int i = states.size(); i < palette.size(); i++) states.add(parse(palette.get(i)));
            status = step.report;
            bar.setName(Component.literal("Jour " + Math.round(step.day) + " · Rang " + step.rank + " · " + step.people + " personnes · " + (step.text.length() > 110 ? step.text.substring(0, 108) + "…" : step.text)));
            bar.setProgress((float) Math.min(1, step.day / 370));
            int y = floorOf(step);
            mark = new SectPayload(origin, minX + step.x + .5f, y, minZ + step.z + .5f, step.radius, step.ring);
            if (marks) send();
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int[] keys = step.change.keys(), blocks = step.change.blocks();
        while (cursor < keys.length) {
            int key = keys[cursor], b = blocks[cursor++];
            pos.set(minX + SectPainter.keyX(key), SectPainter.keyY(key), minZ + SectPainter.keyZ(key));
            if (level.isOutsideBuildHeight(pos)) continue;
            BlockState old = level.getBlockState(pos), next;
            if (b == SectPainter.RESTORE) next = originals.getOrDefault(key, Blocks.AIR.defaultBlockState());
            else { originals.putIfAbsent(key, old); next = states.get(b); }
            if (old != next) level.setBlock(pos, next, FLAGS, 0);
            if (b != SectPainter.RESTORE && next.isAir() && !old.isAir()) seal(pos);
            if (joins(next)) shapes.add(key);
            if ((cursor & 63) == 0 && System.nanoTime() > end) return;
        }
        while (shapeCursor < shapes.size()) {                                 // les escaliers, murets et barrières se raccordent entre eux
            int key = shapes.getInt(shapeCursor++);
            pos.set(minX + SectPainter.keyX(key), SectPainter.keyY(key), minZ + SectPainter.keyZ(key));
            BlockState old = level.getBlockState(pos), next = Block.updateFromNeighbourShapes(old, level, pos);
            if (joins(old) && next != old && !next.isAir()) level.setBlock(pos, next, FLAGS, 0);
            if ((shapeCursor & 63) == 0 && System.nanoTime() > end) return;
        }
        if (step.last) { finished = true; announce(step.text + "."); bar.setProgress(1); }
        step = null;
    }

    private final BlockPos.MutableBlockPos beside = new BlockPos.MutableBlockPos();

    /** On vient de creuser ici : une eau ou une lave voisine se referme d'une berge, sinon elle coulerait sur la secte. L'eau posée par la secte ne compte pas. */
    private void seal(BlockPos pos) {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            if (d == net.minecraft.core.Direction.DOWN) continue;
            beside.setWithOffset(pos, d);
            int x = beside.getX() - minX, z = beside.getZ() - minZ;
            if (!Grid.in(x, z) || level.isOutsideBuildHeight(beside)) continue;
            BlockState s = level.getBlockState(beside);
            if (s.getFluidState().isEmpty()) continue;
            int key = SectPainter.key(x, beside.getY(), z);
            if (originals.containsKey(key)) continue;
            originals.put(key, s);
            boolean open = level.getBlockState(beside.above()).isAir();
            level.setBlock(beside, (open ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE).defaultBlockState(), FLAGS, 0);
        }
    }

    private static int floorOf(Step s) { int y = Integer.MAX_VALUE; for (int r : s.ring) y = Math.min(y, r); return y; }

    private static boolean joins(BlockState s) { return s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock; }

    private static BlockState parse(String text) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (CommandSyntaxException e) {
            CTDMod.LOGGER.warn("Bloc de secte inconnu : {}", text);
            return Blocks.AIR.defaultBlockState();
        }
    }

    private boolean restore(long end) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (eraseCursor < eraseKeys.length) {
            int key = eraseKeys[eraseCursor++];
            pos.set(minX + SectPainter.keyX(key), SectPainter.keyY(key), minZ + SectPainter.keyZ(key));
            level.setBlock(pos, originals.get(key), FLAGS, 0);
            if ((eraseCursor & 63) == 0 && System.nanoTime() > end) break;
        }
        bar.setProgress(1 - eraseCursor / (float) Math.max(1, eraseKeys.length));
        return eraseCursor >= eraseKeys.length;
    }
}
