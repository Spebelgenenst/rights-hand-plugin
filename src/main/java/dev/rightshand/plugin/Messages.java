package dev.rightshand.plugin;

import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.domains.DefaultDomain;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.RegionGroup;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionType;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Writes the messages for the mod, which reads them in its class {@code ServerRegions}. Both have to change together,
 * and then the channel needs a new number so that old and new versions ignore each other. The three formats there are only
 * differ in the {@link Format}, and in the messages after {@link #END}, which the oldest one does not have.
 */
final class Messages {
	private static final int START = 0;
	private static final int UPDATE = 1;
	private static final int END = 2;
	private static final int ALL = 3;
	private static final int REFUSED = 4;
	private static final int OFF = 5;

	/** The only thing the mod ever sends: the player wants all regions of the world. */
	private static final byte[] PULL = {0};

	/** Proxies in between do not like large messages. */
	static final int MAX_SIZE = 30_000;

	/** Who may build everywhere. */
	static final int NOBODY = 0;
	static final int THIS_PLAYER = 1;
	static final int EVERYBODY = 2;

	private static final StateFlag[] FLAGS = {Flags.BUILD, Flags.BLOCK_BREAK, Flags.BLOCK_PLACE, Flags.INTERACT, Flags.PASSTHROUGH};
	/** In the order the mod knows them. */
	private static final List<RegionGroup> GROUPS = List.of(RegionGroup.MEMBERS, RegionGroup.OWNERS, RegionGroup.NON_MEMBERS,
			RegionGroup.NON_OWNERS, RegionGroup.ALL, RegionGroup.NONE);
	private static final int ALL_GROUPS = GROUPS.indexOf(RegionGroup.ALL);

	private Messages() { }

	/** What the versions of the mod understand. */
	interface Format {
		/** Without the names of owners and members. */
		Format NAMES = DataOutputStream::writeUTF;

		/** How regions are called: by their name, or by a number in the oldest format. */
		void write(DataOutputStream out, String region) throws IOException;

		/** Whether it tells who the owners and members are. */
		default boolean hasPeople() {
			return false;
		}

		/** @return null if the name of the player is not known */
		default String name(UUID player) {
			return null;
		}
	}

	/** The newest format. */
	record People(Function<UUID, String> names) implements Format {
		@Override
		public void write(DataOutputStream out, String region) throws IOException {
			out.writeUTF(region);
		}

		@Override
		public boolean hasPeople() {
			return true;
		}

		@Override
		public String name(UUID player) {
			return this.names.apply(player);
		}
	}

	private interface Writer {
		void write(DataOutputStream out) throws IOException;
	}

	private static byte[] write(Writer writer) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try {
			writer.write(new DataOutputStream(bytes));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return bytes.toByteArray();
	}

	/** The player entered a world, everything from before is worthless. */
	static byte[] start() {
		return new byte[] {START};
	}

	/** The plugin stops, the mod has to help itself. */
	static byte[] end() {
		return new byte[] {END};
	}

	/**
	 * What is new, in as many messages as needed. The mod uses them together once the last one is there.
	 *
	 * @param free    who may build everywhere, the older formats only tell whether this player may
	 * @param radius  up to this distance from the center every region is known now
	 * @param changed what {@link #region} returned
	 */
	static List<byte[]> update(int free, int centerX, int centerZ, int radius, List<String> removed, List<byte[]> changed, Format format) {
		List<List<byte[]>> parts = new ArrayList<>();
		int size = Integer.MAX_VALUE;
		for (byte[] region : changed) {
			if (size + (long) region.length > MAX_SIZE) {
				parts.add(new ArrayList<>());
				size = 0;
			}
			parts.getLast().add(region);
			size += region.length;
		}
		if (parts.isEmpty()) parts.add(List.of());

		List<byte[]> messages = new ArrayList<>();
		for (int i = 0; i < parts.size(); i++) {
			boolean last = i == parts.size() - 1;
			List<String> gone = i == 0 ? removed : List.of();
			List<byte[]> regions = parts.get(i);
			messages.add(write(out -> {
				out.writeByte(UPDATE);
				out.writeBoolean(last);
				if (format.hasPeople()) {
					out.writeByte(free);
				} else {
					out.writeBoolean(free != NOBODY);
				}
				out.writeInt(centerX);
				out.writeInt(centerZ);
				out.writeInt(radius);
				out.writeInt(gone.size());
				for (String region : gone) format.write(out, region);
				out.writeInt(regions.size());
				for (byte[] region : regions) out.write(region);
			}));
		}
		return messages;
	}

	/** The mod has to do nothing here until the next {@link #start}. */
	static byte[] off() {
		return new byte[] {OFF};
	}

	/** The same for mods that do not know it: a world without regions that never ends, where everything is allowed. */
	static List<byte[]> oldOff(Format format) {
		return update(EVERYBODY, 0, 0, 100_000_000, List.of(), List.of(openWorld(format)), format);
	}

	/** Whether the player asks for all regions of the world. */
	static boolean isPull(byte[] message) {
		return Arrays.equals(message, PULL);
	}

	/** The player may not have all regions. */
	static byte[] refused() {
		return new byte[] {REFUSED};
	}

	/**
	 * A part of all regions of the world.
	 *
	 * @param regions what {@link #region} returned
	 */
	static byte[] all(boolean last, List<byte[]> regions) {
		return write(out -> {
			out.writeByte(ALL);
			out.writeBoolean(last);
			out.writeInt(regions.size());
			for (byte[] region : regions) out.write(region);
		});
	}

	/** The same for a player who may know about every region that is not hidden. */
	static byte[] region(ProtectedRegion region, LocalPlayer player, Format format) {
		return region(region, player, format, parent -> !HideFlag.isHidden(parent));
	}

	/**
	 * Everything about a region the player may know about. Other parents are not mentioned, only what the region inherits from them.
	 *
	 * @param visible whether the player may know about a parent
	 */
	static byte[] region(ProtectedRegion region, LocalPlayer player, Format format, Predicate<ProtectedRegion> visible) {
		List<ProtectedRegion> parents = new ArrayList<>();
		List<ProtectedRegion> together = new ArrayList<>(List.of(region));
		for (ProtectedRegion parent = region.getParent(); parent != null; parent = parent.getParent()) {
			if (visible.test(parent)) {
				parents.add(parent);
			} else if (parents.isEmpty()) {
				together.add(parent);
			}
			// Otherwise it is part of the visible parent below it
		}
		return write(out -> {
			boolean global = region.getType() == RegionType.GLOBAL;
			boolean polygon = region.getType() == RegionType.POLYGON;
			format.write(out, region.getId());
			out.writeByte(global ? 2 : polygon ? 1 : 0);
			out.writeInt(region.getPriority());
			writePeople(out, together.stream().map(ProtectedRegion::getOwners).toList(), player, format);
			writePeople(out, together.stream().map(ProtectedRegion::getMembers).toList(), player, format);
			for (StateFlag flag : FLAGS) out.writeByte(together.stream().mapToInt(one -> value(one, flag)).filter(value -> value != 0).findFirst().orElse(0));
			out.writeInt(parents.size());
			for (ProtectedRegion parent : parents) format.write(out, parent.getId());
			if (global) return;

			for (BlockVector3 corner : List.of(region.getMinimumPoint(), region.getMaximumPoint())) {
				out.writeInt(corner.x());
				out.writeInt(corner.y());
				out.writeInt(corner.z());
			}
			if (!polygon) return;
			out.writeInt(region.getPoints().size());
			for (BlockVector2 corner : region.getPoints()) {
				out.writeInt(corner.x());
				out.writeInt(corner.z());
			}
		});
	}

	/** A world without flags: everything outside of regions is free. */
	static byte[] openWorld(Format format) {
		return emptyWorld(0, format);
	}

	/** A world where nobody may do anything. */
	static byte[] lockedWorld(Format format) {
		return emptyWorld(1 + ALL_GROUPS * 2, format);
	}

	/** @param passthrough the value of the flag */
	private static byte[] emptyWorld(int passthrough, Format format) {
		return write(out -> {
			format.write(out, ProtectedRegion.GLOBAL_REGION);
			out.writeByte(2);
			out.writeInt(0);
			writePeople(out, List.of(), null, format);
			writePeople(out, List.of(), null, format);
			out.write(new byte[FLAGS.length - 1]);
			out.writeByte(passthrough);
			out.writeInt(0);
		});
	}

	private static void writePeople(DataOutputStream out, List<DefaultDomain> domains, LocalPlayer player, Format format) throws IOException {
		out.writeByte(domains.stream().mapToInt(domain -> share(domain, player)).max().orElse(0));
		if (!format.hasPeople()) return;
		// Which groups there are is not told, only that the names are not all
		out.writeBoolean(domains.stream().anyMatch(domain -> !domain.getGroups().isEmpty()));
		// Always in the same order, because only changes are sent
		Set<String> names = new TreeSet<>();
		for (DefaultDomain domain : domains) {
			names.addAll(domain.getPlayers());
			for (UUID id : domain.getUniqueIds()) names.add(Objects.requireNonNullElseGet(format.name(id), id::toString));
		}
		out.writeInt(names.size());
		for (String name : names) out.writeUTF(name);
	}

	/** Whether there are any owners or members (1) and whether the player is one (2). */
	private static int share(DefaultDomain domain, LocalPlayer player) {
		return domain.contains(player) ? 2 : domain.size() > 0 ? 1 : 0;
	}

	/** 0 if the flag is not set, then deny and allow for every group. */
	private static int value(ProtectedRegion region, StateFlag flag) {
		StateFlag.State state = region.getFlag(flag);
		if (state == null) return 0;
		RegionGroup group = flag.getRegionGroupFlag() == null ? RegionGroup.ALL : region.getFlag(flag.getRegionGroupFlag());
		if (group == null) group = flag.getRegionGroupFlag().getDefault();
		if (group == null) group = RegionGroup.NONE;
		return 1 + GROUPS.indexOf(group) * 2 + (state == StateFlag.State.ALLOW ? 1 : 0);
	}
}
