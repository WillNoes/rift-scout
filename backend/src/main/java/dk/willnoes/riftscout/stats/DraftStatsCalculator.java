package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.Role;
import dk.willnoes.riftscout.model.Side;
import dk.willnoes.riftscout.stats.TeamDraftStats.ChampCount;
import dk.willnoes.riftscout.stats.TeamDraftStats.Presence;
import dk.willnoes.riftscout.stats.TeamDraftStats.SideRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pure function: drafts -> pick/ban tendencies for one team. Drafts the team did not play are ignored. */
public final class DraftStatsCalculator {

    private DraftStatsCalculator() {
    }

    public static TeamDraftStats forTeam(long teamId, List<DraftRecord> drafts) {
        int games = 0, wins = 0, blueGames = 0, blueWins = 0, redGames = 0, redWins = 0;

        Counter picks = new Counter();
        Counter bans = new Counter();
        Counter bansAgainst = new Counter();
        Counter firstPicks = new Counter();
        Counter pickedAgainst = new Counter();
        Map<Role, Counter> byRole = new EnumMap<>(Role.class);

        Map<String, int[]> presence = new LinkedHashMap<>(); // champ -> [picks, bans, bansAgainst, gamesPresent]

        for (DraftRecord d : drafts) {
            Side side = d.sideOf(teamId);
            if (side == null) continue;
            boolean won = d.winner() == side;

            games++;
            if (won) wins++;
            if (side == Side.BLUE) {
                blueGames++;
                if (won) blueWins++;
            } else {
                redGames++;
                if (won) redWins++;
            }

            Set<String> presentThisGame = new HashSet<>();
            DraftRecord.Pick first = null;

            for (DraftRecord.Pick p : d.picks()) {
                if (isBlank(p.champion())) continue;
                if (p.side() == side) {
                    picks.add(p.champion(), won);
                    if (p.role() != null) byRole.computeIfAbsent(p.role(), r -> new Counter()).add(p.champion(), won);
                    if (first == null || p.order() < first.order()) first = p;
                    presence.computeIfAbsent(p.champion(), c -> new int[4])[0]++;
                    presentThisGame.add(p.champion());
                } else {
                    pickedAgainst.add(p.champion(), won);
                }
            }
            if (first != null) firstPicks.add(first.champion(), won);

            for (DraftRecord.Ban b : d.bans()) {
                if (isBlank(b.champion())) continue;
                if (b.side() == side) {
                    bans.add(b.champion(), won);
                    presence.computeIfAbsent(b.champion(), c -> new int[4])[1]++;
                } else {
                    bansAgainst.add(b.champion(), won);
                    presence.computeIfAbsent(b.champion(), c -> new int[4])[2]++;
                }
                presentThisGame.add(b.champion());
            }
            for (String champ : presentThisGame) presence.get(champ)[3]++;
        }

        final int totalGames = games;
        List<Presence> presenceList = new ArrayList<>();
        presence.forEach((champ, c) -> presenceList.add(new Presence(champ, c[0], c[1], c[2], c[3],
                totalGames == 0 ? 0 : ChampionStatsCalculator.round(100.0 * c[3] / totalGames))));
        presenceList.sort(Comparator.comparingInt(Presence::gamesPresent).reversed()
                .thenComparing(Comparator.comparingInt(Presence::picks).reversed())
                .thenComparing(Presence::champion));

        Map<Role, List<ChampCount>> picksByRole = new EnumMap<>(Role.class);
        byRole.forEach((role, counter) -> picksByRole.put(role, counter.toList()));

        return new TeamDraftStats(teamId, games, wins, pct(wins, games),
                new SideRecord(blueGames, blueWins, pct(blueWins, blueGames)),
                new SideRecord(redGames, redWins, pct(redWins, redGames)),
                picks.toList(), bans.toList(), bansAgainst.toList(), firstPicks.toList(), pickedAgainst.toList(),
                presenceList, picksByRole);
    }

    private static double pct(int part, int whole) {
        return whole == 0 ? 0 : ChampionStatsCalculator.round(100.0 * part / whole);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /** Counts champion occurrences and how many of those games the team won. */
    private static final class Counter {
        private final Map<String, int[]> map = new LinkedHashMap<>();

        void add(String champion, boolean won) {
            int[] c = map.computeIfAbsent(champion, k -> new int[2]);
            c[0]++;
            if (won) c[1]++;
        }

        List<ChampCount> toList() {
            List<ChampCount> list = new ArrayList<>();
            map.forEach((champ, c) -> list.add(new ChampCount(champ, c[0], c[1], pct(c[1], c[0]))));
            list.sort(Comparator.comparingInt(ChampCount::count).reversed()
                    .thenComparing(Comparator.comparingDouble(ChampCount::winRate).reversed())
                    .thenComparing(ChampCount::champion));
            return list;
        }
    }
}
