package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Checks that /sort and closing a chest sort in the same way. */
class SortingTest extends MockServerTest {

	private static final int HOTBAR_SIZE = 9;
	private static final int SLOTS = 27;

	private enum Trigger {
		SORT_COMMAND, CHEST_CLOSE
	}

	@ParameterizedTest
	@EnumSource
	void sortsByTypeAndMovesEmptySlotsToTheEnd(Trigger trigger) {
		assertSorted(trigger, items(null, stone(1), null, new ItemStack(Material.DIRT)),
				new ItemStack(Material.DIRT), stone(1));
	}

	@ParameterizedTest
	@EnumSource
	void mergesStacksThatFitIntoOne(Trigger trigger) {
		assertSorted(trigger, items(stone(20), stone(30)), stone(50));
	}

	@ParameterizedTest
	@EnumSource
	void keepsTheRestWhenStacksDoNotFitIntoOne(Trigger trigger) {
		assertSorted(trigger, items(stone(40), stone(40)), stone(64), stone(16));
	}

	@ParameterizedTest
	@EnumSource
	void leavesFullStacksAlone(Trigger trigger) {
		assertSorted(trigger, items(stone(64), stone(3)), stone(64), stone(3));
	}

	@ParameterizedTest
	@EnumSource
	void mergesNamedItemsOnlyWithTheSameName(Trigger trigger) {
		assertSorted(trigger, items(named("a", 1), named("a", 2)), named("a", 3));
		assertSorted(trigger, items(named("a", 40), named("a", 40)), named("a", 64), named("a", 16));
		assertSorted(trigger, items(named("a", 1), named("b", 2)), named("a", 1), named("b", 2));
		assertSorted(trigger, items(named("a", 1), stone(2)), named("a", 1), stone(2));
		assertSorted(trigger, items(stone(2), named("a", 1)), stone(2), named("a", 1));
	}

	@ParameterizedTest
	@EnumSource
	void neverLosesOrDuplicatesItems(Trigger trigger) {
		Random random = new Random(42);
		Material[] types = { Material.STONE, Material.DIRT, Material.ENDER_PEARL, Material.DIAMOND_SWORD };
		for (int run = 0; run < 100; run++) {
			ItemStack[] items = new ItemStack[SLOTS];
			for (int i = 0; i < items.length; i++) {
				if (random.nextBoolean()) {
					Material type = types[random.nextInt(types.length)];
					items[i] = new ItemStack(type, 1 + random.nextInt(type.getMaxStackSize()));
				}
			}
			Map<Material, Integer> before = count(items);

			assertEquals(before, count(sort(trigger, items)));
		}
	}

	private void assertSorted(Trigger trigger, ItemStack[] items, ItemStack... expected) {
		assertArrayEquals(items(expected), sort(trigger, items));
	}

	private ItemStack[] sort(Trigger trigger, ItemStack... items) {
		if (trigger == Trigger.CHEST_CLOSE) {
			Inventory chest = container(InventoryType.CHEST);
			chest.setContents(items);
			openAndClose(chest);
			return chest.getContents();
		}
		for (int i = 0; i < SLOTS; i++) {
			inv.setItem(HOTBAR_SIZE + i, items[i]);
		}
		player.performCommand("sort");
		return Arrays.copyOfRange(inv.getContents(), HOTBAR_SIZE, HOTBAR_SIZE + SLOTS);
	}

	private static ItemStack[] items(ItemStack... items) {
		return Arrays.copyOf(items, SLOTS);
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

	private static ItemStack stone(int amount) {
		return new ItemStack(Material.STONE, amount);
	}

	private static ItemStack named(String name, int amount) {
		ItemStack item = stone(amount);
		ItemMeta meta = item.getItemMeta();
		meta.setDisplayName(name);
		item.setItemMeta(meta);
		return item;
	}

}
