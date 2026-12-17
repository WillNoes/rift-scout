package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.config.RiotProperties;
import dk.willnoes.riftscout.service.SettingsService;
import dk.willnoes.riftscout.web.ApiDtos.SaveKeyRequest;
import dk.willnoes.riftscout.web.ApiDtos.SettingsDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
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

    public SettingsController(SettingsService settings, RiotProperties props) {
        this.settings = settings;
        this.props = props;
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
