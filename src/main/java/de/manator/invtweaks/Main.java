package de.manator.invtweaks;

import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;

import de.manator.invtweaks.commands.ConfigCommand;
import de.manator.invtweaks.commands.SortCommand;
import de.manator.invtweaks.listeners.ContainerCloseListener;
import de.manator.invtweaks.listeners.HandRefillListener;

public class Main extends JavaPlugin {

	@Override
	public void onEnable() {
		SettingsStore settings = new SettingsStore(this);
		settings.reload();
		PlayerPreferences preferences = new PlayerPreferences(this);

		getServer().getPluginManager().registerEvents(new ContainerCloseListener(settings, preferences), this);
		getServer().getPluginManager().registerEvents(new HandRefillListener(preferences, PlayerTasks.create(this)),
				this);
		register("sort", new SortCommand(settings, preferences));
		register("invtweaks", new ConfigCommand(settings));
	}

	private void register(String name, TabExecutor executor) {
		PluginCommand command = getCommand(name);
		command.setExecutor(executor);
		command.setTabCompleter(executor);
	}

}
