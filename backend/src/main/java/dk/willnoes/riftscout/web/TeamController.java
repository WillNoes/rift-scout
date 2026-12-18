package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.model.DraftType;
import dk.willnoes.riftscout.model.GameSource;
import dk.willnoes.riftscout.service.StatsService;
import dk.willnoes.riftscout.service.TeamService;
import dk.willnoes.riftscout.stats.TeamDraftStats;
import dk.willnoes.riftscout.web.ApiDtos.CreateTeamRequest;
import dk.willnoes.riftscout.web.ApiDtos.PlayerDto;
import dk.willnoes.riftscout.web.ApiDtos.PlayerRequest;
import dk.willnoes.riftscout.web.ApiDtos.TeamDetail;
import dk.willnoes.riftscout.web.ApiDtos.TeamOverview;
import dk.willnoes.riftscout.web.ApiDtos.TeamSummary;
import dk.willnoes.riftscout.web.ApiDtos.UpdateTeamRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService teams;
    private final StatsService stats;

    public TeamController(TeamService teams, StatsService stats) {
        this.teams = teams;
        this.stats = stats;
    }

    @GetMapping
    public List<TeamSummary> list() {
        return teams.list();
    }

    @GetMapping("/{id}")
    public TeamDetail get(@PathVariable long id) {
        return teams.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamDetail create(@Valid @RequestBody CreateTeamRequest req) {
        return teams.create(req);
    }

    @PutMapping("/{id}")
    public TeamDetail update(@PathVariable long id, @Valid @RequestBody UpdateTeamRequest req) {
        return teams.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        teams.delete(id);
    }

    @PostMapping("/{id}/players")
    @ResponseStatus(HttpStatus.CREATED)
    public PlayerDto addPlayer(@PathVariable long id, @Valid @RequestBody PlayerRequest req) {
        return teams.addPlayer(id, req);
    }

    /** Roster with each player's most played champions. sources = SOLO,FLEX,SCRIM (default: all). */
    @GetMapping("/{id}/overview")
    public TeamOverview overview(@PathVariable long id,
                                 @RequestParam(required = false) Set<GameSource> sources,
                                 @RequestParam(defaultValue = "5") int top) {
        return stats.teamOverview(id, sources, Math.max(1, Math.min(20, top)));
    }

    /**
     * Pick/ban tendencies. type = SCRIM or OFFICIAL (default: both); last = only the N most recent drafts;
     * game = only game N of series (standalone games count as game 1).
     */
    @GetMapping("/{id}/draft-stats")
    public TeamDraftStats draftStats(@PathVariable long id,
                                     @RequestParam(required = false) DraftType type,
                                     @RequestParam(required = false) Integer last,
                                     @RequestParam(required = false) Integer game) {
        return stats.teamDraftStats(id, type, last, game);
    }
}
