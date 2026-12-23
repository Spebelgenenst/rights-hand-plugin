package dev.rightshand.plugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Sends the regions around each player to the client mod Rights Hand, and again whenever something changes. Players
 * without the mod get nothing. The only thing the mod sends is the wish to get all regions, which needs a permission.
 */
public final class RightsHandPlugin extends JavaPlugin implements Listener {
	/** The numbers belong to the formats of {@link Messages}. Mods before 1.6 only know the first one, before 1.7 the first two. */
	private static final String OLDEST_CHANNEL = "rightshand:v1";
	private static final String OLD_CHANNEL = "rightshand:v2";
	private static final String CHANNEL = "rightshand:v3";

	/** WorldGuard does not report changes, so every player is looked at once in this many ticks. */
	private static final int REFRESH = 20;
	private static final int LOOK_FOR_MOD = 5;

	private final Map<UUID, Session> sessions = new HashMap<>();
	private final PlayerNames names = new PlayerNames(this);
	private final VisitedRegions visited = new VisitedRegions(this);
	private Settings settings = Settings.OFF;
	private boolean canHide;
	private int ticks;
	private int nextSlot;

	@Override
	public void onLoad() {
		try {
			HideFlag.register();
			this.canHide = true;
		} catch (IllegalStateException e) {
			this.getLogger().severe(e.getMessage());
		}
	}

	@Override
	public void onEnable() {
		if (!this.canHide) {
			this.getLogger().severe("Without the flag hidden regions would be sent to players, so this plugin does nothing");
			this.getServer().getPluginManager().disablePlugin(this);
			return;
		}
		this.saveDefaultConfig();
		try {
			this.settings = this.read();
		} catch (IOException | InvalidConfigurationException e) {
			this.getLogger().severe("Could not read config.yml, so the mod is switched off for everyone: " + e.getMessage());
		}
		for (String channel : List.of(OLDEST_CHANNEL, OLD_CHANNEL, CHANNEL)) this.getServer().getMessenger().registerOutgoingPluginChannel(this, channel);
		for (String channel : List.of(OLD_CHANNEL, CHANNEL)) {
			this.getServer().getMessenger().registerIncomingPluginChannel(this, channel, (name, player, message) -> {
				Session session = this.sessions.get(player.getUniqueId());
				if (session != null && Messages.isPull(message)) session.pull();
			});
		}
		for (Player player : this.getServer().getOnlinePlayers()) this.names.put(player.getUniqueId(), player.getName());
		this.getServer().getPluginManager().registerEvents(this, this);
		this.getServer().getScheduler().runTaskTimer(this, this::tick, 1, 1);
	}

	/** Not in onDisable, because the server does not let a plugin send anything anymore by then. */
	@EventHandler
	public void disable(PluginDisableEvent event) {
		if (event.getPlugin() != this) return;
		this.sessions.values().forEach(Session::end);
		this.sessions.clear();
	}

	private Settings read() throws IOException, InvalidConfigurationException {
		return Settings.read(new File(this.getDataFolder(), "config.yml"));
	}

	private void tick() {
		this.ticks++;
		for (Player player : this.getServer().getOnlinePlayers()) {
			Session session = this.sessions.get(player.getUniqueId());
			if (session == null) {
				if (this.ticks % LOOK_FOR_MOD != 0) continue;
				session = this.start(player);
				if (session == null) continue;
				this.sessions.put(player.getUniqueId(), session);
			}
			session.tick(this.ticks % REFRESH);
		}
		if (this.ticks % REFRESH == 0) this.names.lookUp();
	}

	/** @return null if the player does not have the mod, which tells the server which messages it understands */
	private Session start(Player player) {
		Set<String> understood = player.getListeningPluginChannels();
		String channel = understood.contains(CHANNEL) ? CHANNEL : understood.contains(OLD_CHANNEL) ? OLD_CHANNEL : OLDEST_CHANNEL;
		if (!understood.contains(channel)) return null;
		Messages.Format format = channel.equals(CHANNEL) ? new Messages.People(this.names::of) : channel.equals(OLD_CHANNEL) ? Messages.Format.NAMES : null;
		Consumer<byte[]> sender = message -> player.sendPluginMessage(this, channel, message);
		return new Session(player, () -> this.settings, this.visited, sender, format, this.nextSlot++ % REFRESH);
	}

	@EventHandler
	public void join(PlayerJoinEvent event) {
		this.names.put(event.getPlayer().getUniqueId(), event.getPlayer().getName());
	}

	@EventHandler
	public void quit(PlayerQuitEvent event) {
		this.sessions.remove(event.getPlayer().getUniqueId());
	}

	/** Not called /rightshand, because that is the command of the mod and would never arrive here. */
	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
		if (arguments.length != 1 || !arguments[0].equalsIgnoreCase("reload")) return false;
		try {
			this.saveDefaultConfig();
			this.settings = this.read();
		} catch (IOException | InvalidConfigurationException e) {
			sender.sendMessage("Could not read config.yml, everything stays as it was: " + e.getMessage());
			return true;
		}
		this.sessions.values().forEach(Session::restart);
		List<String> worlds = this.settings.disabledWorlds();
		sender.sendMessage(!this.settings.enabled() ? "Reloaded. Rights Hand is off on this server"
				: worlds.isEmpty() ? "Reloaded. Rights Hand is on in all worlds"
				: "Reloaded. Rights Hand is off in these worlds: " + String.join(", ", worlds));
		List<String> unknown = worlds.stream().filter(world -> this.getServer().getWorlds().stream().noneMatch(loaded -> loaded.getName().equalsIgnoreCase(world))).toList();
		if (!unknown.isEmpty()) sender.sendMessage("There is no world with this name at the moment: " + String.join(", ", unknown));
		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
		return arguments.length == 1 ? List.of("reload") : List.of();
	}
}
