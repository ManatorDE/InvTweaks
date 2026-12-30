package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class StatisticsTest extends MockServerTest {

	@Test
	void startsBStatsAndKeepsItsServerWideSetting() {
		File file = new File(plugin.getDataFolder().getParentFile(), "bStats/config.yml");
		YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

		// bStats adds the id of the server when a plugin starts it for the first time
		assertTrue(config.isSet("serverUuid"));
		assertFalse(config.getBoolean("enabled"));
	}

}
