package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.GameSource;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChampionStatsCalculatorTest {

    private static ChampionGame solo(String champ, boolean win, int k, int d, int a, int cs, int sec) {
        return new ChampionGame(champ, GameSource.SOLO, win, k, d, a, cs, sec);
    }

    @Test
    void aggregatesPerChampionMostPlayedFirst() {
        List<ChampionGame> games = List.of(
                solo("Ahri", true, 10, 2, 5, 200, 1800),
                solo("Ahri", false, 2, 6, 4, 180, 1800),
                solo("Ahri", true, 6, 0, 10, 250, 1500),
                solo("Syndra", true, 5, 5, 5, 240, 1800)
        );

        List<ChampionStats> stats = ChampionStatsCalculator.aggregate(games, Set.of());

        assertEquals(2, stats.size());
        ChampionStats ahri = stats.get(0);
        assertEquals("Ahri", ahri.champion());
        assertEquals(3, ahri.games());
        assertEquals(2, ahri.wins());
        assertEquals(66.67, ahri.winRate());
        assertEquals(6.0, ahri.avgKills());
        assertEquals(2.67, ahri.avgDeaths());
        // (18 + 19) / 8 deaths
        assertEquals(4.63, ahri.kda());
        // 630 cs over 85 minutes
        assertEquals(7.41, ahri.csPerMin());
        assertEquals(3, ahri.gamesBySource().get(GameSource.SOLO));
    }

    @Test
    void perfectKdaDividesByOne() {
        ChampionStats s = ChampionStatsCalculator.statsFor("Lulu", List.of(solo("Lulu", true, 1, 0, 15, 30, 1200)));
        assertEquals(16.0, s.kda());
    }

    @Test
    void scrimGamesWithoutNumbersStillCountForWinRate() {
        List<ChampionGame> games = List.of(
                solo("Rell", true, 1, 3, 12, 40, 1800),
                new ChampionGame("Rell", GameSource.SCRIM, false, null, null, null, null, null),
                new ChampionGame("Rell", GameSource.SCRIM, true, null, null, null, null, null)
        );

        ChampionStats rell = ChampionStatsCalculator.aggregate(games, Set.of()).get(0);

        assertEquals(3, rell.games());
        assertEquals(2, rell.wins());
        assertEquals(1.0, rell.avgKills()); // only the game that has numbers
        assertEquals(2, rell.gamesBySource().get(GameSource.SCRIM));
    }

    @Test
    void filtersBySource() {
        List<ChampionGame> games = List.of(
                solo("Ahri", true, 1, 1, 1, 100, 1200),
                new ChampionGame("Azir", GameSource.SCRIM, true, null, null, null, null, null)
        );

        List<ChampionStats> onlyScrims = ChampionStatsCalculator.aggregate(games, EnumSet.of(GameSource.SCRIM));

        assertEquals(1, onlyScrims.size());
        assertEquals("Azir", onlyScrims.get(0).champion());
        assertNull(onlyScrims.get(0).kda());
        assertNull(onlyScrims.get(0).csPerMin());
    }
}
