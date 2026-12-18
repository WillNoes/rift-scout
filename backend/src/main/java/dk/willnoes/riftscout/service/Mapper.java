package dk.willnoes.riftscout.service;

import dk.willnoes.riftscout.domain.Draft;
import dk.willnoes.riftscout.domain.Player;
import dk.willnoes.riftscout.domain.Series;
import dk.willnoes.riftscout.domain.Team;
import dk.willnoes.riftscout.stats.SeriesRules;
import dk.willnoes.riftscout.model.Side;
import dk.willnoes.riftscout.stats.DraftRecord;
import dk.willnoes.riftscout.web.ApiDtos.BanDto;
import dk.willnoes.riftscout.web.ApiDtos.DraftDto;
import dk.willnoes.riftscout.web.ApiDtos.PickDto;
import dk.willnoes.riftscout.web.ApiDtos.PlayerDto;
import dk.willnoes.riftscout.web.ApiDtos.RankDto;
import dk.willnoes.riftscout.web.ApiDtos.SeriesDto;
import dk.willnoes.riftscout.web.ApiDtos.SeriesRef;

import java.util.List;

/** Entity -> DTO / stats-record conversions. Call inside a transaction (lazy relations). */
final class Mapper {

    private Mapper() {
    }

    static PlayerDto player(Player p, long storedGames) {
        Team t = p.getTeam();
        RankDto solo = p.getSoloTier() == null ? null
                : new RankDto(p.getSoloTier(), p.getSoloDivision(), p.getSoloLp(), p.getSoloWins(), p.getSoloLosses());
        RankDto flex = p.getFlexTier() == null ? null
                : new RankDto(p.getFlexTier(), p.getFlexDivision(), p.getFlexLp(), null, null);
        return new PlayerDto(p.getId(), t.getId(), t.getName(), p.getGameName(), p.getTagLine(), p.riotId(),
                p.getRole(), p.getPuuid() != null, solo, flex, p.getLastSyncedAt(), p.getLastSyncError(), storedGames);
    }

    static DraftDto draft(Draft d) {
        List<PickDto> picks = d.getPicks().stream()
                .map(p -> new PickDto(p.getSide(), p.getPickOrder(), p.getRole(), p.getChampion(),
                        p.getPlayer() == null ? null : p.getPlayer().getId(),
                        p.getPlayer() == null ? null : p.getPlayer().getGameName(),
                        p.getKills(), p.getDeaths(), p.getAssists(), p.getCs()))
                .toList();
        List<BanDto> bans = d.getBans().stream()
                .map(b -> new BanDto(b.getSide(), b.getBanOrder(), b.getChampion()))
                .toList();
        return new DraftDto(d.getId(), d.getPlayedAt(), d.getPatch(), d.getType(),
                d.getBlueTeam() == null ? null : d.getBlueTeam().getId(), d.displayName(Side.BLUE), d.getBlueLabel(),
                d.getRedTeam() == null ? null : d.getRedTeam().getId(), d.displayName(Side.RED), d.getRedLabel(),
                d.getWinner(), d.getDurationMin(), d.getNotes(), picks, bans,
                d.getSeries() == null ? null : seriesRef(d.getSeries()), d.getGameNumber());
    }

    static SeriesRef seriesRef(Series s) {
        return new SeriesRef(s.getId(), s.getFormat(), s.getGames(), s.isFearless(), s.describe());
    }

    static SeriesDto series(Series s) {
        List<Draft> games = s.getDrafts();
        List<String> winners = games.stream()
                .map(d -> d.getWinner() == null ? null : d.sideKey(d.getWinner()))
                .toList();
        boolean finished = SeriesRules.finished(s.getFormat(), s.getGames(), games.size(), winners);
        int next = games.stream().mapToInt(Draft::effectiveGameNumber).max().orElse(0) + 1;
        return new SeriesDto(s.getId(), s.getFormat(), s.getGames(), s.isFearless(), s.describe(),
                finished, next, games.stream().map(Mapper::draft).toList());
    }

    static DraftRecord record(Draft d) {
        return new DraftRecord(d.getId(), d.getPlayedAt(), d.getType(),
                d.getBlueTeam() == null ? null : d.getBlueTeam().getId(),
                d.getRedTeam() == null ? null : d.getRedTeam().getId(), d.getWinner(),
                d.getPicks().stream()
                        .map(p -> new DraftRecord.Pick(p.getSide(), p.getPickOrder(), p.getRole(), p.getChampion()))
                        .toList(),
                d.getBans().stream()
                        .map(b -> new DraftRecord.Ban(b.getSide(), b.getBanOrder(), b.getChampion()))
                        .toList());
    }
}
