package dk.willnoes.riftscout.repo;

import dk.willnoes.riftscout.domain.PlayerMatch;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface PlayerMatchRepository extends JpaRepository<PlayerMatch, Long> {

    List<PlayerMatch> findByPlayerIdAndQueueIdIn(Long playerId, Collection<Integer> queueIds);

    List<PlayerMatch> findByPlayerIdOrderByGameStartDesc(Long playerId, Pageable pageable);

    @Query("select m.matchId from PlayerMatch m where m.player.id = :playerId")
    Set<String> findMatchIdsByPlayerId(Long playerId);

    long countByPlayerId(Long playerId);

    @Modifying
    @Query("delete from PlayerMatch m where m.player.id = :playerId")
    void deleteByPlayerId(Long playerId);
}
