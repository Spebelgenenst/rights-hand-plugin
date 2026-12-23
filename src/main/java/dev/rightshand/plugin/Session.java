package dev.rightshand.plugin;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.internal.platform.WorldGuardPlatform;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionQuery.QueryOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Knows what one player was told, and tells what is new. */
final class Session {
	/** Regions are sent this much further than the player can see, and again after walking half of it. */
	private static final int MARGIN = 64;
	private final Player player;
	private final LocalPlayer guarded;
	/** Null if the player may see every region. */
	private final VisitedRegions visited;
	private final Consumer<byte[]> sender;
	private final int slot;

	private World world;
	private int centerX;
	private int centerZ;
	private int radius;
	private boolean bypass;
	private long lastBlock;
	/** Numbers instead of the names of the regions. */
	private final Map<String, Integer> numbers = new HashMap<>();
	/** What the player knows about each region, by number. */
	private final Map<Integer, byte[]> known = new HashMap<>();

	/** @param slot in which tick to look for changes, so that not every player is looked at in the same one */
	Session(Player player, VisitedRegions visited, Consumer<byte[]> sender, int slot) {
		this.player = player;
		this.guarded = WorldGuardPlugin.inst().wrapPlayer(player);
		this.visited = visited;
		this.sender = sender;
		this.slot = slot;
	}

	void tick(int tick) {
		Location place = this.player.getLocation();
		boolean entered = place.getWorld() != this.world;
		boolean moved = entered || Math.abs(place.getBlockX() - this.centerX) > MARGIN / 2 || Math.abs(place.getBlockZ() - this.centerZ) > MARGIN / 2;
		if (moved || tick == this.slot || this.visitsNew(place)) this.update(place, entered, moved);
	}

	/** Whether the player just entered a region for the first time. */
	private boolean visitsNew(Location place) {
		if (this.visited == null || place.toBlockKey() == this.lastBlock) return false;
		this.lastBlock = place.toBlockKey();
		RegionManager manager = manager(place.getWorld());
		return manager != null && this.visited.visit(this.player, place, manager);
	}

	private void update(Location place, boolean entered, boolean moved) {
		if (entered) {
			this.world = place.getWorld();
			this.numbers.clear();
			this.known.clear();
			this.sender.accept(Messages.start());
		}
		if (moved) {
			this.centerX = place.getBlockX();
			this.centerZ = place.getBlockZ();
			this.lastBlock = place.toBlockKey();
			this.radius = this.player.getViewDistance() * 16 + MARGIN;
		}

		WorldGuardPlatform platform = WorldGuard.getInstance().getPlatform();
		com.sk89q.worldedit.world.World world = BukkitAdapter.adapt(this.world);
		RegionManager manager = manager(this.world);
		boolean bypass = !platform.getGlobalStateManager().get(world).useRegions || platform.getSessionManager().hasBypass(this.guarded, world);

		Map<Integer, byte[]> now = new HashMap<>();
		if (manager == null) {
			// WorldGuard protects everything if it could not load the regions
			now.put(Messages.GLOBAL, Messages.lockedWorld());
		} else {
			ProtectedRegion global = manager.getRegion(ProtectedRegion.GLOBAL_REGION);
			now.put(Messages.GLOBAL, global == null ? Messages.openWorld() : this.describe(global));
			if (this.visited != null) this.visited.visit(this.player, place, manager);
			for (ProtectedRegion region : this.near(manager)) now.put(this.number(region), this.describe(region));
		}

		List<Integer> removed = new ArrayList<>();
		for (Integer number : this.known.keySet()) if (!now.containsKey(number)) removed.add(number);
		List<byte[]> changed = new ArrayList<>();
		now.forEach((number, region) -> {
			if (!Arrays.equals(region, this.known.get(number))) changed.add(region);
		});
		if (!moved && bypass == this.bypass && removed.isEmpty() && changed.isEmpty()) return;

		Messages.update(bypass, this.centerX, this.centerZ, this.radius, removed, changed).forEach(this.sender);
		this.bypass = bypass;
		this.known.clear();
		this.known.putAll(now);
	}

	/** The regions around the player with all their parents, which can be somewhere else. */
	private Set<ProtectedRegion> near(RegionManager manager) {
		ProtectedRegion around = new Surroundings(this.centerX, this.centerZ, this.radius);
		Set<String> visited = this.visited == null ? null : this.visited.of(this.player);
		Set<ProtectedRegion> near = new LinkedHashSet<>();
		for (ProtectedRegion region : manager.getApplicableRegions(around, QueryOption.NONE)) {
			if (visited != null && !visited.contains(region.getId())) continue;
			for (ProtectedRegion current = region; current != null; current = current.getParent()) near.add(current);
		}
		return near;
	}

	private byte[] describe(ProtectedRegion region) {
		List<Integer> parents = new ArrayList<>();
		for (ProtectedRegion parent = region.getParent(); parent != null; parent = parent.getParent()) parents.add(this.number(parent));
		return Messages.region(this.number(region), region, this.guarded, parents);
	}

	private int number(ProtectedRegion region) {
		if (region.getId().equals(ProtectedRegion.GLOBAL_REGION)) return Messages.GLOBAL;
		return this.numbers.computeIfAbsent(region.getId(), id -> this.numbers.size() + 1);
	}

	private static RegionManager manager(World world) {
		return WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
	}
}
