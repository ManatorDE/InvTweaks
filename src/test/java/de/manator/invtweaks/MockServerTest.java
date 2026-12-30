package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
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

	@BeforeEach
	void startServer() {
		server = MockBukkit.mock();
		plugin = MockBukkit.load(Main.class);
		// MockBukkit creates the empty data folder in advance, a real server leaves that to the plugin
		assertTrue(plugin.getDataFolder().delete());
		Config.createConfig(plugin.getDataFolder());
		player = new PlayerMock(server, "Tester") {
			@Override
			public PlayerInventoryMock getInventory() {
				return inv;
			}
		};
		inv = new StoragePlayerInventory(player);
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

	/** Returns a copy of the contents like a real server does, MockBukkit returns the live array. */
	protected static Inventory container(InventoryType type) {
		return new InventoryMock(null, type) {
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
