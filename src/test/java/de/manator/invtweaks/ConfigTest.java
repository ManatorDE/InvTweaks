package de.manator.invtweaks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigTest {

	private static final int UNKNOWN_TYPE = 99;

	@TempDir
	private Path tempDir;
	private File dataFolder;
	private Path configFile;

	@BeforeEach
	void setUp() {
		dataFolder = tempDir.resolve("InvTweaks").toFile();
		configFile = dataFolder.toPath().resolve("config.yml");
	}

	@Test
	void createsTheDefaultConfig() throws IOException {
		assertFalse(Config.configExists(dataFolder));

		Config.createConfig(dataFolder);

		assertTrue(Config.configExists(dataFolder));
		assertEquals(List.of("Toggle-Chest-Sorting: true", "Toggle-Barrel-Sorting: true",
				"Toggle-Shulker-Box-Sorting: false", "Toggle-Ender-Chest-Sorting: false"),
				Files.readAllLines(configFile));
	}

	@Test
	void keepsAnExistingConfig() throws IOException {
		Files.createDirectories(dataFolder.toPath());
		Files.write(configFile, List.of("toggle-chest-sorting: FALSE"));

		Config.createConfig(dataFolder);

		assertEquals(List.of("toggle-chest-sorting: FALSE"), Files.readAllLines(configFile));
	}

	@Test
	void createsTheConfigInAnExistingFolder() throws IOException {
		Files.createDirectories(dataFolder.toPath());

		Config.createConfig(dataFolder);

		assertTrue(Config.isSortingEnabled(dataFolder, Config.CHEST));
	}

	@Test
	void readingCreatesAMissingConfig() {
		assertTrue(Config.isSortingEnabled(dataFolder, Config.CHEST));
		assertTrue(Files.exists(configFile));
	}

	@ParameterizedTest
	@ValueSource(ints = { Config.CHEST, Config.BARREL, Config.SHULKER, Config.ENDER })
	void togglesOnlyTheGivenType(int toggled) {
		List<Boolean> defaults = List.of(true, true, false, false);

		Config.toggleSorting(dataFolder, toggled);

		for (int type = 0; type < defaults.size(); type++) {
			assertEquals(defaults.get(type) != (type == toggled), Config.isSortingEnabled(dataFolder, type));
		}

		Config.toggleSorting(dataFolder, toggled);

		assertEquals(defaults.get(toggled), Config.isSortingEnabled(dataFolder, toggled));
	}

	@Test
	void unknownTypesAreDisabledAndLeaveTheFileAlone() throws IOException {
		Config.createConfig(dataFolder);
		List<String> before = Files.readAllLines(configFile);

		Config.toggleSorting(dataFolder, UNKNOWN_TYPE);

		assertFalse(Config.isSortingEnabled(dataFolder, UNKNOWN_TYPE));
		assertEquals(before, Files.readAllLines(configFile));
	}

}
