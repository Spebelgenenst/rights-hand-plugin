<img src="docs/icon.png" alt="" width="128">

# Rights Hand for servers

The optional server part of the client mod [Rights Hand](https://github.com/Spebelgenenst/rights-hand), which hides a
player's hand wherever they have no WorldGuard rights and marks these areas with an overlay. The mod works without this
plugin, but then it has to ask with `/rg i` and guess the rest. With the plugin:

- Operators, bypass permissions and permission groups are right.
- The overlay shows regions before a player has been in them, polygons with their exact outline.
- The maps and messages show the names of regions.
- Other players lose their hands exactly where they have no rights.
- Changes to regions, flags, members and permissions arrive within about a second.
- The mod sends no commands, and it does not matter which language or texts your server uses.
- You can [hide single regions](docs/hiding-regions.md), and [switch the mod off](docs/configuration.md#switching-the-mod-off)
  for the server or for single worlds.

Players without the mod do not notice anything.

## Install

1. You need Paper 26.3 or 26.4.1 with [WorldGuard](https://enginehub.org/worldguard) 7, and WorldEdit or FastAsyncWorldEdit.
2. Download `rights-hand-plugin-1.2.0.jar` from the [releases](https://github.com/Spebelgenenst/rights-hand-plugin/releases),
   put it into the `plugins` folder and restart the server.
3. Players need the mod Rights Hand, best 1.7.0 or newer. Nobody has to set up anything.

**By default players see every region around them, also those nobody has visited.** If regions should stay secret, read
[Hiding regions](docs/hiding-regions.md) first. Players with the mod also get the
[names of owners and members](docs/protocol.md#what-players-get-to-know), like with `/rg info`.

## Documentation

| | |
|---|---|
| [Getting started](docs/getting-started.md) | Install, check that it works, update, versions |
| [Configuration](docs/configuration.md) | `config.yml`, reload, switching the mod off |
| [Hiding regions](docs/hiding-regions.md) | The flag `rightshand-hide`, and what else to think of |
| [Permissions and commands](docs/permissions.md) | With examples for LuckPerms |
| [Problems and limits](docs/troubleshooting.md) | When something looks wrong |
| [Message format](docs/protocol.md) | What exactly players are sent |
| [Development](docs/development.md) | Build and code |

## License

[GNU General Public License, version 3](LICENSE)
