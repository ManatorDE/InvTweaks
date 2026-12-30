package de.manator.invtweaks.commands;

import java.util.Arrays;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.StringUtil;

import de.manator.invtweaks.Messages;
import de.manator.invtweaks.PlayerPreferences;
import de.manator.invtweaks.PlayerPreferences.Preference;
import de.manator.invtweaks.SettingsStore;

/** /sort sorts the own inventory, /sort auto and /sort refill change the personal settings. */
public class SortCommand implements TabExecutor {

	private static final int HOTBAR_SIZE = 9;
	private static final String AUTO = "auto";
	private static final String REFILL = "refill";

	private final SettingsStore settings;
	private final PlayerPreferences preferences;

	public SortCommand(SettingsStore settings, PlayerPreferences preferences) {
		this.settings = settings;
		this.preferences = preferences;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player player)) {
			Messages.send(sender, "players-only");
			return true;
		}
		switch (String.join(" ", args)) {
		case "" -> sortInventory(player);
		case AUTO -> toggle(player, Preference.AUTO, AUTO);
		case REFILL -> toggle(player, Preference.REFILL, REFILL);
		default -> Messages.send(player, "usage", "/sort [auto|refill]");
		}
		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
		return args.length == 1
				? List.of(AUTO, REFILL).stream().filter(arg -> StringUtil.startsWithIgnoreCase(arg, args[0])).toList()
				: List.of();
	}

	private void toggle(Player player, Preference preference, String messageKey) {
		Messages.sendState(player, messageKey, preferences.toggle(player, preference));
	}

	private void sortInventory(Player player) {
		ItemStack[] contents = player.getInventory().getStorageContents();
		ItemStack[] sorted = settings.get().sorter()
				.sort(Arrays.copyOfRange(contents, HOTBAR_SIZE, contents.length));
		System.arraycopy(sorted, 0, contents, HOTBAR_SIZE, sorted.length);
		player.getInventory().setStorageContents(contents);
	}

}
