<img src="docs/icon.png" alt="" width="128">

# Rights Hand for servers

The optional server part of the client mod [Rights Hand](https://github.com/Spebelgenenst/rights-hand), which hides a
player's hand wherever they have no WorldGuard rights and marks these areas with an overlay. The mod works without this
plugin, but then it has to ask with `/rg i` and guess the rest. With the plugin:

- Operators, bypass permissions and permission groups are right.
- The maps and messages show the names of regions, except for those you hide.
- You can switch the mod off for the server or for single worlds.
- The overlay shows regions before a player has been in them, polygons with their exact outline.
- Changes to regions, flags, members and permissions arrive within about a second.
- The mod sends no commands, and it does not matter which language or texts your server uses.

Players without the mod do not notice anything.

## Install

1. You need Paper 26.3 or 26.4.1 with [WorldGuard](https://enginehub.org/worldguard) 7, and WorldEdit or FastAsyncWorldEdit.
2. Put `rights-hand-plugin-1.1.0.jar` into the `plugins` folder and restart the server.
3. Players need the mod Rights Hand 1.6.0 or newer. With 1.5.0 everything works except region names and `/rightshand pull`. Nobody has to set up anything.

## Settings

`plugins/RightsHand/config.yml`. After a change run `/rightshand-server reload`, then players see it at once.

| Setting | Default | |
|---|---|---|
| `enabled` | `true` | With `false` the mod does nothing on this server |
| `disabled-worlds` | `[]` | The same for single worlds, for example `[pvp, lobby]` |
| `regions` | `nearby` | `nearby`: players see every region around them, also those nobody has visited. **They can find secret regions this way.** `visited`: only regions they have been in |

A `config.yml` from version 1.0.0 does not have the first two yet, just add them.

**Switched off** means: no overlay, no regions on Xaero's maps, no hidden hand where rights are missing, no
`/rightshand pull` and no commands sent by the mod. Only its "Hide hand in adventure" still works, which has nothing to do
with regions. In a network each server has its own `config.yml`, so the plugin has to be on each server where the mod
should be off.

If `config.yml` has a mistake, a reload changes nothing and says what is wrong. When the server starts with a mistake, the
mod stays off.

## Hide regions

```
/rg flag <region> rightshand-hide true
```

This region is never sent to any player, not even to its owners or operators, and not with `/rightshand pull`. The mod
behaves as if it was not there, so the hand stays visible inside. WorldGuard still protects it. Like other flags it also
counts for the children of the region, unless they have `rightshand-hide false`.

This is about what the plugin sends. WorldGuard itself still answers `/rg info` and `/rg list` for everyone who may use them,
so take away `worldguard.region.info` and `worldguard.region.list` if a region has to stay secret. If a player already had
the region on their map, it goes away once they come close to it.

## Permissions

| Permission | Default | |
|---|---|---|
| `rightshand.pull` | operators | Allows `/rightshand pull`, which fetches all regions of the world at once. With `regions: visited` these players also see regions they have not visited yet |
| `rightshand.bypass` | operators | The mod also works where it is switched off. Hidden regions stay hidden |
| `rightshand.reload` | operators | Allows `/rightshand-server reload` |

They work with every permission plugin, for example LuckPerms:

```
/lp user <player> permission set rightshand.pull true
/lp group <group> permission set rightshand.bypass true
```

## What players get to know

Only for the regions around them, or for the whole world with `rightshand.pull`: the name, the borders, the priority, which
region is the parent, the flags `build`, `block-break`, `block-place`, `interact` and `passthrough`, whether there are owners
or members, and whether the player is one of them. **Names of owners and members are never sent.** The only thing the mod
ever sends is the wish to get all regions, and the plugin checks the permission before it answers.

## Good to know

- It only knows WorldGuard, not claims of other plugins.
- WorldGuard's `build-permission-nodes` are not considered, they depend on the kind of block.
- WorldGuard does not report changes, so the plugin looks at the regions around each player with the mod once per second.
  That takes about 0.1 ms per player on a server with 10,000 regions.

## Build

Needs Java 25. The jar ends up in `build/libs/`.

```
./gradlew build
./gradlew build -Ppaper=26.4.1.build.84-alpha     # the same code against 26.4.1
```

The messages are written in `Messages` and read in the mod's class `ServerRegions`. If the format changes, both have to
change together, and the channel `rightshand:v2` needs a new number, so that old and new versions ignore each other. `rightshand:v1` is
the format of mod 1.5.0, with numbers instead of names.

## License

[GNU General Public License, version 3](LICENSE)
