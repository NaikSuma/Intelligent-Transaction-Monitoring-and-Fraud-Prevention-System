
package com.project.frauddetection.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.project.frauddetection.repository.AlertRepository;
import com.project.frauddetection.model.Alert;

@RestController
@RequestMapping("/alerts")
public class AlertController {

    private final AlertRepository alertRepository;

    // Constructor injection
    public AlertController(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    // GET ALL ALERTS - ADMIN AND ANALYST
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    @GetMapping
    public List<Alert> getAlerts() {
        return alertRepository.findAll();
    }
}
