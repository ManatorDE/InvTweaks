package de.manator.invtweaks;

import java.util.Locale;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** What players turned off for themselves. The server saves it together with the player. */
public class PlayerPreferences {

	public enum Preference {
		AUTO, REFILL, CLICK
	}

	private final Plugin plugin;

	public PlayerPreferences(Plugin plugin) {
		this.plugin = plugin;
	}

	public boolean isEnabled(Player player, Preference preference) {
		return player.getPersistentDataContainer().getOrDefault(key(preference), PersistentDataType.BOOLEAN, true);
	}

	/** Returns the new state. */
	public boolean toggle(Player player, Preference preference) {
		boolean enabled = !isEnabled(player, preference);
		player.getPersistentDataContainer().set(key(preference), PersistentDataType.BOOLEAN, enabled);
		return enabled;
	}

	private NamespacedKey key(Preference preference) {
		return new NamespacedKey(plugin, preference.name().toLowerCase(Locale.ROOT));
	}

}
