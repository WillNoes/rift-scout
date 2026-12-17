package dk.willnoes.riftscout.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    /** True for your own team; everything else is an opponent you scout. */
    private boolean ours;

    @Column(length = 2000)
    private String notes;

    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("role ASC, id ASC")
    private List<Player> players = new ArrayList<>();

    protected Team() {
    }

    public Team(String name, boolean ours) {
        this.name = name;
        this.ours = ours;
    }

    public void addPlayer(Player player) {
        player.setTeam(this);
        players.add(player);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isOurs() { return ours; }
    public void setOurs(boolean ours) { this.ours = ours; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<Player> getPlayers() { return players; }
}
