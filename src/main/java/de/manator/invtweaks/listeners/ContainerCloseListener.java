package de.manator.invtweaks.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;

import de.manator.invtweaks.Containers;
import de.manator.invtweaks.PlayerPreferences;
import de.manator.invtweaks.PlayerPreferences.Preference;
import de.manator.invtweaks.Settings;
import de.manator.invtweaks.SettingsStore;

/** Sorts containers when a player closes them. */
public class ContainerCloseListener implements Listener {

	private final SettingsStore settings;
	private final PlayerPreferences preferences;

	public ContainerCloseListener(SettingsStore settings, PlayerPreferences preferences) {
		this.settings = settings;
		this.preferences = preferences;
	}

	@EventHandler
	public void onInventoryClose(InventoryCloseEvent event) {
		Settings current = settings.get();
		if (preferences.isEnabled((Player) event.getPlayer(), Preference.AUTO)
				&& current.autoSorted().contains(Containers.typeOf(event.getInventory(), event.getPlayer()))) {
			Containers.sort(event.getInventory(), current.sorter());
		}
	}

}
