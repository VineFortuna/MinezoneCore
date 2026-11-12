package anthony.SuperCraftBrawl.cosmetics;

import anthony.SuperCraftBrawl.Core;
import net.minecraft.server.v1_8_R3.EnumParticle;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Snowball;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BlockIterator;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * What the Paintball Gun does. A paintball leaves a trail of colored dust while it flies, and where
 * it hits a surface it paints a splat on that surface: a compact, irregular blob that spreads out over
 * a few ticks, with a few nubs of a second color along its edge and drips running down when it hits a
 * wall. The splat follows the surface (up steps, down steps, around corners) and is always one
 * connected piece. Everything painted turns back to its original block after a few seconds.
 * <p>
 * Nothing here outlives its paintball: a flying ball is only tracked until it hits (or disappears),
 * and every painted block is remembered only until it is restored.
 */
public class PaintSplatter {

    /** How long the paint stays before the blocks turn back. */
    private static final long REVERT_TICKS = 20L * 5;

    /** Bright colors only: white, grays, black, brown and dark green don't read as paint. */
    private static final DyeColor[] PALETTE = {
            DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.LIGHT_BLUE,
            DyeColor.CYAN, DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK
    };

    /** A paintball in flight: the colors it will paint with, and its particle trail. */
    public static final class Shot {
        final DyeColor color;
        final DyeColor accent;
        BukkitTask trail;
        /** Which way it was last seen flying, in case its velocity is already gone when it hits. */
        Vector direction;

        Shot(DyeColor color, DyeColor accent, Vector direction) {
            this.color = color;
            this.accent = accent;
            this.direction = direction;
        }
    }

    /** What a painted block used to be, and which splat last painted it. */
    private static final class Painted {
        final Material type;
        final byte data;
        int owner;

        Painted(Material type, byte data, int owner) {
            this.type = type;
            this.data = data;
            this.owner = owner;
        }
    }

    /** BLOB: the main splat. DOT: a nub of the second color on its edge. DRIP: paint running down a wall. */
    enum Kind {BLOB, DOT, DRIP}

    /** How far a splat can reach from the block that was hit, in blocks along the surface. */
    static final int SIZE = 4;

    /** One block of a splat, as an offset along the surface from the block that was hit. */
    static final class Cell {
        final int du;
        final int dv;
        final Kind kind;
        /** Ticks after the impact that this block gets painted, so the splat spreads outwards. */
        final int delay;

        Cell(int du, int dv, Kind kind, int delay) {
            this.du = du;
            this.dv = dv;
            this.kind = kind;
            this.delay = delay;
        }
    }

    private final Core main;
    private final Random random = new Random();
    private final Map<UUID, Shot> flying = new HashMap<>();
    private final Map<Block, Painted> painted = new HashMap<>();
    private int nextSplatId = 1;

    public PaintSplatter(Core main) {
        this.main = main;
    }

    // ---------------------------------------------------------------- flight

    /** Starts tracking a freshly fired paintball: picks its colors and gives it a colored trail. */
    public void launch(final Snowball ball) {
        DyeColor color = PALETTE[random.nextInt(PALETTE.length)];
        DyeColor accent = color;
        while (accent == color)
            accent = PALETTE[random.nextInt(PALETTE.length)];

        final UUID id = ball.getUniqueId();
        final Shot shot = new Shot(color, accent, ball.getVelocity());
        flying.put(id, shot);

        final Color dust = color.getColor();
        shot.trail = new BukkitRunnable() {
            private int ticks = 0;

            @Override
            public void run() {
                // A ball that despawned without hitting anything must not stay tracked
                if (!ball.isValid() || ++ticks > 100) {
                    endShot(id);
                    return;
                }
                Vector velocity = ball.getVelocity();
                if (velocity.lengthSquared() > 1.0E-4)
                    shot.direction = velocity;
                ParticleHelper.dust(ball.getLocation(), dust.getRed(), dust.getGreen(), dust.getBlue());
            }
        }.runTaskTimer(main, 1L, 1L);
    }

    /** Stops tracking this ball. Returns its colors, or null if it was not one of ours. */
    public Shot endShot(Snowball ball) {
        return endShot(ball.getUniqueId());
    }

    private Shot endShot(UUID id) {
        Shot shot = flying.remove(id);
        if (shot != null && shot.trail != null)
            shot.trail.cancel();
        return shot;
    }

    // ---------------------------------------------------------------- the splat

    /** Paints a splat where this ball hit. Call endShot() first to get the shot. */
    public void splat(Snowball ball, Shot shot) {
        World world = ball.getWorld();
        if (world != main.getLobbyWorld())
            return;

        // The ball is still just before the surface when the hit event fires, so follow its path to
        // find the block it is about to hit and which side of it faces us.
        Vector direction = ball.getVelocity();
        if (direction.lengthSquared() < 1.0E-4)
            direction = shot.direction.clone();
        if (direction.lengthSquared() < 1.0E-4)
            return;
        direction.normalize();

        Block hit = null;
        BlockFace face = null;
        try {
            BlockIterator path = new BlockIterator(world, ball.getLocation().toVector(), direction, 0.0, 3);
            Block previous = null;
            while (path.hasNext()) {
                Block block = path.next();
                if (block.getType().isSolid()) {
                    hit = block;
                    face = previous == null ? null : block.getFace(previous);
                    break;
                }
                previous = block;
            }
        } catch (IllegalStateException e) {
            return;
        }
        if (hit == null)
            return;
        if (face == null)
            face = facing(direction);

        impactEffects(hit, face, shot.color);

        // Group the blocks by when they get painted, so the splat spreads outwards
        Map<Integer, List<Block>> blobWaves = new LinkedHashMap<>();
        Map<Integer, List<Block>> dotWaves = new LinkedHashMap<>();
        int lastDelay = 0;
        for (Planned planned : plan(hit, face)) {
            Map<Integer, List<Block>> waves = planned.cell.kind == Kind.DOT ? dotWaves : blobWaves;
            List<Block> wave = waves.get(planned.cell.delay);
            if (wave == null) {
                wave = new ArrayList<>();
                waves.put(planned.cell.delay, wave);
            }
            wave.add(planned.block);
            lastDelay = Math.max(lastDelay, planned.cell.delay);
        }

        final int splatId = nextSplatId++;
        final List<Block> mine = new ArrayList<>();
        schedulePaint(blobWaves, shot.color, splatId, mine);
        schedulePaint(dotWaves, shot.accent, splatId, mine);

        // Everything this splat painted turns back a few seconds after the last block went on
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Block block : mine)
                    restore(block, splatId);
            }
        }.runTaskLater(main, lastDelay + REVERT_TICKS);
    }

    /** One block a splat will paint, and which part of the splat it is. */
    static final class Planned {
        final Block block;
        final Cell cell;

        Planned(Block block, Cell cell) {
            this.block = block;
            this.cell = cell;
        }
    }

    /**
     * Works out which blocks a splat paints, without changing anything. Starting at the block that was
     * hit it spreads out one step at a time along the surface, following the ground up and down (steps,
     * slabs, corners), so the splat hugs the terrain. Paint only ever spreads from a block that was
     * painted, so the splat is always one connected piece: a block that cannot be painted (a chest, a
     * flower bed) is just a gap, and nothing past it is reached except by going around it.
     */
    List<Planned> plan(Block hit, BlockFace face) {
        // The splat lies in the plane of the hit face: u runs across it, v runs "up" it
        int ux, uy, uz, vx, vy, vz;
        switch (face) {
            case UP:
            case DOWN:
                ux = 1; uy = 0; uz = 0; vx = 0; vy = 0; vz = 1;
                break;
            case NORTH:
            case SOUTH:
                ux = 1; uy = 0; uz = 0; vx = 0; vy = 1; vz = 0;
                break;
            default: // EAST, WEST
                ux = 0; uy = 0; uz = 1; vx = 0; vy = 1; vz = 0;
                break;
        }
        boolean wall = face != BlockFace.UP && face != BlockFace.DOWN;
        boolean floor = face == BlockFace.UP;

        Cell[][] grid = new Cell[2 * SIZE + 1][2 * SIZE + 1];
        for (Cell cell : shape(wall, floor, random))
            grid[cell.du + SIZE][cell.dv + SIZE] = cell;

        Map<Cell, Block> reached = new HashMap<>();
        Deque<Cell> queue = new ArrayDeque<>();
        int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        // Only blocks that can really be painted are ever queued, so the start must be one too. If the
        // block that was hit can't be (a chest, a block under a flower), start from a paintable
        // neighbor instead, so the paintball still does something.
        Block start = hit;
        if (!isSurface(hit, face)) {
            start = null;
            for (int[] step : steps) {
                start = follow(hit, step[0] * ux + step[1] * vx, step[0] * uy + step[1] * vy,
                        step[0] * uz + step[1] * vz, face);
                if (start != null)
                    break;
            }
            if (start == null)
                return new ArrayList<>();
        }

        Cell origin = grid[SIZE][SIZE];
        reached.put(origin, start);
        queue.add(origin);

        List<Planned> plan = new ArrayList<>();
        Set<Block> planned = new HashSet<>();

        while (!queue.isEmpty()) {
            Cell cell = queue.poll();
            Block block = reached.get(cell);

            if (planned.add(block))
                plan.add(new Planned(block, cell));

            for (int[] step : steps) {
                int nu = cell.du + step[0];
                int nv = cell.dv + step[1];
                if (Math.abs(nu) > SIZE || Math.abs(nv) > SIZE)
                    continue;

                Cell next = grid[nu + SIZE][nv + SIZE];
                if (next == null || reached.containsKey(next))
                    continue;

                Block target = follow(block, step[0] * ux + step[1] * vx, step[0] * uy + step[1] * vy,
                        step[0] * uz + step[1] * vz, face);
                if (target == null)
                    continue; // nothing to paint there: a gap. It may still be reached from another side.

                reached.put(next, target);
                queue.add(next);
            }
        }
        return plan;
    }

    /**
     * The block one step along the surface from this one: the one right next to it, or the one a step
     * up (in front of it) or a step down (behind it) if the surface changes height there. Null if
     * there is nothing paintable there.
     */
    private Block follow(Block from, int dx, int dy, int dz, BlockFace face) {
        Block flat = from.getRelative(dx, dy, dz);
        if (isSurface(flat, face))
            return flat;

        Block stepUp = flat.getRelative(face);
        if (isSurface(stepUp, face))
            return stepUp;

        Block stepDown = flat.getRelative(face.getOppositeFace());
        if (isSurface(stepDown, face))
            return stepDown;

        return null; // nothing to paint here
    }

    private void schedulePaint(Map<Integer, List<Block>> waves, final DyeColor color, final int splatId,
                               final List<Block> mine) {
        for (Map.Entry<Integer, List<Block>> entry : waves.entrySet()) {
            final List<Block> blocks = entry.getValue();
            Runnable paint = new Runnable() {
                @Override
                public void run() {
                    for (Block block : blocks) {
                        paint(block, color, splatId);
                        mine.add(block);
                    }
                }
            };

            if (entry.getKey() <= 0)
                paint.run();
            else
                runLater(paint, entry.getKey());
        }
    }

    private void runLater(final Runnable task, long delay) {
        new BukkitRunnable() {
            @Override
            public void run() {
                task.run();
            }
        }.runTaskLater(main, delay);
    }

    /** A dust burst and a squelch where the ball landed. */
    private void impactEffects(Block hit, BlockFace face, DyeColor color) {
        Location at = hit.getLocation().add(0.5 + face.getModX() * 0.55, 0.5 + face.getModY() * 0.55,
                0.5 + face.getModZ() * 0.55);
        at.getWorld().playSound(at, Sound.SLIME_WALK2, 1f, 1.3f);

        Color dust = color.getColor();
        for (int i = 0; i < 18; i++) {
            Location point = at.clone().add((random.nextDouble() - 0.5) * 1.2, (random.nextDouble() - 0.5) * 1.2,
                    (random.nextDouble() - 0.5) * 1.2);
            ParticleHelper.dust(point, dust.getRed(), dust.getGreen(), dust.getBlue());
        }
    }

    // ---------------------------------------------------------------- painting

    @SuppressWarnings("deprecation")
    private void paint(Block block, DyeColor color, int splatId) {
        Painted existing = painted.get(block);
        if (existing == null)
            painted.put(block, new Painted(block.getType(), block.getData(), splatId));
        else
            existing.owner = splatId; // painted over: this splat now owns the block and restores it

        // No physics, so nothing next to the block reacts to it changing
        block.setTypeIdAndData(Material.WOOL.getId(), color.getWoolData(), false);
    }

    @SuppressWarnings("deprecation")
    private void restore(Block block, int splatId) {
        Painted original = painted.get(block);
        // Skip blocks a later splat painted over: that splat puts them back
        if (original == null || original.owner != splatId)
            return;

        painted.remove(block);
        block.setTypeIdAndData(original.type.getId(), original.data, false);
    }

    /** Puts every painted block back and stops every trail. Call when the plugin shuts down. */
    @SuppressWarnings("deprecation")
    public void shutdown() {
        for (Map.Entry<Block, Painted> entry : painted.entrySet())
            entry.getKey().setTypeIdAndData(entry.getValue().type.getId(), entry.getValue().data, false);
        painted.clear();

        for (Shot shot : flying.values()) {
            if (shot.trail != null)
                shot.trail.cancel();
        }
        flying.clear();
    }

    /** Only blocks whose face we can see: a full solid block with nothing solid in front of it. */
    private boolean isSurface(Block block, BlockFace face) {
        if (!isPaintable(block))
            return false;
        if (block.getRelative(face).getType().isOccluding())
            return false;

        // Don't pull the ground out from under a plant or similar
        Material above = block.getRelative(BlockFace.UP).getType();
        return above.isSolid() || above == Material.AIR || above == Material.TORCH;
    }

    private boolean isPaintable(Block block) {
        Material type = block.getType();

        // Full opaque cubes, plus stairs and slabs (they turn into plain blocks for a few seconds).
        // Glass, plants, doors, fences and other odd shapes are left alone.
        if (!type.isOccluding() && !isStairOrSlab(type))
            return false;

        switch (type) {
            case SEA_LANTERN:
            case GLOWSTONE:
            case BEACON:
            case COMMAND:
            case MOB_SPAWNER:
            case NOTE_BLOCK:
            case JUKEBOX:
            case BEDROCK:
            case BARRIER:
            case ENCHANTMENT_TABLE:
            case ENDER_CHEST:
            case BED_BLOCK:
                return false;
            default:
                break;
        }

        // Furnaces, dispensers and the like would lose their contents
        return !(block.getState() instanceof InventoryHolder);
    }

    private static boolean isStairOrSlab(Material type) {
        String name = type.name();
        return name.contains("STAIRS") || name.contains("STEP") || name.contains("SLAB");
    }

    /** The face a ray travelling in this direction runs into: the one opposite its strongest axis. */
    private static BlockFace facing(Vector direction) {
        double ax = Math.abs(direction.getX());
        double ay = Math.abs(direction.getY());
        double az = Math.abs(direction.getZ());
        if (ay >= ax && ay >= az)
            return direction.getY() > 0 ? BlockFace.DOWN : BlockFace.UP;
        if (ax >= az)
            return direction.getX() > 0 ? BlockFace.WEST : BlockFace.EAST;
        return direction.getZ() > 0 ? BlockFace.NORTH : BlockFace.SOUTH;
    }

    // ---------------------------------------------------------------- shape

    /**
     * The blocks of one splat, as offsets from the block that was hit: a small blob with a wobbly
     * edge, a few nubs of the second color on its edge, and (on walls) a couple of short drips
     * hanging from its lower edge. Every block touches another one of the splat, so it is always one
     * piece. No world access, so it can be tried out on its own.
     */
    static List<Cell> shape(boolean wall, boolean floor, Random rng) {
        double phaseA = rng.nextDouble() * 2 * Math.PI;
        double phaseB = rng.nextDouble() * 2 * Math.PI;
        double base = 1.3 + rng.nextDouble() * 0.3;
        double wobbleA = 0.25 + rng.nextDouble() * 0.2;
        double wobbleB = 0.15 + rng.nextDouble() * 0.15;
        double nubChance = floor ? 0.4 : 0.3;

        int width = 2 * SIZE + 1;
        double[][] edge = new double[width][width];
        boolean[][] inside = new boolean[width][width];

        for (int du = -SIZE; du <= SIZE; du++) {
            for (int dv = -SIZE; dv <= SIZE; dv++) {
                double distance = Math.sqrt(du * du + dv * dv);
                double angle = Math.atan2(dv, du);
                double reach = base + wobbleA * Math.sin(2 * angle + phaseA) + wobbleB * Math.sin(3 * angle + phaseB);
                edge[du + SIZE][dv + SIZE] = reach;
                inside[du + SIZE][dv + SIZE] = distance <= reach || (du == 0 && dv == 0);
            }
        }

        // Keep only what joins up with the middle block, so the blob can't leave stray pieces
        boolean[][] joined = new boolean[width][width];
        Deque<int[]> open = new ArrayDeque<>();
        joined[SIZE][SIZE] = true;
        open.add(new int[]{SIZE, SIZE});
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            int[] at = open.poll();
            for (int[] step : around) {
                int x = at[0] + step[0];
                int y = at[1] + step[1];
                if (x < 0 || y < 0 || x >= width || y >= width || joined[x][y] || !inside[x][y])
                    continue;
                joined[x][y] = true;
                open.add(new int[]{x, y});
            }
        }

        Cell[][] grid = new Cell[width][width];
        for (int du = -SIZE; du <= SIZE; du++) {
            for (int dv = -SIZE; dv <= SIZE; dv++) {
                if (!joined[du + SIZE][dv + SIZE])
                    continue;
                double distance = Math.sqrt(du * du + dv * dv);
                grid[du + SIZE][dv + SIZE] = new Cell(du, dv, Kind.BLOB, distance <= 1.2 ? 0 : (distance <= 2.0 ? 1 : 2));
            }
        }

        // Nubs of the second color: only right next to the blob, so they are part of it, not stray dots
        for (int du = -SIZE; du <= SIZE; du++) {
            for (int dv = -SIZE; dv <= SIZE; dv++) {
                int x = du + SIZE;
                int y = dv + SIZE;
                if (joined[x][y])
                    continue;

                boolean touchesBlob = false;
                for (int[] step : around) {
                    int nx = x + step[0];
                    int ny = y + step[1];
                    if (nx >= 0 && ny >= 0 && nx < width && ny < width && joined[nx][ny])
                        touchesBlob = true;
                }
                if (touchesBlob && rng.nextDouble() < nubChance)
                    grid[x][y] = new Cell(du, dv, Kind.DOT, 3);
            }
        }

        if (wall) {
            // Drips: from a few columns of the blob, run paint down just past its lower edge
            List<Integer> columns = new ArrayList<>();
            for (int du = -SIZE; du <= SIZE; du++) {
                for (int dv = -SIZE; dv <= SIZE; dv++) {
                    if (joined[du + SIZE][dv + SIZE]) {
                        columns.add(du);
                        break;
                    }
                }
            }

            int drips = Math.min(columns.size(), 1 + rng.nextInt(3));
            for (int i = 0; i < drips; i++) {
                int du = columns.remove(rng.nextInt(columns.size()));

                int lowest = SIZE;
                for (int dv = -SIZE; dv <= SIZE; dv++) {
                    if (joined[du + SIZE][dv + SIZE]) {
                        lowest = dv;
                        break;
                    }
                }

                int length = 1 + rng.nextInt(2);
                for (int step = 1; step <= length; step++) {
                    int dv = lowest - step;
                    if (dv < -SIZE)
                        break;
                    Cell existing = grid[du + SIZE][dv + SIZE];
                    if (existing == null || existing.kind == Kind.DOT)
                        grid[du + SIZE][dv + SIZE] = new Cell(du, dv, Kind.DRIP, 3 + step);
                }
            }
        }

        List<Cell> cells = new ArrayList<>();
        for (Cell[] column : grid) {
            for (Cell cell : column) {
                if (cell != null)
                    cells.add(cell);
            }
        }
        return cells;
    }
}
