package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;

class ClickSortingTest extends MockServerTest {

	private static final int UNSORTED_SLOT = 20;
	private Inventory chest;

	@BeforeEach
	void fillInventories() {
		// Only the click may sort the chest
		runCommand("sort auto");
		chest = container(InventoryType.CHEST);
		chest.setItem(UNSORTED_SLOT, new ItemStack(Material.STONE));
		inv.setItem(UNSORTED_SLOT, new ItemStack(Material.STONE));
	}

	@Test
	void clickInAChestSortsOnlyTheChest() {
		player.openInventory(chest);

		clickTop(ClickType.SHIFT_RIGHT);

		assertTrue(isSorted(chest, 0));
		assertFalse(isSorted(inv, 9));
	}

	@Test
	void clickInTheInventorySortsOnlyTheInventory() {
		player.openInventory(chest);

		clickBottom(SlotType.CONTAINER);

		assertTrue(isSorted(inv, 9));
		assertFalse(isSorted(chest, 0));
	}

	@Test
	void clickInTheHotbarDoesNothing() {
		player.openInventory(chest);

		clickBottom(SlotType.QUICKBAR);

		assertFalse(isSorted(inv, 9));
	}

	@Test
	void otherClicksDoNothing() {
		player.openInventory(chest);

		clickTop(ClickType.RIGHT);

		assertFalse(isSorted(chest, 0));
	}

	@Test
	void clickOnAnItemDoesNothing() {
		chest.setItem(5, new ItemStack(Material.DIRT));
		player.openInventory(chest);

		clickTop(ClickType.SHIFT_RIGHT);

		assertFalse(isSorted(chest, 0));
	}

	@Test
	void menusOfOtherPluginsAreLeftAlone() {
		Inventory menu = new InventoryMock(null, InventoryType.CHEST);
		menu.setItem(UNSORTED_SLOT, new ItemStack(Material.STONE));
		player.openInventory(menu);

		clickTop(ClickType.SHIFT_RIGHT);
		clickBottom(SlotType.CONTAINER);

		assertFalse(isSorted(menu, 0));
		assertFalse(isSorted(inv, 9));
	}

	@Test
	void playersCanTurnItOffForThemselves() {
		runCommand("sort click");
		player.openInventory(chest);

		clickTop(ClickType.SHIFT_RIGHT);

		assertFalse(isSorted(chest, 0));
	}

	@Test
	void theServerCanTurnItOff() {
		plugin.getConfig().set("click-sort", false);
		plugin.saveConfig();
		runCommand("invtweaks reload");
		player.openInventory(chest);

		clickTop(ClickType.SHIFT_RIGHT);

		assertFalse(isSorted(chest, 0));
	}

	@Test
	void aChestThatWasLeftInTheMeantimeStaysAsItIs() {
		player.openInventory(chest);

		callClick(player.getOpenInventory(), SlotType.CONTAINER, 5, ClickType.SHIFT_RIGHT);
		player.openInventory(container(InventoryType.BARREL));
		server.getScheduler().performOneTick();

		assertFalse(isSorted(chest, 0));
	}

	private void clickTop(ClickType click) {
		callClick(player.getOpenInventory(), SlotType.CONTAINER, 5, click);
		server.getScheduler().performOneTick();
	}

	private void clickBottom(SlotType type) {
		callClick(player.getOpenInventory(), type, player.getOpenInventory().getTopInventory().getSize(),
				ClickType.SHIFT_RIGHT);
		server.getScheduler().performOneTick();
	}

	private void callClick(InventoryView view, SlotType type, int rawSlot, ClickType click) {
		server.getPluginManager()
				.callEvent(new InventoryClickEvent(view, type, rawSlot, click, InventoryAction.NOTHING));
	}

	private static boolean isSorted(Inventory inventory, int firstSlot) {
		ItemStack first = inventory.getItem(firstSlot);
		return first != null && first.getType() == Material.STONE;
	}

}
