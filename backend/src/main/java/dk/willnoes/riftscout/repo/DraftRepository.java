package dk.willnoes.riftscout.repo;

import dk.willnoes.riftscout.domain.Draft;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DraftRepository extends JpaRepository<Draft, Long> {

    List<Draft> findAllByOrderByPlayedAtDescIdDesc();

    @Query("select d from Draft d where d.blueTeam.id = :teamId or d.redTeam.id = :teamId order by d.playedAt desc, d.id desc")
    List<Draft> findByTeam(Long teamId);

    @Query("select count(d) from Draft d where d.blueTeam.id = :teamId or d.redTeam.id = :teamId")
    long countByTeam(Long teamId);
}
