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
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/** One player's line from one ranked game pulled from match-v5. */
@Entity
@Table(
        uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "match_id"}),
        indexes = @Index(columnList = "player_id, game_start")
)
public class PlayerMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id")
    private Player player;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    private int queueId;
    @Column(name = "game_start")
    private Instant gameStart;
    private int durationSec;

    @Column(nullable = false)
    private String champion;

    @Enumerated(EnumType.STRING)
    private Role role;

    private boolean win;
    private int kills;
    private int deaths;
    private int assists;
    private int cs;

    protected PlayerMatch() {
    }

    public PlayerMatch(Player player, String matchId, int queueId, Instant gameStart, int durationSec,
                       String champion, Role role, boolean win, int kills, int deaths, int assists, int cs) {
        this.player = player;
        this.matchId = matchId;
        this.queueId = queueId;
        this.gameStart = gameStart;
        this.durationSec = durationSec;
        this.champion = champion;
        this.role = role;
        this.win = win;
        this.kills = kills;
        this.deaths = deaths;
        this.assists = assists;
        this.cs = cs;
    }

    public Long getId() { return id; }
    public Player getPlayer() { return player; }
    public String getMatchId() { return matchId; }
    public int getQueueId() { return queueId; }
    public Instant getGameStart() { return gameStart; }
    public int getDurationSec() { return durationSec; }
    public String getChampion() { return champion; }
    public Role getRole() { return role; }
    public boolean isWin() { return win; }
    public int getKills() { return kills; }
    public int getDeaths() { return deaths; }
    public int getAssists() { return assists; }
    public int getCs() { return cs; }
}
