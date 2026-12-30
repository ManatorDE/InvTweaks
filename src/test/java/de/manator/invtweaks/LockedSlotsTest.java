package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Locks slots in the menu of /sort lock. */
class LockedSlotsTest extends MockServerTest {

	@Test
	void sortingLeavesLockedSlotsAlone() {
		inv.setItem(10, new ItemStack(Material.STONE));
		inv.setItem(20, new ItemStack(Material.DIRT));
		inv.setItem(30, new ItemStack(Material.STONE));
		clickInMenu(1);

		runCommand("sort");

		assertEquals(new ItemStack(Material.DIRT), inv.getItem(9));
		assertEquals(new ItemStack(Material.STONE), inv.getItem(10));
		assertEquals(new ItemStack(Material.STONE), inv.getItem(11));
	}

	@Test
	void aSecondClickUnlocks() {
		inv.setItem(35, new ItemStack(Material.STONE));

		clickInMenu(26);
		assertEquals(Material.RED_STAINED_GLASS_PANE, iconAt(26));
		clickInMenu(26);
		assertEquals(Material.LIME_STAINED_GLASS_PANE, iconAt(26));
		runCommand("sort");

		assertEquals(new ItemStack(Material.STONE), inv.getItem(9));
	}

	@Test
	void nothingCanBeTakenOutOfTheMenu() {
		runCommand("sort lock");

		assertTrue(click(0).isCancelled());
		assertTrue(click(40).isCancelled());
		assertTrue(click(-999).isCancelled());
		assertTrue(drag().isCancelled());
	}

	@Test
	void otherInventoriesAreNotAffected() {
		player.openInventory(container(InventoryType.CHEST));

		assertFalse(click(0).isCancelled());
		assertFalse(drag().isCancelled());
	}

	private void clickInMenu(int slot) {
		runCommand("sort lock");
		click(slot);
	}

	private Material iconAt(int slot) {
		return player.getOpenInventory().getTopInventory().getItem(slot).getType();
	}

	private InventoryClickEvent click(int rawSlot) {
		InventoryClickEvent event = new InventoryClickEvent(player.getOpenInventory(), SlotType.CONTAINER, rawSlot,
				ClickType.LEFT, InventoryAction.PICKUP_ALL);
		server.getPluginManager().callEvent(event);
		return event;
	}

	private InventoryDragEvent drag() {
		ItemStack item = new ItemStack(Material.STONE);
		InventoryDragEvent event = new InventoryDragEvent(player.getOpenInventory(), null, item, false,
				Map.of(0, item));
		server.getPluginManager().callEvent(event);
		return event;
	}

}
