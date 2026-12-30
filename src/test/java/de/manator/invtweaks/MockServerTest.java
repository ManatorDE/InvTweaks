package de.manator.invtweaks;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;

/** Loads the whole plugin into a simulated server, with one operator online. */
abstract class MockServerTest {

	protected ServerMock server;
	protected Main plugin;
	protected PlayerMock player;
	protected PlayerInventory inv;

	@BeforeEach
	void startServer() throws IOException {
		server = MockBukkit.mock();
		turnOffStatistics();
		plugin = MockBukkit.load(Main.class);
		player = server.addPlayer();
		player.setOp(true);
		inv = player.getInventory();
	}

	@AfterEach
	void stopServer() {
		MockBukkit.unmock();
	}

	/** Keeps the simulated servers out of the statistics on bstats.org. */
	private void turnOffStatistics() throws IOException {
		YamlConfiguration config = new YamlConfiguration();
		config.set("enabled", false);
		config.save(new File(server.getPluginManager().getParentTemporaryDirectory(), "bStats/config.yml"));
	}

	/** A container that stands in the world, or the player's own ender chest. */
	protected Inventory container(InventoryType type) {
		if (type == InventoryType.ENDER_CHEST) {
			return player.getEnderChest();
		}
		Block block = player.getWorld().getBlockAt(0, 20, 0);
		block.setType(Material.valueOf(type.name()));
		return new InventoryMock((InventoryHolder) block.getState(), type);
	}

	/** An entity with an inventory, of which the plugin only looks at the type. */
	protected static InventoryHolder holder(Class<? extends InventoryHolder> type) {
		return (InventoryHolder) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type },
				(proxy, method, args) -> {
					throw new UnsupportedOperationException(method.getName());
				});
	}

	protected void runCommand(String command) {
		player.performCommand(command);
	}

}
