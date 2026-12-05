package anthony.bots;

import anthony.SuperCraftBrawl.Core;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.properties.Property;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The skins of the bots: signed by Mojang, taken from the profile of an account and kept in a file so each one is only
 * ever fetched once. A skin that can't be fetched is not an error, the bot just wears a default one.
 */
final class BotSkins {

	private static final String UUID_LOOKUP = "https://api.mojang.com/users/profiles/minecraft/";
	private static final String PROFILE_LOOKUP = "https://sessionserver.mojang.com/session/minecraft/profile/";
	private static final int TIMEOUT_MILLIS = 5000;

	private final Core main;
	private final File cacheFile;
	private final YamlConfiguration cache;
	/** Accounts that failed this session: Mojang limits how often it answers, so they are not asked again until the next start. */
	private final Set<String> failed = new HashSet<>();

	BotSkins(Core main) {
		this.main = main;
		this.cacheFile = new File(main.getDataFolder(), "bot-skins.yml");
		this.cache = YamlConfiguration.loadConfiguration(cacheFile);
	}

	/** Gives the skin of that account (null if there is none) to the callback, on the main thread. */
	void resolve(String account, Consumer<Property> callback) {
		Property cached = cached(account);
		if (cached != null || failed.contains(account)) {
			callback.accept(cached);
			return;
		}

		Bukkit.getScheduler().runTaskAsynchronously(main, () -> {
			Property fetched = fetch(account);
			Bukkit.getScheduler().runTask(main, () -> {
				if (fetched == null) failed.add(account);
				else store(account, fetched);
				callback.accept(fetched);
			});
		});
	}

	private Property cached(String account) {
		String value = cache.getString(account + ".value");
		String signature = cache.getString(account + ".signature");
		return value == null || signature == null ? null : new Property("textures", value, signature);
	}

	private void store(String account, Property textures) {
		cache.set(account + ".value", textures.getValue());
		cache.set(account + ".signature", textures.getSignature());
		try {
			cache.save(cacheFile);
		} catch (IOException e) {
			main.getLogger().warning("[Bots] Could not save the skin cache: " + e.getMessage());
		}
	}

	/** Asks Mojang for the account's id, then for the skin that goes with it. Runs off the main thread. */
	private Property fetch(String account) {
		try {
			JsonObject idAnswer = getJson(UUID_LOOKUP + account);
			if (idAnswer == null) return null;

			JsonObject profile = getJson(PROFILE_LOOKUP + idAnswer.get("id").getAsString() + "?unsigned=false");
			if (profile == null) return null;

			JsonArray properties = profile.getAsJsonArray("properties");
			for (JsonElement element : properties) {
				JsonObject property = element.getAsJsonObject();
				if ("textures".equals(property.get("name").getAsString()) && property.has("signature")) {
					return new Property("textures", property.get("value").getAsString(), property.get("signature").getAsString());
				}
			}
		} catch (IOException | RuntimeException e) {
			main.getLogger().warning("[Bots] Could not fetch the skin of " + account + ": " + e.getMessage());
		}
		return null;
	}

	/** The JSON the address answers with, or null when it answers with nothing (no such account, or asked too often). */
	private JsonObject getJson(String address) throws IOException {
		HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
		connection.setConnectTimeout(TIMEOUT_MILLIS);
		connection.setReadTimeout(TIMEOUT_MILLIS);
		try {
			if (connection.getResponseCode() != 200) return null;
			try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
				return new JsonParser().parse(reader).getAsJsonObject();
			}
		} finally {
			connection.disconnect();
		}
	}
}
