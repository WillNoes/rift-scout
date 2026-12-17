package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.Role;

import java.util.List;
import java.util.Map;

/**
 * Pick/ban tendencies of one team across the drafts it played.
 *
 * @param picks         champions the team picked (count = games, wins = games won on it)
 * @param bans          champions the team banned
 * @param bansAgainst   champions opponents banned against the team (what people fear from them)
 * @param firstPicks    the team's first pick in each draft (B1 on blue, R1 on red)
 * @param pickedAgainst champions opponents played against them (wins = games the team won anyway)
 * @param presence      champions involved in the team's drafts at all (picked by them, banned by them or against them)
 * @param picksByRole   the team's picks split by role
 */
public record TeamDraftStats(
        long teamId,
        int games,
        int wins,
        double winRate,
        SideRecord blue,
        SideRecord red,
        List<ChampCount> picks,
        List<ChampCount> bans,
        List<ChampCount> bansAgainst,
        List<ChampCount> firstPicks,
        List<ChampCount> pickedAgainst,
        List<Presence> presence,
        Map<Role, List<ChampCount>> picksByRole
) {
    public record SideRecord(int games, int wins, double winRate) {
    }

    public record ChampCount(String champion, int count, int wins, double winRate) {
    }

    public record Presence(String champion, int picks, int bans, int bansAgainst, int gamesPresent, double presence) {
    }
}
