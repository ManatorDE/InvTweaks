package de.manator.invtweaks.commands;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.block.ShulkerBox;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.Event.Result;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.loot.Lootable;

import de.manator.invtweaks.Messages;
import de.manator.invtweaks.PlayerStorage;
import de.manator.invtweaks.SettingsStore;
import de.manator.invtweaks.sorting.ItemSorter;

/** /stash moves items from the inventory into containers nearby that already hold items of the same type. */
public class StashCommand implements TabExecutor {

	private static final int CHUNK_BITS = 4;

	private final SettingsStore settings;
	private final PlayerStorage storage;

	public StashCommand(SettingsStore settings, PlayerStorage storage) {
		this.settings = settings;
		this.storage = storage;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player player)) {
			Messages.send(sender, "players-only");
			return true;
		}
		int items = 0;
		int containers = 0;
		for (Container container : findContainers(player.getLocation(), settings.get().stashRadius())) {
			int moved = hasItemsFor(player, container.getInventory()) && mayOpen(player, container)
					? stash(player, container.getInventory())
					: 0;
			items += moved;
			containers += moved > 0 ? 1 : 0;
		}
		if (items == 0) {
			Messages.send(player, "stashed-nothing");
		} else {
			Messages.send(player, "stashed", items, containers);
		}
		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
		return List.of();
	}

	/** Returns the containers in loaded chunks around the center, the closest first. */
	private static List<Container> findContainers(Location center, int radius) {
		World world = center.getWorld();
		List<Container> found = new ArrayList<>();
		for (int x = center.getBlockX() - radius >> CHUNK_BITS; x <= center.getBlockX() + radius >> CHUNK_BITS; x++) {
			for (int z = center.getBlockZ() - radius >> CHUNK_BITS; z <= center.getBlockZ()
					+ radius >> CHUNK_BITS; z++) {
				if (world.isChunkLoaded(x, z)) {
					for (BlockState state : world.getChunkAt(x, z).getTileEntities()) {
						if (isStorage(state) && state.getLocation().distanceSquared(center) <= radius * radius) {
							found.add((Container) state);
						}
					}
				}
			}
		}
		found.sort(Comparator.comparingDouble(container -> container.getLocation().distanceSquared(center)));
		return found;
	}

	/** Leaves out chests whose loot is not generated yet, because looking into them would generate it. */
	private static boolean isStorage(BlockState state) {
		return (state instanceof Chest || state instanceof Barrel || state instanceof ShulkerBox)
				&& !((Container) state).isLocked()
				&& !(state instanceof Lootable lootable && lootable.getLootTable() != null);
	}

	/** Asks the protection plugins by announcing a right click on the container, as if the player opened it. */
	private static boolean mayOpen(Player player, Container container) {
		Block block = container.getBlock();
		PlayerInteractEvent event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, null, block,
				BlockFace.UP, EquipmentSlot.HAND);
		Bukkit.getPluginManager().callEvent(event);
		return event.useInteractedBlock() != Result.DENY;
	}

	private boolean hasItemsFor(Player player, Inventory container) {
		return storage.unlockedSlots(player).stream().map(player.getInventory()::getItem)
				.anyMatch(item -> !ItemSorter.isEmpty(item) && container.contains(item.getType()));
	}

	private int stash(Player player, Inventory container) {
		PlayerInventory inv = player.getInventory();
		int moved = 0;
		for (int slot : storage.unlockedSlots(player)) {
			ItemStack item = inv.getItem(slot);
			if (!ItemSorter.isEmpty(item) && container.contains(item.getType())) {
				int amount = item.getAmount();
				ItemStack rest = container.addItem(item.clone()).get(0);
				inv.setItem(slot, rest);
				moved += amount - (rest == null ? 0 : rest.getAmount());
			}
		}
		return moved;
	}

}
