package dk.willnoes.riftscout.repo;

import dk.willnoes.riftscout.domain.Series;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeriesRepository extends JpaRepository<Series, Long> {
}
