package dk.willnoes.riftscout.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Riot API settings (application.properties prefix "riot").
 *
 * @param apiKey                 fallback key; a key saved on the Settings page takes priority
 * @param platform               platform routing for league-v4, e.g. euw1
 * @param region                 regional routing for account-v1 and match-v5, e.g. europe
 * @param historySince           pull ranked games played on or after this date (yyyy-MM-dd). Blank = 1 January
 *                               this year (about when the season starts). "all" = as far back as Riot keeps.
 * @param maxMatchesPerQueue     safety cap on games per queue per player
 * @param autoSyncEnabled        sync every tracked player on a schedule
 * @param autoSyncCron           when to auto sync (Spring cron, default every 3 hours)
 * @param requestsPerSecond      rate limit, short window (dev/personal key: 20 per 1 s)
 * @param requestsPerTwoMinutes  rate limit, long window (dev/personal key: 100 per 120 s)
 */
@ConfigurationProperties(prefix = "riot")
public record RiotProperties(
        String apiKey,
        @DefaultValue("euw1") String platform,
        @DefaultValue("europe") String region,
        String historySince,
        @DefaultValue("1000") int maxMatchesPerQueue,
        @DefaultValue("true") boolean autoSyncEnabled,
        @DefaultValue("0 0 */3 * * *") String autoSyncCron,
        @DefaultValue("20") int requestsPerSecond,
        @DefaultValue("100") int requestsPerTwoMinutes
) {
}
