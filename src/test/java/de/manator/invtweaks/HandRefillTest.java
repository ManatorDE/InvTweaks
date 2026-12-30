package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.manator.invtweaks.sorting.ItemSorter;

/** Uses up items like a real server, which calls the event first and removes the item afterwards. */
class HandRefillTest extends MockServerTest {

	private static final int SPARE_SLOT = 15;

	@ParameterizedTest
	@EnumSource(names = { "HAND", "OFF_HAND" })
	void lastPlacedBlockIsRefilledInTheSameHand(EquipmentSlot hand) {
		EquipmentSlot other = hand == EquipmentSlot.HAND ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
		inv.setItem(other, new ItemStack(Material.DIAMOND_SWORD));
		inv.setItem(hand, new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, spareStone());

		place(Material.STONE, hand);

		assertEquals(spareStone(), inv.getItem(hand));
		assertEquals(new ItemStack(Material.DIAMOND_SWORD), inv.getItem(other));
		assertEmpty(SPARE_SLOT);
	}

	@Test
	void nothingIsRefilledWhileBlocksAreLeft() {
		inv.setItemInMainHand(new ItemStack(Material.STONE, 2));
		inv.setItem(SPARE_SLOT, spareStone());

		place(Material.STONE, EquipmentSlot.HAND);

		assertEquals(new ItemStack(Material.STONE), inv.getItemInMainHand());
		assertEquals(spareStone(), inv.getItem(SPARE_SLOT));
	}

	@Test
	void nothingIsRefilledWithoutAMatchingSpare() {
		inv.setItemInMainHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, new ItemStack(Material.DIRT));

		place(Material.STONE, EquipmentSlot.HAND);

		assertTrue(ItemSorter.isEmpty(inv.getItemInMainHand()));
		assertEquals(new ItemStack(Material.DIRT), inv.getItem(SPARE_SLOT));
	}

	@Test
	void itemsThatDifferFromTheirBlockAreRefilled() {
		ItemStack spare = new ItemStack(Material.REDSTONE, 5);
		inv.setItemInMainHand(new ItemStack(Material.REDSTONE));
		inv.setItem(SPARE_SLOT, spare);

		place(Material.REDSTONE_WIRE, EquipmentSlot.HAND);

		assertEquals(spare, inv.getItemInMainHand());
	}

	@Test
	void cancelledPlacingKeepsTheLastBlock() {
		inv.setItemInMainHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, spareStone());
		BlockPlaceEvent event = placeEvent(Material.STONE, EquipmentSlot.HAND);
		event.setCancelled(true);

		use(event, EquipmentSlot.HAND);

		assertNothingMoved();
	}

	/** In creative mode, or when another plugin gives the item back. */
	@Test
	void nothingIsRefilledWhenTheItemStaysInTheHand() {
		inv.setItemInMainHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, spareStone());

		server.getPluginManager().callEvent(placeEvent(Material.STONE, EquipmentSlot.HAND));
		server.getScheduler().performOneTick();

		assertNothingMoved();
	}

	@Test
	void lastFoodIsRefilled() {
		inv.setItemInMainHand(new ItemStack(Material.BREAD));
		inv.setItem(SPARE_SLOT, new ItemStack(Material.BREAD, 12));

		use(new PlayerItemConsumeEvent(player, inv.getItemInMainHand(), EquipmentSlot.HAND), EquipmentSlot.HAND);

		assertEquals(new ItemStack(Material.BREAD, 12), inv.getItemInMainHand());
		assertEmpty(SPARE_SLOT);
	}

	@Test
	void brokenToolIsReplacedByTheOneWithTheMostSimilarEnchantments() {
		ItemStack plain = new ItemStack(Material.IRON_PICKAXE);
		ItemStack weaker = enchanted(Enchantment.EFFICIENCY, 1);
		ItemStack best = enchanted(Enchantment.EFFICIENCY, 3);
		ItemStack other = enchanted(Enchantment.SILK_TOUCH, 1);
		inv.setItem(9, new ItemStack(Material.STONE_PICKAXE));
		inv.setItem(10, plain);
		inv.setItem(11, weaker);
		inv.setItem(12, best);
		inv.setItem(13, other);
		inv.setItemInMainHand(enchanted(Enchantment.EFFICIENCY, 4));

		breakItem(EquipmentSlot.HAND);

		assertEquals(best, inv.getItemInMainHand());
		assertEquals(plain, inv.getItem(10));
		assertEquals(weaker, inv.getItem(11));
		assertEmpty(12);
		assertEquals(other, inv.getItem(13));
	}

	@Test
	void anEqualSpareIsPreferred() {
		inv.setItem(10, enchanted(Enchantment.EFFICIENCY, 1));
		inv.setItem(11, new ItemStack(Material.IRON_PICKAXE));
		inv.setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));

		breakItem(EquipmentSlot.HAND);

		assertEquals(new ItemStack(Material.IRON_PICKAXE), inv.getItemInMainHand());
		assertEmpty(11);
	}

	@Test
	void brokenArmorNeverReplacesTheHeldItem() {
		inv.setItemInMainHand(new ItemStack(Material.DIAMOND_SWORD));
		inv.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
		inv.setItem(SPARE_SLOT, new ItemStack(Material.IRON_CHESTPLATE));

		breakItem(EquipmentSlot.CHEST);

		assertEquals(new ItemStack(Material.DIAMOND_SWORD), inv.getItemInMainHand());
		assertEquals(new ItemStack(Material.IRON_CHESTPLATE), inv.getItem(SPARE_SLOT));
	}

	@Test
	void playersCanTurnTheRefillOffForThemselves() {
		runCommand("sort refill");
		inv.setItemInMainHand(new ItemStack(Material.STONE));
		inv.setItem(SPARE_SLOT, spareStone());

		place(Material.STONE, EquipmentSlot.HAND);

		assertEquals(spareStone(), inv.getItem(SPARE_SLOT));
	}

	/** Spigot has no scheduler per player. */
	@Test
	void theServerSchedulerWorksToo() {
		boolean[] done = { false };

		PlayerTasks.onServerScheduler(plugin).runNextTick(player, () -> done[0] = true);
		server.getScheduler().performOneTick();

		assertTrue(done[0]);
	}

	private void assertNothingMoved() {
		assertEquals(new ItemStack(Material.STONE), inv.getItemInMainHand());
		assertEquals(spareStone(), inv.getItem(SPARE_SLOT));
	}

	private void assertEmpty(int slot) {
		assertTrue(ItemSorter.isEmpty(inv.getItem(slot)));
	}

	private void breakItem(EquipmentSlot slot) {
		use(new PlayerItemBreakEvent(player, inv.getItem(slot)), slot);
	}

	private void place(Material block, EquipmentSlot hand) {
		use(placeEvent(block, hand), hand);
	}

	private BlockPlaceEvent placeEvent(Material placed, EquipmentSlot hand) {
		Block block = player.getWorld().getBlockAt(0, 10, 0);
		block.setType(placed);
		return new BlockPlaceEvent(block, block.getState(), block, inv.getItem(hand), player, true, hand);
	}

	private void use(Event event, EquipmentSlot slot) {
		server.getPluginManager().callEvent(event);
		if (!(event instanceof Cancellable cancellable && cancellable.isCancelled())) {
			ItemStack item = inv.getItem(slot);
			inv.setItem(slot, item.getAmount() == 1 ? null : new ItemStack(item.getType(), item.getAmount() - 1));
		}
		server.getScheduler().performOneTick();
	}

	/** Not a constant, because items can only be created once the server is running. */
	private static ItemStack spareStone() {
		return new ItemStack(Material.STONE, 30);
	}

	private static ItemStack enchanted(Enchantment enchantment, int level) {
		ItemStack item = new ItemStack(Material.IRON_PICKAXE);
		item.addUnsafeEnchantment(enchantment, level);
		return item;
	}

}
