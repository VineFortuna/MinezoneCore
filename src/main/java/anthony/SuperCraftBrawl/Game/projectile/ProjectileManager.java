package anthony.SuperCraftBrawl.Game.projectile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.craftbukkit.v1_8_R3.CraftWorld;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import anthony.SuperCraftBrawl.Game.GameManager;
import net.minecraft.server.v1_8_R3.AxisAlignedBB;
import xyz.xenondevs.particle.ParticleBuilder;
import xyz.xenondevs.particle.ParticleEffect;

public class ProjectileManager {
	private static double JUMP_DISTANCE = 0.1;
	/** The box of a dropped item, and how far past it a block still counts as hit (the edge of a block it almost misses). */
	private static final double ITEM_HALF_WIDTH = 0.125;
	private static final double ITEM_HEIGHT = 0.25;
	private static final double EDGE_MARGIN = 0.1;
	/** The distance between the spots along its flight that are checked for blocks. */
	private static final double EDGE_CHECK_STEP = 0.25;
	/** A trail has about one particle for each block flown, and never more than this many in a tick. */
	private static final double TRAIL_SPACING = 1.0;
	private static final int TRAIL_MAX_PARTICLES_PER_TICK = 3;
	/** The distance between the particles of one dash of a dashed trail. */
	private static final double TRAIL_DASH_PARTICLE_SPACING = 0.25;

	private GameManager manager;
	private List<BaseProjectile> shotProjectiles = new ArrayList<>();

	public ProjectileManager(GameManager manager) {
		this.manager = manager;

		BukkitRunnable checkCollisions = new BukkitRunnable() {
			@Override
			public void run() {
				checkAllCollision();
			}
		};
		checkCollisions.runTaskTimer(manager.getMain(), 0, 1);
	}

	public boolean isProjectile(Entity entity) {
		for (BaseProjectile proj : shotProjectiles)
			if (proj.getEntity().equals(entity))
				return true;
		return false;
	}

	public void shootProjectile(ItemProjectile itemProj, Location loc, Vector vel) {
		ItemStack itemStack = itemProj.getItem().clone();
		itemProj.lastLoc = loc;
		ItemMeta im = itemStack.getItemMeta();
		im.setDisplayName(UUID.randomUUID().toString());
		itemStack.setItemMeta(im);
		Item item = loc.getWorld().dropItem(loc, itemStack);
		item.setVelocity(vel);
		itemProj.setEntity(item);
		shotProjectiles.add(itemProj);
	}

	public void checkAllCollision() {
		List<BaseProjectile> projectilesToRemove = new ArrayList<>();
		for (BaseProjectile baseProj : shotProjectiles) {
			try {
				if (baseProj.tooOld() || checkCollision(baseProj) || checkBlockCollision(baseProj)) {
					projectilesToRemove.add(baseProj);
					baseProj.destroy();
				} else {
					baseProj.addAge(1);
					showTrail(baseProj);
				}
				baseProj.lastLoc = baseProj.getEntity().getLocation();
				baseProj.lastVel = baseProj.getEntity().getVelocity();
			} catch (Exception e) {
				e.printStackTrace();
				baseProj.addAge(1); // so one that keeps failing still times out, instead of being kept forever
			}
		}

		shotProjectiles.removeAll(projectilesToRemove);
	}

	/**
	 * Leaves a light trail of colored dust along the way the projectile flew since the last tick, if it has a trail.
	 * Only about one particle for each block it flew, so a fast projectile doesn't flood the players.
	 */
	private void showTrail(BaseProjectile proj) {
		if (!proj.hasTrail() || proj.lastLoc == null) return;

		Location from = proj.lastLoc;
		Location to = proj.getEntity().getLocation();
		if (from.getWorld() != to.getWorld()) return;

		Vector step = to.toVector().subtract(from.toVector());
		if (proj.isTrailDashed()) showDashedTrail(proj, from, step);
		else showUnbrokenTrail(proj, from, step);
	}

	private void showUnbrokenTrail(BaseProjectile proj, Location from, Vector step) {
		int particles = (int) Math.max(1, Math.min(TRAIL_MAX_PARTICLES_PER_TICK, step.length() / TRAIL_SPACING));
		step.multiply(1.0 / particles);

		Location point = from.clone();
		for (int i = 0; i < particles; i++) {
			point.add(step);
			showTrailParticle(proj, point);
		}
	}

	/** The particles are at the same distances along the flight however fast it goes, with a gap between the dashes. */
	private void showDashedTrail(BaseProjectile proj, Location from, Vector step) {
		double length = step.length();
		double start = proj.getTrailDistance();
		double end = start + length;

		for (double spot : dashedTrailSpots(proj, start, end)) {
			showTrailParticle(proj, from.clone().add(step.clone().multiply((spot - start) / length)));
		}
		proj.setTrailDistance(end);
	}

	/**
	 * How far along the flight, between these two distances, the particles of a dashed trail are. There can be one at
	 * every spot spaced this far along the flight, but only the ones in a dash get it.
	 */
	static List<Double> dashedTrailSpots(BaseProjectile proj, double start, double end) {
		List<Double> spots = new ArrayList<>();
		for (long i = (long) Math.ceil(start / TRAIL_DASH_PARTICLE_SPACING); i * TRAIL_DASH_PARTICLE_SPACING < end; i++) {
			double spot = i * TRAIL_DASH_PARTICLE_SPACING;
			if (proj.isInTrailDash(spot)) spots.add(spot);
		}
		return spots;
	}

	private void showTrailParticle(BaseProjectile proj, Location point) {
		ParticleBuilder particle = new ParticleBuilder(ParticleEffect.REDSTONE);
		particle.setColor(proj.randomTrailColor());
		particle.setLocation(point.clone());
		particle.setOffset(0.0f, 0.0f, 0.0f);
		particle.display(proj.getInstance().players);
	}

	private boolean didStop(double newValue, double oldValue) {
		if (Math.abs(oldValue) > 0.05 && Math.abs(newValue) < 0.01)
			return true;
		return false;
	}

	private boolean isBlockCollision(BaseProjectile proj) {
		Vector newVel = proj.getEntity().getVelocity();
		Vector oldVel = proj.lastVel;

		if (didStop(newVel.getX(), oldVel.getX()))
			return true;
		if (didStop(newVel.getY(), oldVel.getY()))
			return true;
		if (didStop(newVel.getZ(), oldVel.getZ()))
			return true;
		//if (newVel.lengthSquared() < 0.01 * 0.01)
			//return true;
		return false;
	}

	/**
	 * Whether it hit a block, or came within a hair of one, this tick. The speed check above misses one that only grazes
	 * the edge of a block, which loses too little speed to look stopped, so it slid along the block until it came to rest.
	 * And the item on the players' screens can be a hair off from the one on the server, so one that only just misses
	 * the edge here can hit it there and bounce off, which is why a block this close counts as hit too.
	 */
	private boolean touchesBlock(BaseProjectile proj) {
		if (proj.getAge() == 0 || proj.lastLoc == null) return false; // It has not flown yet

		net.minecraft.server.v1_8_R3.Entity handle = ((CraftEntity) proj.getEntity()).getHandle();
		if (handle.positionChanged || handle.onGround) return true; // The server stopped it against something

		Location from = proj.lastLoc;
		Location to = proj.getEntity().getLocation();
		if (from.getWorld() != to.getWorld()) return false;
		net.minecraft.server.v1_8_R3.World world = ((CraftWorld) to.getWorld()).getHandle();

		// Looked at every few steps along the way, so a fast one can't skip over the corner of a block
		Vector path = to.toVector().subtract(from.toVector());
		int steps = Math.max(1, (int) Math.ceil(path.length() / EDGE_CHECK_STEP));
		for (int i = 1; i <= steps; i++) {
			double progress = (double) i / steps;
			double x = from.getX() + path.getX() * progress;
			double y = from.getY() + path.getY() * progress;
			double z = from.getZ() + path.getZ() * progress;
			AxisAlignedBB box = new AxisAlignedBB(x - ITEM_HALF_WIDTH - EDGE_MARGIN, y - EDGE_MARGIN,
					z - ITEM_HALF_WIDTH - EDGE_MARGIN, x + ITEM_HALF_WIDTH + EDGE_MARGIN,
					y + ITEM_HEIGHT + EDGE_MARGIN, z + ITEM_HALF_WIDTH + EDGE_MARGIN);
			if (!world.getCubes(handle, box).isEmpty()) return true;
		}
		return false;
	}

	public boolean checkBlockCollision(BaseProjectile proj) {
		if (this.touchesBlock(proj) || this.isBlockCollision(proj)) {
			try {
			proj.getOnHit().onHit(null);
			} catch (Exception e) {
				e.printStackTrace();
			}
			return true;
		}
		return false;
	}

	public boolean checkCollision(BaseProjectile proj) {
		Entity entity = proj.getEntity();
		// Starting and end locations
		Location entLoc = entity.getLocation();
		Location lastLoc = proj.lastLoc;

		// Calculate direction and length
		Vector dir = entLoc.clone().subtract(lastLoc).toVector();

		// Loop through each player
		for (Player player : proj.getInstance().players) {
			if (player != proj.getShooter()) {
				AABBCollider collider = new AABBCollider(player.getLocation().add(0, 0.8, 0).toVector(),
						new Vector(0.3, 0.8, 0.3));
				if (collider.calculateIntersection(lastLoc.toVector(), dir.clone(), new Vector(0.3, 0.3, 0.3), true)) {
					try {
						proj.getOnHit().onHit(player);
					} catch (Exception e) {
						e.printStackTrace();
					}
					return true;
				}
			}
		}
		return false;
	}

}
