package dk.willnoes.riftscout.repo;

import dk.willnoes.riftscout.domain.DraftPick;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DraftPickRepository extends JpaRepository<DraftPick, Long> {

    @Query("select p from DraftPick p join fetch p.draft where p.player.id = :playerId")
    List<DraftPick> findByPlayerIdWithDraft(Long playerId);

    @Modifying
    @Query("update DraftPick p set p.player = null where p.player.id = :playerId")
    void unlinkPlayer(Long playerId);
}
