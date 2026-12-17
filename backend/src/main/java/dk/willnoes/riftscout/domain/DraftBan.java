package dk.willnoes.riftscout.domain;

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

/** One ban in a draft. banOrder is 1-5 within the side. */
@Entity
public class DraftBan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "draft_id")
    private Draft draft;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Side side;

    private int banOrder;

    @Column(nullable = false)
    private String champion;

    protected DraftBan() {
    }

    public DraftBan(Side side, int banOrder, String champion) {
        this.side = side;
        this.banOrder = banOrder;
        this.champion = champion;
    }

    public Long getId() { return id; }
    public Draft getDraft() { return draft; }
    void setDraft(Draft draft) { this.draft = draft; }
    public Side getSide() { return side; }
    public int getBanOrder() { return banOrder; }
    public String getChampion() { return champion; }
}
