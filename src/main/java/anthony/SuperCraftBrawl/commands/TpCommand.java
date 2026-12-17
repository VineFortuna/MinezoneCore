package anthony.SuperCraftBrawl.commands;

import anthony.SuperCraftBrawl.Core;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * /tp, written to do everything the vanilla tp command does, in our own colors and messages:
 * <pre>
 * /tp &lt;destination&gt;                                   you to an entity
 * /tp &lt;target&gt; &lt;destination&gt;                        target to an entity
 * /tp [target] &lt;x&gt; &lt;y&gt; &lt;z&gt; [yaw] [pitch]            absolute, ~relative and ^local coordinates
 * /tp [target] &lt;x&gt; &lt;y&gt; &lt;z&gt; facing &lt;x&gt; &lt;y&gt; &lt;z&gt;     then look at a point
 * /tp [target] &lt;x&gt; &lt;y&gt; &lt;z&gt; facing entity &lt;entity&gt; [eyes|feet]
 * </pre>
 * Targets can be player names or the selectors @s @p @a @r @e with [x,y,z,r,rm,c,m,l,lm,name,type].
 */
public class TpCommand implements CommandExecutor, TabCompleter {

	private static final String PERMISSION = "scb.tp";
	private static final double MAX_HORIZONTAL = 30000000;
	private static final double MAX_VERTICAL = 4096;
	private static final Pattern NUMBER = Pattern.compile("-?(\\d+\\.?\\d*|\\.\\d+)");
	private static final Pattern SELECTOR = Pattern.compile("@([parse])(?:\\[(.*)])?", Pattern.CASE_INSENSITIVE);
	private static final String[] SELECTOR_NAMES = { "@s", "@p", "@a", "@r", "@e" };

	private final Core main;

	public TpCommand(Core main) {
		this.main = main;
	}

	/** One typed coordinate: 5, 5.5, ~, ~2 or ^2 */
	private static class Coord {
		boolean relative;
		boolean local;
		boolean hasDecimal;
		double value;
	}

	/** A message to show the sender instead of teleporting. */
	private static class TpException extends Exception {
		private static final long serialVersionUID = 1L;

		TpException(String message) {
			super(message);
		}
	}

	// ------------------------------------------------------------------------------------------ command

	@Override
	public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
		if (!sender.hasPermission(PERMISSION)) {
			sender.sendMessage(main.color("&c&l(!) &rYou need the rank &6&lTRAINEE &rto use this command!"));
			return true;
		}
		if (args.length == 0) {
			sendUsage(sender);
			return true;
		}

		try {
			run(sender, args);
		} catch (TpException e) {
			sender.sendMessage(main.color("&c&l(!) &r" + e.getMessage()));
		}
		return true;
	}

	private void sendUsage(CommandSender sender) {
		sender.sendMessage(main.color("&e&l(!) &rTeleport commands:"));
		sender.sendMessage(main.color("&r- &e/tp <destination>"));
		sender.sendMessage(main.color("&r- &e/tp <target> <destination>"));
		sender.sendMessage(main.color("&r- &e/tp [target] <x> <y> <z> [yaw] [pitch]"));
		sender.sendMessage(main.color("&r- &e/tp [target] <x> <y> <z> facing <x> <y> <z>"));
		sender.sendMessage(main.color("&r- &e/tp [target] <x> <y> <z> facing entity <entity>"));
		sender.sendMessage(main.color("&7Use ~ for relative and ^ for local coordinates. Selectors: @s @p @a @r @e"));
	}

	private void run(CommandSender sender, String[] args) throws TpException {
		// "... facing ..." splits the command in two: the part before moves, the part after is what to look at
		int facingIndex = -1;
		for (int i = 0; i < args.length; i++) {
			if (args[i].equalsIgnoreCase("facing")) {
				facingIndex = i;
				break;
			}
		}
		String[] move = facingIndex == -1 ? args : slice(args, 0, facingIndex);
		String[] facing = facingIndex == -1 ? null : slice(args, facingIndex + 1, args.length);

		if (facing != null && move.length != 3 && move.length != 4)
			throw new TpException("Use &e/tp [target] <x> <y> <z> facing <x> <y> <z>&r.");

		switch (move.length) {
		case 1:
			teleportToEntity(sender, selfOrFail(sender), resolveSingle(sender, move[0], "destination"));
			return;
		case 2:
			teleportToEntity(sender, resolve(sender, move[0]), resolveSingle(sender, move[1], "destination"));
			return;
		case 3:
		case 5:
			teleportToCoords(sender, selfOrFail(sender), slice(move, 0, 3), slice(move, 3, move.length), facing);
			return;
		case 4:
		case 6:
			teleportToCoords(sender, resolve(sender, move[0]), slice(move, 1, 4), slice(move, 4, move.length), facing);
			return;
		default:
			sendUsage(sender);
		}
	}

	private List<Entity> selfOrFail(CommandSender sender) throws TpException {
		if (!(sender instanceof Entity))
			throw new TpException("The console has to say who to teleport: &e/tp <target> ...");
		List<Entity> list = new ArrayList<Entity>();
		list.add((Entity) sender);
		return list;
	}

	// ------------------------------------------------------------------------------------------ teleporting

	private void teleportToEntity(CommandSender sender, List<Entity> subjects, Entity destination) throws TpException {
		int moved = 0;
		Entity movedOne = null;
		for (Entity subject : subjects) {
			if (subject.teleport(destination.getLocation())) {
				moved++;
				movedOne = subject;
			}
		}
		report(sender, subjects, moved, "&e" + nameOf(destination), movedOne);
	}

	private void teleportToCoords(CommandSender sender, List<Entity> subjects, String[] coords, String[] rotation,
			String[] facing) throws TpException {
		Coord[] position = parseCoords(coords);
		boolean local = position[0].local;
		for (Coord c : position) {
			if (c.local != local)
				throw new TpException("Don't mix ^ and ~ or plain coordinates in one position.");
		}

		Coord yawArg = null;
		Coord pitchArg = null;
		if (rotation.length != 0) {
			if (facing != null || rotation.length != 2)
				throw new TpException("Use &e/tp [target] <x> <y> <z> [yaw] [pitch]&r.");
			yawArg = parseRotation(rotation[0]);
			pitchArg = parseRotation(rotation[1]);
		}

		Coord[] facingPoint = null;
		List<Entity> facingEntity = null;
		boolean facingEyes = false;
		if (facing != null) {
			if (facing.length >= 1 && facing[0].equalsIgnoreCase("entity")) {
				if (facing.length < 2 || facing.length > 3)
					throw new TpException("Use &e... facing entity <entity> [eyes|feet]&r.");
				facingEntity = resolve(sender, facing[1]);
				if (facingEntity.size() != 1)
					throw new TpException("Facing needs exactly one entity.");
				if (facing.length == 3) {
					if (facing[2].equalsIgnoreCase("eyes"))
						facingEyes = true;
					else if (!facing[2].equalsIgnoreCase("feet"))
						throw new TpException("Look at &eeyes&r or &efeet&r, not &e" + facing[2] + "&r.");
				}
			} else {
				if (facing.length != 3)
					throw new TpException("Use &e... facing <x> <y> <z>&r or &e... facing entity <entity>&r.");
				facingPoint = parseCoords(facing);
			}
		}

		Location last = null;
		Entity movedOne = null;
		int moved = 0;
		for (Entity subject : subjects) {
			Location destination = compute(subject, position, local);
			if (yawArg != null) {
				destination.setYaw(wrapYaw(yawArg.relative ? destination.getYaw() + (float) yawArg.value : (float) yawArg.value));
				float pitch = pitchArg.relative ? destination.getPitch() + (float) pitchArg.value : (float) pitchArg.value;
				destination.setPitch(Math.max(-90f, Math.min(90f, pitch)));
			}

			if (facingEntity != null) {
				Location at = facingEntity.get(0).getLocation();
				if (facingEyes && facingEntity.get(0) instanceof LivingEntity)
					at = ((LivingEntity) facingEntity.get(0)).getEyeLocation();
				lookAt(destination, at.getX(), at.getY(), at.getZ());
			} else if (facingPoint != null) {
				Location base = sender instanceof Entity ? ((Entity) sender).getLocation() : subject.getLocation();
				double[] point = new double[3];
				for (int i = 0; i < 3; i++) {
					double basis = i == 0 ? base.getX() : i == 1 ? base.getY() : base.getZ();
					point[i] = facingPoint[i].relative ? basis + facingPoint[i].value : facingPoint[i].value;
				}
				lookAt(destination, point[0], point[1], point[2]);
			}

			if (subject.teleport(destination)) {
				moved++;
				last = destination;
				movedOne = subject;
			}
		}

		String where = moved == 1 && last != null
				? "&e" + fmt(last.getX()) + "&r, &e" + fmt(last.getY()) + "&r, &e" + fmt(last.getZ())
				: "the new position";
		report(sender, subjects, moved, where, movedOne);
	}

	/** Where the entity ends up for these typed coordinates. */
	private Location compute(Entity subject, Coord[] c, boolean local) throws TpException {
		Location from = subject.getLocation();
		double x;
		double y;
		double z;

		if (local) {
			double yaw = Math.toRadians(from.getYaw());
			double pitch = Math.toRadians(from.getPitch());
			// What the entity sees: forward is where it looks, left is to its left, up is above its view
			double fx = -Math.sin(yaw) * Math.cos(pitch);
			double fy = -Math.sin(pitch);
			double fz = Math.cos(yaw) * Math.cos(pitch);
			double ux = -Math.sin(yaw) * Math.sin(pitch);
			double uy = Math.cos(pitch);
			double uz = Math.cos(yaw) * Math.sin(pitch);
			double lx = Math.cos(yaw);
			double lz = Math.sin(yaw);
			double left = c[0].value;
			double up = c[1].value;
			double forward = c[2].value;
			x = from.getX() + left * lx + up * ux + forward * fx;
			y = from.getY() + up * uy + forward * fy;
			z = from.getZ() + left * lz + up * uz + forward * fz;
		} else {
			x = axis(c[0], from.getX(), true);
			y = axis(c[1], from.getY(), false);
			z = axis(c[2], from.getZ(), true);
		}

		if (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z) || Double.isInfinite(x) || Double.isInfinite(y)
				|| Double.isInfinite(z))
			throw new TpException("That position isn't a real place.");
		if (Math.abs(x) > MAX_HORIZONTAL || Math.abs(z) > MAX_HORIZONTAL)
			throw new TpException("That is too far away, &ex&r and &ez&r have to be within &e30000000&r.");
		if (Math.abs(y) > MAX_VERTICAL)
			throw new TpException("That is too high or low, &ey&r has to be within &e" + (int) MAX_VERTICAL + "&r.");

		return new Location(subject.getWorld(), x, y, z, from.getYaw(), from.getPitch());
	}

	/** A plain whole x or z (no decimal point) means the middle of that block, like vanilla. */
	private double axis(Coord c, double current, boolean centered) {
		if (c.relative)
			return current + c.value;
		return centered && !c.hasDecimal ? c.value + 0.5 : c.value;
	}

	private static void lookAt(Location from, double x, double y, double z) {
		double dx = x - from.getX();
		double dy = y - from.getY();
		double dz = z - from.getZ();
		double flat = Math.sqrt(dx * dx + dz * dz);
		if (flat == 0 && dy == 0)
			return;
		from.setYaw(wrapYaw((float) Math.toDegrees(Math.atan2(-dx, dz))));
		from.setPitch((float) Math.toDegrees(-Math.atan2(dy, flat)));
	}

	private static float wrapYaw(float yaw) {
		yaw %= 360f;
		if (yaw >= 180f)
			yaw -= 360f;
		if (yaw < -180f)
			yaw += 360f;
		return yaw;
	}

	private void report(CommandSender sender, List<Entity> subjects, int moved, String where, Entity movedOne) {
		if (moved == 0) {
			if (!subjects.isEmpty())
				sender.sendMessage(main.color("&c&l(!) &rNobody was teleported."));
			return;
		}
		String text;
		if (moved == 1 && movedOne != null && movedOne.equals(sender))
			text = "Teleported to " + where;
		else if (moved == 1 && movedOne != null)
			text = "Teleported &e" + nameOf(movedOne) + "&r to " + where;
		else
			text = "Teleported &e" + moved + "&r entities to " + where;
		sender.sendMessage(main.color("&a&l(!) &r" + text));
	}

	// ------------------------------------------------------------------------------------------ parsing

	private Coord[] parseCoords(String[] tokens) throws TpException {
		Coord[] coords = new Coord[tokens.length];
		for (int i = 0; i < tokens.length; i++)
			coords[i] = parseCoord(tokens[i]);
		return coords;
	}

	private Coord parseCoord(String token) throws TpException {
		Coord c = new Coord();
		String number = token;
		if (token.startsWith("~") || token.startsWith("^")) {
			c.relative = token.startsWith("~");
			c.local = token.startsWith("^");
			number = token.substring(1);
			if (number.isEmpty()) {
				c.value = 0;
				c.hasDecimal = true;
				return c;
			}
		}
		if (!NUMBER.matcher(number).matches())
			throw new TpException("&e" + token + "&r isn't a number or a ~ or ^ coordinate.");
		c.value = Double.parseDouble(number);
		c.hasDecimal = number.indexOf('.') != -1;
		return c;
	}

	private Coord parseRotation(String token) throws TpException {
		Coord c = parseCoord(token);
		if (c.local)
			throw new TpException("Rotation can use ~ but not ^.");
		return c;
	}

	private static String[] slice(String[] array, int from, int to) {
		String[] out = new String[Math.max(0, to - from)];
		System.arraycopy(array, from, out, 0, out.length);
		return out;
	}

	// ------------------------------------------------------------------------------------------ targets

	private Entity resolveSingle(CommandSender sender, String token, String role) throws TpException {
		List<Entity> found = resolve(sender, token);
		if (found.size() != 1)
			throw new TpException("The " + role + " has to be one entity, but &e" + token + "&r found &e" + found.size() + "&r.");
		return found.get(0);
	}

	/** A player name or a selector, to the entities it means. Never empty: nothing found is an error. */
	private List<Entity> resolve(CommandSender sender, String token) throws TpException {
		if (!token.startsWith("@")) {
			Player player = Bukkit.getPlayerExact(token);
			if (player == null) {
				for (Player online : Bukkit.getOnlinePlayers()) {
					if (online.getName().equalsIgnoreCase(token) || online.getDisplayName().equalsIgnoreCase(token)) {
						player = online;
						break;
					}
				}
			}
			if (player == null)
				throw new TpException("&e" + token + "&r is not online!");
			List<Entity> single = new ArrayList<Entity>();
			single.add(player);
			return single;
		}

		Matcher m = SELECTOR.matcher(token);
		if (!m.matches())
			throw new TpException("&e" + token + "&r isn't a selector, try &e@s @p @a @r @e&r.");
		char kind = Character.toLowerCase(m.group(1).charAt(0));
		List<Entity> result = select(sender, kind, m.group(2));
		if (result.isEmpty())
			throw new TpException("No entities found for &e" + token + "&r.");
		return result;
	}

	private List<Entity> select(final CommandSender sender, char kind, String filterText) throws TpException {
		// Options
		Double ox = null, oy = null, oz = null, radius = null, minRadius = null;
		Integer count = null, minLevel = null, maxLevel = null;
		GameMode mode = null;
		String name = null, type = null;
		boolean nameNegated = false, typeNegated = false;

		if (filterText != null && !filterText.trim().isEmpty()) {
			for (String part : filterText.split(",")) {
				int eq = part.indexOf('=');
				if (eq <= 0)
					throw new TpException("&e" + part + "&r should look like &ekey=value&r.");
				String key = part.substring(0, eq).trim().toLowerCase();
				String value = part.substring(eq + 1).trim();
				if (key.equals("x")) ox = number(key, value);
				else if (key.equals("y")) oy = number(key, value);
				else if (key.equals("z")) oz = number(key, value);
				else if (key.equals("r")) radius = number(key, value);
				else if (key.equals("rm")) minRadius = number(key, value);
				else if (key.equals("c")) count = (int) number(key, value).doubleValue();
				else if (key.equals("l")) maxLevel = (int) number(key, value).doubleValue();
				else if (key.equals("lm")) minLevel = (int) number(key, value).doubleValue();
				else if (key.equals("m")) mode = parseMode(value);
				else if (key.equals("name")) {
					nameNegated = value.startsWith("!");
					name = nameNegated ? value.substring(1) : value;
				} else if (key.equals("type")) {
					typeNegated = value.startsWith("!");
					type = typeNegated ? value.substring(1) : value;
				} else
					throw new TpException("Unknown selector option &e" + key + "&r. Use x y z r rm c m l lm name type.");
			}
		}

		// Where distances are measured from
		Location origin = originOf(sender);
		if (ox != null || oy != null || oz != null) {
			origin = origin.clone();
			if (ox != null) origin.setX(ox);
			if (oy != null) origin.setY(oy);
			if (oz != null) origin.setZ(oz);
		}

		EntityType wantedType = null;
		boolean playerType = false;
		if (type != null) {
			if (type.equalsIgnoreCase("player") || type.equalsIgnoreCase("minecraft:player")) {
				playerType = true;
			} else {
				wantedType = parseType(type);
			}
		}

		// Who can be picked
		List<Entity> pool = new ArrayList<Entity>();
		if (kind == 's') {
			if (!(sender instanceof Entity))
				throw new TpException("&e@s&r only works for an entity, the console is none.");
			pool.add((Entity) sender);
		} else if (kind == 'e') {
			pool.addAll(origin.getWorld().getEntities());
		} else {
			pool.addAll(Bukkit.getOnlinePlayers());
		}
		// @p @a @r only pick players unless a type was asked for on @e
		final Location from = origin;
		List<Entity> picked = new ArrayList<Entity>();
		for (Entity candidate : pool) {
			if (kind != 'e' && kind != 's' && !(candidate instanceof Player))
				continue;
			if (playerType && (candidate instanceof Player) == typeNegated)
				continue;
			if (wantedType != null && (candidate.getType() == wantedType) == typeNegated)
				continue;
			if (name != null) {
				String candidateName = nameOf(candidate);
				if (candidateName.equalsIgnoreCase(name) == nameNegated)
					continue;
			}
			if (mode != null && !(candidate instanceof Player && ((Player) candidate).getGameMode() == mode))
				continue;
			if (minLevel != null && !(candidate instanceof Player && ((Player) candidate).getLevel() >= minLevel))
				continue;
			if (maxLevel != null && !(candidate instanceof Player && ((Player) candidate).getLevel() <= maxLevel))
				continue;
			if (radius != null || minRadius != null) {
				if (!candidate.getWorld().equals(from.getWorld()))
					continue;
				double d = candidate.getLocation().distance(from);
				if (radius != null && d > radius)
					continue;
				if (minRadius != null && d < minRadius)
					continue;
			}
			picked.add(candidate);
		}

		// @r picks at random, everything else is nearest first (and c=-n means the farthest n)
		if (kind == 'r') {
			Collections.shuffle(picked);
		} else if (kind == 'p' || count != null) {
			Collections.sort(picked, new Comparator<Entity>() {
				@Override
				public int compare(Entity a, Entity b) {
					return Double.compare(distance(a, from), distance(b, from));
				}
			});
		}

		int limit = count != null ? count : (kind == 'p' || kind == 'r' || kind == 's') ? 1 : Integer.MAX_VALUE;
		if (limit < 0 && count != null) {
			Collections.reverse(picked);
			limit = -limit;
		}
		if (limit == 0)
			return new ArrayList<Entity>();
		return picked.size() > limit ? new ArrayList<Entity>(picked.subList(0, limit)) : picked;
	}

	private static double distance(Entity entity, Location from) {
		return entity.getWorld().equals(from.getWorld()) ? entity.getLocation().distanceSquared(from) : Double.MAX_VALUE;
	}

	private Location originOf(CommandSender sender) {
		if (sender instanceof Entity)
			return ((Entity) sender).getLocation();
		World world = Bukkit.getWorlds().get(0);
		return world.getSpawnLocation();
	}

	private Double number(String key, String value) throws TpException {
		if (!NUMBER.matcher(value).matches())
			throw new TpException("&e" + key + "&r needs a number, not &e" + value + "&r.");
		return Double.valueOf(value);
	}

	private GameMode parseMode(String value) throws TpException {
		String v = value.toLowerCase();
		if (v.equals("0") || v.equals("s") || v.equals("survival")) return GameMode.SURVIVAL;
		if (v.equals("1") || v.equals("c") || v.equals("creative")) return GameMode.CREATIVE;
		if (v.equals("2") || v.equals("a") || v.equals("adventure")) return GameMode.ADVENTURE;
		if (v.equals("3") || v.equals("sp") || v.equals("spectator")) return GameMode.SPECTATOR;
		throw new TpException("&e" + value + "&r isn't a game mode.");
	}

	@SuppressWarnings("deprecation")
	private EntityType parseType(String value) throws TpException {
		String bare = value.toLowerCase().replace("minecraft:", "");
		for (EntityType t : EntityType.values()) {
			if (t == EntityType.UNKNOWN)
				continue;
			if (t.name().equalsIgnoreCase(bare) || (t.getName() != null && t.getName().equalsIgnoreCase(bare)))
				return t;
		}
		throw new TpException("&e" + value + "&r isn't an entity type.");
	}

	// ------------------------------------------------------------------------------------------ helpers

	private static String nameOf(Entity entity) {
		if (entity instanceof Player)
			return ((Player) entity).getName();
		if (entity instanceof LivingEntity && ((LivingEntity) entity).getCustomName() != null)
			return ((LivingEntity) entity).getCustomName();
		String raw = entity.getType().name().toLowerCase().replace('_', ' ');
		return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
	}

	private static String fmt(double d) {
		return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US)).format(d);
	}

	// ------------------------------------------------------------------------------------------ tab complete

	@Override
	public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
		if (!sender.hasPermission(PERMISSION))
			return new ArrayList<String>();

		String current = args[args.length - 1];
		List<String> options = new ArrayList<String>();

		int facing = -1;
		for (int i = 0; i < args.length - 1; i++) {
			if (args[i].equalsIgnoreCase("facing"))
				facing = i;
		}

		if (facing != -1) {
			int after = args.length - 1 - facing; // 1 = first thing after "facing"
			if (after == 1) {
				options.add("entity");
				options.add("~");
			} else if (args[facing + 1].equalsIgnoreCase("entity")) {
				if (after == 2) {
					addEntities(options);
				} else if (after == 3) {
					options.add("eyes");
					options.add("feet");
				}
			} else {
				options.add("~");
			}
		} else if (args.length == 1) {
			addEntities(options);
			options.add("~");
		} else if (args.length == 2) {
			if (looksLikeCoordinate(args[0])) {
				options.add("~");
			} else {
				addEntities(options);
				options.add("~");
			}
		} else {
			options.add("~");
			if (args.length >= 4)
				options.add("facing");
		}

		return StringUtil.copyPartialMatches(current, options, new ArrayList<String>());
	}

	private void addEntities(List<String> options) {
		for (Player player : Bukkit.getOnlinePlayers())
			options.add(player.getName());
		Collections.addAll(options, SELECTOR_NAMES);
	}

	private static boolean looksLikeCoordinate(String token) {
		return token.startsWith("~") || token.startsWith("^") || NUMBER.matcher(token).matches();
	}
}
