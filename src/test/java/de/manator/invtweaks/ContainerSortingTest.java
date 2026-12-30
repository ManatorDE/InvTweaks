package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.minecart.StorageMinecart;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;

/** Closes containers like a player would. */
class ContainerSortingTest extends MockServerTest {

	@ParameterizedTest
	@CsvSource({ "CHEST, togglechestsorting, true", "BARREL, togglebarrelsorting, true",
			"SHULKER_BOX, toggleshulkersorting, false", "ENDER_CHEST, toggleendersorting, false" })
	void containersAreSortedOnlyWhenEnabled(InventoryType type, String subcommand, boolean enabledByDefault) {
		assertEquals(enabledByDefault, isSortedOnClose(container(type)));

		runCommand("invtweaks " + subcommand);

		assertEquals(!enabledByDefault, isSortedOnClose(container(type)));
	}

	@Test
	void otherContainersAreNotSorted() {
		assertFalse(isSortedOnClose(container(InventoryType.DISPENSER)));
	}

	@ParameterizedTest
	@EnumSource(names = { "CHEST", "BARREL", "SHULKER_BOX", "ENDER_CHEST" })
	void menusOfOtherPluginsAreNotSorted(InventoryType type) {
		runCommand("invtweaks toggleshulkersorting");
		runCommand("invtweaks toggleendersorting");

		assertFalse(isSortedOnClose(new InventoryMock(null, type)));
	}

	@Test
	void doubleChestsAndChestVehiclesAreSorted() {
		assertTrue(isSortedOnClose(new InventoryMock(new DoubleChest(null), InventoryType.CHEST)));
		assertTrue(isSortedOnClose(new InventoryMock(holder(StorageMinecart.class), InventoryType.CHEST)));
	}

	@Test
	void saddlebagsAreNotSorted() {
		assertFalse(isSortedOnClose(new InventoryMock(holder(ChestedHorse.class), InventoryType.CHEST)));
	}

	@Test
	void playersCanTurnTheSortingOffForThemselves() {
		runCommand("sort auto");
		assertFalse(isSortedOnClose(container(InventoryType.CHEST)));

		runCommand("sort auto");
		assertTrue(isSortedOnClose(container(InventoryType.CHEST)));
	}

	private boolean isSortedOnClose(Inventory container) {
		container.clear();
		container.setItem(5, new ItemStack(Material.STONE));
		player.openInventory(container);
		player.closeInventory();
		// Once more, now that a sorted container is already in order
		player.openInventory(container);
		player.closeInventory();
		return container.getItem(0) != null;
	}

}
