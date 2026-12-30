package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.ChestedHorse;
import org.bukkit.entity.minecart.StorageMinecart;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Uses the loaded plugin like a player would. */
class PluginIntegrationTest extends MockServerTest {

	private static final ItemStack SPARE_STONE = new ItemStack(Material.STONE, 30);
	private static final int SPARE_SLOT = 15;

	@Test
	void pluginDescriptionContainsTheBuildVersion() {
		assertTrue(plugin.getDescription().getVersion().matches("\\d+\\.\\d+\\.\\d+.*"));
	}

	@Test
	void sortCommandKeepsTheHotbar() {
		inv.setItem(0, new ItemStack(Material.STONE, 5));
		inv.setItem(35, new ItemStack(Material.STONE, 10));

		assertTrue(player.performCommand("sort"));

		assertEquals(new ItemStack(Material.STONE, 5), inv.getItem(0));
		assertEquals(new ItemStack(Material.STONE, 10), inv.getItem(9));
		assertNull(inv.getItem(35));
	}

	@Test
	void sortCommandIgnoresTheConsole() {
		assertTrue(server.dispatchCommand(server.getConsoleSender(), "sort"));
	}

	@ParameterizedTest
	@CsvSource({ "togglechestsorting, 0, Chest, false", "togglebarrelsorting, 1, Barrel, false",
			"toggleshulkersorting, 2, Shulker box, true", "toggleendersorting, 3, Ender chest, true" })
	void toggleCommandReportsTheNewState(String subcommand, int type, String name, boolean firstState) {
		for (boolean enabled : new boolean[] { firstState, !firstState }) {
			player.performCommand("invtweaks " + subcommand);

			player.assertSaid("[InvTweaks] " + (enabled ? ChatColor.GREEN : ChatColor.RED) + name + " sorting was "
					+ (enabled ? "enabled!" : "disabled!"));
			assertEquals(enabled, Config.isSortingEnabled(plugin.getDataFolder(), type));
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "invtweaks", "invtweaks unknown", "invtweaks togglechestsorting extra" })
	void invalidToggleCommandsDoNothing(String command) {
		player.performCommand(command);

		player.assertNoMoreSaid();
		assertTrue(Config.isSortingEnabled(plugin.getDataFolder(), Config.CHEST));
	}

	@Test
	void tabCompletionOffersTheSubcommandsForTheFirstArgument() {
		assertEquals(List.of("togglechestsorting", "togglebarrelsorting", "toggleshulkersorting", "toggleendersorting"),
				server.getCommandTabComplete(player, "invtweaks "));
		assertEquals(List.of(), server.getCommandTabComplete(player, "invtweaks togglechestsorting "));
	}

	@ParameterizedTest
	@CsvSource({ "CHEST, 0, true", "BARREL, 1, true", "SHULKER_BOX, 2, false", "ENDER_CHEST, 3, false" })
	void closingAContainerSortsItOnlyWhenEnabled(InventoryType container, int type, boolean enabledByDefault) {
		assertEquals(enabledByDefault, isSortedOnClose(container));

		Config.toggleSorting(plugin.getDataFolder(), type);

		assertEquals(!enabledByDefault, isSortedOnClose(container));
	}

	@Test
	void closingOtherContainersChangesNothing() {
		assertFalse(isSortedOnClose(InventoryType.DISPENSER));
	}

	@ParameterizedTest
	@EnumSource(names = { "CHEST", "BARREL", "SHULKER_BOX", "ENDER_CHEST" })
	void menusOfOtherPluginsAreNotSorted(InventoryType type) {
		Config.toggleSorting(plugin.getDataFolder(), Config.SHULKER);
		Config.toggleSorting(plugin.getDataFolder(), Config.ENDER);

		assertFalse(isSortedOnClose(inventory(null, type)));
	}

	@Test
	void doubleChestsAndChestVehiclesAreSorted() {
		assertTrue(isSortedOnClose(inventory(new DoubleChest(null), InventoryType.CHEST)));
		assertTrue(isSortedOnClose(inventory(holder(StorageMinecart.class), InventoryType.CHEST)));
	}

	@Test
	void saddlebagsAreNotSorted() {
		assertFalse(isSortedOnClose(inventory(holder(ChestedHorse.class), InventoryType.CHEST)));
	}

	@Test
	void everyPlayerMaySortButOnlyOperatorsMayChangeTheConfig() {
		// MockBukkit ignores the defaults, so this checks what the plugin declares
		assertEquals(PermissionDefault.TRUE, defaultOf("invtweaks.sort"));
		assertEquals(PermissionDefault.OP, defaultOf("invtweaks.base"));
	}

	@Test
	void lastPlacedBlockIsRefilledInTheMainHand() {
		inv.setItemInMainHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, SPARE_STONE);

		placeStone(EquipmentSlot.HAND);

		assertEquals(SPARE_STONE, inv.getItemInMainHand());
		assertNull(inv.getItem(SPARE_SLOT));
	}

	/** Regression test for https://github.com/ManatorDE/InvTweaks/issues/1 */
	@Test
	void lastPlacedBlockIsRefilledInTheOffHand() {
		inv.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
		inv.setItemInOffHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, SPARE_STONE);

		placeStone(EquipmentSlot.OFF_HAND);

		assertEquals(new ItemStack(Material.DIAMOND_SWORD), inv.getItemInMainHand());
		assertEquals(SPARE_STONE, inv.getItemInOffHand());
		assertNull(inv.getItem(SPARE_SLOT));
	}

	@ParameterizedTest
	@EnumSource(names = { "HAND", "OFF_HAND" })
	void nothingIsRefilledWhileBlocksAreLeft(EquipmentSlot hand) {
		inv.setItemInMainHand(new ItemStack(Material.STONE, 2));
		inv.setItemInOffHand(new ItemStack(Material.STONE, 2));
		inv.setItem(SPARE_SLOT, SPARE_STONE);

		placeStone(hand);

		assertEquals(SPARE_STONE, inv.getItem(SPARE_SLOT));
	}

	@ParameterizedTest
	@EnumSource(names = { "HAND", "OFF_HAND" })
	void nothingIsRefilledWithoutAMatchingSpare(EquipmentSlot hand) {
		inv.setItem(hand, new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, new ItemStack(Material.DIRT));

		placeStone(hand);

		assertTrue(isEmpty(hand));
		assertEquals(new ItemStack(Material.DIRT), inv.getItem(SPARE_SLOT));
	}

	@Test
	void cancelledPlacingKeepsTheLastBlock() {
		inv.setItemInMainHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, SPARE_STONE);

		place(Material.STONE, EquipmentSlot.HAND, true);

		assertEquals(new ItemStack(Material.STONE), inv.getItemInMainHand());
		assertEquals(SPARE_STONE, inv.getItem(SPARE_SLOT));
	}

	/** In creative mode, placing does not use up the item. */
	@Test
	void nothingIsRefilledWhenTheItemStaysInTheHand() {
		inv.setItemInMainHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, SPARE_STONE);
		Block block = player.getWorld().getBlockAt(0, 10, 0);

		server.getPluginManager().callEvent(new BlockPlaceEvent(block, block.getState(), block,
				inv.getItemInMainHand(), player, true, EquipmentSlot.HAND));
		server.getScheduler().performOneTick();

		assertEquals(new ItemStack(Material.STONE), inv.getItemInMainHand());
		assertEquals(SPARE_STONE, inv.getItem(SPARE_SLOT));
	}

	@Test
	void itemsThatDifferFromTheirBlockAreRefilled() {
		ItemStack spare = new ItemStack(Material.REDSTONE, 5);
		inv.setItemInMainHand(new ItemStack(Material.REDSTONE));
		inv.setItem(SPARE_SLOT, spare);

		place(Material.REDSTONE_WIRE, EquipmentSlot.HAND, false);

		assertEquals(spare, inv.getItemInMainHand());
	}

	@Test
	void brokenArmorNeverReplacesTheHeldItem() {
		inv.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
		inv.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
		inv.setItem(SPARE_SLOT, new ItemStack(Material.IRON_CHESTPLATE));

		breakItem(EquipmentSlot.CHEST);

		assertEquals(new ItemStack(Material.DIAMOND_SWORD), inv.getItemInMainHand());
		assertEquals(new ItemStack(Material.IRON_CHESTPLATE), inv.getItem(SPARE_SLOT));
	}

	@Test
	void brokenShieldIsReplacedInTheOffHand() {
		inv.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
		inv.setItemInOffHand(new ItemStack(Material.SHIELD));
		inv.setItem(SPARE_SLOT, new ItemStack(Material.SHIELD));

		breakItem(EquipmentSlot.OFF_HAND);

		assertEquals(new ItemStack(Material.DIAMOND_SWORD), inv.getItemInMainHand());
		assertEquals(new ItemStack(Material.SHIELD), inv.getItemInOffHand());
		assertNull(inv.getItem(SPARE_SLOT));
	}

	@Test
	void brokenToolIsReplacedByTheSameType() {
		inv.setItem(10, new ItemStack(Material.STONE_PICKAXE));
		inv.setItem(11, new ItemStack(Material.IRON_PICKAXE));

		breakIronPickaxe();

		assertEquals(new ItemStack(Material.IRON_PICKAXE), inv.getItemInMainHand());
		assertEquals(new ItemStack(Material.STONE_PICKAXE), inv.getItem(10));
		assertNull(inv.getItem(11));
	}

	@Test
	void brokenToolIsNotReplacedByAnotherType() {
		inv.setItem(10, new ItemStack(Material.STONE_PICKAXE));

		breakIronPickaxe();

		assertEquals(new ItemStack(Material.STONE_PICKAXE), inv.getItem(10));
	}

	private PermissionDefault defaultOf(String permission) {
		return plugin.getDescription().getPermissions().stream().filter(p -> p.getName().equals(permission))
				.findFirst().orElseThrow().getDefault();
	}

	private boolean isEmpty(EquipmentSlot slot) {
		ItemStack item = inv.getItem(slot);
		return item == null || item.getType() == Material.AIR;
	}

	/** An entity with an inventory. MockBukkit has none, and the plugin only looks at its type. */
	private static InventoryHolder holder(Class<? extends InventoryHolder> type) {
		return (InventoryHolder) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type },
				(proxy, method, args) -> {
					throw new UnsupportedOperationException(method.getName());
				});
	}

	private boolean isSortedOnClose(InventoryType type) {
		return isSortedOnClose(container(type));
	}

	private boolean isSortedOnClose(Inventory container) {
		container.clear();
		container.setItem(5, new ItemStack(Material.STONE));
		openAndClose(container);
		return container.getItem(0) != null;
	}

	private void breakIronPickaxe() {
		inv.setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
		breakItem(EquipmentSlot.HAND);
	}

	/** Like a real server, calls the event first and removes the item afterwards. */
	private void breakItem(EquipmentSlot slot) {
		server.getPluginManager().callEvent(new PlayerItemBreakEvent(player, inv.getItem(slot)));
		inv.setItem(slot, null);
		server.getScheduler().performOneTick();
	}

	private void placeStone(EquipmentSlot hand) {
		place(Material.STONE, hand, false);
	}

	/** Like a real server, calls the event first and uses up the item afterwards, unless the event is cancelled. */
	private void place(Material placed, EquipmentSlot hand, boolean cancelled) {
		Block block = player.getWorld().getBlockAt(0, 10, 0);
		block.setType(placed);
		ItemStack item = inv.getItem(hand);
		BlockPlaceEvent event = new BlockPlaceEvent(block, block.getState(), block, item, player, true, hand);
		event.setCancelled(cancelled);
		server.getPluginManager().callEvent(event);
		if (!event.isCancelled()) {
			inv.setItem(hand, item.getAmount() == 1 ? null : new ItemStack(item.getType(), item.getAmount() - 1));
		}
		server.getScheduler().performOneTick();
	}

}
