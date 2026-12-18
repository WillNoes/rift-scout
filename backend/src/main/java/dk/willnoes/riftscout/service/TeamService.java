package dk.willnoes.riftscout.service;

import dk.willnoes.riftscout.domain.Player;
import dk.willnoes.riftscout.domain.Team;
import dk.willnoes.riftscout.repo.DraftPickRepository;
import dk.willnoes.riftscout.repo.DraftRepository;
import dk.willnoes.riftscout.repo.PlayerMatchRepository;
import dk.willnoes.riftscout.repo.PlayerRepository;
import dk.willnoes.riftscout.repo.TeamRepository;
import dk.willnoes.riftscout.web.ApiDtos.CreateTeamRequest;
import dk.willnoes.riftscout.web.ApiDtos.PlayerDto;
import dk.willnoes.riftscout.web.ApiDtos.PlayerRequest;
import dk.willnoes.riftscout.web.ApiDtos.TeamDetail;
import dk.willnoes.riftscout.web.ApiDtos.TeamSummary;
import dk.willnoes.riftscout.web.ApiDtos.UpdateTeamRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TeamService {

    private final TeamRepository teams;
    private final PlayerRepository players;
    private final PlayerMatchRepository matches;
    private final DraftRepository drafts;
    private final DraftPickRepository draftPicks;

    public TeamService(TeamRepository teams, PlayerRepository players, PlayerMatchRepository matches,
                       DraftRepository drafts, DraftPickRepository draftPicks) {
        this.teams = teams;
        this.players = players;
        this.matches = matches;
        this.drafts = drafts;
        this.draftPicks = draftPicks;
    }

    // ---------- teams ----------

    @Transactional(readOnly = true)
    public List<TeamSummary> list() {
        return teams.findAllByOrderByOursDescNameAsc().stream()
                .map(t -> new TeamSummary(t.getId(), t.getName(), t.isOurs(), t.getNotes(),
                        t.getPlayers().size(), drafts.countByTeam(t.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public TeamDetail get(long id) {
        return detail(find(id));
    }

    @Transactional
    public TeamDetail create(CreateTeamRequest req) {
        String name = req.name().trim();
        if (teams.existsByNameIgnoreCase(name)) throw new BadRequestException("A team called '" + name + "' already exists");
        Team t = new Team(name, req.ours());
        t.setNotes(req.notes());
        return detail(teams.save(t));
    }

    @Transactional
    public TeamDetail update(long id, UpdateTeamRequest req) {
        Team t = find(id);
        String name = req.name().trim();
        if (!t.getName().equalsIgnoreCase(name) && teams.existsByNameIgnoreCase(name)) {
            throw new BadRequestException("A team called '" + name + "' already exists");
        }
        t.setName(name);
        t.setNotes(req.notes());
        return detail(t);
    }

    @Transactional
    public void delete(long id) {
        Team t = find(id);
        if (drafts.countByTeam(id) > 0) {
            throw new BadRequestException("This team is in saved drafts. Delete those drafts first.");
        }
        for (Player p : t.getPlayers()) {
            matches.deleteByPlayerId(p.getId());
        }
        teams.delete(t);
    }

    // ---------- players ----------

    @Transactional
    public PlayerDto addPlayer(long teamId, PlayerRequest req) {
        Team t = find(teamId);
        String[] id = parseRiotId(req.riotId());
        if (players.existsByGameNameIgnoreCaseAndTagLineIgnoreCase(id[0], id[1])) {
            throw new BadRequestException(id[0] + "#" + id[1] + " is already tracked");
        }
        Player p = new Player(id[0], id[1], req.role());
        t.addPlayer(p);
        players.save(p);
        return Mapper.player(p, 0);
    }

    @Transactional
    public PlayerDto updatePlayer(long playerId, PlayerRequest req) {
        Player p = findPlayer(playerId);
        String[] id = parseRiotId(req.riotId());
        boolean renamed = !p.getGameName().equalsIgnoreCase(id[0]) || !p.getTagLine().equalsIgnoreCase(id[1]);
        if (renamed) {
            if (players.existsByGameNameIgnoreCaseAndTagLineIgnoreCase(id[0], id[1])) {
                throw new BadRequestException(id[0] + "#" + id[1] + " is already tracked");
            }
            // Different account: forget everything we pulled for the old one
            matches.deleteByPlayerId(p.getId());
            p.setPuuid(null);
            p.setSoloRank(null, null, null, null, null);
            p.setFlexRank(null, null, null);
            p.setLastSyncedAt(null);
            p.setLastSyncError(null);
        }
        p.setGameName(id[0]);
        p.setTagLine(id[1]);
        p.setRole(req.role());
        return Mapper.player(p, matches.countByPlayerId(p.getId()));
    }

    @Transactional
    public void deletePlayer(long playerId) {
        Player p = findPlayer(playerId);
        draftPicks.unlinkPlayer(playerId);
        matches.deleteByPlayerId(playerId);
        p.getTeam().getPlayers().remove(p);
        players.delete(p);
    }

    @Transactional(readOnly = true)
    public PlayerDto getPlayer(long playerId) {
        Player p = findPlayer(playerId);
        return Mapper.player(p, matches.countByPlayerId(playerId));
    }

    // ---------- helpers ----------

    /** "name#tag" -> [name, tag]. Splits on the last '#', since game names can't contain '#' anyway. */
    public static String[] parseRiotId(String riotId) {
        if (riotId == null) throw new BadRequestException("Riot ID is required, e.g. prey#rat");
        String s = riotId.trim();
        int hash = s.lastIndexOf('#');
        if (hash <= 0 || hash == s.length() - 1) {
            throw new BadRequestException("Riot ID must look like name#tag, e.g. prey#rat");
        }
        String name = s.substring(0, hash).trim();
        String tag = s.substring(hash + 1).trim();
        if (name.length() > 16 || tag.length() > 5 || tag.length() < 2) {
            throw new BadRequestException("That doesn't look like a valid Riot ID (name up to 16 chars, tag 2-5 chars)");
        }
        return new String[]{name, tag};
    }

    Team find(long id) {
        return teams.findById(id).orElseThrow(() -> new NotFoundException("Team " + id + " not found"));
    }

    Player findPlayer(long id) {
        return players.findById(id).orElseThrow(() -> new NotFoundException("Player " + id + " not found"));
    }

    TeamDetail detail(Team t) {
        List<PlayerDto> ps = t.getPlayersInRoleOrder().stream()
                .map(p -> Mapper.player(p, p.getId() == null ? 0 : matches.countByPlayerId(p.getId())))
                .toList();
        return new TeamDetail(t.getId(), t.getName(), t.isOurs(), t.getNotes(), ps);
    }
}
