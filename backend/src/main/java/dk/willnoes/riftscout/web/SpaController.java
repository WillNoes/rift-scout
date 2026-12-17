package dk.willnoes.riftscout.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the built React app (copied into resources/static by `npm run build`) for the frontend's
 * client-side routes, so reloading e.g. /teams/3 works. Add new frontend routes here too.
 */
@Controller
public class SpaController {

    @GetMapping({"/", "/teams", "/teams/**", "/players/**", "/drafts", "/drafts/**", "/settings"})
    public String index() {
        return "forward:/index.html";
    }
}
