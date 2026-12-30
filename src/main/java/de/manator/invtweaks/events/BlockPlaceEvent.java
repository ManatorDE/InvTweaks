package de.manator.invtweaks.events;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class BlockPlaceEvent implements Listener {

	private final HandRefill refill;

	public BlockPlaceEvent(Plugin plugin) {
		refill = new HandRefill(plugin);
	}

	@EventHandler(ignoreCancelled = true)
	public void blockPlaceEvent(org.bukkit.event.block.BlockPlaceEvent e) {
		// The item and not the block, because some differ, such as redstone and redstone wire
		ItemStack placed = e.getItemInHand();
		if (placed.getAmount() == 1) {
			refill.refillWhenUsedUp(e.getPlayer(), placed.getType());
		}
	}

}
