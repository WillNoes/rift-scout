package dk.willnoes.riftscout.riot;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** The small parts of Riot's JSON responses this app uses. Unknown fields are ignored. */
public final class RiotDtos {

    private RiotDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Account(String puuid, String gameName, String tagLine) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LeagueEntry(String queueType, String tier, String rank, int leaguePoints, int wins, int losses) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Match(Metadata metadata, Info info) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Metadata(String matchId) {
    }

    /** gameDuration is in seconds for all matches since patch 11.20. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Info(long gameStartTimestamp, long gameCreation, long gameDuration, int queueId,
                       String gameVersion, List<Participant> participants) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Participant(String puuid, String championName, String teamPosition, boolean win,
                              int kills, int deaths, int assists,
                              int totalMinionsKilled, int neutralMinionsKilled,
                              boolean gameEndedInEarlySurrender) {
    }
}
