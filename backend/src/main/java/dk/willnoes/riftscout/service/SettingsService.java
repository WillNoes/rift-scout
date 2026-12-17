package dk.willnoes.riftscout.service;

import dk.willnoes.riftscout.config.RiotProperties;
import dk.willnoes.riftscout.domain.AppSetting;
import dk.willnoes.riftscout.repo.AppSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/** The Riot API key: one saved on the Settings page wins over riot.api-key in the config. */
@Service
public class SettingsService {

    static final String RIOT_KEY = "riot.apiKey";
    static final String RIOT_KEY_SAVED_AT = "riot.apiKeySavedAt";

    private final AppSettingRepository repo;
    private final RiotProperties props;

    public SettingsService(AppSettingRepository repo, RiotProperties props) {
        this.repo = repo;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public Optional<String> riotApiKey() {
        Optional<String> saved = repo.findById(RIOT_KEY).map(AppSetting::getValue).filter(v -> !v.isBlank());
        if (saved.isPresent()) return saved;
        return Optional.ofNullable(props.apiKey()).filter(v -> !v.isBlank());
    }

    @Transactional(readOnly = true)
    public Optional<Instant> riotApiKeySavedAt() {
        return repo.findById(RIOT_KEY_SAVED_AT).map(s -> Instant.parse(s.getValue()));
    }

    @Transactional
    public void saveRiotApiKey(String key) {
        // People often paste with spaces, line breaks or quotes around the key
        String trimmed = key == null ? "" : key.replaceAll("\\s", "").replaceAll("^[\"']+|[\"']+$", "");
        put(RIOT_KEY, trimmed);
        put(RIOT_KEY_SAVED_AT, Instant.now().toString());
    }

    private void put(String key, String value) {
        AppSetting s = repo.findById(key).orElseGet(() -> new AppSetting(key, value));
        s.setValue(value);
        repo.save(s);
    }

    /** "RGAPI-…1a2b" style hint so people can see which key is active without exposing it. */
    public static String mask(String key) {
        if (key == null || key.length() < 8) return "set";
        return key.substring(0, Math.min(6, key.length())) + "…" + key.substring(key.length() - 4);
    }
}
