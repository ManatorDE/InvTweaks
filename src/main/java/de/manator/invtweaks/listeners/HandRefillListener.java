package de.manator.invtweaks.listeners;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import de.manator.invtweaks.PlayerPreferences;
import de.manator.invtweaks.PlayerPreferences.Preference;
import de.manator.invtweaks.PlayerStorage;
import de.manator.invtweaks.PlayerTasks;
import de.manator.invtweaks.sorting.ItemSorter;

/** Moves a spare item from the inventory into a hand that was just used up. */
public class HandRefillListener implements Listener {

	private static final int OFF_HAND_SLOT = 40;

	private final PlayerPreferences preferences;
	private final PlayerTasks tasks;

	public HandRefillListener(PlayerPreferences preferences, PlayerTasks tasks) {
		this.preferences = preferences;
		this.tasks = tasks;
	}

	@EventHandler(ignoreCancelled = true)
	public void onBlockPlace(BlockPlaceEvent event) {
		// The item and not the block, because some differ, such as redstone and redstone wire
		refillWhenUsedUp(event.getPlayer(), event.getItemInHand());
	}

	@EventHandler(ignoreCancelled = true)
	public void onItemConsume(PlayerItemConsumeEvent event) {
		refillWhenUsedUp(event.getPlayer(), event.getItem());
	}

	@EventHandler
	public void onItemBreak(PlayerItemBreakEvent event) {
		refillWhenUsedUp(event.getPlayer(), event.getBrokenItem());
	}

	/**
	 * Refills the hands that hold the given item now and are empty in the next tick. Waiting for the server to use up
	 * the item means that a refill can never overwrite one, for example when the event is cancelled later on.
	 */
	private void refillWhenUsedUp(Player player, ItemStack used) {
		if (used.getAmount() == 1 && preferences.isEnabled(player, Preference.REFILL)) {
			ItemStack wanted = used.clone();
			refillWhenUsedUp(player, wanted, player.getInventory().getHeldItemSlot());
			refillWhenUsedUp(player, wanted, OFF_HAND_SLOT);
		}
	}

	private void refillWhenUsedUp(Player player, ItemStack wanted, int hand) {
		PlayerInventory inv = player.getInventory();
		if (hasType(inv.getItem(hand), wanted.getType())) {
			tasks.runNextTick(player, () -> {
				if (player.isOnline() && ItemSorter.isEmpty(inv.getItem(hand))) {
					moveBestSpare(inv, wanted, hand);
				}
			});
		}
	}

	private static void moveBestSpare(PlayerInventory inv, ItemStack wanted, int hand) {
		int end = inv.getStorageContents().length;
		int best = -1;
		int bestLikeness = -1;
		for (int slot = PlayerStorage.FIRST_SLOT; slot < end; slot++) {
			ItemStack spare = inv.getItem(slot);
			if (hasType(spare, wanted.getType()) && likeness(spare, wanted) > bestLikeness) {
				best = slot;
				bestLikeness = likeness(spare, wanted);
			}
		}
		if (best >= 0) {
			ItemStack spare = inv.getItem(best);
			inv.clear(best);
			inv.setItem(hand, spare);
		}
	}

	/** Equal items are the most alike, then those that share the most enchantment levels. */
	private static int likeness(ItemStack spare, ItemStack wanted) {
		if (spare.isSimilar(wanted)) {
			return Integer.MAX_VALUE;
		}
		int shared = 0;
		for (Enchantment enchantment : wanted.getEnchantments().keySet()) {
			shared += Math.min(wanted.getEnchantmentLevel(enchantment), spare.getEnchantmentLevel(enchantment));
		}
		return shared;
	}

	private static boolean hasType(ItemStack item, Material type) {
		return item != null && item.getType() == type;
	}

}
