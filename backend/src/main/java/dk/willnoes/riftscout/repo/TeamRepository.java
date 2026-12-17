package dk.willnoes.riftscout.repo;

import dk.willnoes.riftscout.domain.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {
    List<Team> findAllByOrderByOursDescNameAsc();

    Optional<Team> findFirstByOursTrueOrderByIdAsc();

    boolean existsByNameIgnoreCase(String name);
}
