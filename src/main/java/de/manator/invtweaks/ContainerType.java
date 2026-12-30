package de.manator.invtweaks;

import org.bukkit.event.inventory.InventoryType;

/** The containers that can be sorted automatically. */
public enum ContainerType {

	CHEST("chest", "togglechestsorting", "Toggle-Chest-Sorting"),
	BARREL("barrel", "togglebarrelsorting", "Toggle-Barrel-Sorting"),
	SHULKER_BOX("shulker-box", "toggleshulkersorting", "Toggle-Shulker-Box-Sorting"),
	ENDER_CHEST("ender-chest", "toggleendersorting", "Toggle-Ender-Chest-Sorting");

	private final String key;
	private final String subcommand;
	private final String legacyPath;

	ContainerType(String key, String subcommand, String legacyPath) {
		this.key = key;
		this.subcommand = subcommand;
		this.legacyPath = legacyPath;
	}

	/** The name in the config and in the message files. */
	public String key() {
		return key;
	}

	/** The argument of /invtweaks that turns the sorting on or off. */
	public String subcommand() {
		return subcommand;
	}

	String configPath() {
		return "auto-sort." + key;
	}

	/** The path in config files from before version 1.0.0. */
	String legacyPath() {
		return legacyPath;
	}

	/** Returns the container for an inventory type, or null if it is never sorted automatically. */
	public static ContainerType of(InventoryType type) {
		return switch (type) {
		case CHEST -> CHEST;
		case BARREL -> BARREL;
		case SHULKER_BOX -> SHULKER_BOX;
		case ENDER_CHEST -> ENDER_CHEST;
		default -> null;
		};
	}

}
