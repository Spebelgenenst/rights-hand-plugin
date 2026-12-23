# Message format

The plugin and the mod talk with plugin messages. `Messages` writes them, the class `ServerRegions` of the mod reads them.

## What players get to know

For each region around them, or in the whole world with `rightshand.pull`: the name, the borders, the priority, the parents, five
flags, whether there are owners or members, and whether the player is one of them.

Since version 1.2.0 mods from 1.7.0 on also get **the names of the owners and members**, no matter whether the player may use
`/rg info`. The mod needs them to know which other players have rights. Players whose name WorldGuard does not know are sent with
their UUID. Groups are not named, the mod only gets to know that there are some.

[Hidden regions](hiding-regions.md) are never sent. If a region inherits owners and members from a hidden parent, they count as
its own.

## Channels

| Channel | |
|---|---|
| `rightshand:v3` | Mod 1.7.0 and newer |
| `rightshand:v2` | Mod 1.6.0. Without names of owners and members |
| `rightshand:v1` | Mod 1.5.0. Regions have numbers instead of names, and only the messages 0 to 2 exist |

The mod registers the channels it understands, like every client. The plugin uses the newest of them, and sends nothing if there
is none. If the format changes, plugin and mod have to change together and the channel needs a new number, so that old and new
versions ignore each other.

## From the mod to the plugin

Only one message, a single byte `0`: the player wants all regions of the world. The plugin checks `rightshand.pull` before it
answers.

## From the plugin to the mod

Written with Java's `DataOutputStream`: numbers have the highest byte first, names are written with `writeUTF`. The first byte
says what it is:

| Byte | | Content |
|---|---|---|
| 0 | Start | The player entered a world. Everything from before is worthless |
| 1 | Update | See below |
| 2 | End | The plugin stops. The mod goes on with `/rg i` |
| 3 | All regions | `boolean` last part, `int` number of regions, regions |
| 4 | Refused | The player may not have all regions |
| 5 | Off | The mod has to do nothing until the next start |

### Update

Sent after a start, whenever something changed, and when the player moved more than 32 blocks. It only has what is new. Large
updates come in several parts of about 30,000 bytes, and count once the last one is there.

| Type | |
|---|---|
| `boolean` | Whether this is the last part |
| `byte` | Who may build everywhere: 0 nobody, 1 this player, 2 everybody. Before `v3` only 0 and 1 |
| `int`, `int`, `int` | x and z of the center, and the distance from it up to which every region is known now |
| `int`, names | Regions that are gone |
| `int`, regions | New and changed regions |

With `regions: visited`, "every region" means those the player may see.

### Region

| Type | |
|---|---|
| name | In `v1` an `int`, 0 is `__global__` |
| `byte` | 0 cuboid, 1 polygon, 2 `__global__` |
| `int` | Priority |
| people, people | Owners, then members |
| 5 × `byte` | The flags `build`, `block-break`, `block-place`, `interact`, `passthrough` |
| `int`, names | Parents, closest first |
| 6 × `int` | Lowest x, y, z, then highest x, y, z. Not for `__global__` |
| `int`, pairs of `int` | Corners with x and z. Only for polygons |

People, for owners and for members:

| Type | |
|---|---|
| `byte` | 0 there are none, 1 only others, 2 the player is one |
| `boolean` | Whether there are groups among them. Only in `v3` |
| `int`, names | Names of the players, or their UUIDs. Only in `v3` |

A flag is 0 if it is not set. Otherwise it is `1 + 2 × group`, plus 1 if it allows. The groups are 0 members, 1 owners,
2 non-members, 3 non-owners, 4 all, 5 none.
