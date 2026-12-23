package dev.rightshand.plugin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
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

	/** Numbers in the order of the first use, and 7 for the one that is gone. */
	private static final Messages.Format OLD_IDS = (out, region) -> out.writeInt(List.of("__global__", "city", "plot", "", "", "", "", "gone").indexOf(region));

	/** The test ServerRegionsTest of the mod reads exactly these bytes. If this has to change, the channel needs a new number. */
	private static final String FORMAT = "01010000000005fffffffa000000e0000000010004676f6e6500000003000a5f5f676c6f62616c5f5f0200000000000000000000090000"
			+ "000000046369747900000000000100060000000000000000fffffff6ffffffc0ffffffec0000001e0000013f000000280004706c6f7401"
			+ "000000050002000000090000000001000463697479000000000000003c0000000000000009000000460000000900000003000000000000"
			+ "000000000009000000000000000000000009";
	private static final String PEOPLE_FORMAT = "01010000000005fffffffa000000e0000000010004676f6e6500000002000a5f5f676c6f62616c5f5f02000000000000000000000000"
			+ "000000000000000000000000000004636974790000000000010000000002002430303030303030302d303030302d303030352d303030"
			+ "302d3030303030303030303030360003626f62020100000002002430303030303030302d303030302d303030312d303030302d303030"
			+ "3030303030303030320004416c6578000000000000000000000000010000000200000003000000040000000500000006";
	private static final String OLD_FORMAT = "01010000000005fffffffa000000e000000001000000070000000300000000020000000000000000000009000000000000000100000000"
			+ "000100060000000000000000fffffff6ffffffc0ffffffec0000001e0000013f0000002800000002010000000500020000000900000000"
			+ "0100000001000000000000003c000000000000000900000046000000090000000300000000000000000000000900000000000000000000"
			+ "0009";

	@Test
	void format() throws Exception {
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

		plot.setParent(city);

		assertEquals(OLD_FORMAT, update(OLD_IDS, global, city, plot));
		assertEquals(FORMAT, update(Messages.Format.NAMES, global, city, plot));
	}

	/** The newest format also tells the names of owners and members. The test ServerRegionsTest of the mod reads these bytes. */
	@Test
	void people() {
		UUID known = new UUID(3, 4);
		UUID unknown = new UUID(5, 6);
		Messages.Format people = new Messages.People(id -> id.equals(known) ? "Alex" : null);
		ProtectedRegion global = new GlobalProtectedRegion(ProtectedRegion.GLOBAL_REGION);
		ProtectedRegion city = cuboid("city");
		city.getOwners().addPlayer(unknown);
		city.getOwners().addPlayer("Bob");
		city.getMembers().addPlayer(known);
		city.getMembers().addPlayer(ID);
		city.getMembers().addGroup("builders");
		assertEquals(PEOPLE_FORMAT, update(people, global, city));
		assertArrayEquals(Messages.region(global, PLAYER, people), Messages.openWorld(people));

		String text = new String(Messages.region(city, PLAYER, people), StandardCharsets.ISO_8859_1);
		assertTrue(text.contains("Alex") && text.contains("bob") && text.contains(unknown.toString()));
		assertFalse(text.contains("builders"));
		String before = new String(Messages.region(city, PLAYER, Messages.Format.NAMES), StandardCharsets.ISO_8859_1);
		assertFalse(before.contains("Alex") || before.contains("bob") || before.contains(unknown.toString()));

		// Whether everybody may build everywhere is only told in the newest format
		assertEquals(Messages.EVERYBODY, Messages.update(Messages.EVERYBODY, 0, 0, 1, List.of(), List.of(), people).getFirst()[2]);
		assertEquals(1, Messages.update(Messages.EVERYBODY, 0, 0, 1, List.of(), List.of(), Messages.Format.NAMES).getFirst()[2]);
	}

	private static String update(Messages.Format ids, ProtectedRegion... regions) {
		List<byte[]> changed = Stream.of(regions).map(region -> Messages.region(region, PLAYER, ids)).toList();
		return HexFormat.of().formatHex(Messages.update(Messages.NOBODY, 5, -6, 224, List.of("gone"), changed, ids).getFirst());
	}

	/** Nothing about a hidden region leaves the server, not even through its children. */
	@Test
	void hiddenParents() throws Exception {
		ProtectedRegion top = cuboid("top");
		ProtectedRegion secret = cuboid("secret");
		ProtectedRegion plot = cuboid("plot");
		ProtectedRegion room = cuboid("room");
		room.setParent(plot);
		plot.setParent(secret);
		secret.setParent(top);
		secret.setFlag(HideFlag.DEFAULT, true);
		assertTrue(HideFlag.isHidden(secret) && HideFlag.isHidden(plot) && HideFlag.isHidden(room));
		assertFalse(HideFlag.isHidden(top));

		plot.setFlag(HideFlag.DEFAULT, false);
		assertFalse(HideFlag.isHidden(plot) || HideFlag.isHidden(room));
		secret.getMembers().addPlayer(ID);
		secret.setFlag(Flags.BUILD, State.DENY);
		secret.setFlag(Flags.INTERACT, State.DENY);
		plot.setFlag(Flags.BUILD, State.ALLOW);

		// What it inherits is still right
		ProtectedRegion expected = cuboid("plot");
		expected.setParent(top);
		expected.getMembers().addPlayer(ID);
		expected.setFlag(Flags.BUILD, State.ALLOW);
		expected.setFlag(Flags.INTERACT, State.DENY);
		assertArrayEquals(Messages.region(expected, PLAYER, Messages.Format.NAMES), Messages.region(plot, PLAYER, Messages.Format.NAMES));
		ProtectedRegion expectedRoom = cuboid("room");
		expectedRoom.setParent(expected);
		assertArrayEquals(Messages.region(expectedRoom, PLAYER, Messages.Format.NAMES), Messages.region(room, PLAYER, Messages.Format.NAMES));
	}

	/** With "regions: visited" the same goes for parents the player has not been in. */
	@Test
	void unvisitedParents() throws Exception {
		ProtectedRegion top = cuboid("top");
		ProtectedRegion city = cuboid("city");
		ProtectedRegion plot = cuboid("plot");
		plot.setParent(city);
		city.setParent(top);
		city.getMembers().addPlayer(ID);
		city.setFlag(Flags.INTERACT, State.DENY);

		ProtectedRegion expected = cuboid("plot");
		expected.setParent(top);
		expected.getMembers().addPlayer(ID);
		expected.setFlag(Flags.INTERACT, State.DENY);
		byte[] before = Messages.region(plot, PLAYER, Messages.Format.NAMES, parent -> !parent.getId().equals("city"));
		assertArrayEquals(Messages.region(expected, PLAYER, Messages.Format.NAMES), before);
		assertFalse(new String(before, StandardCharsets.ISO_8859_1).contains("city"));

		// Mentioned as soon as the player was there
		byte[] after = Messages.region(plot, PLAYER, Messages.Format.NAMES, parent -> true);
		assertTrue(new String(after, StandardCharsets.ISO_8859_1).contains("city"));
	}

	private static ProtectedRegion cuboid(String name) {
		return new ProtectedCuboidRegion(name, BlockVector3.at(1, 2, 3), BlockVector3.at(4, 5, 6));
	}

	@Test
	void largeUpdatesAreSplit() {
		byte[] region = Messages.region(cuboid("a"), PLAYER, OLD_IDS);
		List<byte[]> messages = Messages.update(Messages.THIS_PLAYER, 0, 0, 1, List.of("a", "b"), new ArrayList<>(Collections.nCopies(5_000, region)), OLD_IDS);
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

	/** The test SeenRegionsTest of the mod reads these bytes. */
	@Test
	void allRegions() {
		ProtectedRegion region = cuboid("a");
		region.getOwners().addPlayer("Bob");
		assertEquals("030100000001000161" + "000000000001000000000000000000000000000100000002000000030000000400000005" + "00000006",
				HexFormat.of().formatHex(Messages.all(true, List.of(Messages.region(region, PLAYER, Messages.Format.NAMES)))));
		assertTrue(Messages.isPull(new byte[] {0}));
		assertFalse(Messages.isPull(new byte[] {0, 0}) || Messages.isPull(new byte[0]));
	}

	@Test
	void worldsWithoutRegions() {
		ProtectedRegion global = new GlobalProtectedRegion(ProtectedRegion.GLOBAL_REGION);
		assertArrayEquals(Messages.region(global, PLAYER, Messages.Format.NAMES), Messages.openWorld(Messages.Format.NAMES));
		global.setFlag(Flags.PASSTHROUGH, State.DENY);
		assertArrayEquals(Messages.region(global, PLAYER, Messages.Format.NAMES), Messages.lockedWorld(Messages.Format.NAMES));
	}
}
