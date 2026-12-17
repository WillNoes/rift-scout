package dk.willnoes.riftscout.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param teamPassword if set, the whole app asks for this password (HTTP Basic, any username).
 *                     Set it before you put the app on the internet.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String teamPassword) {
}
