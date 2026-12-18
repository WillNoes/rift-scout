package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.service.DraftService;
import dk.willnoes.riftscout.web.ApiDtos.SeriesDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/series")
public class SeriesController {

    private final DraftService drafts;

    public SeriesController(DraftService drafts) {
        this.drafts = drafts;
    }

    /** The series with all its games, whether it's finished, and the next game number. */
    @GetMapping("/{id}")
    public SeriesDto get(@PathVariable long id) {
        return drafts.getSeries(id);
    }
}
