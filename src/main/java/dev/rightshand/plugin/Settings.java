package dev.rightshand.plugin;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * What the config.yml says.
 *
 * @param disabledWorlds in lower case
 * @param onlyVisited    whether players only see regions they have been in
 */
record Settings(boolean enabled, List<String> disabledWorlds, boolean onlyVisited) {
	/** If the file cannot be read, rather show nothing than something the owner wanted to hide. */
	static final Settings OFF = new Settings(false, List.of(), true);

	static Settings read(File file) throws IOException, InvalidConfigurationException {
		YamlConfiguration config = new YamlConfiguration();
		config.load(file);
		return of(config);
	}

	static Settings of(YamlConfiguration config) throws InvalidConfigurationException {
		// A typo must not switch on what should be off
		if (config.contains("enabled") && !config.isBoolean("enabled")) throw new InvalidConfigurationException("\"enabled\" has to be true or false");
		if (config.contains("disabled-worlds") && !config.isList("disabled-worlds")) throw new InvalidConfigurationException("\"disabled-worlds\" has to be a list like [pvp, lobby]");
		String regions = config.getString("regions", "nearby");
		if (!regions.equalsIgnoreCase("nearby") && !regions.equalsIgnoreCase("visited")) throw new InvalidConfigurationException("\"regions\" has to be nearby or visited");
		return new Settings(config.getBoolean("enabled", true),
				config.getStringList("disabled-worlds").stream().map(world -> world.trim().toLowerCase(Locale.ROOT)).toList(), regions.equalsIgnoreCase("visited"));
	}

	/** Whether the mod should do nothing in a world. */
	boolean isOff(String world) {
		return !this.enabled || this.disabledWorlds.contains(world.toLowerCase(Locale.ROOT));
	}
}
