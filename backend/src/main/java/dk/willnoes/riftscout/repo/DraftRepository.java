package dk.willnoes.riftscout.repo;

import dk.willnoes.riftscout.domain.Draft;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DraftRepository extends JpaRepository<Draft, Long> {

    List<Draft> findAllByOrderByPlayedAtDescIdDesc();

    @Query("select d from Draft d left join d.blueTeam b left join d.redTeam r where b.id = :teamId or r.id = :teamId order by d.playedAt desc, d.id desc")
    List<Draft> findByTeam(Long teamId);

    @Query("select count(d) from Draft d left join d.blueTeam b left join d.redTeam r where b.id = :teamId or r.id = :teamId")
    long countByTeam(Long teamId);
}
