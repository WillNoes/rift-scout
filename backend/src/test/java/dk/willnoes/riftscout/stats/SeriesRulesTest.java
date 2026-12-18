package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.SeriesFormat;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeriesRulesTest {

    @Test
    void locksEveryChampionPickedInEarlierGamesOnly() {
        List<SeriesRules.PlayedGame> games = List.of(
                new SeriesRules.PlayedGame(1, List.of("Azir", "Orianna")),
                new SeriesRules.PlayedGame(2, List.of("Syndra", "KSante")),
                new SeriesRules.PlayedGame(3, List.of("Ahri")));

        Map<String, Integer> beforeGame3 = SeriesRules.fearlessLocks(games, 3);

        assertEquals(4, beforeGame3.size());
        assertEquals(1, beforeGame3.get("azir"));
        assertEquals(2, beforeGame3.get("ksante"));
        assertTrue(!beforeGame3.containsKey("ahri"), "game 3's own picks aren't locked for game 3");
        assertTrue(SeriesRules.fearlessLocks(games, 1).isEmpty());
    }

    @Test
    void bestOfEndsAtMajorityFixedPlaysAllGames() {
        assertTrue(SeriesRules.finished(SeriesFormat.BEST_OF, 3, 2, List.of("us", "us")));
        assertTrue(!SeriesRules.finished(SeriesFormat.BEST_OF, 3, 2, List.of("us", "them")));
        assertTrue(SeriesRules.finished(SeriesFormat.BEST_OF, 5, 3, List.of("them", "them", "them")));
        assertTrue(!SeriesRules.finished(SeriesFormat.FIXED, 3, 2, List.of("us", "us")));
        assertTrue(SeriesRules.finished(SeriesFormat.FIXED, 3, 3, Arrays.asList("us", null, "them")));
    }
}
