package dk.willnoes.riftscout.repo;

import dk.willnoes.riftscout.domain.AppSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppSettingRepository extends JpaRepository<AppSetting, String> {
}
