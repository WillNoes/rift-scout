package dk.willnoes.riftscout.model;

/**
 * BEST_OF: first to win a majority of {@code games} (Bo3, Bo5) - the series can end early.
 * FIXED: all {@code games} are played no matter the score (e.g. "3 games fearless" in scrims).
 */
public enum SeriesFormat {
    BEST_OF, FIXED
}
