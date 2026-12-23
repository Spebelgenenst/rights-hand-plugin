package dev.rightshand.plugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class SettingsTest {
	private static Settings read(String text) throws InvalidConfigurationException {
		YamlConfiguration config = new YamlConfiguration();
		config.loadFromString(text);
		return Settings.of(config);
	}

	@Test
	void defaults() throws Exception {
		Settings defaults = new Settings(true, List.of(), false);
		assertEquals(defaults, Settings.read(new File("src/main/resources/config.yml")));
		// Files of version 1.0 only have this one
		assertEquals(defaults, read("regions: nearby"));
	}

	@Test
	void worlds() throws Exception {
		Settings settings = read("disabled-worlds: [PvP, ' lobby']\nregions: visited");
		assertTrue(settings.isOff("pvp") && settings.isOff("Lobby") && settings.onlyVisited());
		assertFalse(settings.isOff("world"));
		assertTrue(read("enabled: false").isOff("world"));
	}

	@Test
	void mistakesDoNotSwitchAnythingOn() {
		for (String text : List.of("enabled: flase", "disabled-worlds: pvp", "regions: visted", "enabled: [")) {
			assertThrows(InvalidConfigurationException.class, () -> read(text));
		}
	}
}
