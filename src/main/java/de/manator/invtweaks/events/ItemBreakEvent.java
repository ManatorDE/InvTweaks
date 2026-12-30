package de.manator.invtweaks.events;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.plugin.Plugin;

public class ItemBreakEvent implements Listener {

	private final HandRefill refill;

	public ItemBreakEvent(Plugin plugin) {
		refill = new HandRefill(plugin);
	}

	@EventHandler
	public void itemBreakEvent(PlayerItemBreakEvent e) {
		refill.refillWhenUsedUp(e.getPlayer(), e.getBrokenItem().getType());
	}

}
