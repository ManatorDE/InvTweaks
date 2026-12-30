package de.manator.invtweaks;

import java.util.List;

import org.bstats.bukkit.Metrics;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import de.manator.invtweaks.commands.ConfigCommand;
import de.manator.invtweaks.commands.SortCommand;
import de.manator.invtweaks.commands.StashCommand;
import de.manator.invtweaks.listeners.ClickSortListener;
import de.manator.invtweaks.listeners.ContainerCloseListener;
import de.manator.invtweaks.listeners.HandRefillListener;

public class Main extends JavaPlugin {

	/** The id of the plugin on bstats.org. */
	private static final int BSTATS_ID = 36374;

	@Override
	public void onEnable() {
		SettingsStore settings = new SettingsStore(this);
		settings.reload();
		PlayerPreferences preferences = new PlayerPreferences(this);

		PlayerStorage storage = new PlayerStorage(this);
		PlayerTasks tasks = PlayerTasks.create(this);
		LockMenu lockMenu = new LockMenu(this, storage);

		for (Listener listener : List.of(new ContainerCloseListener(settings, preferences),
				new HandRefillListener(preferences, tasks),
				new ClickSortListener(settings, preferences, storage, tasks), lockMenu)) {
			getServer().getPluginManager().registerEvents(listener, this);
		}
		register("sort", new SortCommand(settings, preferences, storage, lockMenu));
		register("stash", new StashCommand(settings, storage));
		register("invtweaks", new ConfigCommand(settings));

		new Metrics(this, BSTATS_ID);
	}

	private void register(String name, TabExecutor executor) {
		PluginCommand command = getCommand(name);
		command.setExecutor(executor);
		command.setTabCompleter(executor);
	}

}
