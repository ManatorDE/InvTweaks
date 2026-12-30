package de.manator.invtweaks;

import java.util.Arrays;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import be.seeseemelk.mockbukkit.inventory.InventoryMock;
import be.seeseemelk.mockbukkit.inventory.PlayerInventoryMock;

/** Loads the whole plugin into a simulated server, with one operator online. */
abstract class MockServerTest {

	protected ServerMock server;
	protected Main plugin;
	protected PlayerMock player;
	protected PlayerInventoryMock inv;
	private Inventory enderChest;

	@BeforeEach
	void startServer() {
		server = MockBukkit.mock();
		plugin = MockBukkit.load(Main.class);
		player = new PlayerMock(server, "Tester") {
			@Override
			public PlayerInventoryMock getInventory() {
				return inv;
			}

			@Override
			public Inventory getEnderChest() {
				return enderChest;
			}
		};
		inv = new StoragePlayerInventory(player);
		enderChest = inventory(player, InventoryType.ENDER_CHEST);
		server.addPlayer(player);
		player.setOp(true);
	}

	@AfterEach
	void stopServer() {
		MockBukkit.unmock();
	}

	protected void openAndClose(Inventory container) {
		player.openInventory(container);
		player.closeInventory();
	}

	/** A container that stands in the world, or the player's own ender chest. */
	protected Inventory container(InventoryType type) {
		if (type == InventoryType.ENDER_CHEST) {
			return player.getEnderChest();
		}
		Block block = player.getWorld().getBlockAt(0, 20, 0);
		block.setType(Material.valueOf(type.name()));
		return inventory((InventoryHolder) block.getState(), type);
	}

	/** Returns a copy of the contents like a real server does, MockBukkit returns the live array. */
	protected static Inventory inventory(InventoryHolder holder, InventoryType type) {
		return new InventoryMock(holder, type) {
			@Override
			public ItemStack[] getContents() {
				return super.getContents().clone();
			}
		};
	}

	/** Adds the method that MockBukkit does not implement for player inventories. */
	private static final class StoragePlayerInventory extends PlayerInventoryMock {

		StoragePlayerInventory(PlayerMock holder) {
			super(holder);
		}

		@Override
		public void setStorageContents(ItemStack[] items) {
			ItemStack[] contents = Arrays.copyOf(getContents(), getSize());
			System.arraycopy(items, 0, contents, 0, items.length);
			setContents(contents);
		}

	}

}
