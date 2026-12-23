<img src="docs/icon.png" alt="" width="128">

# Rights Hand for servers

The optional server part of the client mod [Rights Hand](https://github.com/Spebelgenenst/rights-hand), which hides a
player's hand wherever they have no WorldGuard rights and marks these areas with an overlay. The mod works without this
plugin, but then it has to ask with `/rg i` and guess the rest. With the plugin:

- Operators, bypass permissions and permission groups are right.
- The overlay shows regions before a player has been in them, polygons with their exact outline.
- Changes to regions, flags, members and permissions arrive within about a second.
- The mod sends no commands, and it does not matter which language or texts your server uses.

Players without the mod do not notice anything.

## Install

1. You need Paper 26.3 or 26.4.1 with [WorldGuard](https://enginehub.org/worldguard) 7, and WorldEdit or FastAsyncWorldEdit.
2. Put `rights-hand-plugin-1.0.0.jar` into the `plugins` folder and restart the server.
3. Players need the mod Rights Hand 1.5.0 or newer. Nobody has to set up anything.

## Setting

In `plugins/RightsHand/config.yml`, restart the server after a change:

| `regions` | |
|---|---|
| `nearby` (default) | The overlay shows every region around the player, also those nobody has visited. **Players can find hidden regions this way** |
| `visited` | Only regions the player has been in |

## What players get to know

Only for the regions around them: the borders, the priority, which region is the parent, the flags `build`,
`block-break`, `block-place`, `interact` and `passthrough`, whether there are owners or members, and whether the player is
one of them. **Names of regions, owners and members are never sent.** The mod sends nothing back, so changed clients have
nothing to abuse.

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
change together, and the channel `rightshand:v1` needs a new number, so that old and new versions ignore each other.

## License

[GNU General Public License, version 3](LICENSE)
