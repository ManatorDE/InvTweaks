package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.TileState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.world.ChunkMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import de.manator.invtweaks.sorting.ItemSorter;

class StashTest extends MockServerTest {

	private static final int SLOT = 15;
	private static final int HEIGHT = 10;

	private TileEntityWorld world;

	@BeforeEach
	void movePlayer() {
		world = new TileEntityWorld();
		server.addWorld(world);
		player.teleport(new Location(world, 0, HEIGHT, 0));
	}

	@ParameterizedTest
	@EnumSource(names = { "CHEST", "TRAPPED_CHEST", "BARREL", "SHULKER_BOX" })
	void movesItemsIntoContainersThatHoldTheSameType(Material type) {
		Inventory container = place(type, 3, new ItemStack(Material.STONE, 60));
		inv.setItem(SLOT, new ItemStack(Material.STONE, 10));
		inv.setItem(SLOT + 1, new ItemStack(Material.DIRT, 10));

		runCommand("stash");

		assertEquals(70, count(container));
		assertEmpty(SLOT);
		assertEquals(new ItemStack(Material.DIRT, 10), inv.getItem(SLOT + 1));
		assertEquals("[InvTweaks] Items moved: 10, containers used: 1.", player.nextMessage());
	}

	@Test
	void fillsTheClosestContainerFirstAndKeepsTheRest() {
		Inventory far = place(Material.CHEST, 6, new ItemStack(Material.STONE, 1));
		Inventory near = place(Material.CHEST, -3, fullChest());
		near.setItem(0, new ItemStack(Material.STONE, 60));
		far.setContents(fullChest());
		far.setItem(0, new ItemStack(Material.STONE, 62));
		inv.setItem(SLOT, new ItemStack(Material.STONE, 10));

		runCommand("stash");

		assertEquals(64, near.getItem(0).getAmount());
		assertEquals(64, far.getItem(0).getAmount());
		assertEquals(new ItemStack(Material.STONE, 4), inv.getItem(SLOT));
		assertEquals("[InvTweaks] Items moved: 6, containers used: 2.", player.nextMessage());
	}

	@Test
	void ignoresContainersOutOfReach() {
		assertNothingIsMovedInto(place(Material.CHEST, 9, new ItemStack(Material.STONE)));
	}

	@Test
	void ignoresOtherBlocksWithAnInventory() {
		assertNothingIsMovedInto(place(Material.DISPENSER, 3, new ItemStack(Material.STONE)));
	}

	@Test
	void ignoresContainersThatNeedAKey() {
		world.locked = true;

		assertNothingIsMovedInto(place(Material.CHEST, 3, new ItemStack(Material.STONE)));
	}

	@Test
	void ignoresChestsWithLootThatNobodyOpenedYet() {
		world.lootTable = (LootTable) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { LootTable.class }, (proxy, method, args) -> null);

		assertNothingIsMovedInto(place(Material.CHEST, 3, new ItemStack(Material.STONE)));
	}

	@Test
	void respectsProtectionPlugins() {
		server.getPluginManager().registerEvents(new Listener() {
			@EventHandler
			public void onInteract(PlayerInteractEvent event) {
				event.setCancelled(true);
			}
		}, plugin);

		assertNothingIsMovedInto(place(Material.CHEST, 3, new ItemStack(Material.STONE)));
	}

	@Test
	void leavesTheHotbarAndLockedSlotsAlone() {
		place(Material.CHEST, 3, new ItemStack(Material.STONE));
		new PlayerStorage(plugin).toggleLock(player, SLOT);
		inv.setItem(0, new ItemStack(Material.STONE, 10));
		inv.setItem(SLOT, new ItemStack(Material.STONE, 10));

		runCommand("stash");

		assertEquals(new ItemStack(Material.STONE, 10), inv.getItem(0));
		assertEquals(new ItemStack(Material.STONE, 10), inv.getItem(SLOT));
	}

	private void assertNothingIsMovedInto(Inventory container) {
		inv.setItem(SLOT, new ItemStack(Material.STONE, 10));

		runCommand("stash");

		assertEquals(1, count(container));
		assertEquals(new ItemStack(Material.STONE, 10), inv.getItem(SLOT));
		assertEquals("[InvTweaks] There is no container nearby with space for your items.", player.nextMessage());
	}

	private void assertEmpty(int slot) {
		assertTrue(ItemSorter.isEmpty(inv.getItem(slot)));
	}

	private Inventory place(Material type, int x, ItemStack... contents) {
		Block block = player.getWorld().getBlockAt(x, HEIGHT, 0);
		block.setType(type);
		Inventory container = ((Container) block.getState()).getInventory();
		container.setContents(contents);
		return container;
	}

	/** A chest full of dirt, in which the tests make room. */
	private static ItemStack[] fullChest() {
		ItemStack[] contents = new ItemStack[27];
		Arrays.setAll(contents, i -> new ItemStack(Material.DIRT, 64));
		return contents;
	}

	private static int count(Inventory container) {
		return Arrays.stream(container.getContents()).filter(Objects::nonNull).mapToInt(ItemStack::getAmount).sum();
	}

	/** Adds what MockBukkit does not implement for chunks and containers. All containers of this test are at one height. */
	private static final class TileEntityWorld extends WorldMock {

		private static final int CHUNK_SIZE = 16;

		private boolean locked;
		private LootTable lootTable;

		TileEntityWorld() {
			super(Material.AIR, 1);
		}

		@Override
		public boolean isChunkLoaded(int x, int z) {
			return true;
		}

		@Override
		public ChunkMock getChunkAt(int chunkX, int chunkZ) {
			return new ChunkMock(this, chunkX, chunkZ) {
				@Override
				public BlockState[] getTileEntities() {
					return IntStream.range(0, CHUNK_SIZE * CHUNK_SIZE)
							.mapToObj(i -> getBlock(i % CHUNK_SIZE, HEIGHT, i / CHUNK_SIZE).getState())
							.filter(TileState.class::isInstance).map(TileEntityWorld.this::complete).toArray(BlockState[]::new);
				}
			};
		}

		private BlockState complete(BlockState state) {
			Class<?>[] interfaces = Stream.<Class<?>>iterate(state.getClass(), Objects::nonNull, Class::getSuperclass)
					.flatMap(type -> Arrays.stream(type.getInterfaces())).distinct().toArray(Class<?>[]::new);
			return (BlockState) Proxy.newProxyInstance(getClass().getClassLoader(), interfaces,
					(proxy, method, args) -> switch (method.getName()) {
					case "isLocked" -> locked;
					case "getLootTable" -> lootTable;
					default -> method.invoke(state, args);
					});
		}

	}

}
