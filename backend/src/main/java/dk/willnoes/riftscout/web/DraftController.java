package dk.willnoes.riftscout.web;

import dk.willnoes.riftscout.service.DraftService;
import dk.willnoes.riftscout.web.ApiDtos.DraftDto;
import dk.willnoes.riftscout.web.ApiDtos.DraftRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/drafts")
public class DraftController {

    private final DraftService drafts;

    public DraftController(DraftService drafts) {
        this.drafts = drafts;
    }

    @GetMapping
    public List<DraftDto> list(@RequestParam(required = false) Long teamId) {
        return drafts.list(teamId);
    }

    @GetMapping("/{id}")
    public DraftDto get(@PathVariable long id) {
        return drafts.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DraftDto create(@Valid @RequestBody DraftRequest req) {
        return drafts.create(req);
    }

    @PutMapping("/{id}")
    public DraftDto update(@PathVariable long id, @Valid @RequestBody DraftRequest req) {
        return drafts.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        drafts.delete(id);
    }
}
