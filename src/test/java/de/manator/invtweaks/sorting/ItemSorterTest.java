package de.manator.invtweaks.sorting;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemSorterTest {

	private static final int SLOTS = 27;

	@BeforeEach
	void startServer() {
		MockBukkit.mock();
	}

	@AfterEach
	void stopServer() {
		MockBukkit.unmock();
	}

	@Test
	void sortsByCategoryAndThenByName() {
		assertSorted(SortMode.CATEGORY, items(item(Material.STICK, 1), item(Material.BREAD, 1),
				item(Material.STONE, 1), null, item(Material.IRON_AXE, 1), item(Material.DIRT, 1)),
				item(Material.DIRT, 1), item(Material.STONE, 1), item(Material.IRON_AXE, 1), item(Material.BREAD, 1),
				item(Material.STICK, 1));
	}

	@Test
	void usesTheGivenOrderOfCategories() {
		ItemStack[] sorted = new ItemSorter(SortMode.CATEGORY, List.of(Category.FOOD, Category.TOOLS))
				.sort(item(Material.STONE, 1), item(Material.IRON_AXE, 1), item(Material.BREAD, 1));

		assertArrayEquals(
				new ItemStack[] { item(Material.BREAD, 1), item(Material.IRON_AXE, 1), item(Material.STONE, 1) },
				sorted);
	}

	@Test
	void sortsByName() {
		assertSorted(SortMode.NAME, items(item(Material.STONE, 1), item(Material.BREAD, 1), item(Material.DIRT, 1)),
				item(Material.BREAD, 1), item(Material.DIRT, 1), item(Material.STONE, 1));
	}

	@Test
	void sortsByTheTotalAmount() {
		assertSorted(SortMode.AMOUNT, items(item(Material.APPLE, 50), item(Material.STONE, 40),
				item(Material.STONE, 40), item(Material.DIRT, 50)),
				item(Material.STONE, 64), item(Material.STONE, 16), item(Material.APPLE, 50), item(Material.DIRT, 50));
	}

	/** Up to version 0.0.4, stacks were only merged when they happened to end up next to each other. */
	@Test
	void mergesAllStacksOfTheSameItem() {
		assertSorted(SortMode.CATEGORY,
				items(item(Material.STONE, 20), named("a", 40), item(Material.STONE, 50), named("b", 1), named("a", 40)),
				item(Material.STONE, 64), item(Material.STONE, 6), named("a", 64), named("a", 16), named("b", 1));
	}

	@Test
	void keepsStacksThatAreLargerThanAllowed() {
		assertSorted(SortMode.CATEGORY, items(item(Material.IRON_AXE, 5), item(Material.IRON_AXE, 1)),
				item(Material.IRON_AXE, 5), item(Material.IRON_AXE, 1));
	}

	@Test
	void leavesTheGivenItemsUnchanged() {
		ItemStack[] items = { item(Material.STONE, 20), item(Material.STONE, 20) };

		new ItemSorter(SortMode.NAME, List.of()).sort(items);

		assertArrayEquals(new ItemStack[] { item(Material.STONE, 20), item(Material.STONE, 20) }, items);
	}

	@ParameterizedTest
	@EnumSource
	void neverLosesOrDuplicatesItems(SortMode mode) {
		Random random = new Random(42);
		Material[] types = { Material.STONE, Material.DIRT, Material.ENDER_PEARL, Material.DIAMOND_SWORD };
		for (int run = 0; run < 100; run++) {
			ItemStack[] items = new ItemStack[SLOTS];
			for (int i = 0; i < items.length; i++) {
				if (random.nextBoolean()) {
					Material type = types[random.nextInt(types.length)];
					items[i] = item(type, 1 + random.nextInt(type.getMaxStackSize()));
				}
			}

			ItemStack[] sorted = new ItemSorter(mode, List.of()).sort(items);

			assertEquals(SLOTS, sorted.length);
			assertEquals(count(items), count(sorted));
			assertTrue(Arrays.stream(sorted).dropWhile(ItemSorterTest::isPresent).noneMatch(ItemSorterTest::isPresent));
		}
	}

	@ParameterizedTest
	@CsvSource({ "OAK_LOG, BLOCKS", "CARVED_PUMPKIN, BLOCKS", "NETHERITE_PICKAXE, TOOLS", "IRON_AXE, TOOLS",
			"FISHING_ROD, TOOLS", "BLAZE_ROD, MISC", "BREEZE_ROD, MISC", "DIAMOND_SWORD, WEAPONS", "MACE, WEAPONS",
			"SPECTRAL_ARROW, WEAPONS", "ELYTRA, ARMOR", "LEATHER_BOOTS, ARMOR", "GOLDEN_APPLE, FOOD",
			"SPLASH_POTION, POTIONS", "STICK, MISC" })
	void knowsTheCategoryOfAnItem(Material type, Category expected) {
		assertEquals(expected, Category.of(type));
	}

	private static void assertSorted(SortMode mode, ItemStack[] items, ItemStack... expected) {
		assertArrayEquals(items(expected), new ItemSorter(mode, List.of()).sort(items));
	}

	private static boolean isPresent(ItemStack item) {
		return item != null;
	}

	private static Map<Material, Integer> count(ItemStack... items) {
		Map<Material, Integer> amounts = new HashMap<>();
		for (ItemStack item : items) {
			if (item != null) {
				amounts.merge(item.getType(), item.getAmount(), Integer::sum);
			}
		}
		return amounts;
	}

	private static ItemStack[] items(ItemStack... items) {
		return Arrays.copyOf(items, SLOTS);
	}

	private static ItemStack item(Material type, int amount) {
		return new ItemStack(type, amount);
	}

	private static ItemStack named(String name, int amount) {
		ItemStack item = item(Material.STONE, amount);
		ItemMeta meta = item.getItemMeta();
		meta.setDisplayName(name);
		item.setItemMeta(meta);
		return item;
	}

}
