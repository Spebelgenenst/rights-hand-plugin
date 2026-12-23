package dev.rightshand.plugin;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionQuery.QueryOption;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Remembers in the save file of each player which regions they have been in. */
final class VisitedRegions {
	/** Then the oldest are forgotten. */
	private static final int MAX_REGIONS = 1_000;

	private final Plugin plugin;

	VisitedRegions(Plugin plugin) {
		this.plugin = plugin;
	}

	/** @return whether the player has not been in one of the regions here before */
	boolean visit(Player player, Location place, RegionManager manager) {
		BlockVector3 block = BlockVector3.at(place.getBlockX(), place.getBlockY(), place.getBlockZ());
		Set<String> visited = null;
		boolean isNew = false;
		// Without the parents, they can be somewhere else
		for (ProtectedRegion region : manager.getApplicableRegions(block, QueryOption.NONE)) {
			if (visited == null) visited = this.of(player);
			isNew |= visited.add(region.getId());
		}
		if (!isNew) return false;
		List<String> stored = List.copyOf(visited);
		player.getPersistentDataContainer().set(this.key(player.getWorld()), PersistentDataType.LIST.strings(),
				stored.subList(Math.max(0, stored.size() - MAX_REGIONS), stored.size()));
		return true;
	}

	/** The names of the regions the player has been in, in the world they are in now. */
	Set<String> of(Player player) {
		return new LinkedHashSet<>(player.getPersistentDataContainer()
				.getOrDefault(this.key(player.getWorld()), PersistentDataType.LIST.strings(), List.of()));
	}

	private NamespacedKey key(World world) {
		return new NamespacedKey(this.plugin, "visited/" + world.getUID());
	}
}
