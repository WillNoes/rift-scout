package dk.willnoes.riftscout.riot;

import java.util.List;

/** The Riot API calls the app needs. An interface so sync logic can be tested with a fake. */
public interface RiotClient {

    RiotDtos.Account accountByRiotId(String gameName, String tagLine);

    List<RiotDtos.LeagueEntry> leagueEntries(String puuid);

    List<String> matchIds(String puuid, int queueId, int count);

    RiotDtos.Match match(String matchId);

    /** Cheap call (server status) used by the Settings page to check that the key works. */
    void ping();
}
