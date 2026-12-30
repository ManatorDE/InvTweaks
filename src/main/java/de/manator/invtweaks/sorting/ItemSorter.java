package de.manator.invtweaks.sorting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Merges and sorts item stacks. */
public class ItemSorter {

	private final Comparator<List<ItemStack>> order;

	/** Categories that are missing in the given order come last. */
	public ItemSorter(SortMode mode, List<Category> categories) {
		List<Category> allCategories = new ArrayList<>(categories);
		allCategories.addAll(List.of(Category.values()));

		Comparator<List<ItemStack>> byName = Comparator.comparing(stacks -> typeOf(stacks).name());
		order = switch (mode) {
		case NAME -> byName;
		case AMOUNT -> Comparator.<List<ItemStack>>comparingInt(ItemSorter::amountOf).reversed().thenComparing(byName);
		case CATEGORY -> Comparator
				.<List<ItemStack>>comparingInt(stacks -> allCategories.indexOf(Category.of(typeOf(stacks))))
				.thenComparing(byName);
		};
	}

	/**
	 * Returns the sorted items in an array of the same length, with the empty slots at the end. The given items stay
	 * unchanged.
	 *
	 * @throws IllegalStateException if the result does not contain exactly the same items
	 */
	public ItemStack[] sort(ItemStack... items) {
		List<List<ItemStack>> groups = new ArrayList<>();
		for (ItemStack item : items) {
			if (!isEmpty(item)) {
				add(groups, item.clone());
			}
		}
		groups.sort(order);

		ItemStack[] sorted = groups.stream().flatMap(List::stream).toArray(size -> new ItemStack[items.length]);
		if (!count(items).equals(count(sorted))) {
			throw new IllegalStateException("Sorting would have changed the items, so nothing was sorted");
		}
		return sorted;
	}

	public static boolean isEmpty(ItemStack item) {
		return item == null || item.getType() == Material.AIR;
	}

	/** Each group holds the stacks of one kind of item, of which only the last one has space left. */
	private static void add(List<List<ItemStack>> groups, ItemStack item) {
		for (List<ItemStack> group : groups) {
			if (group.get(0).isSimilar(item)) {
				addToGroup(group, item);
				return;
			}
		}
		groups.add(new ArrayList<>(List.of(item)));
	}

	private static void addToGroup(List<ItemStack> group, ItemStack item) {
		ItemStack last = group.get(group.size() - 1);
		// Some plugins make stacks that are larger than allowed, those stay as they are
		int moved = Math.max(0, Math.min(item.getAmount(), item.getMaxStackSize() - last.getAmount()));
		last.setAmount(last.getAmount() + moved);
		if (moved < item.getAmount()) {
			item.setAmount(item.getAmount() - moved);
			group.add(item);
		}
	}

	private static Map<ItemStack, Integer> count(ItemStack... items) {
		Map<ItemStack, Integer> amounts = new HashMap<>();
		for (ItemStack item : items) {
			if (!isEmpty(item)) {
				ItemStack single = item.clone();
				single.setAmount(1);
				amounts.merge(single, item.getAmount(), Integer::sum);
			}
		}
		return amounts;
	}

	private static Material typeOf(List<ItemStack> stacks) {
		return stacks.get(0).getType();
	}

	private static int amountOf(List<ItemStack> stacks) {
		return stacks.stream().mapToInt(ItemStack::getAmount).sum();
	}

}
