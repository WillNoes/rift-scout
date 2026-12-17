package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.config.RiotProperties;
import dk.willnoes.riftscout.riot.RiotApiException;
import dk.willnoes.riftscout.riot.RiotClient;
import dk.willnoes.riftscout.service.SettingsService;
import dk.willnoes.riftscout.web.ApiDtos.SaveKeyRequest;
import dk.willnoes.riftscout.web.ApiDtos.SettingsDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The API key itself is never sent back to the browser, only a masked hint. */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settings;
    private final RiotProperties props;
    private final RiotClient riot;

    public SettingsController(SettingsService settings, RiotProperties props, RiotClient riot) {
        this.settings = settings;
        this.props = props;
        this.riot = riot;
    }

    public record KeyTestResult(boolean ok, int status, String message) {
    }

    /** Makes one real call to Riot with the saved key and reports exactly what came back. */
    @PostMapping("/riot-key/test")
    public KeyTestResult testKey() {
        if (settings.riotApiKey().isEmpty()) return new KeyTestResult(false, 0, "No key saved yet.");
        try {
            riot.ping();
            return new KeyTestResult(true, 200, "Riot accepted the key. You can sync now.");
        } catch (RiotApiException e) {
            return new KeyTestResult(false, e.status(), e.getMessage());
        } catch (RuntimeException e) {
            return new KeyTestResult(false, 0, "Couldn't reach Riot: " + e.getMessage());
        }
    }

    @GetMapping
    public SettingsDto get() {
        var key = settings.riotApiKey();
        return new SettingsDto(key.isPresent(), key.map(SettingsService::mask).orElse(null),
                settings.riotApiKeySavedAt().orElse(null),
                props.platform(), props.region(), props.autoSyncEnabled(), props.autoSyncCron());
    }

    @PutMapping("/riot-key")
    public SettingsDto saveKey(@Valid @RequestBody SaveKeyRequest req) {
        settings.saveRiotApiKey(req.apiKey());
        return get();
    }
}
