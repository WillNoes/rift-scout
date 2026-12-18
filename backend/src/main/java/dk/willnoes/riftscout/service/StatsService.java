package dk.willnoes.riftscout.service;

import dk.willnoes.riftscout.domain.Draft;
import dk.willnoes.riftscout.domain.DraftPick;
import dk.willnoes.riftscout.domain.Player;
import dk.willnoes.riftscout.domain.PlayerMatch;
import dk.willnoes.riftscout.domain.Team;
import dk.willnoes.riftscout.model.DraftType;
import dk.willnoes.riftscout.model.GameSource;
import dk.willnoes.riftscout.model.Side;
import dk.willnoes.riftscout.repo.DraftPickRepository;
import dk.willnoes.riftscout.repo.DraftRepository;
import dk.willnoes.riftscout.repo.PlayerMatchRepository;
import dk.willnoes.riftscout.stats.ChampionGame;
import dk.willnoes.riftscout.stats.ChampionStats;
import dk.willnoes.riftscout.stats.ChampionStatsCalculator;
import dk.willnoes.riftscout.stats.DraftRecord;
import dk.willnoes.riftscout.stats.DraftStatsCalculator;
import dk.willnoes.riftscout.stats.TeamDraftStats;
import dk.willnoes.riftscout.web.ApiDtos.PlayerStatsResponse;
import dk.willnoes.riftscout.web.ApiDtos.RecentGame;
import dk.willnoes.riftscout.web.ApiDtos.RosterEntry;
import dk.willnoes.riftscout.web.ApiDtos.TeamOverview;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
public class StatsService {

    private static final int RECENT_GAMES = 20;

    private final TeamService teamService;
    private final PlayerMatchRepository matches;
    private final DraftPickRepository draftPicks;
    private final DraftRepository drafts;

    public StatsService(TeamService teamService, PlayerMatchRepository matches,
                        DraftPickRepository draftPicks, DraftRepository drafts) {
        this.teamService = teamService;
        this.matches = matches;
        this.draftPicks = draftPicks;
        this.drafts = drafts;
    }

    public static Set<GameSource> normalize(Set<GameSource> sources) {
        return sources == null || sources.isEmpty() ? EnumSet.allOf(GameSource.class) : EnumSet.copyOf(sources);
    }

    @Transactional(readOnly = true)
    public PlayerStatsResponse playerStats(long playerId, Set<GameSource> requested) {
        Set<GameSource> sources = normalize(requested);
        Player p = teamService.findPlayer(playerId);
        List<Played> games = gamesOf(p, sources);

        List<ChampionGame> champGames = games.stream().map(Played::game).toList();
        List<ChampionStats> champions = ChampionStatsCalculator.aggregate(champGames, sources);
        int wins = (int) champGames.stream().filter(ChampionGame::win).count();
        double wr = champGames.isEmpty() ? 0 : Math.round(1000.0 * wins / champGames.size()) / 10.0;

        List<RecentGame> recent = games.stream()
                .sorted(Comparator.comparing(Played::sortKey).reversed())
                .limit(RECENT_GAMES)
                .map(Played::recent)
                .toList();

        return new PlayerStatsResponse(Mapper.player(p, matches.countByPlayerId(playerId)), sources,
                champGames.size(), wins, wr, champions, recent);
    }

    @Transactional(readOnly = true)
    public TeamOverview teamOverview(long teamId, Set<GameSource> requested, int topN) {
        Set<GameSource> sources = normalize(requested);
        Team t = teamService.find(teamId);
        List<RosterEntry> roster = new ArrayList<>();
        for (Player p : t.getPlayersInRoleOrder()) {
            List<ChampionGame> games = gamesOf(p, sources).stream().map(Played::game).toList();
            List<ChampionStats> champs = ChampionStatsCalculator.aggregate(games, sources);
            roster.add(new RosterEntry(Mapper.player(p, matches.countByPlayerId(p.getId())), games.size(),
                    champs.subList(0, Math.min(topN, champs.size()))));
        }
        return new TeamOverview(teamService.detail(t), sources, roster);
    }

    @Transactional(readOnly = true)
    /** game = only that game number of series (standalone games count as game 1); null = all games. */
    public TeamDraftStats teamDraftStats(long teamId, DraftType type, Integer lastN, Integer game) {
        teamService.find(teamId);
        List<DraftRecord> records = drafts.findByTeam(teamId).stream()
                .filter(d -> type == null || d.getType() == type)
                .filter(d -> game == null || d.effectiveGameNumber() == game)
                .limit(lastN == null || lastN <= 0 ? Long.MAX_VALUE : lastN)
                .map(Mapper::record)
                .toList();
        return DraftStatsCalculator.forTeam(teamId, records);
    }

    // ---------- gathering games ----------

    private record Played(ChampionGame game, Instant sortKey, RecentGame recent) {
    }

    private List<Played> gamesOf(Player p, Set<GameSource> sources) {
        List<Played> out = new ArrayList<>();

        List<Integer> queues = sources.stream().filter(s -> s != GameSource.SCRIM).map(GameSource::queueId).toList();
        if (!queues.isEmpty()) {
            for (PlayerMatch m : matches.findByPlayerIdAndQueueIdIn(p.getId(), queues)) {
                GameSource src = GameSource.fromQueueId(m.getQueueId());
                ChampionGame g = new ChampionGame(m.getChampion(), src, m.isWin(),
                        m.getKills(), m.getDeaths(), m.getAssists(), m.getCs(), m.getDurationSec());
                RecentGame r = new RecentGame(src, m.getGameStart(), null, m.getChampion(), m.getRole(), m.isWin(),
                        m.getKills(), m.getDeaths(), m.getAssists(), m.getCs(), m.getDurationSec(), null, null);
                out.add(new Played(g, m.getGameStart(), r));
            }
        }

        if (sources.contains(GameSource.SCRIM)) {
            for (DraftPick pick : draftPicks.findByPlayerIdWithDraft(p.getId())) {
                Draft d = pick.getDraft();
                boolean win = d.getWinner() == pick.getSide();
                Integer duration = d.getDurationMin() == null ? null : d.getDurationMin() * 60;
                String opponent = d.displayName(pick.getSide().opposite());
                ChampionGame g = new ChampionGame(pick.getChampion(), GameSource.SCRIM, win,
                        pick.getKills(), pick.getDeaths(), pick.getAssists(), pick.getCs(), duration);
                RecentGame r = new RecentGame(GameSource.SCRIM, null, d.getPlayedAt(), pick.getChampion(),
                        pick.getRole(), win, pick.getKills(), pick.getDeaths(), pick.getAssists(), pick.getCs(),
                        duration, d.getId(), opponent);
                // Scrims only have a date; put them at noon UTC so they sort among same-day ranked games
                out.add(new Played(g, d.getPlayedAt().atTime(LocalTime.NOON).toInstant(ZoneOffset.UTC), r));
            }
        }
        return out;
    }
}
