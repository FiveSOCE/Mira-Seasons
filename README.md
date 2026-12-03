# ValkyriaSeasons

Season lifecycle and explicit allowlisted reset coordinator. Version 0.2.2, Paper 1.21.11–26.3. Requires ValkyriaCore; PlaceholderAPI optional.

## Downloads and compatibility

| Server target | Java | Final JAR name | Download |
| --- | --- | --- | --- |
| **Paper 1.21.11–26.3** | Java 21 baseline; Paper 26.3 requires Java 25 | `ValkyriaSeasons_1.21.11-26.3.jar` | [Download modern JAR](https://github.com/FiveSOCE/Valkyria-Seasons/releases/download/valkyria-modern-1.21.11-26.3/ValkyriaSeasons_1.21.11-26.3.jar) |

**Build status:** v0.2.2 passed ([CI run 47118719603](https://github.com/FiveSOCE/Valkyria-Seasons/actions/runs/47118719603)), source `e889795c82786792ce3c8ef2c920e092701aed05`. Published JAR SHA-256: `ab7441e35249902b4ffc2e251610d98d637b6f5dbbef8ff9f7a1f5424b6ec73f`. In-game maintenance and reset testing remain outstanding.

[All releases](https://github.com/FiveSOCE/Valkyria-Seasons/releases) · [Build status](https://github.com/FiveSOCE/Valkyria-Seasons/actions)


## Commands
- /season: current season
- /season start <id> <duration> [name]: first season or prepared next season
- /season end [id]: archive and enter maintenance
- /season winner <name>: record a winner before end
- /season history: archive
- /season status: reset journal
- /season reset preview: show fixed target list and handler availability
- /season reset confirm: console only; all handlers must validate before any reset

Permission: valkyriaseasons.admin (OP). Confirmation is console-only and requires an empty server, including maintenance bypass users.

## Core maintenance integration

Season end (manual or automatic) activates ValkyriaCore maintenance and its configured MOTD. Core kicks all connected players once; users with Core's configured bypass permission (default `miracore.maintenance.bypass`, OP by default) may rejoin during ordinary season maintenance and after preparation. During reset, offline world restoration or failed-reset recovery, all logins remain blocked. Disconnect bypass users before console reset confirmation. Starting the next season releases only maintenance owned by Seasons, not independently enabled maintenance. If Core maintenance is manually disabled while a season reset is pending, Seasons restores it. Existing Core maintenance schedules are cleared when Seasons takes ownership.

## Reset contract
Each owning plugin must register a SeasonResetHandler with Bukkit ServicesManager or expose the narrow validateSeasonReset/resetSeasonData bridge. The fixed enum identifies the allowed owner and target. Missing or duplicate handlers block reset. Handlers must be idempotent, validate before execution, persist their own data and never access protected data. Completed targets are journalled. Restart during reset keeps maintenance active; retry requires a fresh preview.

No arbitrary directory deletion, wildcard targets or command execution. LuckPerms, ranks, entitlements, ResetVault, cosmetics, tags, punishments, reports, staff permissions, configurations, lifetime statistics and season history are excluded. These protections are architectural, not an OS sandbox.

## Development status
Coordinator and all 17 owning-plugin reset targets implemented at source level. Modern compilation and release publication passed. Full live integration testing, including the offline world restore workflow, remains outstanding. Standings snapshots, automatic winner selection and admin GUI are not fully implemented. Not approved for production resets.

The existing lifecycle events and Core service retain their legacy Java API types for compatibility. Placeholder identifier: valkyriaseasons.

## Integrated reset workflow

The coordinator recognizes the narrow owning-plugin validateSeasonReset/resetSeasonData bridge. World targets belong to ValkyriaWorlds. After other targets complete, Seasons persists WAITING_FOR_WORLDS and requests shutdown. Run the Worlds JAR offline with `java -jar plugins/ValkyriaWorlds_1.21.11-26.3.jar . season-restore`, then restart using the guarded launcher. Run `/season reset preview` and `/season reset confirm` again to validate the season-bound receipt before `/season start`. Core economy scope and Warps classifications require explicit configuration. All handlers and the full workflow require live integration tests. Do not use on production data until tested.


## Seasons integration verification (modern build)

v0.2.2 compiles against Core v0.6.2 with pinned SHA-256. All 17 target bridges are implemented at source level; full live reset validation remains outstanding.

Use only on a disposable staging server until full integration testing passes.
