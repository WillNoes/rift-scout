package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.GameSource;

import java.util.Map;

/**
 * Aggregated stats for one champion. Averages are null when no game had the numbers.
 * kda = (kills + assists) / max(1, deaths), summed over games, like op.gg.
 */
public record ChampionStats(
        String champion,
        int games,
        int wins,
        double winRate,
        Double avgKills,
        Double avgDeaths,
        Double avgAssists,
        Double kda,
        Double csPerMin,
        Map<GameSource, Integer> gamesBySource
) {
}
