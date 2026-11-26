package anthony.SuperCraftBrawl.Game.projectile;

import anthony.SuperCraftBrawl.Game.GameInstance;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.util.SegmentBox;
import net.minecraft.server.v1_8_R3.EntityTrackerEntry;
import net.minecraft.server.v1_8_R3.MovingObjectPosition;
import net.minecraft.server.v1_8_R3.Vec3D;
import org.bukkit.Effect;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftFirework;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A bow that shoots fireworks instead of arrows (WitherSkeleton and Firework). The class cancels the arrow its bow
 * would have shot and launches a firework from where the arrow would have started, in the direction it would have gone,
 * and this flies it the way the arrow would have flown (the same speed, drag and drop as EntityArrow in 1.8).
 *
 * A shot only ever ends by hitting a player or the ground (or a wall), exactly where it touches it, and never bursts in
 * the air. What happens then is up to the class, through {@link Impact}. The shot itself is always just removed, so any
 * firework that goes off is one the class launches.
 *
 * One of these lives in each class that shoots and holds only the fireworks of that player. The class calls
 * {@link #tick} every game tick and {@link #clear} when it gets its items.
 */
public final class FireworkShots {

    /** What a shot ends with. The shot is already gone when these are called. */
    public interface Impact {
        /** It hit this player. */
        void onPlayerHit(Player target, double damage);

        /** It hit the ground or a wall at this point. */
        void onGround(Location at, double damage);
    }

    /** The firework flies at this share of the speed the arrow would have had: all of it, so it flies like an arrow. */
    private static final double SPEED = 1.0;
    /** How much it is pulled down each tick, and how much of its speed it keeps: what an arrow has in the air. */
    private static final double GRAVITY = 0.05;
    private static final double DRAG = 0.99;
    /**
     * It only ends by hitting a player or the ground. One that has been flying this long (5 seconds) is taken away
     * without a burst, so a shot that can never land, over the void say, does not stay.
     */
    private static final int MAX_TICKS = 100;
    /** How far around a player's body still counts as hitting them. */
    private static final double HIT_MARGIN = 0.3;
    /** Landing blast, as it was for the arrow. */
    private static final double BLAST_RANGE_HORIZONTAL = 2.5;
    private static final double BLAST_RANGE_VERTICAL = 2.0;
    /**
     * A firework in flight changes its own speed every tick on the server (x and z times 1.15, y plus 0.04, then it
     * moves), so the speed that is set each tick is worked backwards from where the shot should end up.
     */
    private static final double SERVER_ACCELERATION = 1.15;
    private static final double SERVER_RISE = 0.04;

    /** A firework in flight. */
    private static final class Shot {
        final Firework firework;
        /** Blocks per tick: how far it moves the coming tick. Slowed and pulled down after each one. */
        final Vector velocity;
        /** What the class asked to be told when it ends, if it wants it to be different for each shot. */
        final double damage;
        int ticks;

        Shot(Firework firework, Vector velocity, double damage) {
            this.firework = firework;
            this.velocity = velocity;
            this.damage = damage;
        }
    }

    private final BaseClass owner;
    private final GameInstance instance;
    private final Player shooter;
    private final FireworkEffect carrierEffect;
    private final Impact impact;
    private final List<Shot> shots = new ArrayList<>();

    /**
     * @param carrierEffect  what the firework in flight carries. It is never seen, since the shot is removed and not
     *                       burst, but the firework needs something
     */
    public FireworkShots(BaseClass owner, GameInstance instance, Player shooter, FireworkEffect carrierEffect,
                         Impact impact) {
        this.owner = owner;
        this.instance = instance;
        this.shooter = shooter;
        this.carrierEffect = carrierEffect;
        this.impact = impact;
    }

    /**
     * @param start          where the arrow would have started
     * @param arrowVelocity  the arrow's velocity at the start, which the draw of the bow decides
     * @param damage         handed back to the {@link Impact} when it ends
     */
    public void launch(Location start, Vector arrowVelocity, double damage) {
        Vector velocity = arrowVelocity.clone().multiply(SPEED);

        Firework firework = (Firework) start.getWorld().spawnEntity(start, EntityType.FIREWORK);
        FireworkMeta meta = firework.getFireworkMeta();
        meta.setPower(0);
        meta.addEffect(carrierEffect);
        firework.setFireworkMeta(meta);

        // The flight is ours to end, so it must never burst by itself in the air. Only a little later than our own
        // limit, in case the class stops ticking this
        ((CraftFirework) firework).getHandle().expectedLifespan = MAX_TICKS + 20;
        updateEveryTick(firework);

        // It starts moving on the first tick, which pushes it
        shots.add(new Shot(firework, velocity, damage));
    }

    /** Flies every shot one tick. */
    public void tick() {
        if (shots.isEmpty()) return;

        for (Iterator<Shot> it = shots.iterator(); it.hasNext(); ) {
            if (!advance(it.next())) it.remove();
        }
    }

    /** Takes every shot in flight away without anything happening. */
    public void clear() {
        for (Shot shot : shots) shot.firework.remove();
        shots.clear();
    }

    /** The big explosion everyone in the game sees where a shot lands. */
    public void explosionEffect(Location at) {
        for (Player gamePlayer : instance.players)
            gamePlayer.playEffect(at, Effect.EXPLOSION_HUGE, 1);
    }

    /** The players the landing blast reaches: whose body touches the box around the point (what getNearbyEntities does). */
    public List<Player> playersNear(Location at) {
        List<Player> near = new ArrayList<>();
        for (Player target : new ArrayList<>(instance.players)) {
            if (target.getWorld() != at.getWorld() || owner.checkIfDead(target, instance)) continue;

            Location l = target.getLocation();
            boolean touches = Math.abs(l.getX() - at.getX()) < BLAST_RANGE_HORIZONTAL + 0.3
                    && Math.abs(l.getZ() - at.getZ()) < BLAST_RANGE_HORIZONTAL + 0.3
                    && l.getY() < at.getY() + BLAST_RANGE_VERTICAL
                    && l.getY() + 1.8 > at.getY() - BLAST_RANGE_VERTICAL;
            if (touches) near.add(target);
        }
        return near;
    }

    /** Whether this player is on the shooter's team in Duos. */
    public boolean isTeammate(Player other) {
        return instance.duosMap != null && instance.team.get(other) != null
                && instance.team.get(other).equals(instance.team.get(shooter));
    }

    /** The server only tells players where a firework is every 10 ticks, which would make a shot jump instead of fly. */
    private void updateEveryTick(Firework firework) {
        try {
            EntityTrackerEntry entry = ((CraftWorld) firework.getWorld()).getHandle().tracker.trackedEntities
                    .get(firework.getEntityId());
            if (entry != null) entry.c = 1;
        } catch (Throwable ignored) {
            // It still flies, only with a jump every 10 ticks
        }
    }

    /** Sets its speed so that the server's own firework physics move it by exactly the shot's velocity this tick. */
    private void push(Shot shot) {
        Vector v = shot.velocity;
        shot.firework.setVelocity(new Vector(v.getX() / SERVER_ACCELERATION,
                v.getY() - SERVER_RISE, v.getZ() / SERVER_ACCELERATION));
    }

    /**
     * One tick of a shot. The path it is about to fly is checked for players and blocks first, so it ends right where
     * it touches one instead of sliding along the ground for a tick. Returns whether it still flies.
     */
    private boolean advance(Shot shot) {
        Firework firework = shot.firework;
        if (!firework.isValid()) return false; // Gone with its world

        Location now = firework.getLocation();
        World world = now.getWorld();

        // The server stopped it against something the look ahead did not see, a corner it only grazes
        if (shot.ticks > 0 && ((CraftEntity) firework).getHandle().positionChanged) {
            firework.remove();
            impact.onGround(now, shot.damage);
            return false;
        }

        // It never bursts in the air: one that has not landed by now just goes
        if (++shot.ticks > MAX_TICKS || now.getY() < 0) {
            firework.remove();
            return false;
        }

        // It moves by its velocity this coming tick, then slows down and drops, like an arrow (EntityArrow moves first)
        Vector from = now.toVector();
        Vector to = from.clone().add(shot.velocity);

        PlayerHit playerHit = firstPlayerHit(world, from, to);
        Vector blockHit = firstBlockHit(world, from, to);
        double length = shot.velocity.length();

        // Whichever is in the way first
        if (playerHit != null && (blockHit == null || playerHit.touch * length <= blockHit.distance(from))) {
            firework.remove();
            impact.onPlayerHit(playerHit.player, shot.damage);
            return false;
        }
        if (blockHit != null) {
            firework.remove();
            impact.onGround(new Location(world, blockHit.getX(), blockHit.getY(), blockHit.getZ()), shot.damage);
            return false;
        }

        push(shot);
        shot.velocity.multiply(DRAG);
        shot.velocity.setY(shot.velocity.getY() - GRAVITY);
        return true;
    }

    /** The first block on the path, as the point where it is touched, or null. */
    private Vector firstBlockHit(World world, Vector from, Vector to) {
        MovingObjectPosition hit = ((CraftWorld) world).getHandle().rayTrace(
                new Vec3D(from.getX(), from.getY(), from.getZ()), new Vec3D(to.getX(), to.getY(), to.getZ()),
                false, true, false); // Not water, and blocks that can be flown through (grass) are no hit
        if (hit == null || hit.pos == null) return null;
        return new Vector(hit.pos.a, hit.pos.b, hit.pos.c);
    }

    private static final class PlayerHit {
        final Player player;
        /** How far along the path (0 to 1) it touches them. */
        final double touch;

        PlayerHit(Player player, double touch) {
            this.player = player;
            this.touch = touch;
        }
    }

    /** The player the path goes through first, or null. Teammates in Duos are flown through, like the shooter. */
    private PlayerHit firstPlayerHit(World world, Vector from, Vector to) {
        PlayerHit closest = null;

        for (Player candidate : instance.players) {
            if (candidate == shooter || candidate.getWorld() != world || owner.checkIfDead(candidate, instance)
                    || isTeammate(candidate))
                continue;

            Location l = candidate.getLocation();
            Vector min = new Vector(l.getX() - 0.3 - HIT_MARGIN, l.getY() - HIT_MARGIN, l.getZ() - 0.3 - HIT_MARGIN);
            Vector max = new Vector(l.getX() + 0.3 + HIT_MARGIN, l.getY() + 1.8 + HIT_MARGIN, l.getZ() + 0.3 + HIT_MARGIN);

            double touch = SegmentBox.firstTouch(from, to, min, max);
            if (touch >= 0 && (closest == null || touch < closest.touch)) closest = new PlayerHit(candidate, touch);
        }
        return closest;
    }
}
