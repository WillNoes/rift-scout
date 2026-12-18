package dk.willnoes.riftscout.domain;

import dk.willnoes.riftscout.model.SeriesFormat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/** A set of games against the same opponent: Bo3, Bo5 or a fixed number of games, optionally fearless. */
@Entity
@Table(name = "draft_series")
public class Series {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SeriesFormat format;

    /** Bo3 = 3, Bo5 = 5, "3 games" = 3. */
    private int games;

    private boolean fearless;

    @OneToMany(mappedBy = "series")
    @OrderBy("gameNumber ASC")
    private List<Draft> drafts = new ArrayList<>();

    protected Series() {
    }

    public Series(SeriesFormat format, int games, boolean fearless) {
        this.format = format;
        this.games = games;
        this.fearless = fearless;
    }

    /** "Bo3 fearless", "3 games", ... */
    public String describe() {
        String base = format == SeriesFormat.BEST_OF ? "Bo" + games : games + " games";
        return fearless ? base + " fearless" : base;
    }

    public Long getId() { return id; }
    public SeriesFormat getFormat() { return format; }
    public int getGames() { return games; }
    public boolean isFearless() { return fearless; }
    public List<Draft> getDrafts() { return drafts; }
}
