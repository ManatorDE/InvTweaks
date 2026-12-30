package de.manator.invtweaks;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import de.manator.invtweaks.sorting.Category;
import de.manator.invtweaks.sorting.ItemSorter;
import de.manator.invtweaks.sorting.SortMode;

/** Reads and writes config.yml. On Folia, commands and events of different players use it at the same time. */
public class SettingsStore {

	private static final String CONFIG_FILE = "config.yml";
	/** Folia only allows access to blocks close to the player. */
	private static final int MAX_STASH_RADIUS = 16;

	private final JavaPlugin plugin;
	private volatile Settings current;

	public SettingsStore(JavaPlugin plugin) {
		this.plugin = plugin;
	}

	public Settings get() {
		return current;
	}

	public synchronized void reload() {
		if (!new File(plugin.getDataFolder(), CONFIG_FILE).exists()) {
			plugin.saveResource(CONFIG_FILE, false);
		}
		plugin.reloadConfig();
		migrate();
		current = read(plugin.getConfig());
	}

	/** Turns the sorting of a container on or off for the whole server and returns the new state. */
	public synchronized boolean toggle(ContainerType type) {
		boolean enabled = !current.autoSorted().contains(type);
		plugin.getConfig().set(type.configPath(), enabled);
		plugin.saveConfig();
		current = read(plugin.getConfig());
		return enabled;
	}

	/** Moves the settings from before version 1.0.0 into a new config file. */
	private void migrate() {
		Map<ContainerType, Boolean> old = new EnumMap<>(ContainerType.class);
		for (ContainerType type : ContainerType.values()) {
			if (plugin.getConfig().isBoolean(type.legacyPath())) {
				old.put(type, plugin.getConfig().getBoolean(type.legacyPath()));
			}
		}
		if (old.isEmpty()) {
			return;
		}
		plugin.saveResource(CONFIG_FILE, true);
		plugin.reloadConfig();
		old.forEach((type, enabled) -> plugin.getConfig().set(type.configPath(), enabled));
		plugin.saveConfig();
		plugin.getLogger().info("Moved the settings to the new config format");
	}

	private Settings read(FileConfiguration config) {
		Set<ContainerType> autoSorted = EnumSet.noneOf(ContainerType.class);
		for (ContainerType type : ContainerType.values()) {
			if (config.getBoolean(type.configPath())) {
				autoSorted.add(type);
			}
		}
		SortMode mode = parse(SortMode.class, config.getString("sort-by"));
		List<Category> order = new ArrayList<>();
		for (String name : config.getStringList("categories")) {
			Category category = parse(Category.class, name);
			if (category != null) {
				order.add(category);
			}
		}
		int radius = Math.max(1, Math.min(MAX_STASH_RADIUS, config.getInt("stash-radius")));
		return new Settings(autoSorted, new ItemSorter(mode == null ? SortMode.CATEGORY : mode, order),
				config.getBoolean("click-sort"), radius);
	}

	private <T extends Enum<T>> T parse(Class<T> type, String name) {
		try {
			return Enum.valueOf(type, name.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			plugin.getLogger().warning("Ignoring the unknown value \"" + name + "\" in " + CONFIG_FILE);
			return null;
		}
	}

}
