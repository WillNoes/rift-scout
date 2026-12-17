package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.GameSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pure function: list of champion games -> per-champion stats, most played first. */
public final class ChampionStatsCalculator {

    private ChampionStatsCalculator() {
    }

    public static List<ChampionStats> aggregate(List<ChampionGame> games, Set<GameSource> sources) {
        Map<String, List<ChampionGame>> byChampion = new LinkedHashMap<>();
        for (ChampionGame g : games) {
            if (g.champion() == null || g.champion().isBlank()) continue;
            if (sources != null && !sources.isEmpty() && !sources.contains(g.source())) continue;
            byChampion.computeIfAbsent(g.champion(), k -> new ArrayList<>()).add(g);
        }

        List<ChampionStats> result = new ArrayList<>();
        for (Map.Entry<String, List<ChampionGame>> e : byChampion.entrySet()) {
            result.add(statsFor(e.getKey(), e.getValue()));
        }
        result.sort(Comparator
                .comparingInt(ChampionStats::games).reversed()
                .thenComparing(Comparator.comparingDouble(ChampionStats::winRate).reversed())
                .thenComparing(ChampionStats::champion));
        return result;
    }

    public static ChampionStats statsFor(String champion, List<ChampionGame> games) {
        int wins = 0;
        int kdaGames = 0;
        long kills = 0, deaths = 0, assists = 0;
        long cs = 0, seconds = 0;
        Map<GameSource, Integer> bySource = new EnumMap<>(GameSource.class);

        for (ChampionGame g : games) {
            if (g.win()) wins++;
            bySource.merge(g.source(), 1, Integer::sum);
            if (g.hasKda()) {
                kdaGames++;
                kills += g.kills();
                deaths += g.deaths();
                assists += g.assists();
            }
            if (g.hasCsPerMin()) {
                cs += g.cs();
                seconds += g.durationSec();
            }
        }

        int n = games.size();
        Double avgK = kdaGames == 0 ? null : round((double) kills / kdaGames);
        Double avgD = kdaGames == 0 ? null : round((double) deaths / kdaGames);
        Double avgA = kdaGames == 0 ? null : round((double) assists / kdaGames);
        Double kda = kdaGames == 0 ? null : round((double) (kills + assists) / Math.max(1, deaths));
        Double csMin = seconds == 0 ? null : round(cs / (seconds / 60.0));

        return new ChampionStats(champion, n, wins, n == 0 ? 0 : round(100.0 * wins / n),
                avgK, avgD, avgA, kda, csMin, bySource);
    }

    static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
