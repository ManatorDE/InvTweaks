package de.manator.invtweaks;

import java.util.Arrays;

import org.bukkit.block.DoubleChest;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Vehicle;
import org.bukkit.inventory.BlockInventoryHolder;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import de.manator.invtweaks.sorting.ItemSorter;

/** Tells containers from menus and sorts them. */
public final class Containers {

	private Containers() {
	}

	/**
	 * Returns the kind of container, or null if the inventory is none that can be sorted. Menus of other plugins use
	 * the same inventory types, but do not belong to a block or a vehicle.
	 */
	public static ContainerType typeOf(Inventory inv, HumanEntity player) {
		ContainerType type = ContainerType.of(inv.getType());
		if (type == null) {
			return null;
		}
		boolean real = type == ContainerType.ENDER_CHEST ? inv.equals(player.getEnderChest())
				: isInTheWorld(inv.getHolder());
		return real ? type : null;
	}

	public static void sort(Inventory inv, ItemSorter sorter) {
		ItemStack[] contents = inv.getContents();
		ItemStack[] sorted = sorter.sort(contents);
		if (!Arrays.equals(contents, sorted)) {
			inv.setContents(sorted);
		}
	}

	private static boolean isInTheWorld(InventoryHolder holder) {
		// Donkeys and llamas report a chest too, but their first slots are for the saddle and the decoration
		return holder instanceof BlockInventoryHolder || holder instanceof DoubleChest
				|| holder instanceof Vehicle && !(holder instanceof AbstractHorse);
	}

}
