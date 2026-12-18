package dk.willnoes.riftscout.service;

import dk.willnoes.riftscout.model.DraftType;
import dk.willnoes.riftscout.model.GameSource;
import dk.willnoes.riftscout.model.Role;
import dk.willnoes.riftscout.model.Side;
import dk.willnoes.riftscout.riot.RiotClient;
import dk.willnoes.riftscout.riot.RiotDtos;
import dk.willnoes.riftscout.stats.ChampionStats;
import dk.willnoes.riftscout.stats.TeamDraftStats;
import dk.willnoes.riftscout.web.ApiDtos.BanInput;
import dk.willnoes.riftscout.web.ApiDtos.CreateTeamRequest;
import dk.willnoes.riftscout.web.ApiDtos.DraftRequest;
import dk.willnoes.riftscout.web.ApiDtos.PickInput;
import dk.willnoes.riftscout.web.ApiDtos.PlayerDto;
import dk.willnoes.riftscout.web.ApiDtos.PlayerRequest;
import dk.willnoes.riftscout.web.ApiDtos.PlayerStatsResponse;
import dk.willnoes.riftscout.web.ApiDtos.TeamDetail;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Full Spring context with an in-memory DB and a fake Riot API. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:riftscout-test;DB_CLOSE_DELAY=-1",
        "riot.api-key=RGAPI-test-key",
        "riot.auto-sync-enabled=false"
})
class SyncAndStatsIntegrationTest {

    static final String PUUID = "puuid-test-player";

    /** Two solo games on Ahri, one flex on Syndra and one remake that must be skipped. */
    static class FakeRiot implements RiotClient {
        @Override
        public RiotDtos.Account accountByRiotId(String gameName, String tagLine) {
            return new RiotDtos.Account(PUUID, "TestMid", "EUW");
        }

        @Override
        public List<RiotDtos.LeagueEntry> leagueEntries(String puuid) {
            return List.of(new RiotDtos.LeagueEntry("RANKED_SOLO_5x5", "MASTER", "I", 123, 80, 60));
        }

        @Override
        public List<String> matchIds(String puuid, int queueId, int start, int count, Long startTime) {
            if (start > 0) return List.of(); // only one page of games
            return queueId == 420 ? List.of("EUW1_1", "EUW1_2", "EUW1_9") : List.of("EUW1_3");
        }

        @Override
        public RiotDtos.Match match(String matchId) {
            return switch (matchId) {
                case "EUW1_1" -> game(matchId, 420, "Ahri", true, 8, 2, 6, false);
                case "EUW1_2" -> game(matchId, 420, "Ahri", false, 3, 5, 4, false);
                case "EUW1_3" -> game(matchId, 440, "Syndra", true, 7, 1, 9, false);
                default -> game(matchId, 420, "Zed", false, 0, 0, 0, true);
            };
        }

        @Override
        public void ping() {
        }

        static RiotDtos.Match game(String id, int queue, String champ, boolean win, int k, int d, int a, boolean remake) {
            var me = new RiotDtos.Participant(PUUID, champ, "MIDDLE", win, k, d, a, 200, 20, remake);
            var other = new RiotDtos.Participant("someone-else", "Garen", "TOP", !win, 1, 1, 1, 100, 0, remake);
            return new RiotDtos.Match(new RiotDtos.Metadata(id),
                    new RiotDtos.Info(1_765_000_000_000L, 1_765_000_000_000L, 1800, queue, "15.24.1", List.of(me, other)));
        }
    }

    @TestConfiguration
    static class FakeRiotConfig {
        @Bean
        @Primary
        RiotClient fakeRiot() {
            return new FakeRiot();
        }
    }

    @Autowired TeamService teams;
    @Autowired SyncService sync;
    @Autowired StatsService stats;
    @Autowired DraftService drafts;

    @Test
    void syncStoresRankedGamesAndStatsCombineThemWithScrims() {
        TeamDetail us = teams.create(new CreateTeamRequest("Test Us", true, null));
        TeamDetail them = teams.create(new CreateTeamRequest("Test Them", false, null));
        PlayerDto mid = teams.addPlayer(us.id(), new PlayerRequest("testmid#euw", Role.MID));

        int added = sync.syncOne(mid.id(), new HashMap<>());
        assertEquals(3, added, "remake should be skipped");
        assertEquals(0, sync.syncOne(mid.id(), new HashMap<>()), "second sync adds nothing new");

        PlayerDto synced = teams.getPlayer(mid.id());
        assertEquals("TestMid#EUW", synced.riotId());
        assertEquals("MASTER", synced.solo().tier());

        drafts.create(new DraftRequest(LocalDate.of(2026, 12, 10), "15.24", DraftType.SCRIM, us.id(), null, them.id(), null,
                Side.BLUE, 30, null,
                List.of(new PickInput(Side.BLUE, 1, Role.MID, "Ahri", mid.id(), 5, 1, 7, 270),
                        new PickInput(Side.RED, 1, Role.MID, "Azir", null, null, null, null, null)),
                List.of(new BanInput(Side.BLUE, 1, "Yone"), new BanInput(Side.RED, 1, "Kalista"))));

        PlayerStatsResponse all = stats.playerStats(mid.id(), null);
        assertEquals(4, all.games());
        ChampionStats ahri = all.champions().get(0);
        assertEquals("Ahri", ahri.champion());
        assertEquals(3, ahri.games());
        assertEquals(2, ahri.wins());

        PlayerStatsResponse soloOnly = stats.playerStats(mid.id(), EnumSet.of(GameSource.SOLO));
        assertEquals(2, soloOnly.games());

        TeamDraftStats themStats = stats.teamDraftStats(them.id(), null, null);
        assertEquals(1, themStats.games());
        assertEquals(0, themStats.wins());
        assertEquals("Azir", themStats.picks().get(0).champion());
        assertEquals("Kalista", themStats.bans().get(0).champion());
        assertEquals("Yone", themStats.bansAgainst().get(0).champion());
    }

    @Test
    void rejectsImpossibleDrafts() {
        TeamDetail a = teams.create(new CreateTeamRequest("Draft A", false, null));
        TeamDetail b = teams.create(new CreateTeamRequest("Draft B", false, null));

        BadRequestException dup = assertThrows(BadRequestException.class, () -> drafts.create(new DraftRequest(
                LocalDate.now(), null, DraftType.OFFICIAL, a.id(), null, b.id(), null, Side.RED, null, null,
                List.of(new PickInput(Side.BLUE, 1, Role.TOP, "Jax", null, null, null, null, null),
                        new PickInput(Side.RED, 1, Role.TOP, "Jax", null, null, null, null, null)),
                List.of())));
        assertTrue(dup.getMessage().contains("Jax"));

        assertThrows(BadRequestException.class, () -> drafts.create(new DraftRequest(
                LocalDate.now(), null, DraftType.OFFICIAL, a.id(), null, a.id(), null, Side.RED, null, null, List.of(), List.of())));

        assertThrows(BadRequestException.class, () -> drafts.create(new DraftRequest(
                LocalDate.now(), null, DraftType.SCRIM, null, null, null, null, Side.RED, null, null, List.of(), List.of())));
    }

    @Test
    void draftAgainstAnUntrackedEnemyCountsForOurTeamOnly() {
        TeamDetail us = teams.create(new CreateTeamRequest("Enemy Test Us", true, null));

        var saved = drafts.create(new DraftRequest(LocalDate.of(2026, 12, 18), null, DraftType.SCRIM,
                null, "Random EUW team", us.id(), null, Side.RED, null, null,
                List.of(new PickInput(Side.BLUE, 1, Role.TOP, "Gnar", null, null, null, null, null),
                        new PickInput(Side.RED, 1, Role.TOP, "Jax", null, null, null, null, null)),
                List.of(new BanInput(Side.BLUE, 1, "Rumble"))));

        assertEquals("Random EUW team", saved.blueTeamName());
        assertEquals(null, saved.blueTeamId());

        TeamDraftStats s = stats.teamDraftStats(us.id(), null, null);
        assertEquals(1, s.games());
        assertEquals(1, s.wins());
        assertEquals("Jax", s.picks().get(0).champion());
        assertEquals("Rumble", s.bansAgainst().get(0).champion());
        assertTrue(teams.list().stream().anyMatch(t -> t.id() == us.id() && t.draftCount() == 1));
    }
}
