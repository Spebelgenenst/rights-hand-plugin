package dev.rightshand.plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Sends the regions around each player to the client mod Rights Hand, and again whenever something changes. Players
 * without the mod get nothing. The mod never sends anything back, so there is nothing a changed client could abuse.
 */
public final class RightsHandPlugin extends JavaPlugin implements Listener {
	/** The number belongs to the format of {@link Messages}. */
	static final String CHANNEL = "rightshand:v1";

	/** WorldGuard does not report changes, so every player is looked at once in this many ticks. */
	private static final int REFRESH = 20;
	private static final int LOOK_FOR_MOD = 5;

	private final Map<UUID, Session> sessions = new HashMap<>();
	private VisitedRegions visited;
	private int ticks;
	private int nextSlot;

	@Override
	public void onEnable() {
		this.saveDefaultConfig();
		String regions = this.getConfig().getString("regions", "nearby");
		if (regions.equalsIgnoreCase("visited")) {
			this.visited = new VisitedRegions(this);
		} else if (!regions.equalsIgnoreCase("nearby")) {
			// Rather show too little than something the owner wanted to hide
			this.getLogger().warning("Unknown value for \"regions\" in config.yml: " + regions + ". Using \"visited\".");
			this.visited = new VisitedRegions(this);
		}
		this.getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
		this.getServer().getPluginManager().registerEvents(this, this);
		this.getServer().getScheduler().runTaskTimer(this, this::tick, 1, 1);
	}

	@Override
	public void onDisable() {
		for (UUID id : this.sessions.keySet()) {
			Player player = this.getServer().getPlayer(id);
			if (player != null) player.sendPluginMessage(this, CHANNEL, Messages.end());
		}
		this.sessions.clear();
	}

	private void tick() {
		this.ticks++;
		for (Player player : this.getServer().getOnlinePlayers()) {
			Session session = this.sessions.get(player.getUniqueId());
			if (session == null) {
				// The mod tells the server which messages it understands
				if (this.ticks % LOOK_FOR_MOD != 0 || !player.getListeningPluginChannels().contains(CHANNEL)) continue;
				session = new Session(player, this.visited, message -> player.sendPluginMessage(this, CHANNEL, message), this.nextSlot++ % REFRESH);
				this.sessions.put(player.getUniqueId(), session);
			}
			session.tick(this.ticks % REFRESH);
		}
	}

	@EventHandler
	public void quit(PlayerQuitEvent event) {
		this.sessions.remove(event.getPlayer().getUniqueId());
	}
}
