# ValkyriaSeasons

Season lifecycle and explicit allowlisted reset coordinator. Version 0.2.0, Paper 1.21.11–26.3. Requires ValkyriaCore; PlaceholderAPI optional.

## Downloads
[Modern build status](https://github.com/FiveSOCE/Valkyria-Seasons/actions)
[Historical Paper 1.18.2 release](https://github.com/FiveSOCE/Valkyria-Seasons/releases/download/dev-1.18.2/MiraSeasons_1.18.2.jar)

## Commands
- /season: current season
- /season start <id> <duration> [name]: first season or prepared next season
- /season end [id]: archive and enter maintenance
- /season winner <name>: record a winner before end
- /season history: archive
- /season status: reset journal
- /season reset preview: show fixed target list and handler availability
- /season reset confirm: console only; all handlers must validate before any reset

Permission: valkyriaseasons.admin (OP). Confirmation is intentionally console-only because maintenance disconnects all players.

## Reset contract
Each owning plugin must register a SeasonResetHandler with Bukkit ServicesManager. The fixed enum identifies the allowed owner and target. Missing or duplicate handlers block reset. Handlers must be idempotent, validate before execution, persist their own data and never access protected data. Completed targets are journalled. Restart during reset keeps maintenance active; retry requires a fresh preview.

No arbitrary directory deletion, wildcard targets or command execution. LuckPerms, ranks, entitlements, ResetVault, cosmetics, tags, punishments, reports, staff permissions, configurations, lifetime statistics and season history are excluded. These protections are architectural, not an OS sandbox.

## Development status
Coordinator and API implemented; actual owning-plugin handlers are NOT implemented yet. No world deletion or economy reset code is included. All missing handlers block the reset, so this build is not ready for production season transitions. Standings snapshots, automatic winner selection, admin GUI and world preparation remain outstanding. Runtime tests required.

The existing lifecycle events and Core service retain their legacy Java API types for compatibility. Placeholder identifier: valkyriaseasons.

## Integrated reset workflow

The coordinator recognizes the narrow owning-plugin validateSeasonReset/resetSeasonData bridge. World targets belong to ValkyriaWorlds. After other targets complete, Seasons persists WAITING_FOR_WORLDS and requests shutdown. Run the Worlds JAR offline with `java -jar plugins/ValkyriaWorlds_1.21.11-26.3.jar . season-restore`, then restart using the guarded launcher. Run `/season reset preview` and `/season reset confirm` again to validate the season-bound receipt before `/season start`. Core economy scope and Warps classifications require explicit configuration. All handlers and the full workflow require live integration tests. Do not use on production data until tested.

[Download modern JAR](https://github.com/FiveSOCE/Valkyria-Seasons/releases/download/valkyria-modern-1.21.11-26.3/ValkyriaSeasons_1.21.11-26.3.jar)

## Seasons integration verification (modern build)

v0.2.1 compiles against Core v0.6.2 with pinned SHA-256. All 17 target bridges are implemented at source level; full live reset validation remains outstanding.

Use only on a disposable staging server until full integration testing passes.
