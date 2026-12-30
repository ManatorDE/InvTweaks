package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SettingsStoreTest extends MockServerTest {

	private static final Set<ContainerType> DEFAULTS = Set.of(ContainerType.CHEST, ContainerType.BARREL);

	private Path file;
	private SettingsStore store;

	@BeforeEach
	void findConfig() {
		file = plugin.getDataFolder().toPath().resolve("config.yml");
		store = new SettingsStore(plugin);
	}

	@Test
	void createsAMissingConfig() throws IOException {
		Files.delete(file);

		store.reload();

		assertTrue(Files.exists(file));
		assertEquals(DEFAULTS, store.get().autoSorted());
	}

	@Test
	void takesOverTheOldFormat() throws IOException {
		write("Toggle-Chest-Sorting: false", "Toggle-Barrel-Sorting: true", "Toggle-Shulker-Box-Sorting: false",
				"Toggle-Ender-Chest-Sorting: true");

		store.reload();

		assertEquals(Set.of(ContainerType.BARREL, ContainerType.ENDER_CHEST), store.get().autoSorted());
		String migrated = Files.readString(file);
		assertFalse(migrated.contains("Toggle-"));
		assertTrue(migrated.contains("# How items are sorted"));

		store.reload();
		assertEquals(migrated, Files.readString(file));
	}

	@Test
	void togglesAreSavedAndKeepTheComments() throws IOException {
		store.reload();

		assertFalse(store.toggle(ContainerType.CHEST));
		assertEquals(Set.of(ContainerType.BARREL), store.get().autoSorted());

		store.reload();
		assertEquals(Set.of(ContainerType.BARREL), store.get().autoSorted());
		assertTrue(Files.readString(file).contains("# How items are sorted"));
	}

	@Test
	void reloadCommandAppliesChangesInTheFile() throws IOException {
		write("sort-by: name");
		inv.setItem(9, new ItemStack(Material.STONE));
		inv.setItem(10, new ItemStack(Material.APPLE));

		runCommand("invtweaks reload");
		runCommand("sort");

		assertEquals("[InvTweaks] The config was reloaded.", player.nextMessage());
		assertEquals(Material.APPLE, inv.getItem(9).getType());
	}

	@Test
	void unknownValuesAreIgnored() throws IOException {
		write("sort-by: color", "categories: [unknown, food]");
		store.reload();
		ItemStack stone = new ItemStack(Material.STONE);
		ItemStack apple = new ItemStack(Material.APPLE);

		assertEquals(List.of(apple, stone), List.of(store.get().sorter().sort(stone, apple)));
	}

	@ParameterizedTest
	@CsvSource({ "0, 1", "5, 5", "1000, 16" })
	void limitsTheStashRadius(int configured, int used) throws IOException {
		write("stash-radius: " + configured);

		store.reload();

		assertEquals(used, store.get().stashRadius());
	}

	private void write(String... lines) throws IOException {
		Files.write(file, List.of(lines));
	}

}
