package dev.rightshand.plugin;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.BooleanFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;

/**
 * The WorldGuard flag that keeps a region secret: {@code /rg flag <region> rightshand-hide true}. It has no groups,
 * because it counts for everyone, also for owners and operators.
 */
final class HideFlag {
	static final BooleanFlag DEFAULT = new BooleanFlag("rightshand-hide");
	private static BooleanFlag flag = DEFAULT;

	private HideFlag() { }

	/**
	 * Only possible while the server starts.
	 *
	 * @throws IllegalStateException if another plugin uses the name for something else
	 */
	static void register() {
		FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
		try {
			registry.register(DEFAULT);
			flag = DEFAULT;
		} catch (FlagConflictException | IllegalStateException e) {
			// It is still there after /reload
			if (!(registry.get(DEFAULT.getName()) instanceof BooleanFlag existing)) throw new IllegalStateException("The flag " + DEFAULT.getName() + " is not available", e);
			flag = existing;
		}
	}

	/** Like other flags it also counts for the children of a region, unless they set it themselves. */
	static boolean isHidden(ProtectedRegion region) {
		for (ProtectedRegion current = region; current != null; current = current.getParent()) {
			Boolean hidden = current.getFlag(flag);
			if (hidden != null) return hidden;
		}
		return false;
	}
}
