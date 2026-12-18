package com.reunitenet.web;

import com.reunitenet.service.FacilityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class FacilityController {
    private final FacilityService facilities;

    public FacilityController(FacilityService facilities) { this.facilities = facilities; }

    @GetMapping("/api/facilities")
    public List<FacilityView> list() {
        return facilities.facilitiesWithCounts().stream().map(FacilityView::of).toList();
    }
}
