package de.manator.invtweaks.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.Inventory;

import de.manator.invtweaks.Containers;
import de.manator.invtweaks.PlayerPreferences;
import de.manator.invtweaks.PlayerPreferences.Preference;
import de.manator.invtweaks.PlayerStorage;
import de.manator.invtweaks.PlayerTasks;
import de.manator.invtweaks.SettingsStore;
import de.manator.invtweaks.sorting.ItemSorter;

/** Sorts the inventory in which a player clicks an empty slot with shift and the right mouse button. */
public class ClickSortListener implements Listener {

	private final SettingsStore settings;
	private final PlayerPreferences preferences;
	private final PlayerStorage storage;
	private final PlayerTasks tasks;

	public ClickSortListener(SettingsStore settings, PlayerPreferences preferences, PlayerStorage storage,
			PlayerTasks tasks) {
		this.settings = settings;
		this.preferences = preferences;
		this.storage = storage;
		this.tasks = tasks;
	}

	@EventHandler(ignoreCancelled = true)
	public void onInventoryClick(InventoryClickEvent event) {
		if (event.getClick() != ClickType.SHIFT_RIGHT || event.getClickedInventory() == null
				|| !ItemSorter.isEmpty(event.getCurrentItem()) || !ItemSorter.isEmpty(event.getCursor())) {
			return;
		}
		Player player = (Player) event.getWhoClicked();
		Inventory top = event.getInventory();
		boolean topIsContainer = Containers.typeOf(top, player) != null;
		if (!settings.get().clickSort() || !preferences.isEnabled(player, Preference.CLICK)
				|| !topIsContainer && top.getType() != InventoryType.CRAFTING) {
			return;
		}
		// An inventory must not be changed while its click is being handled
		if (event.getClickedInventory().equals(player.getInventory())) {
			if (event.getSlotType() == SlotType.CONTAINER) {
				tasks.runNextTick(player, () -> storage.sort(player, settings.get().sorter()));
			}
		} else if (topIsContainer) {
			tasks.runNextTick(player, () -> sortIfStillOpen(player, top));
		}
	}

	private void sortIfStillOpen(Player player, Inventory container) {
		if (player.getOpenInventory().getTopInventory().equals(container)) {
			Containers.sort(container, settings.get().sorter());
		}
	}

}
