package dev.rightshand.plugin;

import com.sk89q.worldguard.WorldGuard;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.plugin.Plugin;

/**
 * The names of owners and members. WorldGuard only stores their UUIDs, and keeps the names in a file. That is too slow to
 * read all the time, so each one is looked up once and in the background.
 */
final class PlayerNames {
	private final Plugin plugin;
	private final Map<UUID, String> names = new ConcurrentHashMap<>();
	private final Set<UUID> asked = new HashSet<>();
	private List<UUID> wanted = new ArrayList<>();

	PlayerNames(Plugin plugin) {
		this.plugin = plugin;
	}

	/** @return null if it is not known, or not known yet */
	String of(UUID id) {
		String name = this.names.get(id);
		if (name == null && this.asked.add(id)) this.wanted.add(id);
		return name;
	}

	/** A player who joined can have a new name. */
	void put(UUID id, String name) {
		this.names.put(id, name);
	}

	/** Looks up what was asked for since the last time. */
	void lookUp() {
		if (this.wanted.isEmpty()) return;
		List<UUID> ids = this.wanted;
		this.wanted = new ArrayList<>();
		this.plugin.getServer().getScheduler().runTaskAsynchronously(this.plugin, () -> WorldGuard.getInstance().getProfileCache().getAllPresent(ids)
				.forEach((id, profile) -> this.names.putIfAbsent(id, profile.getName())));
	}
}
