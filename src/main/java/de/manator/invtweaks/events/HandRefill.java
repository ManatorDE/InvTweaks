package de.manator.invtweaks.events;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.Plugin;

/** Moves a spare item from the inventory into a hand that was just used up. */
final class HandRefill {

	private static final int FIRST_SPARE_SLOT = 9;
	private static final int OFF_HAND_SLOT = 40;

	private final Plugin plugin;

	HandRefill(Plugin plugin) {
		this.plugin = plugin;
	}

	/**
	 * Refills the hands that hold the given type now and are empty in the next tick. Waiting for the server to use up
	 * the item means that a refill can never overwrite one, for example when the event is cancelled later on.
	 */
	void refillWhenUsedUp(Player player, Material type) {
		PlayerInventory inv = player.getInventory();
		refillWhenUsedUp(player, type, inv.getHeldItemSlot());
		refillWhenUsedUp(player, type, OFF_HAND_SLOT);
	}

	private void refillWhenUsedUp(Player player, Material type, int hand) {
		PlayerInventory inv = player.getInventory();
		if (hasType(inv.getItem(hand), type)) {
			Bukkit.getScheduler().runTask(plugin, () -> {
				if (player.isOnline() && isEmpty(inv.getItem(hand))) {
					moveSpare(inv, type, hand);
				}
			});
		}
	}

	private static void moveSpare(PlayerInventory inv, Material type, int hand) {
		int end = inv.getStorageContents().length;
		for (int slot = FIRST_SPARE_SLOT; slot < end; slot++) {
			ItemStack spare = inv.getItem(slot);
			if (hasType(spare, type)) {
				inv.clear(slot);
				inv.setItem(hand, spare);
				return;
			}
		}
	}

	private static boolean hasType(ItemStack item, Material type) {
		return item != null && item.getType() == type;
	}

	private static boolean isEmpty(ItemStack item) {
		return item == null || item.getType() == Material.AIR;
	}

}
