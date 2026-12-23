package com.reunitenet.web;

import com.reunitenet.service.AlertService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AlertController {
    private final AlertService alerts;

    public AlertController(AlertService alerts) { this.alerts = alerts; }

    @GetMapping("/api/alerts")
    public List<AlertView> recent() {
        return alerts.recent().stream().map(AlertView::of).toList();
    }
}
