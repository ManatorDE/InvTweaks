package de.manator.invtweaks.commands;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import de.manator.invtweaks.LockMenu;
import de.manator.invtweaks.Messages;
import de.manator.invtweaks.PlayerPreferences;
import de.manator.invtweaks.PlayerPreferences.Preference;
import de.manator.invtweaks.PlayerStorage;
import de.manator.invtweaks.SettingsStore;

/** /sort sorts the own inventory, its subcommands change the personal settings. */
public class SortCommand implements TabExecutor {

	private static final String AUTO = "auto";
	private static final String REFILL = "refill";
	private static final String CLICK = "click";
	private static final String LOCK = "lock";
	private static final List<String> SUBCOMMANDS = List.of(AUTO, REFILL, CLICK, LOCK);

	private final SettingsStore settings;
	private final PlayerPreferences preferences;
	private final PlayerStorage storage;
	private final LockMenu lockMenu;

	public SortCommand(SettingsStore settings, PlayerPreferences preferences, PlayerStorage storage,
			LockMenu lockMenu) {
		this.settings = settings;
		this.preferences = preferences;
		this.storage = storage;
		this.lockMenu = lockMenu;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player player)) {
			Messages.send(sender, "players-only");
			return true;
		}
		switch (String.join(" ", args)) {
		case "" -> storage.sort(player, settings.get().sorter());
		case AUTO -> toggle(player, Preference.AUTO, AUTO);
		case REFILL -> toggle(player, Preference.REFILL, REFILL);
		case CLICK -> toggle(player, Preference.CLICK, CLICK);
		case LOCK -> lockMenu.open(player);
		default -> Messages.send(player, "usage", "/sort [" + String.join("|", SUBCOMMANDS) + "]");
		}
		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
		return args.length == 1
				? SUBCOMMANDS.stream().filter(arg -> StringUtil.startsWithIgnoreCase(arg, args[0])).toList()
				: List.of();
	}

	private void toggle(Player player, Preference preference, String messageKey) {
		Messages.sendState(player, messageKey, preferences.toggle(player, preference));
	}

}
