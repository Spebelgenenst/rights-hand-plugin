package dev.rightshand.plugin;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import java.util.Collection;
import java.util.List;

/** The area around a player, to find the regions in it. */
final class Surroundings extends ProtectedCuboidRegion {
	/** Far outside of every world. */
	private static final int FAR = 100_000_000;

	Surroundings(int centerX, int centerZ, int radius) {
		super("rightshand", true, BlockVector3.at(centerX - radius, -FAR, centerZ - radius), BlockVector3.at(centerX + radius, FAR, centerZ + radius));
	}

	/**
	 * WorldGuard's index already found the regions whose box touches this area. It would now cut out the exact shape of
	 * every polygon, which takes most of the time on servers with many regions, and it does not matter here.
	 */
	@Override
	public List<ProtectedRegion> getIntersectingRegions(Collection<ProtectedRegion> regions) {
		return List.copyOf(regions);
	}
}
