package de.manator.invtweaks.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;

import de.manator.invtweaks.ContainerType;
import de.manator.invtweaks.Messages;
import de.manator.invtweaks.SettingsStore;

/** /invtweaks changes the config for the whole server. */
public class ConfigCommand implements TabExecutor {

	private static final String RELOAD = "reload";

	private final SettingsStore settings;

	public ConfigCommand(SettingsStore settings) {
		this.settings = settings;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		String subcommand = String.join(" ", args).toLowerCase(Locale.ROOT);
		if (RELOAD.equals(subcommand)) {
			settings.reload();
			Messages.send(sender, "reloaded");
			return true;
		}
		for (ContainerType type : ContainerType.values()) {
			if (type.subcommand().equals(subcommand)) {
				Messages.sendState(sender, type.key(), settings.toggle(type));
				return true;
			}
		}
		Messages.send(sender, "usage", "/invtweaks <" + String.join("|", subcommands()) + ">");
		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
		return args.length == 1
				? subcommands().stream().filter(arg -> StringUtil.startsWithIgnoreCase(arg, args[0])).toList()
				: List.of();
	}

	private static List<String> subcommands() {
		List<String> subcommands = new ArrayList<>(List.of(RELOAD));
		for (ContainerType type : ContainerType.values()) {
			subcommands.add(type.subcommand());
		}
		return subcommands;
	}

}
