package anthony.SuperCraftBrawl.Game;

import java.util.HashMap; 
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import anthony.SuperCraftBrawl.Game.classes.Ability;
import anthony.SuperCraftBrawl.Game.classes.BaseClass;
import anthony.util.ChatColorHelper;
import org.bukkit.craftbukkit.v1_8_R3.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import anthony.SuperCraftBrawl.Core;
import net.md_5.bungee.api.ChatColor;
import net.minecraft.server.v1_8_R3.IChatBaseComponent.ChatSerializer;
import net.minecraft.server.v1_8_R3.PacketPlayOutChat;
import org.bukkit.scheduler.BukkitTask;

import javax.annotation.Nullable;

public class ActionBarManager {

	private final Core corePlugin;
	private final Map<UUID, ActionBarData> actionBars = new HashMap<>();
    private BukkitTask ticker;

	public ActionBarManager(Core corePlugin) {
		this.corePlugin = corePlugin;
		new BukkitRunnable() {

			@Override
			public void run() {
				tick();
			}
		}.runTaskTimer(corePlugin, 0, 1);
	}

	/**
	 * Sets the action bar of a player.
	 * 
	 * @param p       This is the player who has their action bar set.
	 * @param id      The ID of the action bar. Make sure this is unique.
	 * @param message The actual message.
	 * @param ticks   The number of ticks it will last for.
	 */
	public final void setActionBar(Player p, String id, String message, int ticks) {
		ActionBarData data = actionBars.computeIfAbsent(p.getUniqueId(), t -> new ActionBarData());
		data.setActionBar(id, message, ticks);
	}

	private final void tick() {
		actionBars.entrySet().removeIf(e -> {
			UUID uuid = e.getKey();
			ActionBarData data = e.getValue();

			Player p = corePlugin.getServer().getPlayer(uuid);
			if (p == null)
				return true;

			String message = data.tickAndGetActionBar();
			if (message.isEmpty())
				return false;
			PacketPlayOutChat packet = new PacketPlayOutChat(ChatSerializer.a("{\"text\":\"" + message + "\"}"),
					(byte) 2);
			CraftPlayer craft = (CraftPlayer) p;
			craft.getHandle().playerConnection.sendPacket(packet);
			return false;
		});
	}

	private static class ActionBarData {
		private final Map<String, ActionBarMessage> actionBarMessages = new HashMap<>();

		public String tickAndGetActionBar() {
			if (actionBarMessages.size() == 0)
				return "";
			String msg = actionBarMessages.values().stream().map(m -> m.getMessage())
					.collect(Collectors.joining(ChatColor.DARK_GRAY + " ┃ "));
			actionBarMessages.values().removeIf(ActionBarMessage::shouldRemove);
			return msg;
		}

		public void setActionBar(String id, String message, int ticks) {
			actionBarMessages.put(id, new ActionBarMessage(ticks, message));
		}
	}

	private static class ActionBarMessage {
		int remainingTicks;
		String message;

		public ActionBarMessage(int totalTicks, String message) {
			this.remainingTicks = totalTicks;
			this.message = message;
		}

		public boolean shouldRemove() {
			return --remainingTicks <= 0;
		}

		public String getMessage() {
			return message;
		}
	}

	public static class AbilityActionBar {
		private final BaseClass baseClass;
		private final ActionBarManager actionBarManager;

		public AbilityActionBar(BaseClass baseClass, ActionBarManager actionBarManager) {
			this.baseClass = baseClass;
			this.actionBarManager = actionBarManager;
		}

		public void setActionBarAbility(Player player, Ability ability1, Ability ability2) {
			String name = ability1.getAbilityName();

			if (ability2 != null) name += ability2.getAbilityName();

			actionBarManager.setActionBar(player, name + baseClass, createAbilityMessage(ability1, ability2, false), 2);
		}

		public void setActionBarAbilityWhite(Player player, Ability ability1, Ability ability2) {
			String name = ability1.getAbilityName();

			if (ability2 != null) name += ability2.getAbilityName();

			actionBarManager.setActionBar(player, name + baseClass, createAbilityMessage(ability1, ability2, true), 2);
		}

		/** Same as the white one, but on cooldown it reads "Name in 5s" instead of "Name regenerates in 5s" (for long names). */
		public void setActionBarAbilityWhiteShort(Player player, Ability ability1, Ability ability2) {
			String name = ability1.getAbilityName();

			if (ability2 != null) name += ability2.getAbilityName();

			String message = constructAbilityMessage(ability1, true, true);
			if (ability2 != null)
				message += org.bukkit.ChatColor.DARK_GRAY + " ┃ " + constructAbilityMessage(ability2, true, true);
			actionBarManager.setActionBar(player, name + baseClass, message, 2);
		}

		public String createAbilityMessage(Ability ability1, @Nullable Ability ability2, boolean isWhite) {
			String message1 = constructAbilityMessage(ability1, isWhite);

			if (ability2 == null) return message1;

			String message2 = constructAbilityMessage(ability2, isWhite);
			return message1 + org.bukkit.ChatColor.DARK_GRAY + " ┃ " + message2;
		}

		String constructAbilityMessage(Ability ability, boolean isWhite) {
			return constructAbilityMessage(ability, isWhite, false);
		}

		String constructAbilityMessage(Ability ability, boolean isWhite, boolean shortCooldownText) {
			long remainingTime = ability.getCooldownInstance().getRemainingCooldownSeconds();

			String colorString;
			if (isWhite) colorString = "&7";
			else colorString = "&r";

			if (remainingTime > 0) { // same reading as the number shown, so they never disagree
				String cooldownText = shortCooldownText ? " in &e" : " regenerates in &e";
				return ChatColorHelper.color(ability.getAbilityName() + colorString + cooldownText + remainingTime + "s");
			} else {
				return ChatColorHelper.color(colorString + "You can use " + ability.getAbilityName());
			}
		}
	}

    public void start(Core core) {
        if (ticker != null) return;
        ticker = new BukkitRunnable() {
            @Override public void run() {
                // your existing tick loop that prunes expired messages & sends bars
            }
        }.runTaskTimer(core, 0L, 1L);
    }

    public void onQuit(UUID uuid) {
        actionBars.remove(uuid); // your map of pending/active messages
    }

    public void shutdown() {
        if (ticker != null) {
            try { ticker.cancel(); } catch (Throwable ignored) {}
            ticker = null;
        }
        actionBars.clear();
    }
}
