package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.service.SyncService;
import dk.willnoes.riftscout.web.ApiDtos.SyncStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncService sync;

    public SyncController(SyncService sync) {
        this.sync = sync;
    }

    @GetMapping("/status")
    public SyncStatus status() {
        return sync.status();
    }

    @PostMapping
    public SyncStatus all() {
        return sync.syncAll();
    }

    @PostMapping("/teams/{id}")
    public SyncStatus team(@PathVariable long id) {
        return sync.syncTeam(id);
    }

    @PostMapping("/players/{id}")
    public SyncStatus player(@PathVariable long id) {
        return sync.syncPlayer(id);
    }
}
