package de.manator.invtweaks.sorting;

import java.util.Set;

import org.bukkit.Material;

/** Groups of items. They are derived from the item type alone. */
public enum Category {

	BLOCKS, TOOLS, WEAPONS, ARMOR, FOOD, POTIONS, MISC;

	private static final Set<String> TOOL_KINDS = Set.of("PICKAXE", "AXE", "SHOVEL", "HOE", "SHEARS", "STEEL", "ROD",
			"BRUSH", "SPYGLASS", "COMPASS", "CLOCK", "BUCKET");
	private static final Set<String> WEAPON_KINDS = Set.of("SWORD", "SPEAR", "BOW", "CROSSBOW", "TRIDENT", "MACE",
			"ARROW");
	private static final Set<String> ARMOR_KINDS = Set.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "ARMOR",
			"SHIELD", "ELYTRA");

	static Category of(Material type) {
		// The last word of a name tells the kind, such as in DIAMOND_PICKAXE
		String kind = type.name().substring(type.name().lastIndexOf('_') + 1);
		if (type.isBlock()) {
			return BLOCKS;
		}
		if (TOOL_KINDS.contains(kind) && type != Material.BLAZE_ROD && type != Material.BREEZE_ROD) {
			return TOOLS;
		}
		if (WEAPON_KINDS.contains(kind)) {
			return WEAPONS;
		}
		if (ARMOR_KINDS.contains(kind)) {
			return ARMOR;
		}
		if (type.isEdible()) {
			return FOOD;
		}
		return "POTION".equals(kind) ? POTIONS : MISC;
	}

}
