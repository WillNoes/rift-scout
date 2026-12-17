package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.GameSource;

/**
 * One game a player played on a champion. Kills/deaths/assists/cs/duration may be null
 * for scrims where nobody typed them in; those games still count for games and win rate.
 */
public record ChampionGame(
        String champion,
        GameSource source,
        boolean win,
        Integer kills,
        Integer deaths,
        Integer assists,
        Integer cs,
        Integer durationSec
) {
    boolean hasKda() {
        return kills != null && deaths != null && assists != null;
    }

    boolean hasCsPerMin() {
        return cs != null && durationSec != null && durationSec > 0;
    }
}
