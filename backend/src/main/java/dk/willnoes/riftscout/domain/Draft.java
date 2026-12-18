package dk.willnoes.riftscout.domain;

import dk.willnoes.riftscout.model.DraftType;
import dk.willnoes.riftscout.model.Side;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** A game's pick & ban phase, typed in by hand (scrims and scouted official games). */
@Entity
public class Draft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate playedAt;

    private String patch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DraftType type;

    /** Null = a team you don't track (random scrim opponent); then blueLabel can name it. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blue_team_id")
    private Team blueTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "red_team_id")
    private Team redTeam;

    private String blueLabel;
    private String redLabel;

    /** Null for a standalone game. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "series_id")
    private Series series;

    /** 1-based game number within the series; null for a standalone game. */
    private Integer gameNumber;

    @Enumerated(EnumType.STRING)
    private Side winner;

    /** Optional game length, used for CS/min on scrim games. */
    private Integer durationMin;

    @Column(length = 2000)
    private String notes;

    @OneToMany(mappedBy = "draft", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("side ASC, pickOrder ASC")
    private List<DraftPick> picks = new ArrayList<>();

    @OneToMany(mappedBy = "draft", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("side ASC, banOrder ASC")
    private List<DraftBan> bans = new ArrayList<>();

    public Draft() {
    }

    public void replacePicks(List<DraftPick> newPicks) {
        picks.clear();
        for (DraftPick p : newPicks) {
            p.setDraft(this);
            picks.add(p);
        }
    }

    public void replaceBans(List<DraftBan> newBans) {
        bans.clear();
        for (DraftBan b : newBans) {
            b.setDraft(this);
            bans.add(b);
        }
    }

    public Long getId() { return id; }
    public LocalDate getPlayedAt() { return playedAt; }
    public void setPlayedAt(LocalDate playedAt) { this.playedAt = playedAt; }
    public String getPatch() { return patch; }
    public void setPatch(String patch) { this.patch = patch; }
    public DraftType getType() { return type; }
    public void setType(DraftType type) { this.type = type; }
    public Team getBlueTeam() { return blueTeam; }
    public void setBlueTeam(Team blueTeam) { this.blueTeam = blueTeam; }
    public Team getRedTeam() { return redTeam; }
    public void setRedTeam(Team redTeam) { this.redTeam = redTeam; }
    public String getBlueLabel() { return blueLabel; }
    public void setBlueLabel(String blueLabel) { this.blueLabel = blueLabel; }
    public String getRedLabel() { return redLabel; }
    public void setRedLabel(String redLabel) { this.redLabel = redLabel; }

    /** Team name, else the label, else "Enemy". */
    public String displayName(Side side) {
        Team t = side == Side.BLUE ? blueTeam : redTeam;
        String label = side == Side.BLUE ? blueLabel : redLabel;
        if (t != null) return t.getName();
        return label == null || label.isBlank() ? "Enemy" : label;
    }

    public Series getSeries() { return series; }
    public void setSeries(Series series) { this.series = series; }
    public Integer getGameNumber() { return gameNumber; }
    public void setGameNumber(Integer gameNumber) { this.gameNumber = gameNumber; }

    /** Standalone games count as game 1 (every champion is available). */
    public int effectiveGameNumber() {
        return gameNumber == null ? 1 : gameNumber;
    }

    /** Stable id of the team on a side, for comparing across games: "team:3" or "enemy". */
    public String sideKey(Side side) {
        Team t = side == Side.BLUE ? blueTeam : redTeam;
        return t == null ? "enemy" : "team:" + t.getId();
    }

    public Side getWinner() { return winner; }
    public void setWinner(Side winner) { this.winner = winner; }
    public Integer getDurationMin() { return durationMin; }
    public void setDurationMin(Integer durationMin) { this.durationMin = durationMin; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<DraftPick> getPicks() { return picks; }
    public List<DraftBan> getBans() { return bans; }
}
