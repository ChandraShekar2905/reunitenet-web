package com.reunitenet.web;

import com.reunitenet.service.ReferenceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReferenceController {
    private final ReferenceService reference;

    public ReferenceController(ReferenceService reference) { this.reference = reference; }

    @GetMapping("/api/reference")
    public ReferenceData get() {
        return new ReferenceData(
                reference.regions().stream()
                        .map(r -> new ReferenceData.RegionOption(r.getRegionId(), r.getName(), r.getState())).toList(),
                reference.incidents().stream()
                        .map(i -> new ReferenceData.IncidentOption(i.getIncidentId(), i.getName(), i.getType())).toList());
    }
}
