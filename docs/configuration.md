# Configuration

The settings are in `plugins/RightsHand/config.yml`. After a change run

```
/rightshand-server reload
```

Players see the change at once.

```yaml
enabled: true
disabled-worlds: []
regions: nearby
```

| Setting | Default | |
|---|---|---|
| `enabled` | `true` | With `false` the mod does nothing on this server |
| `disabled-worlds` | `[]` | The same for single worlds, for example `[pvp, lobby]` |
| `regions` | `nearby` | Which regions players get to see |

## Regions

| Value | |
|---|---|
| `nearby` | Every region around the player, also those nobody has visited. **Players can find secret regions this way** |
| `visited` | Only regions the player has been in |

"Around" means the player's view distance plus 64 blocks, at every height.

With `visited` the plugin remembers in the save file of each player which regions they have been in, up to 1,000 per world.
Players with the permission [`rightshand.pull`](permissions.md) see all regions anyway.

Whichever regions players get to see, they also get the [names of their owners and
members](protocol.md#what-players-get-to-know).

To hide only some regions, keep `nearby` and use the [flag](hiding-regions.md).

## Switching the mod off

With `enabled: false`, or in a world from `disabled-worlds`, the mod shows no overlay and no regions on Xaero's maps, does not
hide the hand where rights are missing, does not answer `/rightshand pull` and sends no commands. Only its "Hide hand in
adventure" still works, which has nothing to do with regions.

- Names of worlds are the names of their folders. Capital letters do not matter.
- Players with the permission [`rightshand.bypass`](permissions.md) can still use the mod. Operators have it by default.
- In a network the plugin has to be on each server where the mod should be off.
- The mod does this because the plugin asks it to. It is not protection against changed clients. They still only get what the
  plugin and WorldGuard send them.

## Mistakes in the file

If `config.yml` has a mistake, a reload changes nothing and says what is wrong. When the server **starts** with a mistake, the
mod stays off for everyone without `rightshand.bypass`, and the reason is in the log. That way a typo never shows something
you wanted to hide.
