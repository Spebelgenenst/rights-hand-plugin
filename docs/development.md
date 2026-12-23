# Development

## Build

Needs Java 25. The jar ends up in `build/libs/`.

```
./gradlew build
./gradlew build -Ppaper=26.4.1.build.84-alpha     # the same code against 26.4.1
```

The build also runs the unit tests.

## Code

Everything is in `dev.rightshand.plugin`.

| Class | |
|---|---|
| `RightsHandPlugin` | Start, reload, and a session for each player with the mod |
| `Session` | Knows what one player was told, and tells what is new |
| `Messages` | Writes the [messages](protocol.md) |
| `Settings` | Reads `config.yml` |
| `HideFlag` | The flag `rightshand-hide` |
| `PlayerNames` | Looks up the names of owners and members in the background |
| `VisitedRegions` | Remembers where players have been, for `regions: visited` |
| `Surroundings` | The area around a player, so that WorldGuard finds the regions in it quickly |

## Tests

`MessagesTest` compares what is written with fixed bytes. The test `ServerRegionsTest` of the mod reads the same bytes, so both
have to change together.

The mod has a test that plays on a real server and can also test this plugin, see its
[documentation](https://github.com/Spebelgenenst/rights-hand/blob/main/docs/development.md#test-against-a-real-server).
