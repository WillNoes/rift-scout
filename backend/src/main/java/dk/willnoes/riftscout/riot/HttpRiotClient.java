package dk.willnoes.riftscout.riot;

import dk.willnoes.riftscout.config.RiotProperties;
import dk.willnoes.riftscout.service.SettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/** Riot API over HTTPS with rate limiting and automatic retry on 429 / 5xx. */
@Component
public class HttpRiotClient implements RiotClient {

    private static final Logger log = LoggerFactory.getLogger(HttpRiotClient.class);
    private static final int MAX_ATTEMPTS = 4;

    private final RestClient http;
    private final RiotProperties props;
    private final SettingsService settings;
    private final RateLimiter limiter;

    public HttpRiotClient(RestClient.Builder builder, RiotProperties props, SettingsService settings) {
        this.http = builder.build();
        this.props = props;
        this.settings = settings;
        this.limiter = new RateLimiter(
                new int[]{props.requestsPerSecond(), props.requestsPerTwoMinutes()},
                new long[]{1_000, 120_000});
    }

    @Override
    public RiotDtos.Account accountByRiotId(String gameName, String tagLine) {
        URI uri = UriComponentsBuilder.fromUriString(regional() + "/riot/account/v1/accounts/by-riot-id/{name}/{tag}")
                .buildAndExpand(gameName, tagLine).encode().toUri();
        return get(uri, res -> res.bodyTo(RiotDtos.Account.class));
    }

    @Override
    public List<RiotDtos.LeagueEntry> leagueEntries(String puuid) {
        URI uri = UriComponentsBuilder.fromUriString(platform() + "/lol/league/v4/entries/by-puuid/{puuid}")
                .buildAndExpand(puuid).encode().toUri();
        return get(uri, res -> res.bodyTo(new ParameterizedTypeReference<List<RiotDtos.LeagueEntry>>() {
        }));
    }

    @Override
    public List<String> matchIds(String puuid, int queueId, int start, int count, Long startTime) {
        UriComponentsBuilder b = UriComponentsBuilder.fromUriString(regional() + "/lol/match/v5/matches/by-puuid/{puuid}/ids")
                .queryParam("queue", queueId)
                .queryParam("start", Math.max(0, start))
                .queryParam("count", Math.max(1, Math.min(100, count)));
        if (startTime != null) b.queryParam("startTime", startTime);
        URI uri = b.buildAndExpand(puuid).encode().toUri();
        return get(uri, res -> res.bodyTo(new ParameterizedTypeReference<List<String>>() {
        }));
    }

    @Override
    public RiotDtos.Match match(String matchId) {
        URI uri = UriComponentsBuilder.fromUriString(regional() + "/lol/match/v5/matches/{id}")
                .buildAndExpand(matchId).encode().toUri();
        return get(uri, res -> res.bodyTo(RiotDtos.Match.class));
    }

    @Override
    public void ping() {
        URI uri = URI.create(platform() + "/lol/status/v4/platform-data");
        get(uri, res -> res.bodyTo(String.class));
    }

    private String regional() {
        return "https://" + props.region() + ".api.riotgames.com";
    }

    private String platform() {
        return "https://" + props.platform() + ".api.riotgames.com";
    }

    private <T> T get(URI uri, BodyReader<T> bodyReader) {
        String key = settings.riotApiKey()
                .orElseThrow(() -> new RiotApiException(401, "No Riot API key set. Add one on the Settings page."));

        for (int attempt = 1; ; attempt++) {
            try {
                limiter.acquire();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RiotApiException(0, "Interrupted while waiting for the rate limit");
            }

            Outcome<T> outcome = http.get().uri(uri)
                    .header("X-Riot-Token", key)
                    .<Outcome<T>>exchange((req, res) -> {
                        int status = res.getStatusCode().value();
                        if (status == 200) {
                            return Outcome.<T>ok(bodyReader.read(res));
                        }
                        String retryAfter = res.getHeaders().getFirst("Retry-After");
                        String body;
                        try {
                            body = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                        } catch (IOException e) {
                            body = "";
                        }
                        return Outcome.<T>failed(status, retryAfter, riotMessage(body));
                    }, true);

            if (outcome.status == 200) return outcome.value;

            int status = outcome.status;
            boolean retryable = status == 429 || status >= 500;
            if (retryable && attempt < MAX_ATTEMPTS) {
                long waitMs = parseRetryAfter(outcome.retryAfter, 1_000L * attempt * attempt);
                log.warn("Riot API {} on {} — retrying in {} ms", status, uri.getPath(), waitMs);
                try {
                    limiter.backOff(waitMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RiotApiException(status, "Interrupted while backing off");
                }
                continue;
            }
            String detail = outcome.riotMessage == null ? "" : " (Riot says: " + outcome.riotMessage + ")";
            throw new RiotApiException(status, describe(status) + detail);
        }
    }

    @FunctionalInterface
    private interface BodyReader<T> {
        T read(RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse res);
    }

    private static long parseRetryAfter(String header, long fallback) {
        if (header == null) return fallback;
        try {
            return Long.parseLong(header.trim()) * 1000L + 250;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String describe(int status) {
        return switch (status) {
            case 400 -> "Riot API: bad request";
            case 401 -> "Riot didn't accept the API key. Check that you copied all of it, or regenerate it on developer.riotgames.com.";
            case 403 -> "Riot refused the API key: it's expired (development keys last 24 hours) or wrong. Regenerate it on developer.riotgames.com and paste the new one.";
            case 404 -> "Not found on the Riot API (check the Riot ID and region)";
            case 429 -> "Riot API rate limit hit repeatedly; try again in a few minutes";
            default -> "Riot API error " + status;
        };
    }

    /** Riot error bodies look like {"status":{"message":"Unknown apikey","status_code":401}}. */
    static String riotMessage(String body) {
        if (body == null) return null;
        Matcher m = MESSAGE.matcher(body);
        return m.find() ? m.group(1) : null;
    }

    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");

    private record Outcome<T>(T value, int status, String retryAfter, String riotMessage) {
        static <T> Outcome<T> ok(T value) {
            return new Outcome<>(value, 200, null, null);
        }

        static <T> Outcome<T> failed(int status, String retryAfter, String riotMessage) {
            return new Outcome<>(null, status, retryAfter, riotMessage);
        }
    }
}
