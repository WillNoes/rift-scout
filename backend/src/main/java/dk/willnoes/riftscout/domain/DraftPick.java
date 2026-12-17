package dk.willnoes.riftscout.domain;

import dk.willnoes.riftscout.model.Role;
import dk.willnoes.riftscout.model.Side;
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

/** One pick in a draft. pickOrder is 1-5 within the side. Player and K/D/A/CS are optional. */
@Entity
public class DraftPick {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "draft_id")
    private Draft draft;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Side side;

    private int pickOrder;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(nullable = false)
    private String champion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    private Player player;

    private Integer kills;
    private Integer deaths;
    private Integer assists;
    private Integer cs;

    protected DraftPick() {
    }

    public DraftPick(Side side, int pickOrder, Role role, String champion, Player player,
                     Integer kills, Integer deaths, Integer assists, Integer cs) {
        this.side = side;
        this.pickOrder = pickOrder;
        this.role = role;
        this.champion = champion;
        this.player = player;
        this.kills = kills;
        this.deaths = deaths;
        this.assists = assists;
        this.cs = cs;
    }

    public Long getId() { return id; }
    public Draft getDraft() { return draft; }
    void setDraft(Draft draft) { this.draft = draft; }
    public Side getSide() { return side; }
    public int getPickOrder() { return pickOrder; }
    public Role getRole() { return role; }
    public String getChampion() { return champion; }
    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }
    public Integer getKills() { return kills; }
    public Integer getDeaths() { return deaths; }
    public Integer getAssists() { return assists; }
    public Integer getCs() { return cs; }
}
