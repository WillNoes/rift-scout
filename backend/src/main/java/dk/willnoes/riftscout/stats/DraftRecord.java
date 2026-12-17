package dk.willnoes.riftscout.stats;

import dk.willnoes.riftscout.model.DraftType;
import dk.willnoes.riftscout.model.Role;
import dk.willnoes.riftscout.model.Side;

import java.time.LocalDate;
import java.util.List;

/** Plain view of a draft used for stats. order = 1..5 within each side (B1-B5 / R1-R5). */
public record DraftRecord(
        long id,
        LocalDate playedAt,
        DraftType type,
        long blueTeamId,
        long redTeamId,
        Side winner,
        List<Pick> picks,
        List<Ban> bans
) {
    public record Pick(Side side, int order, Role role, String champion) {
    }

    public record Ban(Side side, int order, String champion) {
    }

    public Side sideOf(long teamId) {
        if (blueTeamId == teamId) return Side.BLUE;
        if (redTeamId == teamId) return Side.RED;
        return null;
    }
}
