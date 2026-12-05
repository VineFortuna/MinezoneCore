package anthony.bots;

import anthony.SuperCraftBrawl.Core;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** /bots on, /bots off and /bots status: for the staff who run the server. */
public final class BotCommand implements TabExecutor {

	private static final List<String> OPTIONS = Arrays.asList("on", "off", "status");

	private final Core main;
	private final BotManager manager;

	public BotCommand(Core main, BotManager manager) {
		this.main = main;
		this.manager = manager;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		String option = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);

		switch (option) {
			case "on":
				String problem = manager.enable();
				sender.sendMessage(problem == null
						? main.color("&a&l(!) &rThe bots are on. They join over the next minute.")
						: main.color("&c&l(!) &r" + problem));
				return true;

			case "off":
				if (!manager.isEnabled()) {
					sender.sendMessage(main.color("&c&l(!) &rThe bots are already off."));
					return true;
				}
				manager.disable();
				sender.sendMessage(main.color("&a&l(!) &rThe bots are off."));
				return true;

			case "status":
				sender.sendMessage(main.color("&e&l(!) &rThe bots are " + (manager.isEnabled() ? "&aon" : "&coff")
						+ "&r, &e" + manager.getBotCount() + " &rof them online."));
				return true;

			default:
				sender.sendMessage(main.color("&c&l(!) &rUsage: &e/bots <on|off|status>"));
				return true;
		}
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		if (args.length != 1) return Collections.emptyList();
		return OPTIONS.stream().filter(option -> option.startsWith(args[0].toLowerCase(Locale.ROOT))).collect(Collectors.toList());
	}
}
