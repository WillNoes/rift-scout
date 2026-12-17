package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.DraftType;
import dk.willnoes.riftscout.model.Role;
import dk.willnoes.riftscout.model.Side;
import dk.willnoes.riftscout.stats.TeamDraftStats.ChampCount;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DraftStatsCalculatorTest {

    private static final long US = 1, THEM = 2, OTHER = 3;

    private static DraftRecord draft(long id, long blue, long red, Side winner,
                                     List<String> bluePicks, List<String> redPicks,
                                     List<String> blueBans, List<String> redBans) {
        Role[] roles = Role.values();
        List<DraftRecord.Pick> picks = new java.util.ArrayList<>();
        for (int i = 0; i < bluePicks.size(); i++) picks.add(new DraftRecord.Pick(Side.BLUE, i + 1, roles[i], bluePicks.get(i)));
        for (int i = 0; i < redPicks.size(); i++) picks.add(new DraftRecord.Pick(Side.RED, i + 1, roles[i], redPicks.get(i)));
        List<DraftRecord.Ban> bans = new java.util.ArrayList<>();
        for (int i = 0; i < blueBans.size(); i++) bans.add(new DraftRecord.Ban(Side.BLUE, i + 1, blueBans.get(i)));
        for (int i = 0; i < redBans.size(); i++) bans.add(new DraftRecord.Ban(Side.RED, i + 1, redBans.get(i)));
        return new DraftRecord(id, LocalDate.of(2026, 12, 1), DraftType.SCRIM, blue, red, winner, picks, bans);
    }

    private static ChampCount find(List<ChampCount> list, String champ) {
        return list.stream().filter(c -> c.champion().equals(champ)).findFirst().orElseThrow();
    }

    @Test
    void summarisesOneTeamsPicksAndBansFromBothSides() {
        List<DraftRecord> drafts = List.of(
                // them on blue, win
                draft(1, THEM, US, Side.BLUE,
                        List.of("KSante", "Vi", "Azir", "Varus", "Rell"),
                        List.of("Gnar", "Sejuani", "Orianna", "Kaisa", "Nautilus"),
                        List.of("Yone", "Kalista", "Ashe"),
                        List.of("Skarner", "Rumble", "Corki")),
                // them on red, loss
                draft(2, OTHER, THEM, Side.BLUE,
                        List.of("Renekton", "Xin Zhao", "Ahri", "Ezreal", "Braum"),
                        List.of("KSante", "Viego", "Azir", "Jinx", "Lulu"),
                        List.of("Skarner", "Corki", "Rumble"),
                        List.of("Yone", "Kalista", "Taliyah")),
                // a draft they're not in: ignored
                draft(3, US, OTHER, Side.RED, List.of("Aatrox"), List.of("Jax"), List.of(), List.of())
        );

        TeamDraftStats s = DraftStatsCalculator.forTeam(THEM, drafts);

        assertEquals(2, s.games());
        assertEquals(1, s.wins());
        assertEquals(50.0, s.winRate());
        assertEquals(1, s.blue().games());
        assertEquals(100.0, s.blue().winRate());
        assertEquals(1, s.red().games());
        assertEquals(0.0, s.red().winRate());

        ChampCount ksante = find(s.picks(), "KSante");
        assertEquals(2, ksante.count());
        assertEquals(1, ksante.wins());

        assertEquals(2, find(s.bans(), "Yone").count());
        assertEquals(2, find(s.bans(), "Kalista").count());
        assertEquals(2, find(s.bansAgainst(), "Skarner").count());
        assertEquals(2, find(s.bansAgainst(), "Corki").count());

        assertEquals(2, find(s.firstPicks(), "KSante").count());
        assertTrue(s.picksByRole().get(Role.MID).stream().anyMatch(c -> c.champion().equals("Azir") && c.count() == 2));

        TeamDraftStats.Presence skarner = s.presence().stream()
                .filter(p -> p.champion().equals("Skarner")).findFirst().orElseThrow();
        assertEquals(2, skarner.bansAgainst());
        assertEquals(100.0, skarner.presence());

        assertEquals(1, find(s.pickedAgainst(), "Orianna").count());
    }

    @Test
    void emptyWhenTeamHasNoDrafts() {
        TeamDraftStats s = DraftStatsCalculator.forTeam(99, List.of());
        assertEquals(0, s.games());
        assertEquals(0.0, s.winRate());
        assertTrue(s.picks().isEmpty());
    }
}
