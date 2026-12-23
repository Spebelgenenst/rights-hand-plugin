# Hiding regions

```
/rg flag <region> rightshand-hide true
```

This region is never sent to any player, not even to its owners or operators, and not with `/rightshand pull`. The mod behaves
as if it was not there, so the hand stays visible inside. WorldGuard still protects it.

To show it again:

```
/rg flag <region> rightshand-hide
```

## Parents and children

Like other flags it also counts for the children of the region. A child can set `rightshand-hide false` to be shown anyway.
What such a child inherits from its hidden parent still counts, but players are not told that there is a parent.

`__global__` can be hidden as well. Then the mod treats land without a region as free.

## What else to think of

The flag is about what this plugin sends. If a region really has to stay secret:

- **WorldGuard's own commands** still answer. Take away `worldguard.region.info` and `worldguard.region.list` from players who
  should not see it.
- **Players who already had it on their map** keep it there until they come close to it.
- **It can still be noticed.** WorldGuard refuses to let people build there, although the mod shows no region.

## Or hide everything that was not visited

With [`regions: visited`](configuration.md#regions) players only see regions they have been in. You can use both together.
