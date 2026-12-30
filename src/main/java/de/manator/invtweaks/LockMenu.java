package de.manator.invtweaks;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

/** A menu that shows the three upper rows of the inventory, in which a click locks or unlocks a slot. */
public class LockMenu implements Listener {

	private final Plugin plugin;
	private final PlayerStorage storage;

	public LockMenu(Plugin plugin, PlayerStorage storage) {
		this.plugin = plugin;
		this.storage = storage;
	}

	public void open(Player player) {
		Holder holder = new Holder();
		holder.inventory = plugin.getServer().createInventory(holder, PlayerStorage.SIZE,
				Messages.get(player, "lock-title"));
		for (int i = 0; i < PlayerStorage.SIZE; i++) {
			holder.inventory.setItem(i, icon(player, i));
		}
		player.openInventory(holder.inventory);
	}

	@EventHandler
	public void onInventoryClick(InventoryClickEvent event) {
		if (!(event.getInventory().getHolder() instanceof Holder)) {
			return;
		}
		event.setCancelled(true);
		int slot = event.getRawSlot();
		if (slot >= 0 && slot < PlayerStorage.SIZE) {
			Player player = (Player) event.getWhoClicked();
			storage.toggleLock(player, PlayerStorage.FIRST_SLOT + slot);
			event.getInventory().setItem(slot, icon(player, slot));
		}
	}

	@EventHandler
	public void onInventoryDrag(InventoryDragEvent event) {
		if (event.getInventory().getHolder() instanceof Holder) {
			event.setCancelled(true);
		}
	}

	private ItemStack icon(Player player, int index) {
		boolean locked = storage.isLocked(player, PlayerStorage.FIRST_SLOT + index);
		ItemStack icon = new ItemStack(locked ? Material.RED_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE);
		ItemMeta meta = icon.getItemMeta();
		meta.setDisplayName(Messages.get(player, locked ? "slot-locked" : "slot-unlocked"));
		icon.setItemMeta(meta);
		return icon;
	}

	/** Marks the inventories of this menu. */
	private static final class Holder implements InventoryHolder {

		private Inventory inventory;

		@Override
		public Inventory getInventory() {
			return inventory;
		}

	}

}
