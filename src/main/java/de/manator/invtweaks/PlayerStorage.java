package de.manator.invtweaks;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import de.manator.invtweaks.sorting.ItemSorter;

/** The three upper rows of a player's inventory, in which players can lock slots. */
public class PlayerStorage {

	public static final int SIZE = 27;
	/** The first slots of the inventory are the hotbar. */
	public static final int FIRST_SLOT = 9;

	private final NamespacedKey locksKey;

	public PlayerStorage(Plugin plugin) {
		locksKey = new NamespacedKey(plugin, "locked_slots");
	}

	/** Returns the inventory slots that are not locked. */
	public List<Integer> unlockedSlots(Player player) {
		BitSet locks = locks(player);
		List<Integer> slots = new ArrayList<>();
		for (int i = 0; i < SIZE; i++) {
			if (!locks.get(i)) {
				slots.add(FIRST_SLOT + i);
			}
		}
		return slots;
	}

	public boolean isLocked(Player player, int slot) {
		return locks(player).get(slot - FIRST_SLOT);
	}

	public void toggleLock(Player player, int slot) {
		BitSet locks = locks(player);
		locks.flip(slot - FIRST_SLOT);
		player.getPersistentDataContainer().set(locksKey, PersistentDataType.BYTE_ARRAY, locks.toByteArray());
	}

	/** Sorts everything outside the hotbar and the locked slots. */
	public void sort(Player player, ItemSorter sorter) {
		PlayerInventory inv = player.getInventory();
		List<Integer> slots = unlockedSlots(player);
		ItemStack[] sorted = sorter.sort(slots.stream().map(inv::getItem).toArray(ItemStack[]::new));
		for (int i = 0; i < sorted.length; i++) {
			inv.setItem(slots.get(i), sorted[i]);
		}
	}

	private BitSet locks(Player player) {
		return BitSet.valueOf(player.getPersistentDataContainer().getOrDefault(locksKey,
				PersistentDataType.BYTE_ARRAY, new byte[0]));
	}

}
