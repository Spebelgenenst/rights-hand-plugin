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
import java.util.List;

/**
 * Writes the messages for the mod, which reads them in its class {@code ServerRegions}. Both have to change together,
 * and then the channel needs a new number so that old and new versions ignore each other.
 */
final class Messages {
	/** The number of the global region. */
	static final int GLOBAL = 0;

	private static final int START = 0;
	private static final int UPDATE = 1;
	private static final int END = 2;

	/** Proxies in between do not like large messages. */
	private static final int MAX_SIZE = 30_000;

	private static final StateFlag[] FLAGS = {Flags.BUILD, Flags.BLOCK_BREAK, Flags.BLOCK_PLACE, Flags.INTERACT, Flags.PASSTHROUGH};
	/** In the order the mod knows them. */
	private static final List<RegionGroup> GROUPS = List.of(RegionGroup.MEMBERS, RegionGroup.OWNERS, RegionGroup.NON_MEMBERS,
			RegionGroup.NON_OWNERS, RegionGroup.ALL, RegionGroup.NONE);
	private static final int EVERYONE = GROUPS.indexOf(RegionGroup.ALL);

	private Messages() { }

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
	 * @param radius  up to this distance from the center every region is known now
	 * @param changed what {@link #region} returned
	 */
	static List<byte[]> update(boolean bypass, int centerX, int centerZ, int radius, List<Integer> removed, List<byte[]> changed) {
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
			List<Integer> gone = i == 0 ? removed : List.of();
			List<byte[]> regions = parts.get(i);
			messages.add(write(out -> {
				out.writeByte(UPDATE);
				out.writeBoolean(last);
				out.writeBoolean(bypass);
				out.writeInt(centerX);
				out.writeInt(centerZ);
				out.writeInt(radius);
				out.writeInt(gone.size());
				for (int number : gone) out.writeInt(number);
				out.writeInt(regions.size());
				for (byte[] region : regions) out.write(region);
			}));
		}
		return messages;
	}

	/** @param parents the numbers of all ancestors, direct parent first */
	static byte[] region(int number, ProtectedRegion region, LocalPlayer player, List<Integer> parents) {
		return write(out -> {
			boolean global = region.getType() == RegionType.GLOBAL;
			boolean polygon = region.getType() == RegionType.POLYGON;
			out.writeInt(number);
			out.writeByte(global ? 2 : polygon ? 1 : 0);
			out.writeInt(region.getPriority());
			out.writeByte(share(region.getOwners(), player));
			out.writeByte(share(region.getMembers(), player));
			for (StateFlag flag : FLAGS) out.writeByte(value(region, flag));
			out.writeInt(parents.size());
			for (int parent : parents) out.writeInt(parent);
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
	static byte[] openWorld() {
		return emptyWorld(0);
	}

	/** A world where nobody may do anything. */
	static byte[] lockedWorld() {
		return emptyWorld(1 + EVERYONE * 2);
	}

	/** @param passthrough the value of the flag */
	private static byte[] emptyWorld(int passthrough) {
		return write(out -> {
			out.writeInt(GLOBAL);
			out.writeByte(2);
			out.writeInt(0);
			out.write(new byte[2 + FLAGS.length - 1]);
			out.writeByte(passthrough);
			out.writeInt(0);
		});
	}

	/** Not who the owners or members are, only whether there are any (1) and whether the player is one (2). */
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
