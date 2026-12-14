# Mush Player Analyzer (Forge 1.8.9)

Shows **[INICIANTE]**, **[INTERMEDIÁRIO]** or **[PRO]** above MushMC players, using only
the statistics of the mode you are playing. These are this mod's own classes, not MushMC ranks.

## Build
Push to GitHub, open **Actions → Build**, download the `MushPlayerAnalyzer` artifact,
unzip it and put the `.jar` in `.minecraft/mods`.
Local: Gradle 8.8 with JDK 17, plus JDK 8 installed: `gradle build`.

## Required first-run calibration
The official docs (forum.mush.com.br/topic/149525) document `GET /api/player/{nameOrUuid}`
but NOT the names of the statistic fields, and scoreboard texts are not documented either.
The defaults are **unverified candidates**. A wrong name shows no tag; it never borrows
another mode's numbers.

1. `/mpa dump <nick>` saves the real JSON as `mpa-dump-<nick>.json` in the game folder.
2. In `config/mushplayeranalyzer.json`, fix `modes.*.apiKeys` and `fields.*` to match.
3. Inside a match, `/mpa debug` prints the sidebar and detected mode. Fix
   `keywords`, `lobbyMarkers` and `activeMarkers` if needed.
4. `/mpa mode bedwars` forces a mode until the next world change; `/mpa mode auto` undoes it.
5. Restart the game after editing the config.

## Classification
Indicators: progression (level or XP), volume (matches, else wins), win rate, win streak.
- At least 2 indicators are required (except very few matches → INICIANTE).
- PRO also needs `proMinMatches` and at least an intermediate win rate.
- Inconsistent data (more wins than matches) → no tag.
- Kills and KDR are never read; `/leaderboard` is never called.

## Limitations
- A free-for-all mode such as KitPvP may expose no wins/losses. Then PRO is impossible and
  some players get no tag, rather than a guess.
- Sub-modes nested inside a mode object are not summed.
- Missing values are omitted by the API; they are treated as unknown, not as zero.
- Nicked/disguised players may have no profile.
- No tag on sneaking, invisible or nametag-hidden players, or through walls.
- HTTPS needs a reasonably recent Java 8 (8u141+).
- Check MushMC's rules on client mods before using it.
