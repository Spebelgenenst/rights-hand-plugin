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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Knows what one player was told, and tells what is new. */
final class Session {
	/** Regions are sent this much further than the player can see, and again after walking half of it. */
	private static final int MARGIN = 64;
	/** LuckPerms and others can give it to players. */
	private static final String PULL_PERMISSION = "rightshand.pull";
	private static final String BYPASS_PERMISSION = "rightshand.bypass";

	private final Player player;
	private final LocalPlayer guarded;
	private final Supplier<Settings> settings;
	private final VisitedRegions visited;
	private final Consumer<byte[]> sender;
	private final Messages.Format format;
	/** Whether the mod is so old that it only knows the first messages and no names. */
	private final boolean old;
	private final int slot;

	/** Null until something was sent. */
	private World world;
	private int centerX;
	private int centerZ;
	private int radius;
	/** Whether the mod was told to do nothing. */
	private boolean off;
	private int free;
	private long lastBlock;
	/** Instead of the names of the regions, for the old format. */
	private final Map<String, Integer> numbers = new HashMap<>();
	/** What the player knows about each region, by name. */
	private final Map<String, byte[]> known = new HashMap<>();
	/** What is left to send if the player asked for all regions, or null. */
	private Queue<ProtectedRegion> pulling;

	/**
	 * @param format what the mod understands, or null for the oldest format
	 * @param slot   in which tick to look for changes, so that not every player is looked at in the same one
	 */
	Session(Player player, Supplier<Settings> settings, VisitedRegions visited, Consumer<byte[]> sender, Messages.Format format, int slot) {
		this.player = player;
		this.guarded = WorldGuardPlugin.inst().wrapPlayer(player);
		this.settings = settings;
		this.visited = visited;
		this.sender = sender;
		this.old = format == null;
		this.format = format != null ? format : (out, region) -> out.writeInt(this.number(region));
		this.slot = slot;
	}

	void tick(int tick) {
		Location place = this.player.getLocation();
		boolean entered = place.getWorld() != this.world;
		if (entered || tick == this.slot) {
			boolean off = this.settings.get().isOff(place.getWorld().getName()) && !this.player.hasPermission(BYPASS_PERMISSION);
			if (off && (entered || !this.off)) this.switchOff(place.getWorld());
			entered |= this.off && !off;
			this.off = off;
		}
		if (this.off) return;
		boolean moved = entered || Math.abs(place.getBlockX() - this.centerX) > MARGIN / 2 || Math.abs(place.getBlockZ() - this.centerZ) > MARGIN / 2;
		if (moved || tick == this.slot || this.visitsNew(place)) this.update(place, entered, moved);
		if (this.pulling != null) this.sendPulled();
	}

	/** Sends everything again. */
	void restart() {
		this.world = null;
	}

	/** The plugin stops, the mod has to help itself. If it was switched off, it stays that way. */
	void end() {
		if (!this.off) this.sender.accept(Messages.end());
	}

	private void switchOff(World world) {
		this.world = world;
		this.pulling = null;
		this.known.clear();
		if (this.old) {
			this.sender.accept(Messages.start());
			Messages.oldOff(this.format).forEach(this.sender);
		} else {
			this.sender.accept(Messages.off());
		}
	}

	/** The player asks for all regions of the world. */
	void pull() {
		if (this.pulling != null || this.world == null || this.off) return;
		if (!this.player.hasPermission(PULL_PERMISSION)) {
			this.sender.accept(Messages.refused());
			return;
		}
		RegionManager manager = manager(this.world);
		this.pulling = new ArrayDeque<>();
		if (manager == null) return;
		for (ProtectedRegion region : manager.getRegions().values()) if (!HideFlag.isHidden(region)) this.pulling.add(region);
	}

	/** One message per tick, so that worlds with many regions do not slow down the server. */
	private void sendPulled() {
		List<byte[]> regions = new ArrayList<>();
		for (int size = 0; size < Messages.MAX_SIZE && !this.pulling.isEmpty(); size += regions.getLast().length) {
			regions.add(Messages.region(this.pulling.remove(), this.guarded, this.format));
		}
		boolean last = this.pulling.isEmpty();
		if (last) this.pulling = null;
		this.sender.accept(Messages.all(last, regions));
	}

	/** Whether the player just entered a region for the first time. */
	private boolean visitsNew(Location place) {
		if (!this.settings.get().onlyVisited() || place.toBlockKey() == this.lastBlock) return false;
		this.lastBlock = place.toBlockKey();
		RegionManager manager = manager(place.getWorld());
		return manager != null && this.visited.visit(this.player, place, manager);
	}

	private void update(Location place, boolean entered, boolean moved) {
		if (entered) {
			this.world = place.getWorld();
			this.numbers.clear();
			this.known.clear();
			this.pulling = null;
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
		int free = !platform.getGlobalStateManager().get(world).useRegions ? Messages.EVERYBODY
				: platform.getSessionManager().hasBypass(this.guarded, world) ? Messages.THIS_PLAYER : Messages.NOBODY;

		Map<String, byte[]> now = new HashMap<>();
		if (manager == null) {
			// WorldGuard protects everything if it could not load the regions
			now.put(ProtectedRegion.GLOBAL_REGION, Messages.lockedWorld(this.format));
		} else {
			ProtectedRegion global = manager.getRegion(ProtectedRegion.GLOBAL_REGION);
			now.put(ProtectedRegion.GLOBAL_REGION, global == null || HideFlag.isHidden(global) ? Messages.openWorld(this.format) : Messages.region(global, this.guarded, this.format));
			if (this.settings.get().onlyVisited()) this.visited.visit(this.player, place, manager);
			Predicate<ProtectedRegion> visible = this.visible();
			for (ProtectedRegion region : this.near(manager, visible)) now.put(region.getId(), Messages.region(region, this.guarded, this.format, visible));
		}

		List<String> removed = new ArrayList<>();
		for (String name : this.known.keySet()) if (!now.containsKey(name)) removed.add(name);
		List<byte[]> changed = new ArrayList<>();
		now.forEach((name, region) -> {
			if (!Arrays.equals(region, this.known.get(name))) changed.add(region);
		});
		if (!moved && free == this.free && removed.isEmpty() && changed.isEmpty()) return;

		Messages.update(free, this.centerX, this.centerZ, this.radius, removed, changed, this.format).forEach(this.sender);
		this.free = free;
		this.known.clear();
		this.known.putAll(now);
	}

	/** Which regions the player may know about: never hidden ones, and depending on the settings only those they have been in. */
	private Predicate<ProtectedRegion> visible() {
		if (!this.settings.get().onlyVisited() || this.player.hasPermission(PULL_PERMISSION)) return region -> !HideFlag.isHidden(region);
		Set<String> visited = this.visited.of(this.player);
		return region -> visited.contains(region.getId()) && !HideFlag.isHidden(region);
	}

	/** The regions around the player with all their parents, which can be somewhere else. Only visible ones. */
	private Set<ProtectedRegion> near(RegionManager manager, Predicate<ProtectedRegion> visible) {
		ProtectedRegion around = new Surroundings(this.centerX, this.centerZ, this.radius);
		Set<ProtectedRegion> near = new LinkedHashSet<>();
		for (ProtectedRegion region : manager.getApplicableRegions(around, QueryOption.NONE)) {
			if (!visible.test(region)) continue;
			for (ProtectedRegion current = region; current != null; current = current.getParent()) if (visible.test(current)) near.add(current);
		}
		return near;
	}

	private int number(String region) {
		if (region.equals(ProtectedRegion.GLOBAL_REGION)) return 0;
		return this.numbers.computeIfAbsent(region, name -> this.numbers.size() + 1);
	}

	private static RegionManager manager(World world) {
		return WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
	}
}
