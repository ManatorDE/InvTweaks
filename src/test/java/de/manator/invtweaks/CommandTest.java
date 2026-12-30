package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.manator.invtweaks.sorting.ItemSorter;

class CommandTest extends MockServerTest {

	@Test
	void sortKeepsTheHotbar() {
		inv.setItem(0, new ItemStack(Material.STONE, 5));
		inv.setItem(35, new ItemStack(Material.STONE, 10));

		runCommand("sort");

		assertEquals(new ItemStack(Material.STONE, 5), inv.getItem(0));
		assertEquals(new ItemStack(Material.STONE, 10), inv.getItem(9));
		assertTrue(ItemSorter.isEmpty(inv.getItem(35)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "sort", "stash" })
	void playerCommandsAreOnlyForPlayers(String command) {
		server.dispatchCommand(server.getConsoleSender(), command);

		assertEquals("[InvTweaks] Only players can use this command.",
				server.getConsoleSender().nextMessage());
	}

	@ParameterizedTest
	@CsvSource({ "invtweaks togglechestsorting, Chest sorting, false",
			"invtweaks togglebarrelsorting, Barrel sorting, false",
			"invtweaks toggleshulkersorting, Shulker box sorting, true",
			"invtweaks toggleendersorting, Ender chest sorting, true", "sort auto, Automatic sorting for you, false",
			"sort refill, Refilling your hand, false",
			"sort click, Sorting by click, false" })
	void togglesReportTheNewState(String command, String feature, boolean firstState) {
		for (boolean enabled : new boolean[] { firstState, !firstState }) {
			runCommand(command);

			assertSaid(enabled ? ChatColor.GREEN : ChatColor.RED,
					feature + (enabled ? " is now on." : " is now off."));
		}
	}

	@Test
	void messagesUseTheLanguageOfThePlayer() {
		player.setLocale(Locale.GERMANY);
		runCommand("invtweaks togglebarrelsorting");
		assertSaid(ChatColor.RED, "Das Sortieren von Fässern ist jetzt aus.");

		player.setLocale(Locale.FRANCE);
		runCommand("invtweaks togglebarrelsorting");
		assertSaid(ChatColor.GREEN, "Barrel sorting is now on.");
	}

	@ParameterizedTest
	@ValueSource(strings = { "invtweaks", "invtweaks unknown", "invtweaks togglechestsorting extra" })
	void wrongConfigCommandsShowTheUsage(String command) {
		runCommand(command);

		assertSaid("", "Usage: /invtweaks <reload|togglechestsorting|togglebarrelsorting|"
				+ "toggleshulkersorting|toggleendersorting>");
	}

	@Test
	void wrongSortCommandsShowTheUsage() {
		runCommand("sort unknown");

		assertSaid("", "Usage: /sort [auto|refill|click|lock]");
	}

	@Test
	void tabCompletionOffersTheMatchingSubcommands() {
		assertEquals(List.of("auto", "refill", "click", "lock"), server.getCommandTabComplete(player, "sort "));
		assertEquals(List.of("refill"), server.getCommandTabComplete(player, "sort r"));
		assertEquals(List.of(), server.getCommandTabComplete(player, "sort auto "));
		assertEquals(List.of("reload"), server.getCommandTabComplete(player, "invtweaks re"));
		assertEquals(List.of(), server.getCommandTabComplete(player, "invtweaks reload "));
	}

	@Test
	void everyPlayerMaySortButOnlyOperatorsMayChangeTheConfig() {
		player.setOp(false);

		assertTrue(player.hasPermission("invtweaks.sort"));
		assertTrue(player.hasPermission("invtweaks.stash"));
		assertFalse(player.hasPermission("invtweaks.base"));
	}

	private void assertSaid(Object color, String text) {
		assertEquals("[InvTweaks] " + color + text, player.nextMessage());
	}

}
