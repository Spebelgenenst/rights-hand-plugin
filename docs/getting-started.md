# Getting started

## What you need

| | |
|---|---|
| Server | Paper 26.3 or 26.4.1 |
| [WorldGuard](https://enginehub.org/worldguard) | version 7 |
| WorldEdit or FastAsyncWorldEdit | WorldGuard needs one of them anyway |
| Players | the mod [Rights Hand](https://github.com/Spebelgenenst/rights-hand/releases), best 1.7.0 or newer |

## Install

1. Download the jar from the [releases](https://github.com/Spebelgenenst/rights-hand-plugin/releases) and put it into the
   `plugins` folder.
2. Restart the server. The flag for [hidden regions](hiding-regions.md) can only be added while the server starts, so tools
   that load plugins later do not work.
3. If players should not see all regions, change [`regions`](configuration.md#regions) or
   [hide some](hiding-regions.md).

In a network every server needs the plugin and has its own `config.yml`.

## Check that it works

1. Join with the mod and press **K**. Further down it has to say "Detection (answered by the server plugin)".
2. Press **Done**, then **H**. The regions around you appear, also those you have not been in.
3. Change something with `/rg flag`. The overlay follows within about a second.

As an operator you may build everywhere, so no region is red for you and your hand stays. Use a player without
`worldguard.region.bypass` permissions to see what others see.

## Update

Replace the jar and restart the server. A `config.yml` from version 1.0.0 still works. It does not have `enabled` and
`disabled-worlds` yet, just add them if you need them.

**Since 1.2.0 players with mod 1.7.0 or newer also get the names of owners and members**, even if they may not use `/rg info`. A
`config.yml` from before still has a comment that says otherwise.

## Versions of the mod

| Mod | What works with plugin 1.2.0 |
|---|---|
| 1.7.0 | Everything |
| 1.6.0 | Everything except hiding the hands of other players |
| 1.5.0 | The same, and no region names and no `/rightshand pull` |
| 1.4.1 | The mod does not know the plugin and uses `/rg i` |
