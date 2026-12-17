package dk.willnoes.riftscout.riot;

import java.util.List;

/** The Riot API calls the app needs. An interface so sync logic can be tested with a fake. */
public interface RiotClient {

    RiotDtos.Account accountByRiotId(String gameName, String tagLine);

    List<RiotDtos.LeagueEntry> leagueEntries(String puuid);

    /** Newest first. start/count page through the list (count max 100); startTime (epoch seconds) may be null. */
    List<String> matchIds(String puuid, int queueId, int start, int count, Long startTime);

    RiotDtos.Match match(String matchId);

    /** Cheap call (server status) used by the Settings page to check that the key works. */
    void ping();
}
