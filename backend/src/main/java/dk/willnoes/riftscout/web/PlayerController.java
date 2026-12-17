package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.model.GameSource;
import dk.willnoes.riftscout.service.StatsService;
import dk.willnoes.riftscout.service.TeamService;
import dk.willnoes.riftscout.web.ApiDtos.PlayerDto;
import dk.willnoes.riftscout.web.ApiDtos.PlayerRequest;
import dk.willnoes.riftscout.web.ApiDtos.PlayerStatsResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

    private final TeamService teams;
    private final StatsService stats;

    public PlayerController(TeamService teams, StatsService stats) {
        this.teams = teams;
        this.stats = stats;
    }

    @GetMapping("/{id}")
    public PlayerDto get(@PathVariable long id) {
        return teams.getPlayer(id);
    }

    @PutMapping("/{id}")
    public PlayerDto update(@PathVariable long id, @Valid @RequestBody PlayerRequest req) {
        return teams.updatePlayer(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        teams.deletePlayer(id);
    }

    /** Champion stats. sources = SOLO,FLEX,SCRIM (default: all). */
    @GetMapping("/{id}/champions")
    public PlayerStatsResponse champions(@PathVariable long id,
                                         @RequestParam(required = false) Set<GameSource> sources) {
        return stats.playerStats(id, sources);
    }
}
