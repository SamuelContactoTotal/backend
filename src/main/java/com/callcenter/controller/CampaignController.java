package com.callcenter.controller;

import com.callcenter.dto.CampaignDTO;
import com.callcenter.model.Campaign;
import com.callcenter.service.CampaignService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/campaigns")
public class CampaignController {

    private static final Logger logger = LoggerFactory.getLogger(CampaignController.class);

    @Autowired
    private CampaignService campaignService;

    @GetMapping
    public ResponseEntity<Page<Campaign>> getAllCampaigns(Pageable pageable) {
        logger.debug("Getting all campaigns with pagination");
        Page<Campaign> campaigns = campaignService.getAllCampaigns(pageable);
        return ResponseEntity.ok(campaigns);
    }

    @GetMapping("/list")
    public ResponseEntity<List<Campaign>> getAllCampaignsList() {
        logger.debug("Getting all campaigns list");
        List<Campaign> campaigns = campaignService.getAllCampaigns();
        return ResponseEntity.ok(campaigns);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Campaign> getCampaignById(@PathVariable Long id) {
        logger.debug("Getting campaign by id: {}", id);
        Campaign campaign = campaignService.getCampaignById(id);
        return ResponseEntity.ok(campaign);
    }

    @GetMapping("/{id}/statistics")
    public ResponseEntity<CampaignDTO> getCampaignStatistics(@PathVariable Long id) {
        logger.debug("Getting campaign statistics for id: {}", id);
        CampaignDTO statistics = campaignService.getCampaignStatistics(id);
        return ResponseEntity.ok(statistics);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Campaign> createCampaign(@Valid @RequestBody Campaign campaign) {
        logger.info("Creating new campaign: {}", campaign.getName());
        Campaign createdCampaign = campaignService.createCampaign(campaign);
        return ResponseEntity.ok(createdCampaign);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Campaign> updateCampaign(
            @PathVariable Long id,
            @Valid @RequestBody Campaign campaign) {
        logger.info("Updating campaign: {}", id);
        Campaign updatedCampaign = campaignService.updateCampaign(id, campaign);
        return ResponseEntity.ok(updatedCampaign);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<?> deleteCampaign(@PathVariable Long id) {
        logger.info("Deleting campaign: {}", id);
        campaignService.deleteCampaign(id);
        return ResponseEntity.ok().body("Campaign deleted successfully");
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Campaign> startCampaign(@PathVariable Long id) {
        logger.info("Starting campaign: {}", id);
        Campaign campaign = campaignService.startCampaign(id);
        return ResponseEntity.ok(campaign);
    }

    @PostMapping("/{id}/pause")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Campaign> pauseCampaign(@PathVariable Long id) {
        logger.info("Pausing campaign: {}", id);
        Campaign campaign = campaignService.pauseCampaign(id);
        return ResponseEntity.ok(campaign);
    }

    @PostMapping("/{id}/stop")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR')")
    public ResponseEntity<Campaign> stopCampaign(@PathVariable Long id) {
        logger.info("Stopping campaign: {}", id);
        Campaign campaign = campaignService.stopCampaign(id);
        return ResponseEntity.ok(campaign);
    }

    @GetMapping("/active")
    public ResponseEntity<List<Campaign>> getActiveCampaigns() {
        logger.debug("Getting active campaigns");
        List<Campaign> campaigns = campaignService.getActiveCampaigns();
        return ResponseEntity.ok(campaigns);
    }
}
