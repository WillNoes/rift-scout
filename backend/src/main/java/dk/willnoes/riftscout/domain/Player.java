package dk.willnoes.riftscout.domain;

import dk.willnoes.riftscout.model.Role;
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

import java.time.Instant;

/** A player identified by Riot ID (gameName#tagLine). puuid is filled in on the first sync. */
@Entity
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id")
    private Team team;

    @Column(nullable = false)
    private String gameName;

    @Column(nullable = false)
    private String tagLine;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(unique = true)
    private String puuid;

    // Ranked info from league-v4, refreshed on every sync
    private String soloTier;
    private String soloDivision;
    private Integer soloLp;
    private Integer soloWins;
    private Integer soloLosses;
    private String flexTier;
    private String flexDivision;
    private Integer flexLp;

    private Instant lastSyncedAt;

    @Column(length = 500)
    private String lastSyncError;

    protected Player() {
    }

    public Player(String gameName, String tagLine, Role role) {
        this.gameName = gameName;
        this.tagLine = tagLine;
        this.role = role;
    }

    public String riotId() {
        return gameName + "#" + tagLine;
    }

    public Long getId() { return id; }
    public Team getTeam() { return team; }
    void setTeam(Team team) { this.team = team; }
    public String getGameName() { return gameName; }
    public void setGameName(String gameName) { this.gameName = gameName; }
    public String getTagLine() { return tagLine; }
    public void setTagLine(String tagLine) { this.tagLine = tagLine; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getPuuid() { return puuid; }
    public void setPuuid(String puuid) { this.puuid = puuid; }
    public String getSoloTier() { return soloTier; }
    public String getSoloDivision() { return soloDivision; }
    public Integer getSoloLp() { return soloLp; }
    public Integer getSoloWins() { return soloWins; }
    public Integer getSoloLosses() { return soloLosses; }
    public String getFlexTier() { return flexTier; }
    public String getFlexDivision() { return flexDivision; }
    public Integer getFlexLp() { return flexLp; }
    public Instant getLastSyncedAt() { return lastSyncedAt; }
    public void setLastSyncedAt(Instant lastSyncedAt) { this.lastSyncedAt = lastSyncedAt; }
    public String getLastSyncError() { return lastSyncError; }
    public void setLastSyncError(String lastSyncError) { this.lastSyncError = lastSyncError; }

    public void setSoloRank(String tier, String division, Integer lp, Integer wins, Integer losses) {
        this.soloTier = tier;
        this.soloDivision = division;
        this.soloLp = lp;
        this.soloWins = wins;
        this.soloLosses = losses;
    }

    public void setFlexRank(String tier, String division, Integer lp) {
        this.flexTier = tier;
        this.flexDivision = division;
        this.flexLp = lp;
    }
}
