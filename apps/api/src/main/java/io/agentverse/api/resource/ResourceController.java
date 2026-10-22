package io.agentverse.api.resource;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/resources")
public class ResourceController {
    private final ResourceSearchService resourceSearchService;

    public ResourceController(ResourceSearchService resourceSearchService) {
        this.resourceSearchService = resourceSearchService;
    }

    @GetMapping
    public ResourcePage search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String protocol,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return resourceSearchService.search(query, type, protocol, page, size);
    }

    @GetMapping("/{id}")
    public ResourceRecord getById(@PathVariable String id) {
        return resourceSearchService.getById(id);
    }
}
