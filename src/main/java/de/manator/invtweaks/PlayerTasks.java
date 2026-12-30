package de.manator.invtweaks;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Consumer;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Runs something for a player in the next tick. */
@FunctionalInterface
public interface PlayerTasks {

	void runNextTick(Player player, Runnable task);

	/** Uses the scheduler of the player where there is one. Folia has no other, and Spigot does not know it. */
	static PlayerTasks create(Plugin plugin) {
		try {
			return onEntityScheduler(plugin, Entity.class.getMethod("getScheduler"));
		} catch (NoSuchMethodException e) {
			return onServerScheduler(plugin);
		}
	}

	static PlayerTasks onServerScheduler(Plugin plugin) {
		return (player, task) -> plugin.getServer().getScheduler().runTask(plugin, task);
	}

	private static PlayerTasks onEntityScheduler(Plugin plugin, Method getScheduler) throws NoSuchMethodException {
		Method run = getScheduler.getReturnType().getMethod("run", Plugin.class, Consumer.class, Runnable.class);
		return (player, task) -> {
			Consumer<Object> consumer = scheduled -> task.run();
			try {
				run.invoke(getScheduler.invoke(player), plugin, consumer, null);
			} catch (IllegalAccessException | InvocationTargetException e) {
				throw new IllegalStateException("Could not schedule a task for a player", e);
			}
		};
	}

}
