package dk.willnoes.riftscout.config;

import dk.willnoes.riftscout.domain.Player;
import dk.willnoes.riftscout.domain.Team;
import dk.willnoes.riftscout.repo.TeamRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * On the very first start (empty database), creates your team with the five Riot IDs from your op.gg multisearch.
 * Roles are left empty; set them in the app. Edit ROSTER below or delete this class if you don't want it.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    static final String TEAM_NAME = "Our team";
    static final List<String[]> ROSTER = List.of(
            new String[]{"bubbles", "ppgeu"},
            new String[]{"noerring", "euw"},
            new String[]{"prey", "rat"},
            new String[]{"risskovdreng", "8240"},
            new String[]{"aSenseless", "EUW"}
    );

    private final TeamRepository teams;

    public DataSeeder(TeamRepository teams) {
        this.teams = teams;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (teams.count() > 0) return;
        Team ours = new Team(TEAM_NAME, true);
        for (String[] id : ROSTER) {
            ours.addPlayer(new Player(id[0], id[1], null));
        }
        teams.save(ours);
        log.info("Created '{}' with {} players. Rename it and set roles in the app.", TEAM_NAME, ROSTER.size());
    }
}
