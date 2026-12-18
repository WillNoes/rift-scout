package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.SeriesFormat;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure rules for series and fearless draft. */
public final class SeriesRules {

    private SeriesRules() {
    }

    /** One played game of a series: its number and every champion picked in it (both teams). */
    public record PlayedGame(int gameNumber, Collection<String> pickedChampions) {
    }

    /**
     * Fearless draft (the esports rule): a champion picked by either team in an earlier game of the
     * series can't be picked again. Returns lower-cased champion -> the game it was first picked in.
     */
    public static Map<String, Integer> fearlessLocks(List<PlayedGame> games, int beforeGame) {
        Map<String, Integer> locked = new LinkedHashMap<>();
        games.stream()
                .filter(g -> g.gameNumber() < beforeGame)
                .sorted((a, b) -> Integer.compare(a.gameNumber(), b.gameNumber()))
                .forEach(g -> g.pickedChampions().forEach(c -> {
                    if (c != null && !c.isBlank()) locked.putIfAbsent(key(c), g.gameNumber());
                }));
        return locked;
    }

    /**
     * Whether no more games will be played. winners holds one entry per game with a known result: an id for
     * the winning team (team id, or "enemy"). Games without a result count as played but won by nobody.
     */
    public static boolean finished(SeriesFormat format, int games, int playedGames, List<String> winners) {
        if (playedGames >= games) return true;
        if (format == SeriesFormat.FIXED) return false;
        int needed = games / 2 + 1;
        Map<String, Integer> wins = new HashMap<>();
        for (String w : winners) {
            if (w != null && wins.merge(w, 1, Integer::sum) >= needed) return true;
        }
        return false;
    }

    public static String key(String champion) {
        return champion.trim().toLowerCase(Locale.ROOT);
    }
}
