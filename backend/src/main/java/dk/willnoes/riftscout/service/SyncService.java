package dk.willnoes.riftscout.service;

import dk.willnoes.riftscout.config.RiotProperties;
import dk.willnoes.riftscout.domain.Player;
import dk.willnoes.riftscout.domain.PlayerMatch;
import dk.willnoes.riftscout.model.GameSource;
import dk.willnoes.riftscout.model.Role;
import dk.willnoes.riftscout.repo.PlayerMatchRepository;
import dk.willnoes.riftscout.repo.PlayerRepository;
import dk.willnoes.riftscout.riot.RiotApiException;
import dk.willnoes.riftscout.riot.RiotClient;
import dk.willnoes.riftscout.riot.RiotDtos;
import dk.willnoes.riftscout.web.ApiDtos.SyncStatus;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pulls ranked solo/duo and flex games from the Riot API for tracked players.
 * Runs in the background (a dev key allows ~100 requests per 2 minutes, so a first sync takes a while);
 * the UI polls {@link #status()}. Riot calls happen outside DB transactions; results are saved per player.
 */
@Service
public class SyncService {

    private static final Logger log = LoggerFactory.getLogger(SyncService.class);
    private static final List<GameSource> RANKED = List.of(GameSource.SOLO, GameSource.FLEX);
    private static final int PAGE = 100;   // Riot's max ids per request
    private static final int BATCH = 25;   // games saved per transaction

    /** Remakes and missing games: remembered so every sync doesn't fetch them again. */
    private final Set<String> skipped = ConcurrentHashMap.newKeySet();

    private final RiotClient riot;
    private final RiotProperties props;
    private final PlayerRepository players;
    private final PlayerMatchRepository matches;
    private final SettingsService settings;
    private final TransactionTemplate tx;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "riot-sync");
        t.setDaemon(true);
        return t;
    });

    // Status shared with the polling UI; guarded by "this"
    private boolean running;
    private String scope;
    private String currentPlayer;
    private int done;
    private int total;
    private int newGames;
    private int gamesFetched;
    private int gamesToFetch;
    private Instant startedAt;
    private Instant finishedAt;
    private final List<String> errors = new ArrayList<>();

    public SyncService(RiotClient riot, RiotProperties props, PlayerRepository players,
                       PlayerMatchRepository matches, SettingsService settings, TransactionTemplate tx) {
        this.riot = riot;
        this.props = props;
        this.players = players;
        this.matches = matches;
        this.settings = settings;
        this.tx = tx;
    }

    public synchronized SyncStatus status() {
        return new SyncStatus(running, scope, currentPlayer, done, total, newGames, gamesFetched, gamesToFetch,
                startedAt, finishedAt, List.copyOf(errors));
    }

    public SyncStatus syncAll() {
        List<Long> ids = tx.execute(s -> players.findAll().stream().map(Player::getId).toList());
        return start("all players", ids);
    }

    public SyncStatus syncTeam(long teamId) {
        List<Long> ids = tx.execute(s -> players.findByTeamId(teamId).stream().map(Player::getId).toList());
        return start("team", ids);
    }

    public SyncStatus syncPlayer(long playerId) {
        if (!players.existsById(playerId)) throw new NotFoundException("Player " + playerId + " not found");
        return start("player", List.of(playerId));
    }

    @Scheduled(cron = "${riot.auto-sync-cron:0 0 */3 * * *}")
    public void scheduledSync() {
        if (!props.autoSyncEnabled() || settings.riotApiKey().isEmpty()) return;
        synchronized (this) {
            if (running) return;
        }
        log.info("Scheduled sync starting");
        syncAll();
    }

    private SyncStatus start(String scopeName, List<Long> playerIds) {
        if (settings.riotApiKey().isEmpty()) {
            throw new BadRequestException("No Riot API key set. Add one on the Settings page first.");
        }
        synchronized (this) {
            if (running) throw new BadRequestException("A sync is already running");
            running = true;
            scope = scopeName;
            currentPlayer = null;
            done = 0;
            total = playerIds.size();
            newGames = 0;
            startedAt = Instant.now();
            finishedAt = null;
            errors.clear();
        }
        executor.submit(() -> run(playerIds));
        return status();
    }

    private void run(List<Long> playerIds) {
        Map<String, RiotDtos.Match> matchCache = new HashMap<>(); // teammates share flex games
        try {
            for (Long id : playerIds) {
                try {
                    int added = syncOne(id, matchCache);
                    synchronized (this) {
                        newGames += added;
                    }
                } catch (RiotApiException e) {
                    recordError(id, e.getMessage());
                    if (e.isAuthProblem()) {
                        addError("Stopped: the API key was rejected.");
                        break;
                    }
                } catch (RuntimeException e) {
                    log.error("Sync failed for player {}", id, e);
                    recordError(id, "Unexpected error: " + e.getMessage());
                }
                synchronized (this) {
                    done++;
                }
            }
        } finally {
            synchronized (this) {
                running = false;
                currentPlayer = null;
                finishedAt = Instant.now();
            }
        }
    }

    /**
     * Syncs one player. Lists every ranked game since the history start (cheap: 100 ids per request),
     * then fetches details only for games not stored yet, saving in batches so a long first sync
     * keeps its progress if it's interrupted. Returns how many new games were stored. Package-private for tests.
     */
    int syncOne(long playerId, Map<String, RiotDtos.Match> matchCache) {
        Snapshot snap = tx.execute(s -> {
            Player p = players.findById(playerId).orElse(null);
            if (p == null) return null;
            return new Snapshot(p.getGameName(), p.getTagLine(), p.getPuuid(),
                    new HashSet<>(matches.findMatchIdsByPlayerId(playerId)));
        });
        if (snap == null) return 0;
        synchronized (this) {
            currentPlayer = snap.gameName + "#" + snap.tagLine;
            gamesFetched = 0;
            gamesToFetch = 0;
        }

        String puuid = snap.puuid;
        if (puuid == null) {
            RiotDtos.Account acc = riot.accountByRiotId(snap.gameName, snap.tagLine);
            puuid = acc.puuid();
            final String id = puuid;
            final String name = acc.gameName() != null ? acc.gameName() : snap.gameName;
            final String tag = acc.tagLine() != null ? acc.tagLine() : snap.tagLine;
            tx.executeWithoutResult(s -> players.findById(playerId).ifPresent(p -> {
                p.setPuuid(id);
                p.setGameName(name);
                p.setTagLine(tag);
            }));
        }

        List<RiotDtos.LeagueEntry> entries = riot.leagueEntries(puuid);

        // 1. All match ids since the history start, newest first
        Long since = historyStartEpochSeconds();
        List<String> missing = new ArrayList<>();
        for (GameSource queue : RANKED) {
            int max = Math.max(1, props.maxMatchesPerQueue());
            for (int start = 0; start < max; start += PAGE) {
                List<String> page = riot.matchIds(puuid, queue.queueId(), start, Math.min(PAGE, max - start), since);
                for (String id : page) {
                    if (!snap.knownMatchIds.contains(id) && !skipped.contains(id)) missing.add(id);
                }
                if (page.size() < PAGE) break;
            }
        }
        synchronized (this) {
            gamesToFetch = missing.size();
        }

        // 2. Details for the games we don't have, saved every BATCH games
        int added = 0;
        List<NewGame> batch = new ArrayList<>();
        for (String matchId : missing) {
            RiotDtos.Match m = matchCache.get(matchId);
            if (m == null) {
                try {
                    m = riot.match(matchId);
                } catch (RiotApiException e) {
                    if (!e.isNotFound()) {
                        added += save(playerId, batch); // keep what we have before giving up
                        throw e;
                    }
                    skipped.add(matchId); // very old or removed game
                    m = null;
                }
                if (m != null) matchCache.put(matchId, m);
            }
            NewGame g = m == null ? null : toNewGame(m, matchId, puuid);
            if (g == null) skipped.add(matchId); else batch.add(g);
            synchronized (this) {
                gamesFetched++;
            }
            if (batch.size() >= BATCH) {
                added += save(playerId, batch);
            }
        }
        added += save(playerId, batch);

        // 3. Rank and "last synced"
        tx.executeWithoutResult(s -> players.findById(playerId).ifPresent(p -> {
            applyRanks(p, entries);
            p.setLastSyncedAt(Instant.now());
            p.setLastSyncError(null);
        }));
        return added;
    }

    /** Saves and clears the batch; returns how many were new. */
    private int save(long playerId, List<NewGame> batch) {
        if (batch.isEmpty()) return 0;
        List<NewGame> copy = List.copyOf(batch);
        batch.clear();
        Integer n = tx.execute(s -> {
            Player p = players.findById(playerId).orElse(null);
            if (p == null) return 0;
            Set<String> known = new HashSet<>(matches.findMatchIdsByPlayerId(playerId));
            int count = 0;
            for (NewGame g : copy) {
                if (!known.add(g.matchId)) continue;
                matches.save(new PlayerMatch(p, g.matchId, g.queueId, g.start, g.durationSec, g.champion, g.role,
                        g.win, g.kills, g.deaths, g.assists, g.cs));
                count++;
            }
            return count;
        });
        return n == null ? 0 : n;
    }

    /** riot.history-since as epoch seconds; blank = 1 January of the current year (roughly the season start). */
    Long historyStartEpochSeconds() {
        String v = props.historySince();
        LocalDate date;
        if (v == null || v.isBlank()) {
            date = LocalDate.now(ZoneOffset.UTC).withDayOfYear(1);
        } else if (v.equalsIgnoreCase("all")) {
            return null;
        } else {
            date = LocalDate.parse(v.trim());
        }
        return date.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
    }

    static NewGame toNewGame(RiotDtos.Match m, String matchId, String puuid) {
        if (m == null || m.info() == null || m.info().participants() == null) return null;
        for (RiotDtos.Participant part : m.info().participants()) {
            if (!puuid.equals(part.puuid())) continue;
            if (part.gameEndedInEarlySurrender()) return null; // remakes don't count, like op.gg
            long startMs = m.info().gameStartTimestamp() > 0 ? m.info().gameStartTimestamp() : m.info().gameCreation();
            return new NewGame(matchId, m.info().queueId(), Instant.ofEpochMilli(startMs), (int) m.info().gameDuration(),
                    part.championName(), Role.fromRiot(part.teamPosition()), part.win(),
                    part.kills(), part.deaths(), part.assists(),
                    part.totalMinionsKilled() + part.neutralMinionsKilled());
        }
        return null;
    }

    private static void applyRanks(Player p, List<RiotDtos.LeagueEntry> entries) {
        p.setSoloRank(null, null, null, null, null);
        p.setFlexRank(null, null, null);
        if (entries == null) return;
        for (RiotDtos.LeagueEntry e : entries) {
            if ("RANKED_SOLO_5x5".equals(e.queueType())) {
                p.setSoloRank(e.tier(), e.rank(), e.leaguePoints(), e.wins(), e.losses());
            } else if ("RANKED_FLEX_SR".equals(e.queueType())) {
                p.setFlexRank(e.tier(), e.rank(), e.leaguePoints());
            }
        }
    }

    private void recordError(long playerId, String message) {
        String who = tx.execute(s -> players.findById(playerId).map(Player::riotId).orElse("player " + playerId));
        tx.executeWithoutResult(s -> players.findById(playerId).ifPresent(p -> p.setLastSyncError(message)));
        addError(who + ": " + message);
    }

    private synchronized void addError(String message) {
        errors.add(message);
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    private record Snapshot(String gameName, String tagLine, String puuid, Set<String> knownMatchIds) {
    }

    record NewGame(String matchId, int queueId, Instant start, int durationSec, String champion, Role role,
                   boolean win, int kills, int deaths, int assists, int cs) {
    }
}
