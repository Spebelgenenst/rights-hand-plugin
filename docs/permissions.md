# Permissions and commands

## Permissions

| Permission | Default | |
|---|---|---|
| `rightshand.pull` | operators | Allows `/rightshand pull`, which fetches all regions of the world at once. With `regions: visited` these players also see regions they have not visited yet |
| `rightshand.bypass` | operators | The mod also works where it is [switched off](configuration.md#switching-the-mod-off). Hidden regions stay hidden |
| `rightshand.reload` | operators | Allows `/rightshand-server reload` |

Using the mod itself needs no permission. Permissions in the server's permission system count at once, without a reload.

They work with every permission plugin, for example LuckPerms:

```
/lp user <player> permission set rightshand.pull true
/lp group <group> permission set rightshand.bypass true
```

To take one away from an operator, set it to `false`.

## Commands

| Command | Where | |
|---|---|---|
| `/rightshand-server reload` | This plugin, also in the console | Reads [`config.yml`](configuration.md) again |
| `/rightshand pull` | The mod | Fetches all regions of the world. Needs `rightshand.pull` |
| `/rightshand stop` | The mod | Only matters on servers without this plugin |

The two start differently because `/rightshand` belongs to the mod and never reaches the server.
