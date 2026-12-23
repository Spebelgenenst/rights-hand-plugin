# Problems and limits

## Common questions

**The settings of the mod only say "Detection".**
The mod does not hear the plugin. Look with `/plugins` whether RightsHand is green, and in the log for lines from it. The
player needs mod 1.5.0 or newer.

**The plugin turned itself off.**
The log says "The flag rightshand-hide is not available". Another plugin uses the name of the flag, or the plugin was loaded
after the start of the server. Restart the server.

**The mod says "this server switched the mod off".**
Look at `enabled` and `disabled-worlds`. If you did not change them, `config.yml` probably had a mistake when the server
started. The log says which. Correct it and run `/rightshand-server reload`.

**A player cannot use `/rightshand pull`.**
They need `rightshand.pull` and mod 1.6.0 or newer.

**Nothing is red for me.**
You are an operator or have a bypass permission, so you may build everywhere.

**A player still sees a hidden region on the map.**
It goes away once they come close to it. See [Hiding regions](hiding-regions.md#what-else-to-think-of).

## Limits

- It only knows WorldGuard, not claims of other plugins.
- WorldGuard's `build-permission-nodes` are not considered, they depend on the kind of block.

## Performance

WorldGuard does not report changes, so the plugin looks at the regions around each player with the mod once per second. That
takes about 0.1 ms per player on a server with 10,000 regions. Players without the mod cost nothing. Only changes are sent.
`/rightshand pull` is spread over several ticks.

## Report a problem

Open an [issue](https://github.com/Spebelgenenst/rights-hand-plugin/issues) with the versions of Paper, WorldGuard, the plugin
and the mod, your `config.yml`, and the lines about RightsHand from `logs/latest.log`.
