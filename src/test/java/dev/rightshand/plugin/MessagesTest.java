package dev.rightshand.plugin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sk89q.worldedit.math.BlockVector2;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.RegionGroup;
import com.sk89q.worldguard.protection.flags.StateFlag.State;
import com.sk89q.worldguard.protection.regions.GlobalProtectedRegion;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedPolygonalRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MessagesTest {
	private static final UUID ID = new UUID(1, 2);
	private static final LocalPlayer PLAYER = (LocalPlayer) Proxy.newProxyInstance(LocalPlayer.class.getClassLoader(), new Class<?>[] {LocalPlayer.class},
			(proxy, method, arguments) -> switch (method.getName()) {
				case "getUniqueId" -> ID;
				case "getName" -> "Tester";
				case "hasGroup" -> arguments[0].equals("vip");
				default -> throw new UnsupportedOperationException(method.getName());
			});

	/** The test ServerRegionsTest of the mod reads exactly these bytes. If this has to change, the channel needs a new number. */
	private static final String FORMAT = "01010000000005fffffffa000000e000000001000000070000000300000000020000000000000000000009000000000000000100000000"
			+ "000100060000000000000000fffffff6ffffffc0ffffffec0000001e0000013f0000002800000002010000000500020000000900000000"
			+ "0100000001000000000000003c000000000000000900000046000000090000000300000000000000000000000900000000000000000000"
			+ "0009";

	@Test
	void format() {
		ProtectedRegion global = new GlobalProtectedRegion(ProtectedRegion.GLOBAL_REGION);
		global.setFlag(Flags.PASSTHROUGH, State.DENY);
		ProtectedRegion city = new ProtectedCuboidRegion("city", BlockVector3.at(-10, -64, -20), BlockVector3.at(30, 319, 40));
		city.getOwners().addPlayer("Bob");
		city.setFlag(Flags.BUILD, State.ALLOW);
		city.setFlag(Flags.BUILD.getRegionGroupFlag(), RegionGroup.NON_MEMBERS);
		ProtectedRegion plot = new ProtectedPolygonalRegion("plot",
				List.of(BlockVector2.at(0, 0), BlockVector2.at(9, 0), BlockVector2.at(0, 9)), 60, 70);
		plot.setPriority(5);
		plot.getMembers().addGroup("vip");
		plot.setFlag(Flags.INTERACT, State.DENY);

		List<byte[]> regions = List.of(Messages.region(0, global, PLAYER, List.of()), Messages.region(1, city, PLAYER, List.of()),
				Messages.region(2, plot, PLAYER, List.of(1)));
		assertEquals(FORMAT, HexFormat.of().formatHex(Messages.update(false, 5, -6, 224, List.of(7), regions).getFirst()));
	}

	@Test
	void largeUpdatesAreSplit() {
		byte[] region = Messages.region(1, new ProtectedCuboidRegion("a", BlockVector3.ZERO, BlockVector3.ONE), PLAYER, List.of());
		List<byte[]> messages = Messages.update(true, 0, 0, 1, List.of(1, 2), new ArrayList<>(Collections.nCopies(5_000, region)));
		int regions = 0;
		for (int i = 0; i < messages.size(); i++) {
			ByteBuffer message = ByteBuffer.wrap(messages.get(i));
			assertTrue(message.remaining() < 32_000);
			assertEquals(1, message.get());
			assertEquals(i == messages.size() - 1 ? 1 : 0, message.get());
			message.position(15);
			int removed = message.getInt();
			assertEquals(i == 0 ? 2 : 0, removed);
			message.position(message.position() + removed * 4);
			int here = message.getInt();
			assertEquals(here * region.length, message.remaining());
			regions += here;
		}
		assertEquals(5_000, regions);
	}

	@Test
	void worldsWithoutRegions() {
		ProtectedRegion global = new GlobalProtectedRegion(ProtectedRegion.GLOBAL_REGION);
		assertArrayEquals(Messages.region(0, global, PLAYER, List.of()), Messages.openWorld());
		global.setFlag(Flags.PASSTHROUGH, State.DENY);
		assertArrayEquals(Messages.region(0, global, PLAYER, List.of()), Messages.lockedWorld());
	}
}
