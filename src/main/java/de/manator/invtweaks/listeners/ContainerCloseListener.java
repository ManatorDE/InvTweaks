package de.manator.invtweaks.listeners;

import java.util.Arrays;

import org.bukkit.block.DoubleChest;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.BlockInventoryHolder;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import de.manator.invtweaks.ContainerType;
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
		Inventory inv = event.getInventory();
		ContainerType type = ContainerType.of(inv.getType());
		if (type != null && current.autoSorted().contains(type)
				&& preferences.isEnabled((Player) event.getPlayer(), Preference.AUTO)
				&& isRealContainer(inv, type, event.getPlayer())) {
			ItemStack[] contents = inv.getContents();
			ItemStack[] sorted = current.sorter().sort(contents);
			if (!Arrays.equals(contents, sorted)) {
				inv.setContents(sorted);
			}
		}
	}

	/** Menus of other plugins use the same inventory types, but do not belong to a block or a vehicle. */
	private static boolean isRealContainer(Inventory inv, ContainerType type, HumanEntity player) {
		if (type == ContainerType.ENDER_CHEST) {
			return inv.equals(player.getEnderChest());
		}
		InventoryHolder holder = inv.getHolder();
		// Donkeys and llamas report a chest too, but their first slots are for the saddle and the decoration
		return holder instanceof BlockInventoryHolder || holder instanceof DoubleChest
				|| holder instanceof Vehicle && !(holder instanceof AbstractHorse);
	}

}
