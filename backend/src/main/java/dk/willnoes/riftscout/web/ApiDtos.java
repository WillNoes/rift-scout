package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.model.DraftType;
import dk.willnoes.riftscout.model.GameSource;
import dk.willnoes.riftscout.model.Role;
import dk.willnoes.riftscout.model.SeriesFormat;
import dk.willnoes.riftscout.model.Side;
import dk.willnoes.riftscout.stats.ChampionStats;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** JSON shapes for the REST API. */
public final class ApiDtos {

    private ApiDtos() {
    }

    // ---- teams & players ----

    public record TeamSummary(long id, String name, boolean ours, String notes, int playerCount, long draftCount) {
    }

    public record TeamDetail(long id, String name, boolean ours, String notes, List<PlayerDto> players) {
    }

    public record RankDto(String tier, String division, Integer lp, Integer wins, Integer losses) {
    }

    public record PlayerDto(long id, long teamId, String teamName, String gameName, String tagLine, String riotId,
                            Role role, boolean resolved, RankDto solo, RankDto flex,
                            Instant lastSyncedAt, String lastSyncError, long rankedGamesStored) {
    }

    public record CreateTeamRequest(@NotBlank @Size(max = 80) String name, boolean ours, @Size(max = 2000) String notes) {
    }

    public record UpdateTeamRequest(@NotBlank @Size(max = 80) String name, @Size(max = 2000) String notes) {
    }

    /** riotId is "gameName#tagLine", e.g. "prey#rat". */
    public record PlayerRequest(@NotBlank String riotId, Role role) {
    }

    // ---- champion stats ----

    public record PlayerStatsResponse(PlayerDto player, Set<GameSource> sources, int games, int wins,
                                      double winRate, List<ChampionStats> champions, List<RecentGame> recent) {
    }

    public record RecentGame(GameSource source, Instant playedAt, LocalDate playedOn, String champion, Role role,
                             boolean win, Integer kills, Integer deaths, Integer assists, Integer cs,
                             Integer durationSec, Long draftId, String opponent) {
    }

    public record RosterEntry(PlayerDto player, int games, List<ChampionStats> topChampions) {
    }

    public record TeamOverview(TeamDetail team, Set<GameSource> sources, List<RosterEntry> roster) {
    }

    // ---- drafts ----

    /** blueTeamId/redTeamId are null for an untracked enemy; the name is then the label or "Enemy". */
    public record DraftDto(long id, LocalDate playedAt, String patch, DraftType type,
                           Long blueTeamId, String blueTeamName, String blueLabel,
                           Long redTeamId, String redTeamName, String redLabel,
                           Side winner, Integer durationMin, String notes, List<PickDto> picks, List<BanDto> bans,
                           SeriesRef series, Integer gameNumber) {
    }

    /** label is e.g. "Bo3 fearless" or "3 games". */
    public record SeriesRef(long id, SeriesFormat format, int games, boolean fearless, String label) {
    }

    /** finished = no more games will be played (someone won the Bo, or all fixed games are in). */
    public record SeriesDto(long id, SeriesFormat format, int games, boolean fearless, String label,
                            boolean finished, int nextGameNumber, List<DraftDto> drafts) {
    }

    /** Start a series with this draft as game 1. Single games: leave newSeries out. */
    public record NewSeries(@NotNull SeriesFormat format, @Min(1) @Max(7) int games, boolean fearless) {
    }

    public record PickDto(Side side, int order, Role role, String champion, Long playerId, String playerName,
                          Integer kills, Integer deaths, Integer assists, Integer cs) {
    }

    public record BanDto(Side side, int order, String champion) {
    }

    public record DraftRequest(
            @NotNull LocalDate playedAt,
            @Size(max = 20) String patch,
            @NotNull DraftType type,
            Long blueTeamId,                 // null = untracked enemy (needs the other side to be a team)
            @Size(max = 60) String blueLabel,
            Long redTeamId,
            @Size(max = 60) String redLabel,
            Side winner,
            @Min(1) @Max(120) Integer durationMin,
            @Size(max = 2000) String notes,
            @NotNull @Size(max = 10) List<@Valid PickInput> picks,
            @NotNull @Size(max = 10) List<@Valid BanInput> bans,
            Long seriesId,                   // add this draft as the next game of an existing series
            @Valid NewSeries newSeries,      // or start a new series with it
            @Min(1) @Max(7) Integer gameNumber
    ) {
    }

    public record PickInput(@NotNull Side side, @Min(1) @Max(5) int order, Role role, @NotBlank String champion,
                            Long playerId, @Min(0) Integer kills, @Min(0) Integer deaths,
                            @Min(0) Integer assists, @Min(0) Integer cs) {
    }

    public record BanInput(@NotNull Side side, @Min(1) @Max(5) int order, @NotBlank String champion) {
    }

    // ---- sync & settings ----

    /** gamesFetched / gamesToFetch: progress through the current player's missing games. */
    public record SyncStatus(boolean running, String scope, String currentPlayer, int done, int total,
                             int newGames, int gamesFetched, int gamesToFetch,
                             Instant startedAt, Instant finishedAt, List<String> errors) {
    }

    public record SettingsDto(boolean riotKeyConfigured, String riotKeyHint, Instant riotKeySavedAt,
                              String platform, String region, boolean autoSyncEnabled, String autoSyncCron) {
    }

    public record SaveKeyRequest(@NotBlank String apiKey) {
    }

    public record ErrorResponse(int status, String message) {
    }
}
