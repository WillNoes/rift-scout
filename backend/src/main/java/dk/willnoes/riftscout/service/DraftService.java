package dk.willnoes.riftscout.service;

import dk.willnoes.riftscout.domain.Draft;
import dk.willnoes.riftscout.domain.DraftBan;
import dk.willnoes.riftscout.domain.DraftPick;
import dk.willnoes.riftscout.domain.Player;
import dk.willnoes.riftscout.domain.Team;
import dk.willnoes.riftscout.model.Side;
import dk.willnoes.riftscout.repo.DraftRepository;
import dk.willnoes.riftscout.repo.PlayerRepository;
import dk.willnoes.riftscout.repo.TeamRepository;
import dk.willnoes.riftscout.web.ApiDtos.BanInput;
import dk.willnoes.riftscout.web.ApiDtos.DraftDto;
import dk.willnoes.riftscout.web.ApiDtos.DraftRequest;
import dk.willnoes.riftscout.web.ApiDtos.PickInput;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class DraftService {

    private final DraftRepository drafts;
    private final TeamRepository teams;
    private final PlayerRepository players;

    public DraftService(DraftRepository drafts, TeamRepository teams, PlayerRepository players) {
        this.drafts = drafts;
        this.teams = teams;
        this.players = players;
    }

    @Transactional(readOnly = true)
    public List<DraftDto> list(Long teamId) {
        List<Draft> list = teamId == null ? drafts.findAllByOrderByPlayedAtDescIdDesc() : drafts.findByTeam(teamId);
        return list.stream().map(Mapper::draft).toList();
    }

    @Transactional(readOnly = true)
    public DraftDto get(long id) {
        return Mapper.draft(find(id));
    }

    @Transactional
    public DraftDto create(DraftRequest req) {
        Draft d = new Draft();
        apply(d, req);
        return Mapper.draft(drafts.save(d));
    }

    @Transactional
    public DraftDto update(long id, DraftRequest req) {
        Draft d = find(id);
        apply(d, req);
        return Mapper.draft(d);
    }

    @Transactional
    public void delete(long id) {
        drafts.delete(find(id));
    }

    private void apply(Draft d, DraftRequest req) {
        if (req.blueTeamId() == null && req.redTeamId() == null) {
            throw new BadRequestException("Pick a team for at least one side");
        }
        if (req.blueTeamId() != null && req.blueTeamId().equals(req.redTeamId())) {
            throw new BadRequestException("Blue and red side must be different teams");
        }
        Team blue = req.blueTeamId() == null ? null
                : teams.findById(req.blueTeamId()).orElseThrow(() -> new NotFoundException("Blue team not found"));
        Team red = req.redTeamId() == null ? null
                : teams.findById(req.redTeamId()).orElseThrow(() -> new NotFoundException("Red team not found"));

        validate(req);

        d.setPlayedAt(req.playedAt());
        d.setPatch(blankToNull(req.patch()));
        d.setType(req.type());
        d.setBlueTeam(blue);
        d.setRedTeam(red);
        d.setBlueLabel(blue == null ? blankToNull(req.blueLabel()) : null);
        d.setRedLabel(red == null ? blankToNull(req.redLabel()) : null);
        d.setWinner(req.winner());
        d.setDurationMin(req.durationMin());
        d.setNotes(blankToNull(req.notes()));

        List<DraftPick> picks = new ArrayList<>();
        for (PickInput p : req.picks()) {
            Player player = null;
            if (p.playerId() != null) {
                player = players.findById(p.playerId())
                        .orElseThrow(() -> new NotFoundException("Player " + p.playerId() + " not found"));
                Team sideTeam = p.side() == Side.BLUE ? blue : red;
                if (sideTeam == null || !player.getTeam().getId().equals(sideTeam.getId())) {
                    throw new BadRequestException(player.riotId() + " is not on the " + p.side().name().toLowerCase() + " side's team");
                }
            }
            picks.add(new DraftPick(p.side(), p.order(), p.role(), p.champion().trim(), player,
                    p.kills(), p.deaths(), p.assists(), p.cs()));
        }
        List<DraftBan> bans = req.bans().stream()
                .map(b -> new DraftBan(b.side(), b.order(), b.champion().trim()))
                .toList();

        d.replacePicks(picks);
        d.replaceBans(bans);
    }

    /** Rules of a real draft: max 5 picks/bans per side, one slot per order, no champion twice. */
    static void validate(DraftRequest req) {
        Set<String> pickSlots = new HashSet<>();
        Set<String> banSlots = new HashSet<>();
        Set<String> champions = new HashSet<>();
        Set<Long> playersUsed = new HashSet<>();

        for (PickInput p : req.picks()) {
            if (!pickSlots.add(p.side() + "-" + p.order())) {
                throw new BadRequestException("Two picks in the same slot (" + p.side() + " " + p.order() + ")");
            }
            if (!champions.add(p.champion().trim().toLowerCase(Locale.ROOT))) {
                throw new BadRequestException(p.champion() + " appears twice in the draft");
            }
            if (p.playerId() != null && !playersUsed.add(p.playerId())) {
                throw new BadRequestException("The same player is assigned to two picks");
            }
        }
        for (BanInput b : req.bans()) {
            if (!banSlots.add(b.side() + "-" + b.order())) {
                throw new BadRequestException("Two bans in the same slot (" + b.side() + " " + b.order() + ")");
            }
            if (!champions.add(b.champion().trim().toLowerCase(Locale.ROOT))) {
                throw new BadRequestException(b.champion() + " is both banned and picked, or banned twice");
            }
        }
    }

    private Draft find(long id) {
        return drafts.findById(id).orElseThrow(() -> new NotFoundException("Draft " + id + " not found"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
