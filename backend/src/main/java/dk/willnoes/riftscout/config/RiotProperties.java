package dk.willnoes.riftscout.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Riot API settings (application.properties prefix "riot").
 *
 * @param apiKey                 fallback key; a key saved on the Settings page takes priority
 * @param platform               platform routing for league-v4, e.g. euw1
 * @param region                 regional routing for account-v1 and match-v5, e.g. europe
 * @param matchesPerQueue        how many recent games per queue to check on each sync (max 100)
 * @param initialMatchesPerQueue how many games per queue to pull the first time a player is synced (max 100)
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
        @DefaultValue("20") int matchesPerQueue,
        @DefaultValue("60") int initialMatchesPerQueue,
        @DefaultValue("true") boolean autoSyncEnabled,
        @DefaultValue("0 0 */3 * * *") String autoSyncCron,
        @DefaultValue("20") int requestsPerSecond,
        @DefaultValue("100") int requestsPerTwoMinutes
) {
}
